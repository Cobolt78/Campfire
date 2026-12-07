// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.author.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import app.campfire.analytics.Analytics
import app.campfire.analytics.events.ActionEvent
import app.campfire.analytics.events.ContentSelected
import app.campfire.analytics.events.ContentType
import app.campfire.author.api.AuthorRepository
import app.campfire.common.screens.AuthorDetailScreen
import app.campfire.core.coroutines.LoadState
import app.campfire.core.di.UserScope
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.offline.DownloadContent
import app.campfire.offline.Downloads
import app.campfire.offline.observeByItem
import app.campfire.user.api.UserRepository
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NonPausablePresenter
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@CircuitInject(AuthorDetailScreen::class, UserScope::class)
@Inject
class AuthorDetailPresenter(
  private val screen: AuthorDetailScreen,
  private val navigator: Navigator,
  private val authorRepository: AuthorRepository,
  private val downloads: Downloads,
  private val userRepository: UserRepository,
  private val analytics: Analytics,
) : NonPausablePresenter<AuthorDetailUiState> {

  @Composable
  override fun present(): AuthorDetailUiState {
    val scope = rememberCoroutineScope()

    val authorContentState by remember {
      authorRepository.observeAuthor(screen.authorId)
        .map<app.campfire.core.model.Author, LoadState<out app.campfire.core.model.Author>> { LoadState.Loaded(it) }
        .catch { emit(LoadState.Error) }
    }.collectAsState(LoadState.Loading)

    val offlineDownloads by remember {
      downloads.observeByItem()
    }.collectAsState(emptyMap())

    val currentUser by userRepository.userFlow.collectAsState()

    return AuthorDetailUiState(
      authorContentState = authorContentState,
      offlineStates = offlineDownloads,
      canDownload = currentUser.canDownload,
    ) { event ->
      when (event) {
        is AuthorDetailUiEvent.LibraryItemClick -> {
          analytics.send(ContentSelected(ContentType.LibraryItem))
          navigator.goTo(LibraryItemScreen(event.libraryItem.id))
        }
        AuthorDetailUiEvent.Back -> navigator.pop()
        is AuthorDetailUiEvent.DownloadItems -> {
          if (!currentUser.canDownload) return@AuthorDetailUiState
          val contents = event.items
            .filterNot { it.isEbookOnly }
            .map { DownloadContent.Audiobook(it.id) }
          if (contents.isNotEmpty()) {
            analytics.send(ActionEvent("author_batch", "download"))
            downloads.download(contents)
          }
        }
        is AuthorDetailUiEvent.DeleteDownloads -> {
          val items = event.items
          if (items.isNotEmpty()) {
            analytics.send(ActionEvent("author_batch", "delete_download"))
            scope.launch {
              items.forEach { downloads.deleteAll(it.id) }
            }
          }
        }
      }
    }
  }
}
