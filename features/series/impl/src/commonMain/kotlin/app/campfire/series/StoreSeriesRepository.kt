// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series

import app.campfire.CampfireDatabase
import app.campfire.account.api.UrlHydrator
import app.campfire.core.coroutines.CoroutineScopeHolder
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.UserScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.extensions.with
import app.campfire.core.filter.ContentFilter
import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import app.campfire.core.model.LibraryId
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.Series
import app.campfire.core.model.SeriesId
import app.campfire.core.model.User
import app.campfire.core.model.UserId
import app.campfire.core.model.sortedBySeriesSequence
import app.campfire.core.session.UserSession
import app.campfire.core.session.serverUrl
import app.campfire.core.settings.ContentSortMode
import app.campfire.core.settings.SortDirection
import app.campfire.data.Series as DbSeries
import app.campfire.data.SeriesBookJoin
import app.campfire.data.ShelfJoin
import app.campfire.network.models.MinifiedBookMetadata
import app.campfire.network.models.Shelf as NetworkShelf
import app.campfire.data.mapping.asDbModel
import app.campfire.data.mapping.asDomainModel
import app.campfire.data.mapping.asFetcherResult
import app.campfire.data.mapping.model.mapToLibraryItemWithProgress
import app.campfire.data.mapping.store.debugLogging
import app.campfire.db.updatePrimarySeriesSequence
import app.campfire.network.AudioBookShelfApi
import app.campfire.network.models.LibraryItemFilter
import app.campfire.network.models.LibraryItemMinified
import app.campfire.series.api.SeriesRepository
import app.campfire.series.api.paging.SeriesPager
import app.campfire.series.paging.SeriesPagerFactory
import app.campfire.series.paging.SeriesPagingInput
import app.campfire.series.store.SeriesStore
import app.campfire.user.api.UserRepository
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.MemoryPolicy
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.StoreBuilder
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.StoreReadResponseOrigin
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get

