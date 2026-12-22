// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.downloads.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.campfire.common.compose.CampfireWindowInsets
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.Check
import app.campfire.common.compose.icons.rounded.DeleteForever
import app.campfire.common.compose.icons.rounded.DeleteSweep
import app.campfire.common.compose.icons.rounded.DragIndicator
import app.campfire.common.compose.icons.rounded.MenuBook
import app.campfire.common.compose.icons.rounded.MoreVert
import app.campfire.common.compose.icons.rounded.PlayArrow
import app.campfire.common.compose.icons.rounded.Settings
import app.campfire.common.compose.icons.rounded.SortAsc
import app.campfire.common.compose.icons.rounded.SortDesc
import app.campfire.common.compose.layout.LocalSnackBarHost
import app.campfire.common.compose.widgets.CampfireTopAppBar
import app.campfire.common.compose.widgets.CoverImage
import app.campfire.common.compose.widgets.ElevatedContentCard
import app.campfire.common.compose.widgets.EmptyState
import app.campfire.common.compose.widgets.ErrorListState
import app.campfire.common.compose.widgets.IconButtonTooltip
import app.campfire.common.compose.widgets.LoadingListState
import app.campfire.common.compose.widgets.MediaFinishedIndicator
import app.campfire.common.compose.widgets.MediaProgressBar
import app.campfire.common.compose.widgets.NavigationBackButton
import app.campfire.common.compose.widgets.OfflineStatusIndicator
import app.campfire.common.compose.widgets.adaptiveEnterAlwaysScrollBehavior
import app.campfire.common.compose.widgets.placeholderBookPainter
import app.campfire.common.screens.DownloadsScreen
import app.campfire.core.coroutines.LoadState
import app.campfire.core.di.UserScope
import app.campfire.core.extensions.asReadableBytes
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.offline.OfflineStatus
import app.campfire.core.settings.DownloadsSort
import app.campfire.downloads.ui.composables.DownloadRow
import app.campfire.downloads.ui.composables.DownloadSectionHeader
import app.campfire.downloads.ui.composables.DownloadsSummaryHeader
import app.campfire.downloads.ui.composables.ShowDownloadsCard
import app.campfire.downloads.ui.composables.title
import campfire.features.downloads.ui.generated.resources.Res
import campfire.features.downloads.ui.generated.resources.action_delete_all
import campfire.features.downloads.ui.generated.resources.action_delete_finished
import campfire.features.downloads.ui.generated.resources.action_download_settings
import campfire.features.downloads.ui.generated.resources.action_more_options
import campfire.features.downloads.ui.generated.resources.action_play_download
import campfire.features.downloads.ui.generated.resources.action_read_download
import campfire.features.downloads.ui.generated.resources.action_undo_delete
import campfire.features.downloads.ui.generated.resources.dialog_action_cancel
import campfire.features.downloads.ui.generated.resources.dialog_action_delete
import campfire.features.downloads.ui.generated.resources.dialog_delete_all_title
import campfire.features.downloads.ui.generated.resources.dialog_delete_finished_title
import campfire.features.downloads.ui.generated.resources.dialog_delete_message
import campfire.features.downloads.ui.generated.resources.dialog_delete_show_title
import campfire.features.downloads.ui.generated.resources.downloads_empty
import campfire.features.downloads.ui.generated.resources.downloads_empty_hint
import campfire.features.downloads.ui.generated.resources.downloads_error
import campfire.features.downloads.ui.generated.resources.downloads_removed
import campfire.features.downloads.ui.generated.resources.downloads_section_audiobooks
import campfire.features.downloads.ui.generated.resources.downloads_section_ebooks
import campfire.features.downloads.ui.generated.resources.downloads_section_in_progress
import campfire.features.downloads.ui.generated.resources.downloads_section_podcasts
import campfire.features.downloads.ui.generated.resources.downloads_section_unavailable
import campfire.features.downloads.ui.generated.resources.downloads_title
import campfire.features.downloads.ui.generated.resources.downloads_unknown_podcast
import com.slack.circuit.codegen.annotations.CircuitInject
import org.jetbrains.compose.resources.StringResource
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import sh.calvin.reorderable.rememberScroller
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@CircuitInject(DownloadsScreen::class, UserScope::class)
@Composable
fun DownloadsUi(
  state: DownloadsUiState,
  modifier: Modifier = Modifier,
) {
  UndoDeleteSnackbar(
    pendingDelete = state.pendingDelete,
    onUndo = { state.eventSink(DownloadsUiEvent.UndoDelete(it)) },
    onCommit = { state.eventSink(DownloadsUiEvent.CommitDelete(it)) },
  )

  var confirming by remember { mutableStateOf<BulkDelete?>(null) }
  confirming?.let { delete ->
    ConfirmBulkDeleteDialog(
      delete = delete,
      onConfirm = {
        confirming = null
        state.eventSink(DownloadsUiEvent.DeleteDownloads(delete.entries))
      },
      onDismiss = { confirming = null },
    )
  }

  val scrollBehavior = adaptiveEnterAlwaysScrollBehavior()
  val gridState = rememberLazyGridState()
  Scaffold(
    topBar = {
      CampfireTopAppBar(
        title = { Text(stringResource(Res.string.downloads_title)) },
        navigationIcon = {
          NavigationBackButton(onClick = { state.eventSink(DownloadsUiEvent.Back) })
        },
        actions = {
          val content = state.downloads.dataOrNull
          val entries = content?.entries.orEmpty()
          val deleteFinishedTitle = stringResource(Res.string.dialog_delete_finished_title)
          val deleteAllTitle = stringResource(Res.string.dialog_delete_all_title)
          DownloadsActions(
            // Only offered when there's something for them to delete
            onDeleteFinished = content?.finishedBooks?.takeIf { it.isNotEmpty() }?.let { finished ->
              { confirming = BulkDelete(deleteFinishedTitle, finished) }
            },
            onDeleteAll = entries.takeIf { it.isNotEmpty() }?.let { all ->
              { confirming = BulkDelete(deleteAllTitle, all) }
            },
            onSettings = { state.eventSink(DownloadsUiEvent.OpenSettings) },
          )
        },
        scrollBehavior = scrollBehavior,
        // The status bar's height is part of the bar rather than an inset around it, so it
        // scrolls away with the bar and the list passes behind the status bar, as on a series
        windowInsets = WindowInsets(),
        contentPadding = WindowInsets.statusBars.asPaddingValues(),
      )
    },
    contentWindowInsets = CampfireWindowInsets,
    modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
  ) { paddingValues ->
    when (val downloads = state.downloads) {
      LoadState.Loading -> LoadingListState(Modifier.padding(paddingValues))

      LoadState.Error -> ErrorListState(
        message = stringResource(Res.string.downloads_error),
        modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues),
      )

      is LoadState.Loaded -> if (downloads.data.summary.count == 0) {
        EmptyState(
          message = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(stringResource(Res.string.downloads_empty))
              Text(
                text = stringResource(Res.string.downloads_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          },
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        )
      } else {
        DownloadList(
          content = downloads.data,
          onFilterChange = { state.eventSink(DownloadsUiEvent.FilterChange(it)) },
          onShowClick = { state.eventSink(DownloadsUiEvent.ShowClick(it)) },
          onDeleteShow = { show, title -> confirming = BulkDelete(title, show.episodes) },
          onClick = { state.eventSink(DownloadsUiEvent.DownloadClick(it)) },
          onPlayClick = { state.eventSink(DownloadsUiEvent.PlayClick(it)) },
          onRetryClick = { state.eventSink(DownloadsUiEvent.RetryDownload(it)) },
          onDelete = { state.eventSink(DownloadsUiEvent.DeleteDownload(it)) },
          audiobookSortMode = state.audiobookSortMode,
          audiobookSortAscending = state.audiobookSortAscending,
          onSelectAudiobookSort = { state.eventSink(DownloadsUiEvent.SelectAudiobookSort(it)) },
          onToggleAudiobookSortDirection = { state.eventSink(DownloadsUiEvent.ToggleAudiobookSortDirection) },
          onReorderAudiobook = { fromKey, toKey ->
            state.eventSink(DownloadsUiEvent.ReorderAudiobook(fromKey, toKey))
          },
          onReorderAudiobookStopped = { state.eventSink(DownloadsUiEvent.ReorderAudiobookStopped) },
          alternateView = state.alternateView,
          progressByItemId = state.progressByItemId,
          contentPadding = paddingValues,
          gridState = gridState,
        )
      }
    }
  }
}

