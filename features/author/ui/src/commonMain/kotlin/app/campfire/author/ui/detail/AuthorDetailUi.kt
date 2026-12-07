// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.author.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import app.campfire.author.ui.detail.composables.AuthorDetailHeader
import app.campfire.author.ui.detail.composables.AuthorHeader
import app.campfire.common.compose.CampfireWindowInsets
import app.campfire.common.compose.back.OverlayPriorityBackHandler
import app.campfire.common.compose.extensions.plus
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.SelectAll
import app.campfire.common.compose.permission.PermissionState
import app.campfire.common.compose.permission.rememberPostNotificationPermissionState
import app.campfire.common.compose.widgets.AuthorSharedTransitionKey
import app.campfire.common.compose.widgets.BatchSelectionTopAppBar
import app.campfire.common.compose.widgets.CampfireTopAppBar
import app.campfire.common.compose.widgets.ErrorListState
import app.campfire.common.compose.widgets.IconButtonTooltip
import app.campfire.common.compose.widgets.LibraryItemCard
import app.campfire.common.compose.widgets.LoadingListState
import app.campfire.common.compose.widgets.LocalBatchSelectStarter
import app.campfire.common.compose.widgets.NavigationBackButton
import app.campfire.common.compose.widgets.adaptiveEnterAlwaysScrollBehavior
import app.campfire.common.screens.AuthorDetailScreen
import app.campfire.core.coroutines.LoadState
import app.campfire.core.di.UserScope
import app.campfire.core.model.Author
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.Playlist
import app.campfire.core.offline.OfflineStatus
import app.campfire.offline.statusOf
import app.campfire.playlists.api.dialog.AddToPlaylistDialog
import campfire.features.author.ui.generated.resources.Res
import campfire.features.author.ui.generated.resources.author_books_empty_message
import campfire.features.author.ui.generated.resources.author_books_header
import campfire.features.author.ui.generated.resources.error_author_message
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalSharedTransitionApi::class)
@CircuitInject(AuthorDetailScreen::class, UserScope::class)
@Composable
fun AuthorDetail(
  screen: AuthorDetailScreen,
  state: AuthorDetailUiState,
  addToPlaylistDialog: AddToPlaylistDialog,
  modifier: Modifier = Modifier,
) = SharedElementTransitionScope {
  // Capture only what callbacks read: a lambda capturing the whole state is rebuilt on every state
  // change, and every item it reaches then recomposes
  val eventSink = state.eventSink
  val offlineStates = state.offlineStates
  val allItems = (state.authorContentState as? LoadState.Loaded)?.data?.libraryItems.orEmpty()

  val selectedIds = remember { mutableStateListOf<LibraryItemId>() }
  var isSelectionMode by remember { mutableStateOf(false) }
  val isSelecting = isSelectionMode || selectedIds.isNotEmpty()
  var showPlaylistDialog by remember { mutableStateOf(false) }
  var showDeleteConfirmation by remember { mutableStateOf(false) }
  var pendingDownloadItems by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }

  val postNotificationPermissionState = rememberPostNotificationPermissionState { granted ->
    if (granted && pendingDownloadItems.isNotEmpty()) {
      eventSink(AuthorDetailUiEvent.DownloadItems(pendingDownloadItems))
      pendingDownloadItems = emptyList()
      selectedIds.clear()
      isSelectionMode = false
    }
  }

  OverlayPriorityBackHandler(enabled = isSelecting) {
    selectedIds.clear()
    isSelectionMode = false
  }

  val selectedItems = remember(allItems, selectedIds.toList()) {
    val idSet = selectedIds.toHashSet()
    allItems.filter { it.id in idSet }
  }
  val hasUndownloaded = remember(selectedItems, offlineStates) {
    selectedItems.any { item ->
      !item.isEbookOnly && offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } != true
    }
  }
  val hasDownloaded = remember(selectedItems, offlineStates) {
    selectedItems.any { item ->
      offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } == true
    }
  }

  val scrollBehavior = adaptiveEnterAlwaysScrollBehavior()
  Scaffold(
    topBar = {
      AnimatedContent(
        targetState = isSelecting,
        transitionSpec = {
          if (targetState) {
            slideIntoContainer(
              towards = AnimatedContentTransitionScope.SlideDirection.Down,
            ) togetherWith fadeOut(targetAlpha = 0.5f)
          } else {
            fadeIn(initialAlpha = 0.5f) togetherWith
              slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Up,
              )
          }
        },
      ) { selecting ->
        if (selecting) {
          BatchSelectionTopAppBar(
            selectedCount = selectedIds.size,
            canDownload = state.canDownload,
            hasUndownloadedSelected = hasUndownloaded,
            hasDownloadedSelected = hasDownloaded,
            onClose = {
              selectedIds.clear()
              isSelectionMode = false
            },
            onSelectAll = {
              val allIds = allItems.map { it.id }
              if (selectedIds.size == allIds.size) {
                selectedIds.clear()
              } else {
                selectedIds.clear()
                selectedIds.addAll(allIds)
              }
            },
            onDownloadSelected = {
              val targets = selectedItems.filter {
                !it.isEbookOnly && offlineStates[it.id]?.audiobook?.let { dl -> dl.isAvailable || dl.isInProgress } != true
              }
              if (targets.isNotEmpty()) {
                if (postNotificationPermissionState is PermissionState.Granted) {
                  eventSink(AuthorDetailUiEvent.DownloadItems(targets))
                  selectedIds.clear()
                  isSelectionMode = false
                } else {
                  pendingDownloadItems = targets
                  postNotificationPermissionState.launchPermissionRequest()
                }
              }
            },
            onDeleteDownloadsSelected = { showDeleteConfirmation = true },
            onAddToPlaylistSelected = { showPlaylistDialog = true },
            scrollBehavior = scrollBehavior,
          )
        } else {
          CampfireTopAppBar(
            title = { Text(screen.authorName) },
            scrollBehavior = scrollBehavior,
            windowInsets = WindowInsets(),
            contentPadding = WindowInsets.statusBars.asPaddingValues(),
            navigationIcon = {
              NavigationBackButton(onClick = { eventSink(AuthorDetailUiEvent.Back) })
            },
            actions = {
              if (allItems.isNotEmpty()) {
                IconButtonTooltip(text = "Select books") {
                  IconButton(
                    onClick = {
                      selectedIds.clear()
                      isSelectionMode = true
                    },
                  ) {
                    Icon(
                      imageVector = CampfireIcons.Rounded.SelectAll,
                      contentDescription = "Select books",
                    )
                  }
                }
              }
            },
          )
        }
      }
    },
    modifier = modifier
      .sharedBounds(
        sharedContentState = rememberSharedContentState(
          AuthorSharedTransitionKey(
            id = screen.authorId,
            type = AuthorSharedTransitionKey.ElementType.Bounds,
          ),
        ),
        animatedVisibilityScope = requireAnimatedScope(SharedElementTransitionScope.AnimatedScope.Navigation),
      )
      .nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = CampfireWindowInsets,
  ) { paddingValues ->
    when (state.authorContentState) {
      LoadState.Loading -> LoadingListState(Modifier.padding(paddingValues))
      LoadState.Error -> ErrorListState(
        message = stringResource(Res.string.error_author_message),
        modifier = Modifier.padding(paddingValues),
      )

      is LoadState.Loaded -> {
        CompositionLocalProvider(
          LocalBatchSelectStarter provides { item ->
            isSelectionMode = true
            if (item.id !in selectedIds) {
              selectedIds.add(item.id)
            }
          },
        ) {
          LoadedState(
            author = state.authorContentState.data,
            offlineStatus = { offlineStates.statusOf(it) },
            isSelectable = isSelecting,
            isSelected = { it in selectedIds },
            contentPadding = paddingValues,
            onLibraryItemClick = { item ->
              if (isSelecting) {
                if (item.id in selectedIds) {
                  selectedIds.remove(item.id)
                } else {
                  selectedIds.add(item.id)
                }
              } else {
                eventSink(AuthorDetailUiEvent.LibraryItemClick(item))
              }
            },
          )
        }
      }
    }
  }

  if (showDeleteConfirmation && selectedItems.isNotEmpty()) {
    val downloadableCount = selectedItems.count {
      offlineStates[it.id]?.audiobook?.let { dl -> dl.isAvailable || dl.isInProgress } == true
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
            eventSink(AuthorDetailUiEvent.DeleteDownloads(selectedItems))
            showDeleteConfirmation = false
            selectedIds.clear()
            isSelectionMode = false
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
        isSelectionMode = false
      },
      modifier = Modifier,
    )
  }
}

