// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.home.ui

import app.campfire.analytics.events.AnalyticEvent
import app.campfire.analytics.test.FakeAnalytics
import app.campfire.audioplayer.battery.BatteryOptimization
import app.campfire.audioplayer.battery.NoOpBatteryOptimization
import app.campfire.bookinfo.api.ProviderId
import app.campfire.bookinfo.api.ProviderSeriesEntry
import app.campfire.bookinfo.api.UpcomingRelease
import app.campfire.bookinfo.test.FakeBookInfoRegistry
import app.campfire.common.screens.AuthorDetailScreen
import app.campfire.common.screens.HomeScreen
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.common.test.mediaProgress
import app.campfire.core.coroutines.LoadState
import app.campfire.core.lifecycle.ForegroundResumeTracker
import app.campfire.core.lifecycle.NoOpForegroundResumeTracker
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.model.ShelfEntity
import app.campfire.core.model.ShelfType
import app.campfire.core.offline.OfflineStatus
import app.campfire.home.api.FeedResponse
import app.campfire.home.api.model.Shelf
import app.campfire.home.api.model.ShelfIds
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.offline.Download
import app.campfire.offline.DownloadContent
import app.campfire.offline.ItemDownloads
import app.campfire.offline.statusOf
import app.campfire.offline.test.FakeDownloads
import app.campfire.user.api.MediaProgressKey
import app.campfire.user.test.FakeMediaProgressRepository
import app.campfire.updates.source.AppUpdate
import app.campfire.updates.source.AppUpdateProgress
import app.campfire.updates.source.AppUpdateSource
import kotlinx.coroutines.flow.Flow
import assertk.Assert
import assertk.all
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.index
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import assertk.assertions.key
import assertk.assertions.prop
import app.campfire.bookinfo.api.BookInfoRegistry
import app.campfire.home.api.HomeRepository
import app.campfire.libraries.test.FakeLibraryItemRepository
import app.campfire.series.test.FakeSeriesRepository
import app.campfire.settings.test.TestLibraryViewSettings
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class HomePresenterTest {

  val navigator = FakeNavigator(HomeScreen)
  val analytics = FakeAnalytics()
  val downloads = FakeDownloads()
  val mediaProgressRepository = FakeMediaProgressRepository()
  val libraryItemRepository = FakeLibraryItemRepository()
  val seriesRepository = FakeSeriesRepository()
  val libraryViewSettings = TestLibraryViewSettings()
  val fakeAppUpdateSource = object : AppUpdateSource {
    override val isSupported: Boolean = true
    override suspend fun getAvailableUpdate(): AppUpdate? = null
    override suspend fun installUpdate(): Flow<AppUpdateProgress> = emptyFlow()
  }

  private fun createPresenter(
    repository: HomeRepository,
    registry: BookInfoRegistry = FakeBookInfoRegistry(),
    updateSource: AppUpdateSource = fakeAppUpdateSource,
    seriesRepo: app.campfire.series.api.SeriesRepository = seriesRepository,
    batteryOptimization: BatteryOptimization = NoOpBatteryOptimization(),
    foregroundResumeTracker: ForegroundResumeTracker = NoOpForegroundResumeTracker,
    itemRepository: app.campfire.libraries.api.LibraryItemRepository = libraryItemRepository,
  ): HomePresenter {
    return HomePresenter(
      navigator = navigator,
      homeRepository = repository,
      mediaProgressRepository = mediaProgressRepository,
      downloads = downloads,
      libraryItemRepository = itemRepository,
      bookInfoRegistry = registry,
      libraryViewSettings = libraryViewSettings,
      analytics = analytics,
      appUpdateSource = updateSource,
      seriesRepository = seriesRepo,
      batteryOptimization = batteryOptimization,
      foregroundResumeTracker = foregroundResumeTracker,
    )
  }

  @Test
  fun present_BatteryOptimizationWarning_shownWhenSupportedAndOptimized() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val batteryOpt = NoOpBatteryOptimization(isSupported = true, isIgnoring = false)
    val presenter = createPresenter(repository, batteryOptimization = batteryOpt)

    presenter.test {
      val state = awaitItem()
      assertThat(state.showBatteryWarning).isTrue()

      state.eventSink(HomeUiEvent.DismissBatteryWarning)
      val dismissedState = awaitItem()
      assertThat(dismissedState.showBatteryWarning).isFalse()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_BatteryOptimizationWarning_hiddenWhenUnrestricted() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val batteryOpt = NoOpBatteryOptimization(isSupported = true, isIgnoring = true)
    val presenter = createPresenter(repository, batteryOptimization = batteryOpt)

    presenter.test {
      val state = awaitItem()
      assertThat(state.showBatteryWarning).isFalse()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_LoadingState() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      val state = awaitItem()
      assertThat(state).all {
        homeFeed.isLoading()
        offlineStates.isEmpty()
        progressStates.isEmpty()
      }
    }
  }

  @Test
  fun present_ShelvesNoEntitiesState() = runTest {
    val shelves = listOf(
      shelf("one", "Shelf 1", 5),
      shelf("two", "Shelf 2", 3),
    )
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      // First item is always loading state
      assertThat(awaitItem()).all {
        homeFeed.isLoading()
        offlineStates.isEmpty()
        progressStates.isEmpty()
      }

      // Second should be loaded
      assertThat(awaitItem()).all {
        homeFeed
          .isSuccess()
          .all {
            index(0).isShelf(
              id = "one",
              label = "Shelf 1",
              total = 5,
              entities = { isInstanceOf<LoadState.Loading>() },
            )
            index(1).isShelf(
              id = "two",
              label = "Shelf 2",
              total = 3,
              entities = { isInstanceOf<LoadState.Loading>() },
            )
          }
      }
    }
  }

  @Test
  fun present_CachedUpcoming_InsertsShelfAfterDiscover() = runTest {
    val shelves = listOf(
      shelf(ShelfIds.Discover, "Discover", 2),
      shelf(ShelfIds.RecentlyAdded, "Recently Added", 2),
    )
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val registry = FakeBookInfoRegistry()
    registry.cachedUpcomingFlow.value = listOf(
      UpcomingRelease(
        seriesName = "The Stormlight Archive",
        entry = ProviderSeriesEntry(
          providerBookId = "B0UPCOMING",
          position = 6.0,
          title = "Untitled Stormlight 6",
          releaseDate = "2031-12-01",
          isReleased = false,
          providerUrl = "https://www.audible.com/pd/B0UPCOMING",
          coverUrl = null,
        ),
        providerId = ProviderId.Audible,
      ),
    )
    val presenter = createPresenter(repository, registry)

    presenter.test {
      awaitItem() // loading

      assertThat(awaitItem()).homeFeed.isSuccess().all {
        index(0).prop(UiShelf<*>::id).isEqualTo(ShelfIds.Discover)
        index(1).isShelf(
          id = ShelfIds.UpcomingReleases,
          label = "",
          total = 1,
          entities = {
            isInstanceOf<LoadState.Loaded<List<ShelfEntity>>>()
              .prop(LoadState.Loaded<List<ShelfEntity>>::data)
              .containsExactly(
                ShelfEntity.UpcomingBookShelfEntry(
                  id = "audible:B0UPCOMING",
                  title = "Untitled Stormlight 6",
                  seriesName = "The Stormlight Archive",
                  releaseDate = "2031-12-01",
                  coverUrl = null,
                  providerUrl = "https://www.audible.com/pd/B0UPCOMING",
                ),
              )
          },
        )
        index(2).prop(UiShelf<*>::id).isEqualTo(ShelfIds.RecentlyAdded)
      }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_UndatedUpcomingOnly_InsertsNoShelf() = runTest {
    val shelves = listOf(shelf(ShelfIds.Discover, "Discover", 2))
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val registry = FakeBookInfoRegistry()
    registry.cachedUpcomingFlow.value = listOf(
      UpcomingRelease(
        seriesName = "The Stormlight Archive",
        entry = ProviderSeriesEntry(
          providerBookId = "B0TBA",
          position = null,
          title = "Untitled Announcement",
          releaseDate = null,
          isReleased = false,
          providerUrl = null,
          coverUrl = null,
        ),
        providerId = ProviderId.Audible,
      ),
    )
    val presenter = createPresenter(repository, registry)

    presenter.test {
      awaitItem() // loading

      // Undated announcements stay on the Upcoming screen — no home shelf.
      assertThat(awaitItem()).homeFeed.isSuccess().all {
        index(0).prop(UiShelf<*>::id).isEqualTo(ShelfIds.Discover)
        hasSize(1)
      }
    }
  }

  @Test
  fun present_ShelvesWithEntitiesState() = runTest {
    val shelves = listOf(
      shelf("one", "Shelf 1", 5),
      shelf("two", "Shelf 2", 3),
    )
    val shelfOneEntities = List(2) { libraryItem(id = "one_$it") }
    val shelfTwoEntities = List(3) { libraryItem(id = "two_$it") }
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { shelfId, _ ->
        when (shelfId) {
          "one" -> flowOf(shelfOneEntities)
          "two" -> flowOf(shelfTwoEntities)
          else -> throw IllegalStateException("Unknown shelfId: $shelfId")
        }
      },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      // First item is always loading state
      assertThat(awaitItem()).all {
        homeFeed.isLoading()
        offlineStates.isEmpty()
        progressStates.isEmpty()
      }

      // Third should be Loaded shelves, with loading entities
      assertThat(awaitItem()).all {
        homeFeed
          .isSuccess()
          .all {
            index(0).isShelf(
              id = "one",
              label = "Shelf 1",
              total = 5,
              entities = {
                isInstanceOf<LoadState.Loaded<List<*>>>()
                  .prop(LoadState.Loaded<List<*>>::data)
                  .containsExactly(
                    *shelfOneEntities.toTypedArray(),
                  )
              },
            )
            index(1).isShelf(
              id = "two",
              label = "Shelf 2",
              total = 3,
              entities = {
                isInstanceOf<LoadState.Loaded<List<*>>>()
                  .prop(LoadState.Loaded<List<*>>::data)
                  .containsExactly(
                    *shelfTwoEntities.toTypedArray(),
                  )
              },
            )
          }
      }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_UserMediaProgress_mapsToLoadedItems() = runTest {
    val shelves = listOf(
      shelf("one", "Shelf 1", 5),
      shelf("two", "Shelf 2", 3),
    )
    val shelfOneEntities = List(2) { libraryItem(id = "one_$it") }
    val shelfTwoEntities = List(3) { libraryItem(id = "two_$it") }
    val mediaProgress =
      List(2) { mediaProgress(libraryItemId = "one_$it") } +
        List(3) { mediaProgress(libraryItemId = "two_$it") }
    mediaProgressRepository.allProgressFlow.value = mediaProgress
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { shelfId, _ ->
        when (shelfId) {
          "one" -> flowOf(shelfOneEntities)
          "two" -> flowOf(shelfTwoEntities)
          else -> throw IllegalStateException("Unknown shelfId: $shelfId")
        }
      },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      // Pull Loading State
      awaitItem()

      assertThat(awaitItem()).all {
        progressStates.all {
          key(MediaProgressKey("one_0")).isNotNull()
          key(MediaProgressKey("one_1")).isNotNull()
          key(MediaProgressKey("two_0")).isNotNull()
          key(MediaProgressKey("two_1")).isNotNull()
          key(MediaProgressKey("two_2")).isNotNull()
        }
      }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_OfflineDownloads_markItemsAndEpisodes() = runTest {
    val shelves = listOf(
      shelf("one", "Shelf 1", 5),
      shelf("two", "Shelf 2", 3),
    )
    val shelfOneEntities = List(2) { libraryItem(id = "one_$it") }
    val shelfTwoEntities = List(3) { libraryItem(id = "two_$it") }
    downloads.downloads.value = listOf(
      Download(DownloadContent.Audiobook("one_0"), Download.State.Downloaded),
      Download(DownloadContent.Ebook("two_1"), Download.State.Downloading, progress = 0.5f),
      Download(DownloadContent.Episode("podcast", "episode"), Download.State.Downloaded),
    )
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { shelfId, _ ->
        when (shelfId) {
          "one" -> flowOf(shelfOneEntities)
          "two" -> flowOf(shelfTwoEntities)
          else -> throw IllegalStateException("Unknown shelfId: $shelfId")
        }
      },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      // Pull Loading State
      awaitItem()

      val offlineStates = awaitItem().offlineStates
      assertThat(offlineStates.statusOf("one_0")).isEqualTo(OfflineStatus.Available)
      assertThat(offlineStates.statusOf("one_1")).isEqualTo(OfflineStatus.None)
      assertThat(offlineStates.statusOf("two_1")).isEqualTo(OfflineStatus.Downloading(0.5f))
      assertThat(offlineStates.statusOf("podcast", "episode")).isEqualTo(OfflineStatus.Available)
      assertThat(offlineStates.statusOf("podcast", "other")).isEqualTo(OfflineStatus.None)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun eventSink_OpenLibraryItem_analyticsAndNavigates() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)
    val libraryItemId = "test_library_item"
    val sharedTransitionKey = "shared_key"
    val libraryItem = libraryItem(libraryItemId)

    presenter.test {
      val state = awaitItem()

      state.eventSink(HomeUiEvent.OpenLibraryItem(libraryItem, sharedTransitionKey))

      assertThat(navigator.awaitNextScreen()).isEqualTo(LibraryItemScreen(libraryItemId, sharedTransitionKey))
      assertThat(analytics.events.first()).prop(AnalyticEvent::eventName).isEqualTo("library_item_selected")
    }
  }

  @Test
  fun eventSink_OpenAuthor_analyticsAndNavigates() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)
    val authorId = "test_authorId"
    val authorName = "test_author_name"
    val author = author(authorId, authorName)

    presenter.test {
      val state = awaitItem()

      state.eventSink(HomeUiEvent.OpenAuthor(author))

      assertThat(navigator.awaitNextScreen()).isEqualTo(AuthorDetailScreen(authorId, authorName))
      assertThat(analytics.events.first()).prop(AnalyticEvent::eventName).isEqualTo("author_selected")
    }
  }

  @Test
  fun eventSink_OpenSeries_analyticsAndNavigates() = runTest {
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)
    val seriesId = "test_seriesId"
    val seriesName = "test_series_name"
    val series = series(seriesId, seriesName)

    presenter.test {
      val state = awaitItem()

      state.eventSink(HomeUiEvent.OpenSeries(series))

      assertThat(navigator.awaitNextScreen()).isEqualTo(SeriesDetailScreen(seriesId, seriesName))
      assertThat(analytics.events.first()).prop(AnalyticEvent::eventName).isEqualTo("series_selected")
    }
  }

  @Test
  fun eventSink_Refresh_refreshesFeedOnceWhileShowingProgress() = runTest {
    val refreshGate = CompletableDeferred<Unit>()
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
      onRefreshHomeFeed = { refreshGate.await() },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      val idle = awaitItem()
      assertThat(idle.isRefreshing).isFalse()

      idle.eventSink(HomeUiEvent.Refresh)
      val refreshing = awaitItem()
      assertThat(refreshing.isRefreshing).isTrue()

      // Pulling again while the first refresh is in flight doesn't start a second one
      refreshing.eventSink(HomeUiEvent.Refresh)
      refreshGate.complete(Unit)

      assertThat(awaitItem().isRefreshing).isFalse()
      assertThat(repository.refreshCount).isEqualTo(1)
    }
  }

  @Test
  fun eventSink_RefreshDiscoveries_refreshesFeedOnceWhileShowingDiscoveriesProgress() = runTest {
    val refreshGate = CompletableDeferred<Unit>()
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
      onRefreshHomeFeed = { refreshGate.await() },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      val idle = awaitItem()
      assertThat(idle.isRefreshingDiscoveries).isFalse()

      idle.eventSink(HomeUiEvent.RefreshDiscoveries)
      val refreshing = awaitItem()
      assertThat(refreshing.isRefreshingDiscoveries).isTrue()

      // Tapping again while the first refresh is in flight doesn't start a second one
      refreshing.eventSink(HomeUiEvent.RefreshDiscoveries)
      refreshGate.complete(Unit)

      assertThat(awaitItem().isRefreshingDiscoveries).isFalse()
      assertThat(repository.refreshCount).isEqualTo(1)
    }
  }

  @Test
  fun present_foregroundResume_triggersStaleWhileRevalidateCheckSilently() = runTest {
    val resumeEpochFlow = MutableStateFlow(0L)
    val resumeTracker = object : ForegroundResumeTracker {
      override val resumeEpoch: StateFlow<Long> = resumeEpochFlow
    }
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { emptyFlow() },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository, foregroundResumeTracker = resumeTracker)

    presenter.test {
      val initial = awaitItem()
      assertThat(initial.isRefreshing).isFalse()
      assertThat(repository.refreshIfStaleCount).isEqualTo(0)

      resumeEpochFlow.value = 1L
      testScheduler.advanceUntilIdle()
      assertThat(repository.refreshIfStaleCount).isEqualTo(1)

      resumeEpochFlow.value = 2L
      testScheduler.advanceUntilIdle()
      assertThat(repository.refreshIfStaleCount).isEqualTo(2)

      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_downloadsShelf_respectsSortModeAndCustomOrder() = runTest {
    fun titledItem(id: String, title: String): app.campfire.core.model.LibraryItem {
      val base = app.campfire.core.model.preview.libraryItem(id = id)
      val book = base.media as app.campfire.core.model.Media.Book
      return base.copy(
        media = book.copy(
          metadata = book.metadata.copy(title = title),
        ),
      )
    }

    val itemA = titledItem(id = "item_a", title = "Alpha")
    val itemB = titledItem(id = "item_b", title = "Beta")
    val itemC = titledItem(id = "item_c", title = "Gamma")
    val itemsById = mapOf(itemA.id to itemA, itemB.id to itemB, itemC.id to itemC)

    val multiItemRepo = object : app.campfire.libraries.api.LibraryItemRepository {
      override fun observeLibraryItem(itemId: LibraryItemId) = emptyFlow<app.campfire.core.model.LibraryItem>()
      override suspend fun getLibraryItem(itemId: LibraryItemId) = itemsById.getValue(itemId)
      override suspend fun fetchLibraryItem(itemId: LibraryItemId) =
        itemsById[itemId]?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(itemId))
      override suspend fun deleteLibraryItem(itemId: LibraryItemId, hardDelete: Boolean) = Result.success(Unit)
      override suspend fun rescanLibraryItem(itemId: LibraryItemId) =
        Result.success(app.campfire.libraries.api.RescanResult.UpToDate)
      override suspend fun updateBookDetails(
        itemId: LibraryItemId,
        update: app.campfire.libraries.api.BookDetailsUpdate,
      ) = Result.success(true)
    }

    downloads.downloads.value = listOf(
      Download(DownloadContent.Audiobook(itemC.id), Download.State.Downloaded),
      Download(DownloadContent.Audiobook(itemA.id), Download.State.Downloaded),
      Download(DownloadContent.Audiobook(itemB.id), Download.State.Downloaded),
    )

    libraryViewSettings.downloadsSortMode = app.campfire.core.settings.DownloadsSort.Title.storageKey
    libraryViewSettings.downloadsSortAscending = true

    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(listOf(shelf("one", "Shelf 1", 1)))) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository, itemRepository = multiItemRepo)

    presenter.test {
      var state = awaitItem()
      while (state.homeFeed !is FeedResponse.Success) {
        state = awaitItem()
      }
      var downloadsShelf = (state.homeFeed as FeedResponse.Success).data.first { it.id == "downloads" }
      assertThat(downloadsShelf.entities.dataOrNull?.map { (it as app.campfire.core.model.LibraryItem).id })
        .isEqualTo(listOf("item_a", "item_b", "item_c"))

      libraryViewSettings.downloadsSortMode = app.campfire.core.settings.DownloadsSort.Custom.storageKey
      libraryViewSettings.downloadsCustomOrder = listOf("item_c", "item_a", "item_b")

      var updated = awaitItem()
      var updatedIds = (updated.homeFeed as? FeedResponse.Success)
        ?.data
        ?.firstOrNull { it.id == "downloads" }
        ?.entities
        ?.dataOrNull
        ?.map { (it as app.campfire.core.model.LibraryItem).id }
      while (updatedIds != listOf("item_c", "item_a", "item_b")) {
        updated = awaitItem()
        updatedIds = (updated.homeFeed as? FeedResponse.Success)
          ?.data
          ?.firstOrNull { it.id == "downloads" }
          ?.entities
          ?.dataOrNull
          ?.map { (it as app.campfire.core.model.LibraryItem).id }
      }
      assertThat(updatedIds).isEqualTo(listOf("item_c", "item_a", "item_b"))

      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_shelfReorder_movesShelvesAndResetsOrder() = runTest {
    val shelves = listOf(
      shelf("continue-listening_u1_l1", "Continue Listening", 2),
      shelf("recently-added_u1_l1", "Recently Added", 2),
      shelf("recent-series_u1_l1", "Recent Series", 2),
    )
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(shelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> emptyFlow() },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      var loaded = awaitItem()
      while (loaded.homeFeed !is FeedResponse.Success) {
        loaded = awaitItem()
      }
      assertThat(loaded.isReorderingShelves).isFalse()

      loaded.eventSink(HomeUiEvent.ToggleReorderShelves)
      val reordering = awaitItem()
      assertThat(reordering.isReorderingShelves).isTrue()

      // Move "recent-series_u1_l1" up from index 2 to 1, then to 0
      reordering.eventSink(HomeUiEvent.MoveShelf("recent-series_u1_l1", -1))
      var movedOnce = awaitItem()
      while ((movedOnce.homeFeed as? FeedResponse.Success)?.data?.firstOrNull()?.id == "continue-listening_u1_l1" &&
        (movedOnce.homeFeed as FeedResponse.Success).data[1].id != "recent-series_u1_l1"
      ) {
        movedOnce = awaitItem()
      }
      assertThat((movedOnce.homeFeed as FeedResponse.Success).data.map { it.id })
        .isEqualTo(listOf("continue-listening_u1_l1", "recent-series_u1_l1", "recently-added_u1_l1"))
      assertThat(libraryViewSettings.homeShelfOrder)
        .isEqualTo(listOf("continue-listening", "recent-series", "recently-added"))

      // Reset order
      movedOnce.eventSink(HomeUiEvent.ResetShelfOrder)
      var reset = awaitItem()
      while ((reset.homeFeed as? FeedResponse.Success)?.data?.map { it.id } != shelves.map { it.id }) {
        reset = awaitItem()
      }
      assertThat(libraryViewSettings.homeShelfOrder).isEmpty()

      reset.eventSink(HomeUiEvent.ToggleReorderShelves)
      val done = awaitItem()
      assertThat(done.isReorderingShelves).isFalse()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_continueSeriesShelf_mergesLocalContinueSeriesMissingFromServer() = runTest {
    val book1 = libraryItem(id = "book-s1-2")
    val book2 = libraryItem(id = "book-s2-2")
    val book3Done = libraryItem(id = "book-s3-1")
    val book3Next = libraryItem(id = "book-s3-2")

    val series1 = series(id = "s1", name = "Series 1", books = listOf(book1), inProgress = true, firstBookUnreadId = book1.id)
    val series2 = series(id = "s2", name = "Series 2", books = listOf(book2), inProgress = true, firstBookUnreadId = book2.id)
    val series3 = series(
      id = "s3",
      name = "Series 3",
      books = listOf(book3Done, book3Next),
      inProgress = true,
      firstBookUnreadId = book3Next.id,
    )
    seriesRepository.continueSeriesFlow.tryEmit(listOf(series1, series2, series3))
    mediaProgressRepository.allProgressFlow.tryEmit(
      listOf(
        mediaProgress(libraryItemId = book3Done.id, progress = 1f, isFinished = true),
      ),
    )

    val serverShelves = listOf(shelf("continue-series_u1_l1", "Continue Series", 2))
    val repository = FakeHomeRepository(
      homeFeedFlowFactory = { flowOf(FeedResponse.Success(serverShelves)) },
      mediaProgressFlowFactory = { emptyFlow() },
      shelfEntityFlowFactory = { _, _ -> flowOf(listOf(book1, book2)) },
    )
    val presenter = createPresenter(repository)

    presenter.test {
      var loaded = awaitItem()
      while (
        (loaded.homeFeed as? FeedResponse.Success)?.data?.firstOrNull()?.let { s ->
          (s.entities as? LoadState.Loaded)?.data?.size
        } != 3
      ) {
        loaded = awaitItem()
      }

      val shelf = (loaded.homeFeed as FeedResponse.Success).data.single()
      assertThat(shelf.total).isEqualTo(3)
      val entityIds = ((shelf.entities as LoadState.Loaded).data as List<*>).map { (it as app.campfire.core.model.LibraryItem).id }
      assertThat(entityIds).containsExactly(book1.id, book2.id, book3Next.id)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun canonicalShelfKey_handlesKnownIdsCustomUnderscoreIdsAndSimpleIds() {
    assertThat(canonicalShelfKey("continue-listening_u1_l1")).isEqualTo("continue-listening")
    assertThat(canonicalShelfKey("continue-listening_user_with_underscores_lib_1")).isEqualTo("continue-listening")
    assertThat(canonicalShelfKey("downloads")).isEqualTo("downloads")
    assertThat(canonicalShelfKey("custom_shelf_name_u1_l1")).isEqualTo("custom_shelf_name")
    assertThat(canonicalShelfKey("simple_suffix")).isEqualTo("simple")
    assertThat(canonicalShelfKey("plain")).isEqualTo("plain")
  }
}

private fun shelf(
  id: String,
  label: String,
  total: Int,
  type: ShelfType = ShelfType.BOOK,
  order: Int = 0,
) = Shelf(id, label, total, type, order)

typealias AssertHomeFeedResponse = Assert<FeedResponse<out PersistentList<UiShelf<*>>>>

private val Assert<HomeUiState>.homeFeed: AssertHomeFeedResponse
  get() = prop(HomeUiState::homeFeed)

private val Assert<HomeUiState>.offlineStates: Assert<ImmutableMap<LibraryItemId, ItemDownloads>>
  get() = prop(HomeUiState::offlineStates)

private val Assert<HomeUiState>.progressStates: Assert<ImmutableMap<MediaProgressKey, MediaProgress>>
  get() = prop(HomeUiState::progressStates)

private fun AssertHomeFeedResponse.isLoading(): Assert<FeedResponse.Loading> {
  return isInstanceOf()
}

private fun AssertHomeFeedResponse.isSuccess(): Assert<PersistentList<UiShelf<*>>> {
  return isInstanceOf<FeedResponse.Success<PersistentList<UiShelf<*>>>>()
    .prop(FeedResponse.Success<PersistentList<UiShelf<*>>>::data)
}

private inline fun Assert<UiShelf<*>>.isShelf(
  id: String,
  label: String,
  total: Int,
  crossinline entities: Assert<LoadState<*>>.() -> Unit,
) {
  return all {
    prop(UiShelf<*>::id).isEqualTo(id)
    prop(UiShelf<*>::label).isEqualTo(label)
    prop(UiShelf<*>::total).isEqualTo(total)
    prop(UiShelf<*>::entities).entities()
  }
}