/**
 * Tells that [pendingDelete] was taken off the list and offers to put it back. It's removed for
 * good, by [onCommit], once the message goes without Undo being chosen.
 */
@Composable
private fun UndoDeleteSnackbar(
  pendingDelete: DownloadEntry?,
  onUndo: (DownloadEntry) -> Unit,
  onCommit: (DownloadEntry) -> Unit,
) {
  val snackbarHost = LocalSnackBarHost.current
  val message = pendingDelete?.let { stringResource(Res.string.downloads_removed, it.title()) }
  val undoLabel = stringResource(Res.string.action_undo_delete)
  val currentOnUndo by rememberUpdatedState(onUndo)
  val currentOnCommit by rememberUpdatedState(onCommit)
  LaunchedEffect(pendingDelete?.key) {
    if (pendingDelete == null || message == null) return@LaunchedEffect
    snackbarHost.currentSnackbarData?.dismiss()
    val result = snackbarHost.showSnackbar(
      message = message,
      actionLabel = undoLabel,
      duration = SnackbarDuration.Long,
    )
    when (result) {
      SnackbarResult.ActionPerformed -> currentOnUndo(pendingDelete)
      SnackbarResult.Dismissed -> currentOnCommit(pendingDelete)
    }
  }
}

/** Several downloads to delete at once, once it's been asked about under [title]. */
private data class BulkDelete(
  val title: String,
  val entries: List<DownloadEntry>,
)

