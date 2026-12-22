// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.downloads.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import app.campfire.analytics.Analytics
import app.campfire.analytics.events.ActionEvent
import app.campfire.analytics.events.Click
import app.campfire.audioplayer.PlaybackController
import app.campfire.common.screens.DownloadsScreen
import app.campfire.common.screens.SettingsScreen
import app.campfire.core.coroutines.CoroutineScopeHolder
import app.campfire.core.coroutines.LoadState
import app.campfire.core.di.UserScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.settings.DownloadsSort
import app.campfire.core.settings.sortDownloadedItems
import app.campfire.libraries.api.LibraryItemRepository
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.offline.Downloads
import app.campfire.reader.api.screen.ReaderScreen
import app.campfire.settings.api.LibraryViewSettings
import app.campfire.user.api.MediaProgressRepository
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@CircuitInject(DownloadsScreen::class, UserScope::class)
@Inject
class DownloadsPresenter(
  private val navigator: Navigator,
  private val downloads: Downloads,
  private val libraryItemRepository: LibraryItemRepository,
  private val mediaProgressRepository: MediaProgressRepository,
  private val playbackController: PlaybackController,
  private val analytics: Analytics,
  private val libraryViewSettings: LibraryViewSettings,
  // Outlives the screen, for a delete still waiting to be undone when it's left
  @ForScope(UserScope::class) private val userScope: CoroutineScopeHolder,
) : Presenter<DownloadsUiState> {

  @Composable
  override fun present(): DownloadsUiState {
    val retainedItems = rememberRetained { MutableStateFlow<Map<LibraryItemId, LibraryItem?>>(emptyMap()) }
    var retainedEntries by rememberRetained {
      mutableStateOf<LoadState<out List<DownloadEntry>>>(LoadState.Loading)
    }
    var retainedProgress by rememberRetained {
      mutableStateOf<List<MediaProgress>>(emptyList())
    }

    val entries by remember {
      downloads.observeAllWithProgress()
        .asDownloadEntries(
          libraryItem = libraryItemRepository::getLibraryItem,
          initialItems = retainedItems.value,
          onItemsUpdated = { retainedItems.value = it },
        )
        .map<List<DownloadEntry>, LoadState<out List<DownloadEntry>>> { LoadState.Loaded(it) }
        .onEach { retainedEntries = it }
        .catch { emit(LoadState.Error) }
    }.collectAsState(retainedEntries)

    // Looked up apart from the items, which don't carry their progress
    val allProgress by remember {
      mediaProgressRepository.observeAllProgress()
        .onEach { retainedProgress = it }
        .catch { emit(emptyList()) }
    }.collectAsState(retainedProgress)
    val finishedItemIds = remember(allProgress) { allProgress.finishedItemIds() }
    val progressByItemId = remember(allProgress) { allProgress.associateBy { it.libraryItemId } }

    val sortModeRaw by remember {
      libraryViewSettings.observeDownloadsSortMode()
    }.collectAsState()
    val sortMode = DownloadsSort.fromStorageKey(sortModeRaw)

    val sortAscending by remember {
      libraryViewSettings.observeDownloadsSortAscending()
    }.collectAsState()

    val customOrder by remember {
      libraryViewSettings.observeDownloadsCustomOrder()
    }.collectAsState()

    val alternateView by remember {
      libraryViewSettings.observeContinueSeriesAlternateView()
    }.collectAsState()

    var activeDragOrder by remember { mutableStateOf<List<String>?>(null) }

    var pendingDelete by remember { mutableStateOf<DownloadEntry?>(null) }

    // Deletes carried out, kept off the list until their downloads are gone from it
    var deleted by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(entries) {
      val listed = entries.dataOrNull?.map { it.key }?.toSet() ?: return@LaunchedEffect
      deleted = deleted intersect listed
    }

    fun commit(entry: DownloadEntry) {
      deleted = deleted + entry.key
      delete(entry)
    }

    // Leaving the screen is the last chance to undo
    val latestPendingDelete by rememberUpdatedState(pendingDelete)
    DisposableEffect(Unit) {
      onDispose { latestPendingDelete?.let(::delete) }
    }

    var filter by rememberRetained { mutableStateOf<DownloadKind?>(null) }
    val hidden = deleted + setOfNotNull(pendingDelete?.key)
    val content: LoadState<out DownloadsContent> = remember(
      entries,
      hidden,
      filter,
      finishedItemIds,
      progressByItemId,
      sortMode,
      sortAscending,
      customOrder,
      activeDragOrder,
    ) {
      when (val loaded = entries) {
        is LoadState.Loaded -> {
          val listed = loaded.data.filterNot { it.key in hidden }
          val summary = listed.summary()
          // A kind whose last download has gone has nothing left to show
          val shownKind = filter.takeIf { kind -> summary.kinds.any { it.kind == kind } }
          val baseSections = listed.asSections(shownKind)
          val effectiveCustomOrder = if (sortMode == DownloadsSort.Custom && activeDragOrder != null) {
            activeDragOrder!!
          } else {
            customOrder
          }
          val effectiveAscending = if (sortMode == DownloadsSort.Custom && activeDragOrder != null) {
            true
          } else {
            sortAscending
          }
          val sortedAudiobooks = sortDownloadedItems(
            items = baseSections.audiobooks,
            sortMode = sortMode,
            sortAscending = effectiveAscending,
            customOrder = effectiveCustomOrder,
            libraryItem = { it.libraryItem },
            progress = { progressByItemId[it.libraryItem.id] },
            downloadUpdateTimeMs = { it.download.updatedAtMs },
            downloadContentLength = { it.sizeInBytes },
          )
          LoadState.Loaded(
            DownloadsContent(
              entries = listed,
              summary = summary,
              filter = shownKind,
              sections = baseSections.copy(audiobooks = sortedAudiobooks),
              finishedBooks = listed.finishedBooks(finishedItemIds),
            ),
          )
        }
        LoadState.Loading -> LoadState.Loading
        LoadState.Error -> LoadState.Error
      }
    }

    val currentAudiobooks = (content as? LoadState.Loaded)?.data?.sections?.audiobooks.orEmpty()

    return DownloadsUiState(
      downloads = content,
      pendingDelete = pendingDelete,
      audiobookSortMode = sortMode,
      audiobookSortAscending = sortAscending,
      alternateView = alternateView,
      progressByItemId = progressByItemId,
    ) { event ->
      when (event) {
        DownloadsUiEvent.Back -> navigator.pop()

        is DownloadsUiEvent.DownloadClick -> {
          // There's nothing to open for an item that can't be found
          event.entry.libraryItem?.let { item ->
            analytics.send(ActionEvent("download", Click))
            navigator.goTo(
              LibraryItemScreen(
                libraryItemId = item.id,
                episodeId = (event.entry as? DownloadEntry.Episode)?.episode?.id,
              ),
            )
          }
        }

        is DownloadsUiEvent.ShowClick -> {
          analytics.send(ActionEvent("download_show", Click))
          navigator.goTo(LibraryItemScreen(libraryItemId = event.libraryItem.id))
        }

        is DownloadsUiEvent.FilterChange -> {
          analytics.send(ActionEvent("download_filter", Click))
          filter = event.kind
        }

        is DownloadsUiEvent.PlayClick -> when (val entry = event.entry) {
          is DownloadEntry.Book -> {
            analytics.send(ActionEvent("download", "play"))
            playbackController.startSession(itemId = entry.libraryItem.id)
          }

          is DownloadEntry.Episode -> {
            analytics.send(ActionEvent("download", "play"))
            playbackController.startSession(itemId = entry.libraryItem.id, episodeId = entry.episode.id)
          }

          is DownloadEntry.Ebook -> {
            analytics.send(ActionEvent("download", "read"))
            navigator.goTo(ReaderScreen(entry.libraryItem.id))
          }

          is DownloadEntry.Unavailable -> Unit
        }

        is DownloadsUiEvent.RetryDownload -> {
          analytics.send(ActionEvent("retry_download", Click))
          downloads.download(listOf(event.entry.download.content))
        }

        is DownloadsUiEvent.DeleteDownload -> {
          // Only the latest delete can be undone
          pendingDelete?.let(::commit)
          pendingDelete = event.entry
        }

        is DownloadsUiEvent.DeleteDownloads -> {
          // Asked about first, so there's no undoing these, nor the delete that was waiting
          pendingDelete?.let(::commit)
          pendingDelete = null
          event.entries.forEach(::commit)
        }

        DownloadsUiEvent.OpenSettings -> {
          analytics.send(ActionEvent("download_settings", Click))
          navigator.goTo(SettingsScreen(SettingsScreen.Page.Downloads))
        }

        is DownloadsUiEvent.UndoDelete -> {
          if (pendingDelete?.key == event.entry.key) pendingDelete = null
        }

        is DownloadsUiEvent.CommitDelete -> {
          if (pendingDelete?.key == event.entry.key) {
            pendingDelete?.let(::commit)
            pendingDelete = null
          }
        }

        is DownloadsUiEvent.SelectAudiobookSort -> {
          activeDragOrder = null
          if (sortMode == event.sort) {
            libraryViewSettings.downloadsSortAscending = !sortAscending
          } else {
            if (event.sort == DownloadsSort.Custom && customOrder.isEmpty() && currentAudiobooks.isNotEmpty()) {
              libraryViewSettings.downloadsCustomOrder = currentAudiobooks.map { it.key }
            }
            libraryViewSettings.downloadsSortMode = event.sort.storageKey
            libraryViewSettings.downloadsSortAscending = event.sort.defaultAscending
          }
          analytics.send(ActionEvent("downloads_sort", "selected", event.sort.name))
        }

        DownloadsUiEvent.ToggleAudiobookSortDirection -> {
          activeDragOrder = null
          libraryViewSettings.downloadsSortAscending = !sortAscending
        }

        is DownloadsUiEvent.ReorderAudiobook -> {
          val working = (activeDragOrder ?: currentAudiobooks.map { it.key }).toMutableList()
          val fromIndex = working.indexOf(event.fromKey)
          val toIndex = working.indexOf(event.toKey)
          if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
            working.add(toIndex, working.removeAt(fromIndex))
            activeDragOrder = working
          }
        }

        DownloadsUiEvent.ReorderAudiobookStopped -> {
          activeDragOrder?.let { finalOrder ->
            libraryViewSettings.downloadsCustomOrder = finalOrder
            if (!sortAscending) {
              libraryViewSettings.downloadsSortAscending = true
            }
            activeDragOrder = null
          }
        }
      }
    }
  }

  private fun delete(entry: DownloadEntry) {
    analytics.send(ActionEvent("delete_download", Click))
    when (entry) {
      // Deleting one download needs its item, so a missing item's go together by its id
      is DownloadEntry.Unavailable -> userScope.get().launch {
        downloads.deleteAll(entry.download.content.itemId)
      }

      else -> downloads.delete(entry.download.content)
    }
  }
}
