// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.playlists.store

import app.campfire.CampfireDatabase
import app.campfire.account.api.UrlHydrator
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.model.LibraryId
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaType
import app.campfire.core.model.Media
import app.campfire.core.model.Playlist
import app.campfire.core.model.PlaylistId
import app.campfire.core.model.UserId
import app.campfire.core.time.FatherTime
import app.campfire.data.PlaylistItemJoin
import app.campfire.data.Playlists
import app.campfire.data.mapping.asDbModel
import app.campfire.data.mapping.asDomainModel
import app.campfire.data.mapping.asEpisodeDbModel
import app.campfire.data.mapping.dao.LibraryItemDao
import app.cash.sqldelight.SuspendingTransactionWithoutReturn
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import org.mobilenativefoundation.store.store5.SourceOfTruth

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistsSourceOfTruthFactory(
  private val db: CampfireDatabase,
  private val libraryItemDao: LibraryItemDao,
  private val dispatcherProvider: DispatcherProvider,
  private val urlHydrator: UrlHydrator,
  private val fatherTime: FatherTime,
) {

  fun create(): SourceOfTruth<PlaylistsStore.Operation, List<Playlist>, PlaylistsStore.Output> {
    return SourceOfTruth.of(
      reader = { operation -> handleRead(operation) },
      writer = { operation, playlists -> handleWrite(operation, playlists) },
      delete = { operation ->
        require(operation is PlaylistsStore.Operation.Mutation.Delete)
        handleDelete(operation)
      },
    )
  }

  private fun handleRead(operation: PlaylistsStore.Operation): Flow<PlaylistsStore.Output> {
    require(operation is PlaylistsStore.Operation.All || operation is PlaylistsStore.Operation.Single)
    return when (operation) {
      is PlaylistsStore.Operation.All -> readAll(operation.userId, operation.libraryId)
      is PlaylistsStore.Operation.Single -> readSingle(operation.playlistId, operation.isCreatedId)
    }
  }

  private fun readAll(userId: UserId, libraryId: LibraryId): Flow<PlaylistsStore.Output.Collection> {
    return db.playlistsQueries.selectByLibraryId(libraryId, userId)
      .asFlow()
      .mapToList(dispatcherProvider.databaseRead)
      .mapLatest { playlists ->
        playlists.map { playlist ->
          val items = hydratePlaylistItems(playlist.id, maxCovers = MaxCoverHydration)
          playlist.asDomainModel(items)
        }
      }
      .map { PlaylistsStore.Output.Collection(it) }
  }

  private fun readSingle(playlistId: PlaylistId, isCreatedId: Boolean): Flow<PlaylistsStore.Output.Single> {
    return if (isCreatedId) {
      db.playlistsQueries.selectByCreatedId(playlistId)
    } else {
      db.playlistsQueries.selectById(playlistId)
    }
      .asFlow()
      .mapToOneOrNull(dispatcherProvider.databaseRead)
      .mapNotNull { playlist ->
        playlist?.let { p ->
          val items = hydratePlaylistItems(p.id)
          p.asDomainModel(items)
        }
      }
      .map { PlaylistsStore.Output.Single(it) }
  }

  private suspend fun hydratePlaylistItems(
    playlistId: PlaylistId,
    maxCovers: Int? = null,
  ): List<Playlist.Item.Expanded> {
    // Get junction entries (carries episodeId and ordering).
    val junctionEntries = db.playlistItemJoinQueries
      .selectForPlaylist(playlistId)
      .awaitAsList()

    return junctionEntries.mapIndexedNotNull { index, junction ->
      val resolvedEpisodeId = junction.episodeId.takeIf { it.isNotEmpty() }
      if (maxCovers != null && index >= maxCovers) {
        // Beyond the cover limit for list display: preserve count, ordering, and ID keys
        // without executing heavy disk queries for unused metadata.
        Playlist.Item.Expanded(
          index = index,
          libraryItemId = junction.libraryItemId,
          episodeId = resolvedEpisodeId,
          libraryItem = stubLibraryItem(junction.libraryItemId),
          episode = null,
        )
      } else {
        val libraryItem = libraryItemDao.hydrateLightweightById(junction.libraryItemId)
          ?: return@mapIndexedNotNull null
        val episode = resolvedEpisodeId?.let { episodeId ->
          (libraryItem.media as? Media.Podcast)
            ?.episodes
            ?.firstOrNull { it.id == episodeId }
            ?: db.podcastEpisodeQueries
              .selectForId(episodeId)
              .awaitAsOneOrNull()
              ?.let { row ->
                val track = db.podcastEpisodeAudioTrackQueries
                  .selectForEpisodeId(episodeId)
                  .awaitAsOneOrNull()
                  ?.asDomainModel(urlHydrator)
                row.asDomainModel(audioTrack = track)
              }
        }
        Playlist.Item.Expanded(
          index = index,
          libraryItemId = junction.libraryItemId,
          episodeId = resolvedEpisodeId,
          libraryItem = libraryItem,
          episode = episode,
        )
      }
    }
  }

  private fun stubLibraryItem(id: LibraryItemId): LibraryItem {
    return LibraryItem(
      id = id,
      ino = "",
      libraryId = "",
      oldLibraryId = null,
      folderId = "",
      path = "",
      relPath = "",
      isFile = false,
      mtimeMs = 0L,
      ctimeMs = 0L,
      birthtimeMs = 0L,
      isMissing = false,
      isInvalid = false,
      mediaType = MediaType.Book,
      numFiles = 0,
      sizeInBytes = 0L,
      addedAtMillis = 0L,
      updatedAtMillis = 0L,
      media = Media.Book(
        id = id,
        metadata = Media.Metadata.Book(
          title = "",
          titleIgnorePrefix = null,
          subtitle = null,
          authorName = null,
          authorNameLastFirst = null,
          narratorName = null,
          seriesName = null,
          series = emptyList(),
          genres = emptyList(),
          publishedYear = null,
          publishedDate = null,
          publisher = null,
          description = null,
          ISBN = null,
          ASIN = null,
          language = null,
          isExplicit = false,
          isAbridged = false,
        ),
        coverImageUrl = "",
        coverPath = null,
        tags = emptyList(),
        numTracks = 0,
        numAudioFiles = 0,
        numChapters = 0,
        numMissingParts = 0,
        numInvalidAudioFiles = 0,
        durationInMillis = 0L,
        sizeInBytes = 0L,
      ),
    )
  }

  companion object {
    private const val MaxCoverHydration = 8
  }

  private suspend fun handleWrite(
    operation: PlaylistsStore.Operation,
    playlists: List<Playlist> = emptyList(),
  ) {
    when (operation) {
      is PlaylistsStore.Operation.All -> writeAll(operation.userId, operation.libraryId, playlists)
      is PlaylistsStore.Operation.Single -> writeSingle(operation.userId, operation.libraryId, playlists.first())
      is PlaylistsStore.Operation.Mutation.Create -> writeCreate(operation)
      is PlaylistsStore.Operation.Mutation.Update -> writeUpdate(operation)
      is PlaylistsStore.Operation.Mutation.Add -> handleAdd(operation)
      is PlaylistsStore.Operation.Mutation.BatchAdd -> handleBatchAdd(operation)
      is PlaylistsStore.Operation.Mutation.Remove -> handleRemove(operation)
      is PlaylistsStore.Operation.Mutation.Delete -> handleDelete(operation)
      is PlaylistsStore.Operation.Mutation.FromCollection -> {
        // No-op for SoT write; the updater handles persisting the server response
      }
    }
  }

  private suspend fun writeAll(
    userId: UserId,
    libraryId: LibraryId,
    playlists: List<Playlist>,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.transaction {
      // Delete any existing entries that no longer exist for this user & library
      if (playlists.isEmpty()) {
        db.playlistsQueries.deleteAllForLibrary(userId = userId, libraryId = libraryId)
      } else {
        db.playlistsQueries.deleteOld(userId = userId, libraryId = libraryId, ids = playlists.map { it.id })
      }
      db.playlistItemJoinQueries.deleteOrphaned()

      playlists.forEach { playlist ->
        // Insert playlist
        db.playlistsQueries.insert(playlist.asDbModel(userId, libraryId))

        // Replace, not add to, the playlist's items so removed ones don't linger
        db.playlistItemJoinQueries.delete(playlist.id)

        // Insert the playlist items
        playlist.items.forEachIndexed { index, item ->
          writePlaylistItem(playlist.id, item, index)
        }
      }
    }
  }

  internal suspend fun writeSingle(
    userId: UserId,
    libraryId: LibraryId,
    playlist: Playlist,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.transaction {
      // Insert playlist
      db.playlistsQueries.insert(playlist.asDbModel(userId, libraryId))

      // Replace, not add to, the playlist's items so removed ones don't linger
      db.playlistItemJoinQueries.delete(playlist.id)

      // Insert the playlist items
      playlist.items.forEachIndexed { index, item ->
        writePlaylistItem(playlist.id, item, index)
      }
    }
  }

  /**
   * Write a single playlist item: the library item row, the junction row, and (for
   * podcast episode entries) the episode row.
   *
   * For podcasts the server returns a *minified* libraryItem (no episodes array) inside
   * the playlist payload — using INSERT OR REPLACE on the libraryItem would cascade-delete
   * any episodes previously cached from a podcast detail fetch. We use ignoreOnInsert so
   * the existing podcast cache is preserved, then write the playlist's specific episode
   * row separately so it's available even when no full podcast fetch has happened.
   */
  private suspend fun SuspendingTransactionWithoutReturn.writePlaylistItem(
    playlistId: PlaylistId,
    item: Playlist.Item.Expanded,
    order: Int,
  ) {
    libraryItemDao.insert(
      item = item.libraryItem,
      asTransaction = false,
      ignoreOnInsert = true,
    )

    // Persist the resolved episode (if any) so the hydration path can find it.
    val podcast = item.libraryItem.media as? Media.Podcast
    val episode = item.episode
    if (podcast != null && episode != null) {
      db.podcastEpisodeQueries.insert(
        episode.asDbModel(podcastMediaId = podcast.id),
      )
      episode.audioTrack?.let { track ->
        db.podcastEpisodeAudioTrackQueries.insert(
          track.asEpisodeDbModel(episodeId = episode.id, urlHydrator = urlHydrator),
        )
      }
    }

    db.playlistItemJoinQueries.insert(
      PlaylistItemJoin(
        playlistId = playlistId,
        libraryItemId = item.libraryItemId,
        episodeId = item.episodeId.orEmpty(),
        itemOrder = order,
      ),
    )
  }

  private suspend fun writeCreate(
    mutation: PlaylistsStore.Operation.Mutation.Create,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.transaction {
      db.playlistsQueries
        .insert(
          Playlists(
            id = mutation.creationId,
            creationId = mutation.creationId,
            userId = mutation.userId,
            name = mutation.name,
            description = mutation.description,
            libraryId = mutation.libraryId,
            lastUpdated = fatherTime.nowInEpochMillis(),
            createdAt = fatherTime.nowInEpochMillis(),
          ),
        )

      mutation.items.forEachIndexed { index, item ->
        db.playlistItemJoinQueries.insert(
          PlaylistItemJoin(
            playlistId = mutation.creationId,
            libraryItemId = item.libraryItemId,
            episodeId = item.episodeId.orEmpty(),
            itemOrder = index,
          ),
        )
      }
    }
  }

  private suspend fun writeUpdate(
    mutation: PlaylistsStore.Operation.Mutation.Update,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.transaction {
      db.playlistsQueries.updateName(
        name = mutation.name,
        lastUpdated = fatherTime.nowInEpochMillis(),
        id = mutation.id,
      )
      if (mutation.description != null) {
        db.playlistsQueries.updateDescription(
          description = mutation.description,
          lastUpdated = fatherTime.nowInEpochMillis(),
          id = mutation.id,
        )
      }

      // Replace all junction entries with the updated items list
      db.playlistItemJoinQueries.delete(mutation.id)
      mutation.items.forEachIndexed { index, item ->
        db.playlistItemJoinQueries.insert(
          PlaylistItemJoin(
            playlistId = mutation.id,
            libraryItemId = item.libraryItemId,
            episodeId = item.episodeId.orEmpty(),
            itemOrder = index,
          ),
        )
      }
    }
  }

  private suspend fun handleAdd(
    mutation: PlaylistsStore.Operation.Mutation.Add,
  ) = withContext(dispatcherProvider.databaseRead) {
    val playlistCount = db.playlistItemJoinQueries
      .countForPlaylist(mutation.playlistId)
      .awaitAsOne()

    withContext(dispatcherProvider.databaseWrite) {
      db.playlistItemJoinQueries.insert(
        PlaylistItemJoin(
          playlistId = mutation.playlistId,
          libraryItemId = mutation.item.libraryItemId,
          episodeId = mutation.item.episodeId.orEmpty(),
          itemOrder = playlistCount.toInt(),
        ),
      )
    }
  }

  private suspend fun handleBatchAdd(
    mutation: PlaylistsStore.Operation.Mutation.BatchAdd,
  ) = withContext(dispatcherProvider.databaseWrite) {
    val existing = db.playlistItemJoinQueries
      .selectForPlaylist(mutation.playlistId)
      .awaitAsList()
    val existingKeys = existing.map { it.libraryItemId to it.episodeId }.toHashSet()
    var nextOrder = (existing.maxOfOrNull { it.itemOrder } ?: -1) + 1

    db.transaction {
      mutation.items.forEach { item ->
        val episodeId = item.episodeId.orEmpty()
        if (existingKeys.add(item.libraryItemId to episodeId)) {
          db.playlistItemJoinQueries.insert(
            PlaylistItemJoin(
              playlistId = mutation.playlistId,
              libraryItemId = item.libraryItemId,
              episodeId = episodeId,
              itemOrder = nextOrder++,
            ),
          )
        }
      }
    }
  }

  private suspend fun handleRemove(
    mutation: PlaylistsStore.Operation.Mutation.Remove,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.playlistItemJoinQueries.deleteForItem(
      playlistId = mutation.playlistId,
      libraryItemId = mutation.item.libraryItemId,
      episodeId = mutation.item.episodeId.orEmpty(),
    )
  }

  private suspend fun handleDelete(
    mutation: PlaylistsStore.Operation.Mutation.Delete,
  ) = withContext(dispatcherProvider.databaseWrite) {
    db.transaction {
      db.playlistItemJoinQueries.delete(mutation.id)
      db.playlistsQueries.delete(mutation.id)
    }
  }
}