@Composable
private fun ConfirmBulkDeleteDialog(
  delete: BulkDelete,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismiss,
    title = { Text(delete.title) },
    text = {
      Text(
        pluralStringResource(
          Res.plurals.dialog_delete_message,
          delete.entries.size,
          delete.entries.size,
          delete.entries.sumOf { it.sizeOnDevice }.asReadableBytes(),
        ),
      )
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(stringResource(Res.string.dialog_action_delete))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(Res.string.dialog_action_cancel))
      }
    },
  )
}

/**
 * What can be done to the downloads as a whole: their settings as an action on the top bar, and
 * the deletes in a menu beside it. A delete with nothing to delete, null here, is left out, and
 * the menu with it when that leaves it empty.
 */
@Composable
private fun DownloadsActions(
  onDeleteFinished: (() -> Unit)?,
  onDeleteAll: (() -> Unit)?,
  onSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(modifier) {
    val settingsLabel = stringResource(Res.string.action_download_settings)
    IconButtonTooltip(text = settingsLabel) {
      IconButton(onClick = onSettings) {
        Icon(CampfireIcons.Rounded.Settings, contentDescription = settingsLabel)
      }
    }

    if (onDeleteFinished != null || onDeleteAll != null) {
      var expanded by remember { mutableStateOf(false) }
      val moreLabel = stringResource(Res.string.action_more_options)
      Box {
        IconButtonTooltip(text = moreLabel) {
          IconButton(onClick = { expanded = true }) {
            Icon(CampfireIcons.Rounded.MoreVert, contentDescription = moreLabel)
          }
        }
        DropdownMenu(
          expanded = expanded,
          onDismissRequest = { expanded = false },
        ) {
          if (onDeleteFinished != null) {
            DropdownMenuItem(
              text = { Text(stringResource(Res.string.action_delete_finished)) },
              leadingIcon = { Icon(CampfireIcons.Rounded.DeleteSweep, contentDescription = null) },
              onClick = {
                expanded = false
                onDeleteFinished()
              },
            )
          }
          if (onDeleteAll != null) {
            DropdownMenuItem(
              text = { Text(stringResource(Res.string.action_delete_all)) },
              leadingIcon = { Icon(CampfireIcons.Rounded.DeleteForever, contentDescription = null) },
              onClick = {
                expanded = false
                onDeleteAll()
              },
            )
          }
        }
      }
    }
  }
}

