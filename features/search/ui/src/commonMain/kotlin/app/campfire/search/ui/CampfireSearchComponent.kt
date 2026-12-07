// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.campfire.common.compose.back.OverlayPriorityBackHandler
import app.campfire.common.compose.permission.PermissionState
import app.campfire.common.compose.permission.rememberPostNotificationPermissionState
import app.campfire.common.compose.widgets.CompactBatchSelectionBar
import app.campfire.common.compose.widgets.LocalBatchSelectStarter
import app.campfire.common.compose.widgets.dialog.ConfirmDownloadSeriesDialog
import app.campfire.common.compose.widgets.sheets.SeriesActionsBottomSheet
import app.campfire.core.di.UserScope
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.Playlist
import app.campfire.offline.statusOf
import app.campfire.playlists.api.dialog.AddToPlaylistDialog
import app.campfire.search.api.SearchResult
import app.campfire.search.api.ui.LocalSearchEventHandler
import app.campfire.search.api.ui.SearchComponent
import app.campfire.search.ui.composables.SearchResultContent
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

@ContributesBinding(UserScope::class)
@Inject
class CampfireSearchComponent(
  private val searchPresenterFactory: SearchPresenterFactory,
  private val addToPlaylistDialog: AddToPlaylistDialog,
) : SearchComponent {

  @Composable
  override fun ResultContent(
    textFieldState: TextFieldState,
    submitTrigger: Int,
  ) {
    val localSearchEventHandler by rememberUpdatedState(LocalSearchEventHandler.current)

    val presenter = remember {
      searchPresenterFactory(textFieldState, localSearchEventHandler)
    }

    val uiState = presenter.present()
    LaunchedEffect(submitTrigger) {
      if (submitTrigger > 0) {
        uiState.eventSink(SearchUiEvent.OnSearchSubmitted)
      }
    }
    SearchResultContent(uiState)
  }

  @OptIn(ExperimentalSharedTransitionApi::class)
  @Composable
  private fun SearchResultContent(
    state: SearchUiState,
  ) = SharedElementTransitionLayout {
    val eventSink = state.eventSink
    val selectedIds = remember { mutableStateListOf<LibraryItemId>() }
    val isSelecting = selectedIds.isNotEmpty()
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var pendingDownloadItems by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }
    var seriesDownloadBooks by remember { mutableStateOf<List<LibraryItem>?>(null) }
    var seriesPlaylistTarget by remember { mutableStateOf<Pair<String, List<LibraryItem>>?>(null) }

    LaunchedEffect(state.query) {
      selectedIds.clear()
    }

    OverlayPriorityBackHandler(enabled = isSelecting) {
      selectedIds.clear()
    }

    val postNotificationPermissionState = rememberPostNotificationPermissionState { granted ->
      if (granted && pendingDownloadItems.isNotEmpty()) {
        eventSink(SearchUiEvent.DownloadItems(pendingDownloadItems))
        pendingDownloadItems = emptyList()
        selectedIds.clear()
        seriesDownloadBooks = null
      }
    }

    val resultBooks = (state.searchResult as? SearchResult.Success)?.books.orEmpty()
    val selectedItems = remember(resultBooks, selectedIds.toList()) {
      val idSet = selectedIds.toHashSet()
      resultBooks.filter { it.id in idSet }
    }
    val hasUndownloadedSelected = remember(selectedItems, state.offlineStates) {
      selectedItems.any { item ->
        !item.isEbookOnly &&
          state.offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } != true
      }
    }
    val hasDownloadedSelected = remember(selectedItems, state.offlineStates) {
      selectedItems.any { item ->
        state.offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } == true
      }
    }

    Box(modifier = Modifier.fillMaxSize()) {
      CompositionLocalProvider(
        LocalBatchSelectStarter provides { item ->
          if (item.id !in selectedIds) {
            selectedIds.add(item.id)
          }
        },
      ) {
        SearchResultContent(
          query = state.query,
          results = state.searchResult,
          offlineStatus = { state.offlineStates.statusOf(it) },
          recentSearches = state.recentSearches,
          matchingRecentSearches = state.matchingRecentSearches,
          isSearchingRemote = state.isSearchingRemote,
          isSelectable = isSelecting,
          isSelected = { it in selectedIds },
          onSelectAllBooks = {
            resultBooks.forEach { book ->
              if (book.id !in selectedIds) {
                selectedIds.add(book.id)
              }
            }
          },
          onSeriesLongClick = { series -> eventSink(SearchUiEvent.SeriesLongClicked(series)) },
          onRecentSearchClick = { eventSink(SearchUiEvent.OnRecentSearchClick(it)) },
          onDeleteRecentSearch = { eventSink(SearchUiEvent.OnDeleteRecentSearch(it)) },
          onClearRecentSearches = { eventSink(SearchUiEvent.OnClearRecentSearches) },
          onBookClick = { book ->
            if (isSelecting) {
              if (book.id in selectedIds) {
                selectedIds.remove(book.id)
              } else {
                selectedIds.add(book.id)
              }
            } else {
              eventSink(SearchUiEvent.OnBookClick(book))
            }
          },
          onNarratorClick = { narrator -> eventSink(SearchUiEvent.OnNarratorClick(narrator)) },
          onAuthorClick = { author -> eventSink(SearchUiEvent.OnAuthorClick(author)) },
          onSeriesClick = { series -> eventSink(SearchUiEvent.OnSeriesClick(series)) },
          onTagClick = { tag -> eventSink(SearchUiEvent.OnTagClick(tag)) },
          onGenreClick = { genre -> eventSink(SearchUiEvent.OnGenreClick(genre)) },
        )
      }

      AnimatedVisibility(
        visible = isSelecting,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.align(Alignment.BottomCenter),
      ) {
        CompactBatchSelectionBar(
          selectedCount = selectedItems.size,
          canDownload = state.canDownload,
          hasUndownloadedSelected = hasUndownloadedSelected,
          hasDownloadedSelected = hasDownloadedSelected,
          onClose = { selectedIds.clear() },
          onSelectAll = {
            val allIds = resultBooks.map { it.id }
            if (selectedIds.size == allIds.size) {
              selectedIds.clear()
            } else {
              selectedIds.clear()
              selectedIds.addAll(allIds)
            }
          },
          onDownloadSelected = {
            val targets = selectedItems.filter {
              !it.isEbookOnly &&
                state.offlineStates[it.id]?.audiobook?.let { dl -> dl.isAvailable || dl.isInProgress } != true
            }
            if (targets.isNotEmpty()) {
              if (postNotificationPermissionState is PermissionState.Granted) {
                eventSink(SearchUiEvent.DownloadItems(targets))
                selectedIds.clear()
              } else {
                pendingDownloadItems = targets
                postNotificationPermissionState.launchPermissionRequest()
              }
            }
          },
          onDeleteDownloadsSelected = { showDeleteConfirmation = true },
          onAddToPlaylistSelected = { showPlaylistDialog = true },
        )
      }
    }

    if (showDeleteConfirmation && selectedItems.isNotEmpty()) {
      val downloadableCount = selectedItems.count {
        state.offlineStates[it.id]?.audiobook?.let { dl -> dl.isAvailable || dl.isInProgress } == true
      }
      AlertDialog(
        onDismissRequest = { showDeleteConfirmation = false },
        title = { Text("Remove downloads?") },
        text = {
          Text("Remove downloaded files for $downloadableCount selected book${if (downloadableCount == 1) "" else "s"}? They will remain on your server.")
        },
        confirmButton = {
          TextButton(
            onClick = {
              eventSink(SearchUiEvent.DeleteDownloads(selectedItems))
              showDeleteConfirmation = false
              selectedIds.clear()
            },
          ) {
            Text("Remove")
          }
        },
        dismissButton = {
          TextButton(onClick = { showDeleteConfirmation = false }) {
            Text("Cancel")
          }
        },
      )
    }

    if (showPlaylistDialog && selectedItems.isNotEmpty()) {
      addToPlaylistDialog.Content(
        items = selectedItems.map { Playlist.Item.Minified(-1, it.id, null) },
        itemTitle = "${selectedItems.size} selected book${if (selectedItems.size == 1) "" else "s"}",
        onDismiss = {
          showPlaylistDialog = false
          selectedIds.clear()
        },
        modifier = Modifier,
      )
    }

    state.seriesActionsTarget?.let { targetSeries ->
      SeriesActionsBottomSheet(
        seriesName = targetSeries.name,
        books = state.seriesActionsBooks,
        canDownload = state.canDownload,
        onDownloadSeries = { books ->
          eventSink(SearchUiEvent.DismissSeriesActions)
          seriesDownloadBooks = books
        },
        onAddSeriesToPlaylist = { books ->
          eventSink(SearchUiEvent.DismissSeriesActions)
          seriesPlaylistTarget = targetSeries.name to books
        },
        onDismiss = { eventSink(SearchUiEvent.DismissSeriesActions) },
      )
    }

    seriesDownloadBooks?.let { books ->
      val (completedItems, unlistenedItems) = remember(books, state.offlineStates) {
        val notDownloaded = books.filter { item ->
          !item.isEbookOnly &&
            state.offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } != true
        }
        notDownloaded.partition { it.userMediaProgress?.isFinished == true }
      }
      ConfirmDownloadSeriesDialog(
        unlistenedItems = unlistenedItems,
        completedItems = completedItems,
        onConfirm = { itemsToDownload ->
          if (postNotificationPermissionState is PermissionState.Granted) {
            eventSink(SearchUiEvent.DownloadItems(itemsToDownload))
            seriesDownloadBooks = null
          } else {
            pendingDownloadItems = itemsToDownload
            postNotificationPermissionState.launchPermissionRequest()
          }
        },
        onDismissRequest = { seriesDownloadBooks = null },
      )
    }

    seriesPlaylistTarget?.let { (seriesTitle, books) ->
      addToPlaylistDialog.Content(
        items = books.map { Playlist.Item.Minified(-1, it.id, null) },
        itemTitle = seriesTitle,
        onDismiss = { seriesPlaylistTarget = null },
        modifier = Modifier,
      )
    }
  }
}
