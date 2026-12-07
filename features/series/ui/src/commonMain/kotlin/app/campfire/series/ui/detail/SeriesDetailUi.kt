// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series.ui.detail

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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import app.campfire.common.compose.back.OverlayPriorityBackHandler
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.Download
import app.campfire.common.compose.icons.rounded.SelectAll
import app.campfire.common.compose.permission.PermissionState
import app.campfire.common.compose.permission.rememberPostNotificationPermissionState
import app.campfire.common.compose.widgets.BatchSelectionTopAppBar
import app.campfire.common.compose.widgets.IconButtonTooltip
import app.campfire.common.compose.widgets.LocalBatchSelectStarter
import app.campfire.core.model.Playlist
import app.campfire.playlists.api.dialog.AddToPlaylistDialog
import app.campfire.series.ui.detail.composables.ConfirmDownloadSeriesDialog
import campfire.features.series.ui.generated.resources.action_download_series
import app.campfire.common.compose.CampfireWindowInsets
import app.campfire.common.compose.extensions.plus
import app.campfire.common.compose.widgets.CampfireTopAppBar
import app.campfire.common.compose.widgets.ErrorListState
import app.campfire.common.compose.widgets.ItemCollectionSharedTransitionKey
import app.campfire.common.compose.widgets.LibraryItemCard
import app.campfire.common.compose.widgets.LoadingListState
import app.campfire.common.compose.widgets.MaxBookDisplay
import app.campfire.common.compose.widgets.NavigationBackButton
import app.campfire.common.compose.widgets.adaptiveEnterAlwaysScrollBehavior
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.core.coroutines.LoadState
import app.campfire.core.di.UserScope
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.SeriesId
import app.campfire.core.model.SeriesSequence
import app.campfire.core.model.isDatedSeries
import app.campfire.core.offline.OfflineStatus
import app.campfire.offline.statusOf
import app.campfire.series.ui.detail.composables.ConfirmSeriesProgressDialog
import app.campfire.series.ui.detail.composables.MissingSeriesBookCard
import app.campfire.series.ui.detail.composables.SeriesProgressAction
import app.campfire.series.ui.detail.composables.SeriesProgressMenu
import app.campfire.series.ui.detail.composables.seriesBookLabel
import campfire.features.series.ui.generated.resources.Res
import campfire.features.series.ui.generated.resources.error_series_detail_message
import campfire.features.series.ui.generated.resources.missing_section_title
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalSharedTransitionApi::class)
@CircuitInject(SeriesDetailScreen::class, UserScope::class)
@Composable
fun SeriesDetail(
  screen: SeriesDetailScreen,
  state: SeriesDetailUiState,
  addToPlaylistDialog: AddToPlaylistDialog,
  modifier: Modifier = Modifier,
) = SharedElementTransitionScope {
  // Capture only what callbacks read: a lambda capturing the whole state is rebuilt on every state
  // change, and every item it reaches then recomposes
  val eventSink = state.eventSink
  val offlineStates = state.offlineStates

  val scrollBehavior = adaptiveEnterAlwaysScrollBehavior()
  var confirmProgressAction by remember { mutableStateOf<SeriesProgressAction?>(null) }
  val seriesItems = state.seriesContentState.dataOrNull.orEmpty()

  val selectedIds = remember { mutableStateListOf<LibraryItemId>() }
  var isSelectionMode by remember { mutableStateOf(false) }
  val isSelecting = isSelectionMode || selectedIds.isNotEmpty()
  var showPlaylistDialog by remember { mutableStateOf(false) }
  var showDeleteConfirmation by remember { mutableStateOf(false) }

  OverlayPriorityBackHandler(enabled = isSelecting) {
    selectedIds.clear()
    isSelectionMode = false
  }

  val selectedItems = remember(seriesItems, selectedIds.toList()) {
    val idSet = selectedIds.toHashSet()
    seriesItems.filter { it.id in idSet }
  }
  val hasUndownloadedSelected = remember(selectedItems, offlineStates) {
    selectedItems.any { item ->
      !item.isEbookOnly && offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } != true
    }
  }
  val hasDownloadedSelected = remember(selectedItems, offlineStates) {
    selectedItems.any { item ->
      offlineStates[item.id]?.audiobook?.let { it.isAvailable || it.isInProgress } == true
    }
  }

  val unlistenedDownloadable = remember(seriesItems, state.offlineStates) {
    seriesItems.filter { item ->
      val dl = state.offlineStates[item.id]?.audiobook
      val isDownloadedOrActive = dl?.let { it.isAvailable || it.isInProgress } == true
      item.userMediaProgress?.isFinished != true && !isDownloadedOrActive
    }
  }

  val completedDownloadable = remember(seriesItems, state.offlineStates) {
    seriesItems.filter { item ->
      val dl = state.offlineStates[item.id]?.audiobook
      val isDownloadedOrActive = dl?.let { it.isAvailable || it.isInProgress } == true
      item.userMediaProgress?.isFinished == true && !isDownloadedOrActive
    }
  }

  var showDownloadDialog by remember { mutableStateOf(false) }
  var pendingDownloadItems by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }

  val postNotificationPermissionState = rememberPostNotificationPermissionState { granted ->
    if (granted && pendingDownloadItems.isNotEmpty()) {
      state.eventSink(SeriesDetailUiEvent.DownloadSeries(pendingDownloadItems))
      pendingDownloadItems = emptyList()
      showDownloadDialog = false
    }
  }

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
            hasUndownloadedSelected = hasUndownloadedSelected,
            hasDownloadedSelected = hasDownloadedSelected,
            onClose = {
              selectedIds.clear()
              isSelectionMode = false
            },
            onSelectAll = {
              val allIds = seriesItems.map { it.id }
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
                  eventSink(SeriesDetailUiEvent.DownloadSeries(targets))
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
            title = { Text(screen.seriesName) },
            scrollBehavior = scrollBehavior,
            windowInsets = WindowInsets(),
            contentPadding = WindowInsets.statusBars
              .asPaddingValues(),
            navigationIcon = {
              NavigationBackButton(onClick = { eventSink(SeriesDetailUiEvent.Back) })
            },
            actions = {
              if (seriesItems.isNotEmpty()) {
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
              if (state.canDownload && seriesItems.isNotEmpty()) {
                val downloadLabel = stringResource(Res.string.action_download_series)
                IconButtonTooltip(text = downloadLabel) {
                  IconButton(onClick = { showDownloadDialog = true }) {
                    Icon(
                      CampfireIcons.Rounded.Download,
                      contentDescription = downloadLabel,
                    )
                  }
                }
              }
              if (state.unfinishedCount > 0 || state.finishedCount > 0) {
                SeriesProgressMenu(
                  unfinishedCount = state.unfinishedCount,
                  finishedCount = state.finishedCount,
                  enabled = !state.isUpdatingProgress,
                  canDownload = state.canDownload && seriesItems.isNotEmpty(),
                  onDownloadClick = { showDownloadDialog = true },
                  onActionClick = { confirmProgressAction = it },
                )
              }
            },
          )
        }
      }
    },
    modifier = modifier
      .sharedBounds(
        sharedContentState = rememberSharedContentState(
          ItemCollectionSharedTransitionKey(
            id = screen.seriesId,
            type = ItemCollectionSharedTransitionKey.ElementType.Bounds,
          ),
        ),
        animatedVisibilityScope = requireAnimatedScope(SharedElementTransitionScope.AnimatedScope.Navigation),
        zIndexInOverlay = -(MaxBookDisplay + 1).toFloat(),
      )
      .nestedScroll(scrollBehavior.nestedScrollConnection),
    contentWindowInsets = CampfireWindowInsets,
  ) { paddingValues ->
    when (state.seriesContentState) {
      LoadState.Loading -> LoadingListState(Modifier.padding(paddingValues))
      LoadState.Error -> ErrorListState(
        message = stringResource(Res.string.error_series_detail_message),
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
            seriesId = screen.seriesId,
            seriesName = screen.seriesName,
            items = state.seriesContentState.data,
            missingSection = state.missingSection,
            offlineStatus = { offlineStates.statusOf(it) },
            isSelectable = isSelecting,
            isSelected = { it in selectedIds },
            onLibraryItemClick = { item ->
              if (isSelecting) {
                if (item.id in selectedIds) {
                  selectedIds.remove(item.id)
                } else {
                  selectedIds.add(item.id)
                }
              } else {
                eventSink(SeriesDetailUiEvent.LibraryItemClick(item))
              }
            },
            onMissingBookClick = { url -> eventSink(SeriesDetailUiEvent.MissingBookClick(url)) },
            contentPadding = paddingValues,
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
            eventSink(SeriesDetailUiEvent.DeleteDownloads(selectedItems))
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

  if (showDownloadDialog) {
    ConfirmDownloadSeriesDialog(
      unlistenedItems = unlistenedDownloadable,
      completedItems = completedDownloadable,
      onConfirm = { itemsToDownload ->
        if (postNotificationPermissionState is PermissionState.Granted) {
          state.eventSink(SeriesDetailUiEvent.DownloadSeries(itemsToDownload))
          showDownloadDialog = false
        } else {
          pendingDownloadItems = itemsToDownload
          postNotificationPermissionState.launchPermissionRequest()
        }
      },
      onDismissRequest = { showDownloadDialog = false },
    )
  }

  confirmProgressAction?.let { action ->
    ConfirmSeriesProgressDialog(
      action = action,
      bookCount = when (action) {
        SeriesProgressAction.MarkFinished -> state.unfinishedCount
        SeriesProgressAction.MarkNotFinished -> state.finishedCount
      },
      onConfirm = {
        confirmProgressAction = null
        eventSink(
          when (action) {
            SeriesProgressAction.MarkFinished -> SeriesDetailUiEvent.MarkSeriesFinished
            SeriesProgressAction.MarkNotFinished -> SeriesDetailUiEvent.MarkSeriesNotFinished
          },
        )
      },
      onDismiss = { confirmProgressAction = null },
    )
  }
}

@Composable
private fun LoadedState(
  seriesId: SeriesId,
  seriesName: String,
  items: List<LibraryItem>,
  missingSection: MissingSection?,
  offlineStatus: (LibraryItemId) -> OfflineStatus,
  isSelectable: Boolean,
  isSelected: (LibraryItemId) -> Boolean,
  onLibraryItemClick: (LibraryItem) -> Unit,
  onMissingBookClick: (String) -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(),
  gridState: LazyGridState = rememberLazyGridState(),
) {
  // Dated series read "#2026.10.10" rather than "Book 2026.10.10", for every book alike.
  val bookNumbered = remember(items, seriesId) {
    !isDatedSeries(items.mapNotNull { it.media.metadata.seriesSequence(seriesId) })
  }
  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    state = gridState,
    modifier = modifier,
    contentPadding = contentPadding + PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    itemsIndexed(
      items = items,
      key = { _, item -> item.id },
    ) { index, item ->
      val seriesSequence = item.media.metadata.series
        .firstOrNull { it.id == seriesId || it.name.equals(seriesName, ignoreCase = true) }
        ?: item.media.metadata.seriesSequence

      val seqNumber = seriesSequence?.takeIf { it.sequence != SeriesSequence.UNKNOWN_SEQUENCE }?.formattedSequence
        ?.takeIf { it.isNotBlank() }
        ?: item.media.metadata.seriesName?.let { SERIES_SEQUENCE_REGEX.find(it)?.groupValues?.getOrNull(1) }
        ?: item.media.metadata.title?.let { SERIES_SEQUENCE_REGEX.find(it)?.groupValues?.getOrNull(1) }
        ?: (index + 1).toString()

      val seriesBadge = "#$seqNumber"

      val resolvedPosition = seriesSequence?.takeIf { it.sequence != SeriesSequence.UNKNOWN_SEQUENCE }?.sequence
        ?: seqNumber.toDoubleOrNull()
        ?: (index + 1).toDouble()

      LibraryItemCard(
        item = item,
        // Same "Book 2 · 2014" line as the missing books, in place of the author.
        subtitle = seriesBookLabel(
          position = item.media.metadata.seriesSequence(seriesId)?.formattedSequence
            ?: seqNumber,
          year = item.media.metadata.publishedYear,
          bookNumbered = bookNumbered,
        ),
        seriesBadge = seriesBadge,
        isSelectable = isSelectable,
        selected = isSelected(item.id),
        sharedTransitionKey = item.id + seriesName,
        sharedTransitionZIndex = (items.size - index) + 1f,
        offlineStatus = offlineStatus(item.id),
        onClick = { onLibraryItemClick(item) },
      )
    }

    if (missingSection != null) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "missing-header") {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Text(
            text = stringResource(Res.string.missing_section_title),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
      items(
        items = missingSection.books,
        key = { it.key },
      ) { missing ->
        MissingSeriesBookCard(
          entry = missing.entry,
          onClick = missing.entry.providerUrl?.let { url -> { onMissingBookClick(url) } },
        )
      }
    }
  }
}

private val SERIES_SEQUENCE_REGEX = ".*#([0-9]+(?:\\.[0-9]+)?)".toRegex()
