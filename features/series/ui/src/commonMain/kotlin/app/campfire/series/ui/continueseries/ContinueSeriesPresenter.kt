// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series.ui.continueseries

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.campfire.analytics.Analytics
import app.campfire.analytics.events.ActionEvent
import app.campfire.analytics.events.ContentSelected
import app.campfire.analytics.events.ContentType
import app.campfire.common.compose.lifecycle.RefreshOnForegroundStaleOut
import app.campfire.common.screens.ContinueSeriesScreen
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.core.di.UserScope
import app.campfire.core.lifecycle.ForegroundResumeTracker
import app.campfire.core.lifecycle.NoOpForegroundResumeTracker
import app.campfire.core.model.LibraryItemId
import app.campfire.core.time.FatherTime
import app.campfire.core.time.GrandFatherTime
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.offline.Downloads
import app.campfire.offline.ItemDownloads
import app.campfire.offline.observeByItem
import app.campfire.series.api.SeriesRepository
import app.campfire.series.api.resolveContinueSeries
import app.campfire.settings.api.LibraryViewSettings
import app.campfire.user.api.MediaProgressRepository
import app.campfire.user.api.UserRepository
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NonPausablePresenter
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.retained.rememberRetainedSaveable
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

@CircuitInject(ContinueSeriesScreen::class, UserScope::class)
@Inject
class ContinueSeriesPresenter(
  private val navigator: Navigator,
  private val seriesRepository: SeriesRepository,
  private val mediaProgressRepository: MediaProgressRepository,
  private val downloads: Downloads,
  private val libraryViewSettings: LibraryViewSettings,
  private val userRepository: UserRepository,
  private val analytics: Analytics,
  private val foregroundResumeTracker: ForegroundResumeTracker = NoOpForegroundResumeTracker,
  private val fatherTime: FatherTime = GrandFatherTime,
) : NonPausablePresenter<ContinueSeriesUiState> {

  @OptIn(ExperimentalCoroutinesApi::class)
  @Composable
  override fun present(): ContinueSeriesUiState {
    val alternateView by remember { libraryViewSettings.observeContinueSeriesAlternateView() }.collectAsState()
    val currentUser by userRepository.userFlow.collectAsState()
    val cacheScopeKey = "${currentUser.id}:${currentUser.selectedLibraryId}"

    var sortMode by rememberRetainedSaveable {
      mutableStateOf(ContinueSeriesSort.Recent)
    }

    var sortAscending by rememberRetainedSaveable {
      mutableStateOf(false)
    }

    var cachedItems by rememberRetained(cacheScopeKey) {
      mutableStateOf(memoryCache.takeIf { memoryCacheScopeKey == cacheScopeKey })
    }

    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    fun refresh(force: Boolean = false) {
      val hasValidCache = memoryCache != null && memoryCacheScopeKey == cacheScopeKey
      if (!force && hasValidCache && fatherTime.nowInEpochMillis() - lastRefreshEpochMillis < 300_000L) {
        return
      }
      coroutineScope.launch {
        isRefreshing = true
        try {
          if (seriesRepository.refreshContinueSeries().isSuccess) {
            lastRefreshEpochMillis = fatherTime.nowInEpochMillis()
          }
        } finally {
          isRefreshing = false
        }
      }
    }

    LaunchedEffect(cacheScopeKey) {
      refresh(force = false)
    }

    RefreshOnForegroundStaleOut(
      foregroundResumeTracker = foregroundResumeTracker,
      fatherTime = fatherTime,
      isExternalRefreshInProgress = isRefreshing,
    ) {
      seriesRepository.refreshContinueSeries()
    }

    LaunchedEffect(cacheScopeKey, sortMode, sortAscending) {
      combine(
        seriesRepository.observeContinueSeries(),
        mediaProgressRepository.observeAllProgress().map { it.associateBy { p -> p.libraryItemId } },
      ) { seriesList, progressMap ->
        resolveContinueSeries(seriesList, progressMap).map { resolved ->
          ContinueSeriesItem(
            series = resolved.series,
            nextUpBook = resolved.nextUpBook,
            nextUpBookProgress = resolved.nextUpBookProgress,
            totalBooks = resolved.totalBooks,
            completedBooks = resolved.completedBooks,
            lastReadTimestamp = resolved.lastReadTimestamp,
          )
        }.let { list ->
          val comparator = when (sortMode) {
            ContinueSeriesSort.Recent -> compareBy<ContinueSeriesItem> { it.lastReadTimestamp }
            ContinueSeriesSort.Name -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.series.name }
            ContinueSeriesSort.Progress -> compareBy<ContinueSeriesItem> {
              it.completedBooks.toFloat() / it.totalBooks.toFloat()
            }
            ContinueSeriesSort.DateAdded -> compareBy<ContinueSeriesItem> { it.series.addedAt }
          }
          if (sortAscending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
        }
      }
      .flowOn(Dispatchers.Default)
      .collect {
        memoryCacheScopeKey = cacheScopeKey
        memoryCache = it
        cachedItems = it
      }
    }

    val isLoading = cachedItems == null

    var retainedOfflineDownloads by rememberRetained(cacheScopeKey) {
      mutableStateOf<Map<LibraryItemId, ItemDownloads>>(emptyMap())
    }
    val offlineDownloads by remember(cacheScopeKey) {
      downloads.observeByItem()
        .onEach { retainedOfflineDownloads = it }
    }.collectAsState(retainedOfflineDownloads)

    return ContinueSeriesUiState(
      items = cachedItems ?: emptyList(),
      offlineStates = offlineDownloads,
      isLoading = isLoading,
      isRefreshing = isRefreshing,
      sortMode = sortMode,
      sortAscending = sortAscending,
      alternateView = alternateView,
    ) { event ->
      when (event) {
        ContinueSeriesUiEvent.Back -> navigator.pop()
        ContinueSeriesUiEvent.Refresh -> refresh(force = true)

        is ContinueSeriesUiEvent.OpenSeries -> {
          analytics.send(ContentSelected(ContentType.Series))
          navigator.goTo(SeriesDetailScreen(event.series.id, event.series.name))
        }

        is ContinueSeriesUiEvent.OpenBook -> {
          analytics.send(ContentSelected(ContentType.LibraryItem))
          navigator.goTo(LibraryItemScreen(event.book.id))
        }

        is ContinueSeriesUiEvent.SelectSort -> {
          if (sortMode == event.sort) {
            sortAscending = !sortAscending
          } else {
            sortMode = event.sort
            sortAscending = when (event.sort) {
              ContinueSeriesSort.Name -> true
              else -> false
            }
          }
          analytics.send(ActionEvent("continue_series_sort", "selected", event.sort.name))
        }

        ContinueSeriesUiEvent.ToggleSortDirection -> {
          sortAscending = !sortAscending
        }
      }
    }
  }

  companion object {
    @kotlin.concurrent.Volatile
    private var memoryCacheScopeKey: String? = null

    @kotlin.concurrent.Volatile
    private var memoryCache: List<ContinueSeriesItem>? = null

    @kotlin.concurrent.Volatile
    private var lastRefreshEpochMillis: Long = 0L

    internal fun clearMemoryCache() {
      memoryCacheScopeKey = null
      memoryCache = null
      lastRefreshEpochMillis = 0L
    }
  }
}
