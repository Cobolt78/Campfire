// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.playlists.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.campfire.core.coroutines.LoadState
import app.campfire.core.model.Playlist
import app.campfire.playlists.api.PlaylistsRepository
import app.campfire.playlists.api.dialog.PlaylistDialogResult
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

typealias OnDismissListener = (PlaylistDialogResult) -> Unit

@AssistedFactory
fun interface AddToPlaylistDialogPresenterFactory {
  operator fun invoke(
    items: List<Playlist.Item.Minified>,
    onDismiss: OnDismissListener,
  ): AddToPlaylistDialogPresenter
}

@AssistedInject
class AddToPlaylistDialogPresenter(
  @Assisted private val items: List<Playlist.Item.Minified>,
  @Assisted private val onDismiss: OnDismissListener,
  private val playlistsRepository: PlaylistsRepository,
) : Presenter<AddToPlaylistViewState> {

  @Composable
  override fun present(): AddToPlaylistViewState {
    val scope = rememberCoroutineScope()

    val playlists by remember {
      playlistsRepository.observeAllPlaylists()
        .map { LoadState.Loaded(it) }
        .catch<LoadState<out List<Playlist>>> { emit(LoadState.Error) }
    }.collectAsState(LoadState.Loading)

    var loadingState by remember {
      mutableStateOf<AddLoadingState>(AddLoadingState.None)
    }

    return AddToPlaylistViewState(
      playlists = playlists,
      addLoadingState = loadingState,
      eventSink = { event ->
        when (event) {
          is AddToPlaylistViewEvent.PlaylistClicked -> {
            if (items.isEmpty()) {
              onDismiss(PlaylistDialogResult.None)
              return@AddToPlaylistViewState
            }
            loadingState = AddLoadingState.Playlist(event.playlist.id)
            scope.launch {
              val result = if (items.size > 1) {
                playlistsRepository.batchAddToPlaylist(
                  playlistId = event.playlist.id,
                  items = items,
                )
              } else {
                playlistsRepository.addToPlaylist(
                  playlistId = event.playlist.id,
                  item = items.first(),
                )
              }
              result.onSuccess {
                onDismiss(
                  PlaylistDialogResult.Existing(
                    playlistId = event.playlist.id,
                  ),
                )
              }.onFailure {
                loadingState = AddLoadingState.Error
              }
            }
          }

          is AddToPlaylistViewEvent.CreatePlaylist -> {
            loadingState = AddLoadingState.New
            scope.launch {
              playlistsRepository.createPlaylist(
                name = event.playlistName,
                items = items,
              ).onSuccess { newPlaylistId ->
                onDismiss(PlaylistDialogResult.New(newPlaylistId))
              }.onFailure {
                loadingState = AddLoadingState.Error
              }
            }
          }
        }
      },
    )
  }
}