/**
 * The summary, then each section that has anything in it under a heading. Rows sit in as many columns as fit, one on a phone, with the summary
 * and the headings across them all.
 *
 * @param onDeleteShow called to delete every downloaded episode of a show, with the title to ask
 *   about it under.
 */
@Composable
internal fun DownloadList(
  content: DownloadsContent,
  onFilterChange: (DownloadKind?) -> Unit,
  onShowClick: (LibraryItem) -> Unit,
  onDeleteShow: (ShowDownloads, title: String) -> Unit,
  onClick: (DownloadEntry) -> Unit,
  onPlayClick: (DownloadEntry) -> Unit,
  onRetryClick: (DownloadEntry) -> Unit,
  onDelete: (DownloadEntry) -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(),
  audiobookSortMode: DownloadsSort = DownloadsSort.RecentlyPlayed,
  audiobookSortAscending: Boolean = false,
  onSelectAudiobookSort: (DownloadsSort) -> Unit = {},
  onToggleAudiobookSortDirection: () -> Unit = {},
  onReorderAudiobook: (fromKey: String, toKey: String) -> Unit = { _, _ -> },
  onReorderAudiobookStopped: () -> Unit = {},
  alternateView: Boolean = false,
  progressByItemId: Map<LibraryItemId, MediaProgress> = emptyMap(),
  gridState: LazyGridState = rememberLazyGridState(),
) {
  val sections = content.sections
  val layoutDirection = LocalLayoutDirection.current
  val audiobookKeys = remember(sections.audiobooks) {
    sections.audiobooks.map { it.key }.toSet()
  }
  val isCustomSort = audiobookSortMode == DownloadsSort.Custom
  val showReorderHint = isCustomSort && sections.audiobooks.size > 1
  var isReorderingAudiobooks by remember { mutableStateOf(false) }
  LaunchedEffect(isCustomSort, sections.audiobooks.size) {
    if (!isCustomSort || sections.audiobooks.size <= 1) {
      isReorderingAudiobooks = false
    }
  }

  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current
  val maxAutoScrollPxPerSecond = with(density) { 1800.dp.toPx() }
  val baseViewConfig = LocalViewConfiguration.current
  val reorderViewConfig = remember(baseViewConfig) {
    object : ViewConfiguration by baseViewConfig {
      override val longPressTimeoutMillis: Long = 500L
    }
  }
  val gridScroller = rememberScroller(
    scrollableState = gridState,
    pixelPerSecond = maxAutoScrollPxPerSecond,
  )
  val reorderGridState = rememberReorderableLazyGridState(
    lazyGridState = gridState,
    scrollThresholdPadding = contentPadding,
    scrollThreshold = 120.dp,
    scroller = gridScroller,
  ) { from, to ->
    val fromKey = from.key as? String ?: return@rememberReorderableLazyGridState
    val toKey = to.key as? String ?: return@rememberReorderableLazyGridState
    if (fromKey in audiobookKeys && toKey in audiobookKeys) {
      haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
      onReorderAudiobook(fromKey, toKey)
    }
  }

  CompositionLocalProvider(LocalViewConfiguration provides reorderViewConfig) {
    val itemSpacing = if (alternateView) GridSpacing else RowSpacing
    LazyVerticalGrid(
      state = gridState,
      columns = GridCells.Adaptive(if (alternateView) GridCardMinWidth else RowMinWidth),
      contentPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + ListPadding,
        end = contentPadding.calculateEndPadding(layoutDirection) + ListPadding,
        top = contentPadding.calculateTopPadding() + RowSpacing,
        bottom = contentPadding.calculateBottomPadding() + ListPadding,
      ),
      verticalArrangement = Arrangement.spacedBy(itemSpacing),
      horizontalArrangement = Arrangement.spacedBy(itemSpacing),
      modifier = modifier.fillMaxSize(),
    ) {
      item(key = "summary", span = { GridItemSpan(maxLineSpan) }, contentType = "summary") {
        DownloadsSummaryHeader(
          summary = content.summary,
          filter = content.filter,
          onFilterChange = onFilterChange,
        )
      }

      fun rows(entries: List<DownloadEntry>) = items(
        items = entries,
        key = { it.key },
        span = if (alternateView) ({ GridItemSpan(maxLineSpan) }) else null,
        contentType = { "download" },
      ) { entry ->
        DownloadRow(
          entry = entry,
          onClick = { onClick(entry) },
          onPlayClick = { onPlayClick(entry) },
          onRetryClick = { onRetryClick(entry) },
          onDelete = { onDelete(entry) },
          modifier = Modifier.animateItem(),
        )
      }

      if (sections.inProgress.isNotEmpty()) {
        // What's been fetched so far says little, so these are only counted
        sectionHeader(Res.string.downloads_section_in_progress, sections.inProgress.size, sizeInBytes = 0L)
        rows(sections.inProgress)
      }

      if (sections.audiobooks.isNotEmpty()) {
        sectionHeader(
          title = Res.string.downloads_section_audiobooks,
          count = sections.audiobooks.size,
          sizeInBytes = sections.audiobooks.sumOf { it.sizeInBytes },
          trailingContent = {
            AudiobookSortControl(
              sortMode = audiobookSortMode,
              sortAscending = audiobookSortAscending,
              onSelectSort = onSelectAudiobookSort,
              onToggleDirection = onToggleAudiobookSortDirection,
            )
          },
        )
        if (showReorderHint) {
          item(
            key = "custom_reorder_hint",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "hint",
          ) {
            AudiobookReorderToggleBanner(
              isReordering = isReorderingAudiobooks,
              onToggle = { isReorderingAudiobooks = !isReorderingAudiobooks },
            )
          }
        }
        items(
          items = sections.audiobooks,
          key = { it.key },
          contentType = { if (alternateView) "download_grid" else "download" },
        ) { entry ->
          ReorderableItem(reorderGridState, key = entry.key) { isDragging ->
            val interactionSource = remember { MutableInteractionSource() }
            val reorderModifier = Modifier
              .animateItem()
              .downloadReorderModifier(
                scope = this@ReorderableItem,
                enabled = isReorderingAudiobooks,
                isDragging = isDragging,
                interactionSource = interactionSource,
                onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                onDragStopped = {
                  haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                  onReorderAudiobookStopped()
                },
              )
            if (alternateView) {
              DownloadedBookGridCard(
                entry = entry,
                progress = progressByItemId[entry.libraryItem.id],
                onClick = { onClick(entry) },
                onPlayClick = { onPlayClick(entry) },
                isReordering = isReorderingAudiobooks,
                dragHandle = if (isReorderingAudiobooks) {
                  {
                    Surface(
                      shape = CircleShape,
                      color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                      contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                      Box(
                        modifier = with(this@ReorderableItem) {
                          Modifier
                            .size(32.dp)
                            .draggableHandle(
                              interactionSource = interactionSource,
                              onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                              onDragStopped = {
                                haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                onReorderAudiobookStopped()
                              },
                            )
                        },
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = CampfireIcons.Rounded.DragIndicator,
                          contentDescription = "Drag to reorder",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                } else {
                  null
                },
                modifier = reorderModifier,
              )
            } else {
              DownloadRow(
                entry = entry,
                onClick = { onClick(entry) },
                onPlayClick = { onPlayClick(entry) },
                onRetryClick = { onRetryClick(entry) },
                onDelete = { onDelete(entry) },
                offersActions = !isReorderingAudiobooks,
                swipeToDeleteEnabled = !isReorderingAudiobooks,
                trailingContentOverride = if (isReorderingAudiobooks) {
                  {
                    Box(
                      modifier = with(this@ReorderableItem) {
                        Modifier
                          .size(40.dp)
                          .draggableHandle(
                            interactionSource = interactionSource,
                            onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                            onDragStopped = {
                              haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                              onReorderAudiobookStopped()
                            },
                          )
                      },
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = CampfireIcons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                } else {
                  null
                },
                modifier = reorderModifier,
              )
            }
          }
        }
      }

      if (sections.shows.isNotEmpty()) {
        sectionHeader(
          title = Res.string.downloads_section_podcasts,
          count = sections.shows.sumOf { it.episodes.size },
          sizeInBytes = sections.shows.sumOf { it.sizeInBytes },
        )
        items(
          items = sections.shows,
          key = { "show:${it.libraryItem.id}" },
          span = if (alternateView) ({ GridItemSpan(maxLineSpan) }) else null,
          contentType = { "show" },
        ) { show ->
          val deleteTitle = stringResource(
            Res.string.dialog_delete_show_title,
            show.libraryItem.media.metadata.title ?: stringResource(Res.string.downloads_unknown_podcast),
          )
          ShowDownloadsCard(
            show = show,
            onShowClick = { onShowClick(show.libraryItem) },
            onEpisodeClick = onClick,
            onPlayClick = onPlayClick,
            onDelete = onDelete,
            onDeleteAll = { onDeleteShow(show, deleteTitle) },
            modifier = Modifier.animateItem(),
          )
        }
      }

      if (sections.ebooks.isNotEmpty()) {
        sectionHeader(
          title = Res.string.downloads_section_ebooks,
          count = sections.ebooks.size,
          sizeInBytes = sections.ebooks.sumOf { it.sizeInBytes },
        )
        if (alternateView) {
          items(
            items = sections.ebooks,
            key = { it.key },
            contentType = { "download_grid" },
          ) { entry ->
            DownloadedBookGridCard(
              entry = entry,
              progress = entry.libraryItem?.id?.let { progressByItemId[it] },
              onClick = { onClick(entry) },
              onPlayClick = { onPlayClick(entry) },
              isReordering = false,
              modifier = Modifier.animateItem(),
            )
          }
        } else {
          rows(sections.ebooks)
        }
      }

      if (sections.unavailable.isNotEmpty()) {
        sectionHeader(
          title = Res.string.downloads_section_unavailable,
          count = sections.unavailable.size,
          sizeInBytes = sections.unavailable.sumOf { it.sizeInBytes },
        )
        rows(sections.unavailable)
      }
    }
  }
}

private fun LazyGridScope.sectionHeader(
  title: StringResource,
  count: Int,
  sizeInBytes: Long,
  trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
  item(key = "header:${title.key}", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
    DownloadSectionHeader(
      title = stringResource(title),
      count = count,
      sizeInBytes = sizeInBytes,
      modifier = Modifier.animateItem(),
      trailingContent = trailingContent,
    )
  }
}

@Composable
private fun AudiobookSortControl(
  sortMode: DownloadsSort,
  sortAscending: Boolean,
  onSelectSort: (DownloadsSort) -> Unit,
  onToggleDirection: () -> Unit,
) {
  var showSortMenu by remember { mutableStateOf(false) }
  Box {
    IconButton(
      onClick = { showSortMenu = true },
      modifier = Modifier.size(32.dp),
    ) {
      Icon(
        imageVector = if (sortAscending) CampfireIcons.Rounded.SortAsc else CampfireIcons.Rounded.SortDesc,
        contentDescription = "Sort audiobooks",
        modifier = Modifier.size(18.dp),
      )
    }
    DropdownMenu(
      expanded = showSortMenu,
      onDismissRequest = { showSortMenu = false },
    ) {
      DownloadsSort.entries.forEach { sort ->
        DropdownMenuItem(
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = sort.label,
                fontWeight = if (sortMode == sort) FontWeight.Bold else FontWeight.Normal,
              )
              if (sortMode == sort) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = if (sortAscending) CampfireIcons.Rounded.SortAsc else CampfireIcons.Rounded.SortDesc,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          },
          onClick = {
            onSelectSort(sort)
            showSortMenu = false
          },
        )
      }
      DropdownMenuItem(
        text = { Text(if (sortAscending) "Sort Descending" else "Sort Ascending") },
        onClick = {
          onToggleDirection()
          showSortMenu = false
        },
      )
    }
  }
}

@Composable
private fun Modifier.downloadReorderModifier(
  scope: ReorderableCollectionItemScope,
  enabled: Boolean,
  isDragging: Boolean,
  interactionSource: MutableInteractionSource,
  onDragStarted: () -> Unit,
  onDragStopped: () -> Unit,
): Modifier {
  val scale by animateFloatAsState(if (isDragging) 1.03f else 1f)
  val elevation by animateDpAsState(if (isDragging) 12.dp else 0.dp)
  val cardShape = MaterialTheme.shapes.large
  val base = this
    .zIndex(if (isDragging) 1f else 0f)
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
      shape = cardShape
      shadowElevation = elevation.toPx()
    }
    .then(
      if (isDragging) {
        Modifier.border(
          width = 1.5.dp,
          color = MaterialTheme.colorScheme.primary,
          shape = cardShape,
        )
      } else {
        Modifier
      },
    )
  return with(scope) {
    base.longPressDraggableHandle(
      enabled = enabled,
      interactionSource = interactionSource,
      onDragStarted = { onDragStarted() },
      onDragStopped = onDragStopped,
    )
  }
}

@Composable
private fun AudiobookReorderToggleBanner(
  isReordering: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onToggle,
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = if (isReordering) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
    },
    contentColor = if (isReordering) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSecondaryContainer
    },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (isReordering) CampfireIcons.Rounded.Check else CampfireIcons.Rounded.DragIndicator,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (isReordering) {
          "Drag handle or hold & drag to reorder • Tap here when done"
        } else {
          "Tap here to reorder books"
        },
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
private fun DownloadedBookGridCard(
  entry: DownloadEntry,
  progress: MediaProgress?,
  onClick: () -> Unit,
  onPlayClick: () -> Unit,
  isReordering: Boolean,
  modifier: Modifier = Modifier,
  dragHandle: (@Composable () -> Unit)? = null,
) {
  val item = entry.libraryItem ?: return
  val isFinished = progress?.isFinished == true
  val hasActiveProgress = !isFinished && progress != null && progress.actualProgress > 0f

  ElevatedContentCard(
    modifier = modifier,
    onClick = onClick,
  ) {
    Column {
      Box(modifier = Modifier.aspectRatio(1f).fillMaxWidth()) {
        CoverImage(
          imageUrl = item.media.coverImageUrl,
          contentDescription = item.media.metadata.title,
          placeholder = placeholderBookPainter(),
          size = Dp.Unspecified,
          requestSize = Dp.Unspecified,
          shape = RoundedCornerShape(0.dp),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        if (isFinished) {
          MediaFinishedIndicator(
            size = 20.dp,
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
          )
        }

        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp),
        ) {
          if (isReordering && dragHandle != null) {
            dragHandle()
          } else {
            OfflineStatusIndicator(
              status = OfflineStatus.Available,
              size = 18.dp,
            )
          }
        }

        if (!isReordering) {
          val reads = entry is DownloadEntry.Ebook
          val playLabel = stringResource(if (reads) Res.string.action_read_download else Res.string.action_play_download)
          FilledTonalIconButton(
            onClick = onPlayClick,
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(end = 8.dp, bottom = if (hasActiveProgress) 10.dp else 8.dp)
              .size(32.dp),
          ) {
            Icon(
              imageVector = if (reads) CampfireIcons.Rounded.MenuBook else CampfireIcons.Rounded.PlayArrow,
              contentDescription = playLabel,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (hasActiveProgress) {
          MediaProgressBar(
            mediaProgress = progress!!,
            trackHeight = 4.dp,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth(),
          )
        }
      }

      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = entry.title(),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          modifier = Modifier.basicMarquee(),
        )

        Spacer(modifier = Modifier.height(2.dp))

        val subtitle = buildString {
          item.media.metadata.authorName?.let { append(it) }
          if (entry.sizeInBytes > 0L) {
            if (isNotEmpty()) append(" • ")
            append(entry.sizeInBytes.asReadableBytes())
          }
        }

        if (subtitle.isNotEmpty()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            modifier = Modifier.basicMarquee(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private val ListPadding = 16.dp
private val RowSpacing = 8.dp
private val GridSpacing = 12.dp

/** The narrowest a row gets before the list takes fewer columns: a phone is one column wide. */
private val RowMinWidth = 340.dp

/** The narrowest a grid card gets in alternate view: a phone shows two columns. */
private val GridCardMinWidth = 160.dp