@SingleIn(UserScope::class)
@ContributesBinding(UserScope::class)
@Inject
class StoreSeriesRepository(
  private val userSession: UserSession,
  private val api: AudioBookShelfApi,
  private val db: CampfireDatabase,
  private val userRepository: UserRepository,
  private val urlHydrator: UrlHydrator,
  private val dispatcherProvider: DispatcherProvider,
  private val seriesStoreFactory: SeriesStore.Factory,
  private val seriesPagerFactory: SeriesPagerFactory,
  @ForScope(UserScope::class) private val coroutineScopeHolder: CoroutineScopeHolder,
) : SeriesRepository {

  private val serverUrl by lazy {
    userSession.serverUrl
      ?: throw IllegalStateException("Only logged-in users can fetch the list of series")
  }

  private val seriesStore by lazy { seriesStoreFactory.create() }

  data class SeriesItems(
    val userId: UserId,
    val libraryId: LibraryId,
    val seriesId: SeriesId,
  )

  data class SeriesNetworkResult(
    val series: app.campfire.network.models.Series,
    val books: List<LibraryItemMinified.Book>,
  )

  @Deprecated("This store interface needs to be extracted and updated to account for the APIs eccentricities")
  @OptIn(ExperimentalEncodingApi::class)
  private val libraryItemStore = StoreBuilder.from(
    fetcher = Fetcher.ofResult { s: SeriesItems ->
      withContext(dispatcherProvider.io) {
        val series = async { api.getSeriesById(s.libraryId, s.seriesId) }
        val books = async {
          runCatching {
            api.getLibraryItemsMinified(
              libraryId = s.libraryId,
              filter = LibraryItemFilter(
                group = "series",
                value = s.seriesId,
              ),
              // The server's series order, kept for books whose sequence we can't read.
              sortMode = "sequence",
            ).getOrNull()
          }.getOrNull()
        }

        val seriesResult = series.await()
        val minifiedResponse = books.await()

        seriesResult.map { seriesObj ->
          val minifiedBooks = minifiedResponse?.data?.filterIsInstance<LibraryItemMinified.Book>()
          val resolvedBooks = seriesObj.books?.takeIf { it.isNotEmpty() }
            ?: minifiedBooks?.takeIf { it.isNotEmpty() }
            ?: emptyList()
          SeriesNetworkResult(
            series = seriesObj,
            books = resolvedBooks,
          )
        }.asFetcherResult()
      }
    },
    sourceOfTruth = SourceOfTruth.of(
      reader = { s: SeriesItems ->
        db.libraryItemsQueries
          .selectForSeries(
            userId = s.userId,
            seriesId = s.seriesId,
            mapper = ::mapToLibraryItemWithProgress,
          )
          .asFlow()
          .mapToList(dispatcherProvider.databaseRead)
          .map { items ->
            items.map { it.asDomainModel(urlHydrator) }
          }
          .map {
            // Store REALLY doesn't like empty lists as a state from the database
            // and can cause some odd emissions in certain circumstances and breaking
            // of the state machine as an empty list will appear as a valid return from
            // the SoT and then not load from network, etc.
            it.takeIf { it.isNotEmpty() }
          }
      },
      writer = { s, networkResult ->
        withContext(dispatcherProvider.databaseWrite) {
          db.transaction {
            // Insert the series first,
            val series = networkResult.series.asDbModel(s.userId, s.libraryId)
            db.seriesQueries.insertOrIgnore(series)

            // This is the series' full book list, so replace its links rather than adding to
            // them — books removed from the series (or the server) would otherwise linger.
            if (networkResult.books.isNotEmpty()) {
              db.seriesBookJoinQueries.deleteForSeries(s.seriesId)
            }

            // Insert the books in reading order. The server lists them by
            // CAST(sequence AS FLOAT), which mis-orders dated series, so their join positions
            // come from our own order instead.
            networkResult.books
              .mapIndexed { index, item ->
                item to item.media.asDbModel(item.id, fallbackSeriesSequence = (index + 1).toDouble())
              }
              .sortedBySeriesSequence { (_, media) -> media.metadata_series?.find { it.id == s.seriesId } }
              .forEachIndexed { index, (item, media) ->
                val libraryItem = item.asDbModel(serverUrl)
                db.libraryItemsQueries.insertOrIgnore(libraryItem)
                db.mediaQueries.insertOrIgnore(media)

                // Make sure we keep our item series sequence up to date
                db.mediaQueries.updatePrimarySeriesSequence(media)

                // Insert junction entry
                db.seriesBookJoinQueries.insert(
                  SeriesBookJoin(
                    seriesId = s.seriesId,
                    libraryItemId = item.id,
                    position = index.toLong(),
                  ),
                )
              }
          }
        }
      },
    ),
  ).cachePolicy(
    MemoryPolicy.builder<SeriesItems, List<LibraryItem>>()
      .setExpireAfterAccess(5.minutes)
      .build(),
  ).build()

  override fun observeAllSeries(refresh: Boolean): Flow<List<Series>> {
    return userRepository.observeCurrentUser()
      .flatMapLatest { user ->
        val key = SeriesStore.Key(user.id, user.selectedLibraryId)
        seriesStore.stream(StoreReadRequest.cached(key, refresh = refresh))
          .debugLogging("Series")
          .filterNot { it is StoreReadResponse.Loading || it is StoreReadResponse.NoNewData }
          .mapNotNull { response ->
            response.dataOrNull()?.let { series ->
              // While a refresh is in flight an empty local listing just means
              // the network hasn't landed yet — hold for it. Without a refresh
              // the empty listing is the answer.
              val isEmptyNotAllowedForOrigin = refresh &&
                (
                  response.origin is StoreReadResponseOrigin.SourceOfTruth ||
                    response.origin is StoreReadResponseOrigin.Fetcher
                  )
              if (series.isEmpty() && isEmptyNotAllowedForOrigin) {
                return@mapNotNull null
              }

              series.sortedBy { it.name }
            }
          }
      }
  }

  override suspend fun getAllSeries(): List<Series> {
    val user = userRepository.getCurrentUser()
    val key = SeriesStore.Key(user.id, user.selectedLibraryId)
    val series = try {
      seriesStore.fresh(key)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      bark(LogPriority.WARN, throwable = e) { "Failed to fetch the series listing, falling back to the cache" }
      seriesStore.get(key)
    }
    return series.sortedBy { it.name }
  }

  override fun createSeriesPager(
    user: User,
    filter: ContentFilter?,
    sortMode: ContentSortMode,
    sortDirection: SortDirection,
  ): SeriesPager {
    val input = SeriesPagingInput(filter, sortMode, sortDirection)
    return seriesPagerFactory.create(user, input)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeFilteredSeriesCount(
    filter: ContentFilter?,
    sortMode: ContentSortMode,
    sortDirection: SortDirection,
  ): Flow<Int?> {
    return userRepository.observeCurrentUser()
      .flatMapLatest { user ->
        val input = SeriesPagingInput(filter, sortMode, sortDirection)
        db.seriesPageQueries
          .selectOldestPage(
            input = input.databaseKey,
            userId = user.id,
            libraryId = user.selectedLibraryId,
          )
          .asFlow()
          .mapToOneOrNull(dispatcherProvider.databaseRead)
          .map { it?.total }
      }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeSeriesLibraryItems(seriesId: String): Flow<List<LibraryItem>> {
    return userRepository.observeCurrentUser()
      .flatMapLatest { user ->
        val request = StoreReadRequest.cached(
          SeriesItems(user.id, user.selectedLibraryId, seriesId),
          refresh = true,
        )
        libraryItemStore.stream(request)
          .debugLogging("LibraryItemStore::series")
          .mapNotNull { response ->
            response.dataOrNull()
          }.mapLatest { items ->
            // A book can sit in several series; order by its position in this one.
            items.sortedBySeriesSequence(seriesId)
          }.mapLatest { items ->
            val uniqueIds = items.map { it.id }.toSet()
            if (uniqueIds.size != items.size) {
              val duplicateItems = items
                .groupBy { it.id }
                .filter { it.value.size > 1 }
              bark(LogPriority.WARN) {
                "Duplicate LibraryItems found for Series: ${duplicateItems.keys}"
              }

              // Filter out the duplicates to keep the UI from breaking
              return@mapLatest items.toMutableList().apply {
                duplicateItems.forEach { item ->
                  removeAt(indexOfFirst { it.id == item.key })
                }
              }
            }

            items
          }
      }
      .flowOn(dispatcherProvider.databaseRead)
  }

  override suspend fun getSeriesLibraryItems(seriesId: String): List<LibraryItem> {
    val user = userRepository.getCurrentUser()
    val items = runCatching {
      libraryItemStore.fresh(SeriesItems(user.id, user.selectedLibraryId, seriesId))
    }.getOrElse {
      observeSeriesLibraryItems(seriesId).first()
    }
    return items
      .sortedBySeriesSequence(seriesId)
      .distinctBy { it.id }
  }

  private val repositoryScope
    get() = coroutineScopeHolder.get()

  @OptIn(ExperimentalCoroutinesApi::class)
  private val continueSeriesFlow: Flow<List<Series>> by lazy {
    userRepository.observeCurrentUser()
      .distinctUntilChangedBy { it.id to it.selectedLibraryId }
      .flatMapLatest { user ->
        repositoryScope.launch(dispatcherProvider.databaseWrite) {
          runCatching {
            db.transaction {
              db.seriesQueries.insertMissingShelfSeries(user.id)
              db.seriesBookJoinQueries.insertMissingShelfJoins()
              db.seriesBookJoinQueries.insertMissingMediaSeriesJoins()
            }
          }.onFailure {
            bark(LogPriority.WARN, throwable = it) { "Failed to backfill continue series joins" }
          }
        }
        db.seriesQueries
          .selectContinueSeries(
            libraryId = user.selectedLibraryId,
            userId = user.id,
          )
          .asFlow()
          .mapToList(dispatcherProvider.databaseRead)
          .distinctUntilChanged()
          .mapLatest { seriesList ->
            withContext(dispatcherProvider.databaseRead) {
              if (seriesList.isEmpty()) return@withContext emptyList()

              val seriesIds = seriesList.map { it.id }
              val allBooksFlat = db.libraryItemsQueries
                .selectForMultipleSeries(
                  userId = user.id,
                  seriesIds = seriesIds,
                )
                .awaitAsList()

              val booksBySeriesId = allBooksFlat.groupBy { it.joinSeriesId }

              seriesList.map { s ->
                val booksForSeries = booksBySeriesId[s.id] ?: emptyList()
                val sortedBooks = booksForSeries
                  .map { row ->
                    mapToLibraryItemWithProgress(
                      id = row.id, ino = row.ino, libraryId = row.libraryId, oldLibraryItemId = row.oldLibraryItemId,
                      folderId = row.folderId, path = row.path, relPath = row.relPath, isFile = row.isFile,
                      mtimeMs = row.mtimeMs, ctimeMs = row.ctimeMs, birthtimeMs = row.birthtimeMs,
                      addedAt = row.addedAt, updatedAt = row.updatedAt, isMissing = row.isMissing,
                      isInvalid = row.isInvalid, mediaType = row.mediaType, numFiles = row.numFiles,
                      size = row.size, serverUrl = row.serverUrl, mediaId = row.mediaId, coverPath = row.coverPath,
                      tags = row.tags, numTracks = row.numTracks, numAudioFiles = row.numAudioFiles,
                      numChapters = row.numChapters, numMissingParts = row.numMissingParts,
                      numInvalidAudioFiles = row.numInvalidAudioFiles, durationInMillis = row.durationInMillis,
                      sizeInBytes = row.sizeInBytes, propertySize = row.propertySize, ebookFormat = row.ebookFormat,
                      metadata_title = row.metadata_title, metadata_subtitle = row.metadata_subtitle,
                      metadata_genres = row.metadata_genres, metadata_publishedYear = row.metadata_publishedYear,
                      metadata_publishedDate = row.metadata_publishedDate, metadata_publisher = row.metadata_publisher,
                      metadata_description = row.metadata_description, metadata_isbn = row.metadata_isbn,
                      metadata_asin = row.metadata_asin, metadata_language = row.metadata_language,
                      metadata_explicit = row.metadata_explicit, metadata_abridged = row.metadata_abridged,
                      metadata_titleIgnorePrefix = row.metadata_titleIgnorePrefix, metadata_authorName = row.metadata_authorName,
                      metadata_authorNameLF = row.metadata_authorNameLF, metadata_narratorName = row.metadata_narratorName,
                      metadata_seriesName = row.metadata_seriesName, metadata_series_id = row.metadata_series_id,
                      metadata_series_name = row.metadata_series_name, metadata_series_sequence = row.metadata_series_sequence,
                      libraryItemId = row.libraryItemId, metadata_series = row.metadata_series,
                      metadata_narrators = row.metadata_narrators,
                      id_ = row.id_, libraryItemId_ = row.libraryItemId_, userId = row.userId,
                      episodeId = row.episodeId, mediaItemId = row.mediaItemId, mediaItemType = row.mediaItemType,
                      duration = row.duration, progress = row.progress, currentTime = row.currentTime,
                      isFinished = row.isFinished, hideFromContinueListening = row.hideFromContinueListening,
                      ebookLocation = row.ebookLocation, ebookProgress = row.ebookProgress, lastUpdate = row.lastUpdate,
                      startedAt = row.startedAt, finishedAt = row.finishedAt, source = row.source
                    ).asDomainModel(urlHydrator)
                  }
                  .sortedBy { it.media.metadata.seriesSequence?.sequence }

                s.asDomainModel(sortedBooks)
              }
            }
          }
      }
      .shareIn(
        scope = repositoryScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 300_000, replayExpirationMillis = 300_000),
        replay = 1,
      )
  }

  override fun observeContinueSeries(): Flow<List<Series>> = continueSeriesFlow

  override suspend fun refreshContinueSeries(): Result<Unit> {
    return runCatching {
      val user = userRepository.getCurrentUser()
      val networkShelves = api.getPersonalizedHome(
        libraryId = user.selectedLibraryId,
        bustCache = true,
        limit = 50,
      ).getOrThrow()

      val continueShelf = networkShelves.firstOrNull { it.id.startsWith("continue-series") }
        ?: return Result.success(Unit)

      withContext(dispatcherProvider.databaseWrite) {
        db.transaction {
          when (continueShelf) {
            is NetworkShelf.BookShelf -> {
              val books = continueShelf.entities
              books.forEach { item ->
                val libraryItem = item.asDbModel()
                val media = item.media.asDbModel(item.id)
                db.libraryItemsQueries.insertOrIgnore(libraryItem)
                db.mediaQueries.insertOrIgnore(media)

                (item.media.metadata as? MinifiedBookMetadata)?.series?.let { s ->
                  db.seriesQueries.insertOrIgnore(
                    DbSeries(
                      id = s.id,
                      name = s.name,
                      description = null,
                      addedAt = libraryItem.addedAt,
                      updatedAt = libraryItem.updatedAt,
                      userId = user.id,
                      libraryId = user.selectedLibraryId,
                      inProgress = true,
                      hasActiveBook = false,
                      hideFromContinueListening = false,
                      bookInProgressLastUpdate = null,
                      firstBookUnreadId = libraryItem.id,
                    ),
                  )
                  db.seriesBookJoinQueries.insert(
                    SeriesBookJoin(
                      seriesId = s.id,
                      libraryItemId = libraryItem.id,
                      position = null,
                    ),
                  )
                }
              }

              val shelfId = "${continueShelf.id}_${user.id}_${user.selectedLibraryId}"
              db.shelfQueries.deleteJoinsForShelf(shelfId)
              books.forEachIndexed { index, item ->
                db.shelfQueries.insertJoins(
                  ShelfJoin(
                    shelfId = shelfId,
                    entityId = item.id,
                    shelfOrder = index,
                    episodeId = "",
                  ),
                )
              }
            }
            is NetworkShelf.SeriesShelf -> {
              val seriesList = continueShelf.entities
              seriesList.forEach { series ->
                db.seriesQueries.insertOrIgnore(series.asDbModel(user.id, user.selectedLibraryId))
              }
              val shelfId = "${continueShelf.id}_${user.id}_${user.selectedLibraryId}"
              db.shelfQueries.deleteJoinsForShelf(shelfId)
              seriesList.forEachIndexed { index, series ->
                db.shelfQueries.insertJoins(
                  ShelfJoin(
                    shelfId = shelfId,
                    entityId = series.id,
                    shelfOrder = index,
                    episodeId = "",
                  ),
                )
              }
            }
            else -> Unit
          }

          db.seriesQueries.insertMissingShelfSeries(user.id)
          db.seriesBookJoinQueries.insertMissingShelfJoins()
          db.seriesBookJoinQueries.insertMissingMediaSeriesJoins()
        }
      }
    }
  }
}
