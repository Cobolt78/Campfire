// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series.ui.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.paging.LoadState
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import app.campfire.analytics.Analytics
import app.campfire.analytics.events.ActionEvent
import app.campfire.analytics.events.ContentSelected
import app.campfire.analytics.events.ContentType
import app.campfire.common.compose.lifecycle.RefreshOnForegroundStaleOut
import app.campfire.common.compose.util.rememberRetainedCoroutineScope
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.common.screens.SeriesScreen
import app.campfire.core.coroutines.map
import app.campfire.core.di.UserScope
import app.campfire.core.filter.ContentFilter
import app.campfire.core.lifecycle.ForegroundResumeTracker
import app.campfire.core.lifecycle.NoOpForegroundResumeTracker
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.Series
import app.campfire.core.model.sortedBySeriesSequence
import app.campfire.core.time.FatherTime
import app.campfire.core.time.GrandFatherTime
import app.campfire.offline.DownloadContent
import app.campfire.offline.Downloads
import app.campfire.offline.observeByItem
import app.campfire.series.api.SeriesRepository
import app.campfire.settings.api.LibraryViewSettings
import app.campfire.user.api.UserRepository
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NonPausablePresenter
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.retained.rememberRetainedSaveable
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal const val INVALID_SERIES_COUNT = -1

@CircuitInject(SeriesScreen::class, UserScope::class)
@Inject
class SeriesPresenter(
  private val screen: SeriesScreen,
  private val navigator: Navigator,
  private val userRepository: UserRepository,
  private val seriesRepository: SeriesRepository,
  private val downloads: Downloads,
  private val libraryViewSettings: LibraryViewSettings,
  private val analytics: Analytics,
  private val foregroundResumeTracker: ForegroundResumeTracker = NoOpForegroundResumeTracker,
  private val fatherTime: FatherTime = GrandFatherTime,
) : NonPausablePresenter<SeriesUiState> {

  @OptIn(ExperimentalCoroutinesApi::class)
  @Composable
  override fun present(): SeriesUiState {
    // Using a pager requires us to remember the coroutine scope passed the
    // composition of this pager / ui. We should remember it until this screen
    // leaves the back stack
    val scope = rememberRetainedCoroutineScope()

    var filter by rememberRetainedSaveable {
      mutableStateOf<ContentFilter?>(null)
    }

    var overrideSortMode by rememberRetainedSaveable {
      mutableStateOf(screen.sortMode)
    }

    var overrideSortDirection by rememberRetainedSaveable {
      mutableStateOf(screen.sortDirection)
    }

    val storedSortMode by remember {
      libraryViewSettings.observeSeriesSortMode()
    }.collectAsState()

    val storedSortDirection by remember {
      libraryViewSettings.observeSeriesSortDirection()
    }.collectAsState()

    val sortMode = overrideSortMode ?: storedSortMode
    val sortDirection = overrideSortDirection ?: storedSortDirection

    val displayState by remember {
      libraryViewSettings.observeSeriesDisplayState()
    }.collectAsState()

    val currentUser by userRepository.userFlow.collectAsState()

    val lazyPagingItems = rememberRetained(
      currentUser.id,
      currentUser.selectedLibraryId,
      filter,
      sortMode,
      sortDirection,
    ) {
      seriesRepository.createSeriesPager(
        user = currentUser,
        filter = filter,
        sortMode = sortMode,
        sortDirection = sortDirection,
      ).flow.cachedIn(scope)
    }.collectAsLazyPagingItems()

    RefreshOnForegroundStaleOut(
      foregroundResumeTracker = foregroundResumeTracker,
      fatherTime = fatherTime,
      currentUser.id,
      currentUser.selectedLibraryId,
      filter,
      sortMode,
      sortDirection,
      isExternalRefreshInProgress = lazyPagingItems.loadState.refresh is LoadState.Loading,
    ) {
      lazyPagingItems.refresh()
    }

    val totalSeriesCount by remember {
      seriesRepository.observeFilteredSeriesCount(
        filter = filter,
        sortMode = sortMode,
        sortDirection = sortDirection,
      ).map { it ?: INVALID_SERIES_COUNT }
    }.collectAsState(INVALID_SERIES_COUNT)

    val offlineStates by remember {
      downloads.observeByItem()
    }.collectAsState(emptyMap())

    var seriesActionsTarget by remember { mutableStateOf<Series?>(null) }
    var seriesActionsBooks by remember { mutableStateOf<List<LibraryItem>?>(null) }

    return SeriesUiState(
      totalCount = totalSeriesCount,
      lazyPagingItems = lazyPagingItems,
      filter = filter,
      sortMode = sortMode,
      sortDirection = sortDirection,
      displayState = displayState,
      canDownload = currentUser.canDownload,
      offlineStates = offlineStates,
      seriesActionsTarget = seriesActionsTarget,
      seriesActionsBooks = seriesActionsBooks,
    ) { event ->
      when (event) {
        is SeriesUiEvent.SeriesClicked -> {
          analytics.send(ContentSelected(ContentType.Series))
          navigator.goTo(SeriesDetailScreen(event.series.id, event.series.name))
        }

        is SeriesUiEvent.SeriesLongClicked -> {
          seriesActionsTarget = event.series
          seriesActionsBooks = null
          scope.launch {
            val resolved = seriesRepository.getSeriesLibraryItems(event.series.id)
              .ifEmpty { event.series.books?.sortedBySeriesSequence(event.series.id).orEmpty() }
            if (seriesActionsTarget?.id == event.series.id) {
              seriesActionsBooks = resolved
            }
          }
        }

        SeriesUiEvent.DismissSeriesActions -> {
          seriesActionsTarget = null
          seriesActionsBooks = null
        }

        is SeriesUiEvent.DownloadSeries -> {
          if (!currentUser.canDownload || event.items.isEmpty()) return@SeriesUiState
          val contents = event.items
            .filterNot { it.isEbookOnly }
            .map { DownloadContent.Audiobook(it.id) }
          if (contents.isNotEmpty()) {
            analytics.send(ActionEvent("series_list", "download"))
            downloads.download(contents)
          }
        }

        is SeriesUiEvent.FilterChanged -> {
          analytics.send(ActionEvent("series_item_filter", "selected"))
          filter = event.filter
        }

        is SeriesUiEvent.SortModeChanged -> {
          analytics.send(ActionEvent("series_sort_mode", "selected", event.mode.storageKey))
          if (overrideSortMode != null) {
            if (sortMode == event.mode) {
              overrideSortDirection = sortDirection.flip()
            }
            overrideSortMode = event.mode
          } else {
            if (sortMode == event.mode) {
              libraryViewSettings.seriesSortDirection = sortDirection.flip()
            }
            libraryViewSettings.seriesSortMode = event.mode
          }
        }

        SeriesUiEvent.ToggleDisplayState -> {
          analytics.send(ActionEvent("series_display_state", "toggle"))
          libraryViewSettings.seriesDisplayState = displayState.next()
        }
      }
    }
  }
}
