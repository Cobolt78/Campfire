// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui

import androidx.compose.foundation.text.input.TextFieldState
import app.campfire.analytics.test.FakeAnalytics
import app.campfire.common.screens.AuthorDetailScreen
import app.campfire.common.screens.SeriesDetailScreen
import app.campfire.core.coroutines.CoroutineScopeHolder
import app.campfire.core.model.BasicSearchResult
import app.campfire.home.ui.author
import app.campfire.home.ui.libraryItem
import app.campfire.home.ui.media
import app.campfire.home.ui.mediaMetadata
import app.campfire.home.ui.series
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.libraries.api.screen.LibraryScreen
import app.campfire.offline.Download
import app.campfire.offline.DownloadContent
import app.campfire.offline.ItemDownloads
import app.campfire.offline.test.FakeDownloads
import app.campfire.search.api.SearchRepository
import app.campfire.search.api.SearchResult
import app.campfire.search.api.ui.SearchResultNavEvent
import app.campfire.series.test.FakeSeriesRepository
import app.campfire.user.test.FakeUserRepository
import app.campfire.user.test.fixtures.user
import app.cash.turbine.ReceiveTurbine
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SearchPresenterTest {

  private val book = libraryItem(id = "book")
  private val repository = FakeSearchRepository(SearchResult.Empty.copy(books = listOf(book)))
  private val downloads = FakeDownloads()
  private val userRepository = FakeUserRepository().apply {
    currentUserFlow.tryEmit(user(id = "fake_user_id"))
  }
  private val seriesRepository = FakeSeriesRepository()
  private val navEvents = mutableListOf<SearchResultNavEvent>()

  private fun TestScope.presenter(
    query: String,
    searchRepository: SearchRepository = repository,
    userScope: CoroutineScope = backgroundScope,
  ) = SearchPresenter(
    searchRepository = searchRepository,
    textFieldState = TextFieldState(query),
    onSearchEvent = { navEvents += it },
    downloads = downloads,
    analytics = FakeAnalytics(),
    userRepository = userRepository,
    seriesRepository = seriesRepository,
    coroutineScopeHolder = CoroutineScopeHolder { userScope },
  )

  @Test
  fun present_searchesTheQuery_withEachResultsDownloads() = runTest {
    val download = Download(DownloadContent.Audiobook(book.id), Download.State.Downloaded)
    downloads.downloads.value = listOf(download)

    presenter("dune").test {
      val state = awaitItemMatching {
        (it.searchResult as? SearchResult.Success)?.books?.isNotEmpty() == true && it.offlineStates.isNotEmpty()
      }

      assertThat(state.query).isEqualTo("dune")
      assertThat(state.offlineStates).isEqualTo(mapOf(book.id to ItemDownloads(book.id, audiobook = download)))
      assertThat(repository.queries).containsExactly("dune")
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun cachedQueryEmitsSuccessImmediatelyWithoutLoadingOrRefetch() = runTest {
    val cachedBook = libraryItem(id = "book-1", media = media(metadata = mediaMetadata(title = "Dune")))
    val expected = SearchResult.Empty.copy(books = listOf(cachedBook))
    val cachedRepo = FakeSearchRepository(SearchResult.Empty).apply {
      cached["dune"] = expected
    }

    presenter("dune", cachedRepo).test {
      val initial = awaitItem()
      assertThat(initial.searchResult).isInstanceOf<SearchResult.Success>()
      assertThat((initial.searchResult as SearchResult.Success).books.map { it.id })
        .isEqualTo(listOf("book-1"))
      assertThat(cachedRepo.queries).isEmpty()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun uncachedQueryFetchesViaRepository() = runTest {
    val fetchedBook = libraryItem(id = "book-2", media = media(metadata = mediaMetadata(title = "Foundation")))
    val expected = SearchResult.Empty.copy(books = listOf(fetchedBook))
    val fetchRepo = FakeSearchRepository(expected)

    presenter("foundation", fetchRepo).test {
      val state = awaitItemMatching {
        (it.searchResult as? SearchResult.Success)?.books?.isNotEmpty() == true
      }
      assertThat((state.searchResult as SearchResult.Success).books.map { it.id })
        .isEqualTo(listOf("book-2"))
      assertThat(fetchRepo.queries).isEqualTo(listOf("foundation"))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun present_blankQuery_searchesNothing() = runTest {
    presenter(" ").test {
      assertThat(awaitItem().searchResult).isEqualTo(SearchResult.Empty)
      assertThat(repository.queries).isEmpty()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun resultClicks_navigate() = runTest {
    val author = author(id = "au_1", name = "Frank Herbert")
    val series = series(id = "se_1", name = "Dune")
    val narrator = BasicSearchResult("Scott Brick", 3)
    val tag = BasicSearchResult("Classics", 2)
    val genre = BasicSearchResult("Science Fiction", 9)

    presenter("").test {
      val eventSink = awaitItem().eventSink
      eventSink(SearchUiEvent.OnBookClick(book))
      eventSink(SearchUiEvent.OnAuthorClick(author))
      eventSink(SearchUiEvent.OnSeriesClick(series))
      eventSink(SearchUiEvent.OnNarratorClick(narrator))
      eventSink(SearchUiEvent.OnTagClick(tag))
      eventSink(SearchUiEvent.OnGenreClick(genre))

      // ContentFilters compare by identity, so the library filters are compared by kind and value
      assertThat(navEvents.map { it.describe() }).containsExactly(
        SearchResultNavEvent(LibraryItemScreen(book.id), false).toString(),
        SearchResultNavEvent(AuthorDetailScreen("au_1", "Frank Herbert"), false).toString(),
        SearchResultNavEvent(SeriesDetailScreen("se_1", "Dune"), false).toString(),
        "Narrators Scott Brick, resetRoot=true",
        "Tags Classics, resetRoot=true",
        "Genres Science Fiction, resetRoot=true",
      )
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun recentSearches_recordedOnlyOnSubmitOrClick_andFilteredWhileTyping() = runTest {
    val repo = FakeSearchRepository(SearchResult.Empty.copy(books = listOf(book)))
    presenter("dune", repo).test {
      val initial = awaitItem()
      assertThat(repo.recorded).isEmpty()

      initial.eventSink(SearchUiEvent.OnSearchSubmitted)
      val afterSubmit = awaitItemMatching { it.recentSearches == listOf("dune") }
      assertThat(repo.recorded).containsExactly("dune")

      afterSubmit.eventSink(SearchUiEvent.OnRecentSearchClick("dune messiah"))
      val afterMessiah = awaitItemMatching { it.recentSearches == listOf("dune messiah", "dune") }
      assertThat(repo.recorded).containsExactly("dune", "dune messiah")

      afterMessiah.eventSink(SearchUiEvent.OnRecentSearchClick("du"))
      val matchingState = awaitItemMatching {
        it.query == "du" && "du" in it.recentSearches && "dune messiah" in it.matchingRecentSearches
      }
      assertThat(matchingState.recentSearches).containsExactly("du", "dune messiah", "dune")
      assertThat(matchingState.matchingRecentSearches).containsExactly("dune messiah", "dune")

      matchingState.eventSink(SearchUiEvent.OnDeleteRecentSearch("du"))
      val afterDelete = awaitItemMatching { it.recentSearches == listOf("dune messiah", "dune") }
      assertThat(repo.recentSearchesFlow.value).containsExactly("dune messiah", "dune")

      afterDelete.eventSink(SearchUiEvent.OnClearRecentSearches)
      awaitItemMatching { it.recentSearches.isEmpty() }
      assertThat(repo.recentSearchesFlow.value).isEmpty()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun hybridSearch_emitsLocalCacheBeforeRemoteCompletes() = runTest {
    val localBook = libraryItem(id = "local-1", media = media(metadata = mediaMetadata(title = "Dune Local")))
    val remoteBook = libraryItem(id = "remote-1", media = media(metadata = mediaMetadata(title = "Dune Remote")))
    val repo = FakeSearchRepository(SearchResult.Empty.copy(books = listOf(remoteBook))).apply {
      localResult = SearchResult.Empty.copy(books = listOf(localBook))
    }

    presenter("dune", repo).test {
      val localState = awaitItemMatching {
        (it.searchResult as? SearchResult.Success)?.books?.firstOrNull()?.id == "local-1"
      }
      assertThat(localState.isSearchingRemote).isTrue()

      val remoteState = awaitItemMatching {
        (it.searchResult as? SearchResult.Success)?.books?.firstOrNull()?.id == "remote-1"
      }
      assertThat(remoteState.isSearchingRemote).isFalse()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun batchDownloadAndDelete_invokesDownloadsForSelectedItems() = runTest {
    val book2 = libraryItem(id = "book-2")
    presenter("dune").test {
      val state = awaitItemMatching { it.canDownload }
      state.eventSink(SearchUiEvent.DownloadItems(listOf(book, book2)))
      state.eventSink(SearchUiEvent.DeleteDownloads(listOf(book)))
      testScheduler.advanceUntilIdle()

      assertThat(downloads.invocations).containsExactly(
        FakeDownloads.Invocation.Download(
          listOf(
            DownloadContent.Audiobook(book.id),
            DownloadContent.Audiobook(book2.id),
          ),
        ),
        FakeDownloads.Invocation.DeleteAll(book.id),
      )
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun seriesLongClick_resolvesBooksAndDismissClearsTarget() = runTest {
    val seriesBook = libraryItem(id = "s-book-1")
    val targetSeries = series(id = "se_1", name = "Dune", books = listOf(seriesBook))
    presenter("dune").test {
      val initial = awaitItem()
      initial.eventSink(SearchUiEvent.SeriesLongClicked(targetSeries))

      val openState = awaitItemMatching { it.seriesActionsTarget == targetSeries && it.seriesActionsBooks != null }
      assertThat(openState.seriesActionsBooks).isEqualTo(listOf(seriesBook))

      openState.eventSink(SearchUiEvent.DismissSeriesActions)
      val dismissed = awaitItemMatching { it.seriesActionsTarget == null && it.seriesActionsBooks == null }
      assertThat(dismissed.seriesActionsBooks).isNull()
      cancelAndIgnoreRemainingEvents()
    }
  }
}

private fun SearchResultNavEvent.describe(): String {
  val filter = (screen as? LibraryScreen)?.filter ?: return toString()
  return "${filter::class.simpleName} ${filter.value}, resetRoot=$resetRoot"
}

private class FakeSearchRepository(private val result: SearchResult) : SearchRepository {

  val queries = mutableListOf<String>()
  val cached = mutableMapOf<String, SearchResult.Success>()
  val recorded = mutableListOf<String>()
  val recentSearchesFlow = MutableStateFlow<List<String>>(emptyList())
  var localResult: SearchResult.Success = SearchResult.Empty

  override fun getCachedResult(query: String): SearchResult.Success? = cached[query.trim()]

  override fun searchCurrentLibrary(query: String): Flow<SearchResult> {
    queries += query
    val hit = cached[query.trim()] ?: result
    return flowOf(hit)
  }

  override fun observeRecentSearches(limit: Int): Flow<List<String>> = recentSearchesFlow

  override suspend fun recordRecentSearch(query: String) {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return
    recorded += trimmed
    recentSearchesFlow.value = (listOf(trimmed) + recentSearchesFlow.value.filterNot { it == trimmed }).take(20)
  }

  override suspend fun removeRecentSearch(query: String) {
    recentSearchesFlow.value = recentSearchesFlow.value.filterNot { it == query }
  }

  override suspend fun clearRecentSearches() {
    recentSearchesFlow.value = emptyList()
  }

  override suspend fun searchLocalCache(query: String, limit: Int): SearchResult.Success = localResult
}

private suspend inline fun ReceiveTurbine<SearchUiState>.awaitItemMatching(
  predicate: (SearchUiState) -> Boolean,
): SearchUiState {
  while (true) {
    val item = awaitItem()
    if (predicate(item)) return item
  }
}