@Composable
private fun LoadedState(
  author: Author,
  offlineStatus: (LibraryItemId) -> OfflineStatus,
  isSelectable: Boolean,
  isSelected: (LibraryItemId) -> Boolean,
  onLibraryItemClick: (LibraryItem) -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(),
  gridState: LazyGridState = rememberLazyGridState(),
) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    state = gridState,
    contentPadding = contentPadding + PaddingValues(16.dp),
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item(
      key = "header",
      span = { GridItemSpan(maxLineSpan) },
    ) {
      AuthorHeader(author)
    }

    item(
      key = "library_items_header",
      span = { GridItemSpan(maxLineSpan) },
    ) {
      AuthorDetailHeader(
        title = stringResource(Res.string.author_books_header),
      )
    }

    items(
      items = author.libraryItems,
      key = { it.id },
    ) { item ->
      LibraryItemCard(
        item = item,
        offlineStatus = offlineStatus(item.id),
        isSelectable = isSelectable,
        selected = isSelected(item.id),
        onClick = { onLibraryItemClick(item) },
      )
    }

    if (author.libraryItems.isEmpty()) {
      item(
        span = { GridItemSpan(maxLineSpan) },
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(128.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(Res.string.author_books_empty_message),
            modifier = Modifier
              .padding(16.dp),
          )
        }
      }
    }
  }
}
