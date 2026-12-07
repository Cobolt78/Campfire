// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series.ui.list

import androidx.compose.runtime.Immutable
import androidx.paging.compose.LazyPagingItems
import app.campfire.core.filter.ContentFilter
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.Series
import app.campfire.core.settings.ContentSortMode
import app.campfire.core.settings.GroupDisplayState
import app.campfire.core.settings.SortDirection
import app.campfire.offline.ItemDownloads
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

@Immutable
data class SeriesUiState(
  val totalCount: Int,
  val lazyPagingItems: LazyPagingItems<Series>,
  val filter: ContentFilter?,
  val sortMode: ContentSortMode,
  val sortDirection: SortDirection,
  val displayState: GroupDisplayState,
  val canDownload: Boolean = false,
  val offlineStates: Map<LibraryItemId, ItemDownloads> = emptyMap(),
  val seriesActionsTarget: Series? = null,
  val seriesActionsBooks: List<LibraryItem>? = null,
  val eventSink: (SeriesUiEvent) -> Unit,
) : CircuitUiState

sealed interface SeriesUiEvent : CircuitUiEvent {
  data class SeriesClicked(val series: Series) : SeriesUiEvent
  data class SeriesLongClicked(val series: Series) : SeriesUiEvent
  data object DismissSeriesActions : SeriesUiEvent
  data class DownloadSeries(val items: List<LibraryItem>) : SeriesUiEvent
  data class FilterChanged(val filter: ContentFilter?) : SeriesUiEvent
  data class SortModeChanged(val mode: ContentSortMode) : SeriesUiEvent
  data object ToggleDisplayState : SeriesUiEvent
}
