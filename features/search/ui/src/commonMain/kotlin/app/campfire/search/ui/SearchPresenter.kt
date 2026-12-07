// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import app.campfire.analytics.Analytics
import app.campfire.analytics.events.ActionEvent
import app.campfire.analytics.events.ContentSelected
import app.campfire.analytics.events.ContentType
import app.campfire.analytics.events.SearchEvent
import app.campfire.common.screens.AuthorDetailScreen
import app.campfire.common.screens.BaseScreen
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.core.coroutines.CoroutineScopeHolder
import app.campfire.core.di.UserScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.filter.ContentFilter
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.Series
import app.campfire.core.model.sortedBySeriesSequence
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.libraries.api.screen.LibraryScreen
import app.campfire.offline.DownloadContent
import app.campfire.offline.Downloads
import app.campfire.offline.observeByItem
import app.campfire.search.api.SearchRepository
import app.campfire.search.api.SearchResult
import app.campfire.search.api.ui.SearchResultNavEvent
import app.campfire.series.api.SeriesRepository
import app.campfire.user.api.UserRepository
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@AssistedFactory
fun interface SearchPresenterFactory {
  operator fun invoke(
    textFieldState: TextFieldState,
    onSearchEvent: (SearchResultNavEvent) -> Unit,
  ): SearchPresenter
}

@OptIn(ExperimentalCoroutinesApi::class)
@AssistedInject
class SearchPresenter(
  private val searchRepository: SearchRepository,
  @Assisted private val textFieldState: TextFieldState,
  @Assisted private val onSearchEvent: (SearchResultNavEvent) -> Unit,
  private val downloads: Downloads,
  private val analytics: Analytics,
  private val userRepository: UserRepository,
  private val seriesRepository: SeriesRepository,
  @ForScope(UserScope::class) private val coroutineScopeHolder: CoroutineScopeHolder,
) : Presenter<SearchUiState> {

  @Composable
  override fun present(): SearchUiState {
    val scope = rememberCoroutineScope()

    val recentSearches by remember {
      searchRepository.observeRecentSearches()
    }.collectAsState(emptyList())

    val searchState by remember {
      snapshotFlow { textFieldState.text }
        .flatMapLatest { query ->
          val queryStr = query.toString()
          if (queryStr.isBlank()) {
            flowOf(SearchResult.Empty to false)
          } else {
            val cached = searchRepository.getCachedResult(queryStr)
            if (cached != null) {
              flowOf(cached to false)
            } else {
              flow<Pair<SearchResult, Boolean>> {
                val local = searchRepository.searchLocalCache(queryStr)
                if (!local.isEmpty) {
                  emit(local to true)
                } else {
                  emit(SearchResult.Loading to true)
                }
                delay(400.milliseconds)
                analytics.send(SearchEvent())
                searchRepository.searchCurrentLibrary(queryStr).collect { remote ->
                  when (remote) {
                    // Keep any instant local results visible while remote fetch finishes.
                    is SearchResult.Loading -> Unit
                    else -> emit(remote to false)
                  }
                }
              }
            }
          }
        }
    }.collectAsState(
      initial = (searchRepository.getCachedResult(textFieldState.text.toString()) ?: SearchResult.Empty) to false,
    )

    val offlineDownloads by remember {
      downloads.observeByItem()
    }.collectAsState(emptyMap())

    val currentUser by remember {
      userRepository.observeCurrentUser()
    }.collectAsState(null)

    var seriesActionsTarget by remember { mutableStateOf<Series?>(null) }
    var seriesActionsBooks by remember { mutableStateOf<List<LibraryItem>?>(null) }

    val currentQuery = textFieldState.text.toString()
    val trimmedQuery = currentQuery.trim()
    val matchingRecentSearches = remember(recentSearches, trimmedQuery) {
      if (trimmedQuery.isBlank()) {
        emptyList()
      } else {
        recentSearches.filter { recent ->
          recent.contains(trimmedQuery, ignoreCase = true) &&
            !recent.equals(trimmedQuery, ignoreCase = true)
        }
      }
    }

    fun recordCurrentQuery() {
      val toRecord = textFieldState.text.toString().trim()
      if (toRecord.isNotBlank()) {
        scope.launch { searchRepository.recordRecentSearch(toRecord) }
      }
    }

    return SearchUiState(
      query = currentQuery,
      searchResult = searchState.first,
      offlineStates = offlineDownloads,
      canDownload = currentUser?.canDownload == true,
      seriesActionsTarget = seriesActionsTarget,
      seriesActionsBooks = seriesActionsBooks,
      recentSearches = recentSearches,
      matchingRecentSearches = matchingRecentSearches,
      isSearchingRemote = searchState.second,
    ) { event ->
      when (event) {
        SearchUiEvent.OnSearchSubmitted -> recordCurrentQuery()

        is SearchUiEvent.OnRecentSearchClick -> {
          textFieldState.setTextAndPlaceCursorAtEnd(event.query)
          scope.launch { searchRepository.recordRecentSearch(event.query) }
        }

        is SearchUiEvent.OnDeleteRecentSearch -> {
          scope.launch { searchRepository.removeRecentSearch(event.query) }
        }

        SearchUiEvent.OnClearRecentSearches -> {
          scope.launch { searchRepository.clearRecentSearches() }
        }

        is SearchUiEvent.DownloadItems -> {
          if (currentUser?.canDownload != true || event.items.isEmpty()) return@SearchUiState
          val contents = event.items
            .filterNot { it.isEbookOnly }
            .map { DownloadContent.Audiobook(it.id) }
          if (contents.isNotEmpty()) {
            analytics.send(ActionEvent("search_batch", "download"))
            downloads.download(contents)
          }
        }

        is SearchUiEvent.DeleteDownloads -> {
          if (event.items.isNotEmpty()) {
            analytics.send(ActionEvent("search_batch", "delete_download"))
            coroutineScopeHolder.get().launch {
              event.items.forEach { downloads.deleteAll(it.id) }
            }
          }
        }

        is SearchUiEvent.SeriesLongClicked -> {
          seriesActionsTarget = event.series
          seriesActionsBooks = null
          scope.launch {
            val resolved = runCatching {
              seriesRepository.getSeriesLibraryItems(event.series.id)
            }.getOrDefault(emptyList())
              .ifEmpty { event.series.books?.sortedBySeriesSequence(event.series.id).orEmpty() }
            if (seriesActionsTarget?.id == event.series.id) {
              seriesActionsBooks = resolved
            }
          }
        }

        SearchUiEvent.DismissSeriesActions -> {
          seriesActionsTarget = null
          seriesActionsBooks = null
        }

        is SearchUiEvent.OnAuthorClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.Author))
          navigateTo(
            AuthorDetailScreen(
              event.author.id,
              event.author.name,
            ),
          )
        }

        is SearchUiEvent.OnBookClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.LibraryItem))
          navigateTo(LibraryItemScreen(event.book.id))
        }
        is SearchUiEvent.OnGenreClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.Genre))
          navigateTo(LibraryScreen(ContentFilter.Genres(event.genre.name)), true)
        }
        is SearchUiEvent.OnNarratorClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.Narrator))
          navigateTo(
            screen = LibraryScreen(ContentFilter.Narrators(event.narrator.name)),
            resetRoot = true,
          )
        }
        is SearchUiEvent.OnSeriesClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.Series))
          navigateTo(
            SeriesDetailScreen(
              event.series.id,
              event.series.name,
            ),
          )
        }

        is SearchUiEvent.OnTagClick -> {
          recordCurrentQuery()
          analytics.send(ContentSelected(ContentType.Tag))
          navigateTo(LibraryScreen(ContentFilter.Tags(event.tag.name)), true)
        }
      }
    }
  }

  private fun navigateTo(screen: BaseScreen, resetRoot: Boolean = false) {
    onSearchEvent(SearchResultNavEvent(screen, resetRoot))
  }
}
