// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.downloads.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withCompositionLocal
import app.campfire.analytics.test.FakeAnalytics
import app.campfire.audioplayer.test.FakePlaybackController
import app.campfire.audioplayer.test.PlaybackControllerSession
import app.campfire.common.screens.DownloadsScreen
import app.campfire.common.screens.SettingsScreen
import app.campfire.core.coroutines.CoroutineScopeHolder
import app.campfire.core.coroutines.LoadState
import app.campfire.core.model.PodcastEpisode
import app.campfire.core.model.preview.mediaProgress
import app.campfire.core.settings.DownloadsSort
import app.campfire.home.ui.libraryItem
import app.campfire.libraries.api.screen.LibraryItemScreen
import app.campfire.libraries.test.FakeLibraryItemRepository
import app.campfire.offline.Download
import app.campfire.offline.DownloadContent
import app.campfire.offline.test.FakeDownloads
import app.campfire.offline.test.FakeDownloads.Invocation
import app.campfire.reader.api.screen.ReaderScreen
import app.campfire.settings.test.TestLibraryViewSettings
import app.campfire.user.test.FakeMediaProgressRepository
import app.cash.molecule.RecompositionMode
import app.cash.molecule.moleculeFlow
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.prop
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.RetainedStateRegistry
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DownloadsPresenterTest {

  private val navigator = FakeNavigator(DownloadsScreen)
  private val downloads = FakeDownloads()
  private val libraryItemRepository = FakeLibraryItemRepository()
  private val mediaProgressRepository = FakeMediaProgressRepository()
  private val playbackController = FakePlaybackController()
  private val libraryViewSettings = TestLibraryViewSettings()
  private val userScope = TestScope()

  private val book = libraryItem(id = "book")
  private val bookDownload = Download(
    content = DownloadContent.Audiobook(book.id),
    state = Download.State.Downloaded,
  )

  private val presenter = DownloadsPresenter(
    navigator = navigator,
    downloads = downloads,
    libraryItemRepository = libraryItemRepository,
    mediaProgressRepository = mediaProgressRepository,
    playbackController = playbackController,
    analytics = FakeAnalytics(),
    libraryViewSettings = libraryViewSettings,
    userScope = CoroutineScopeHolder { userScope },
  )

  private val episode = PodcastEpisode(
    id = "ep_1",
    libraryItemId = "podcast",
    podcastId = "podcast_media",
    title = "Episode One",
    addedAtMillis = 0L,
    updatedAtMillis = 0L,
    durationInMillis = 0L,
    sizeInBytes = 0L,
  )
  private val episodeEntry = DownloadEntry.Episode(
    libraryItem = libraryItem(id = "podcast"),
    episode = episode,
    download = Download(
      content = DownloadContent.Episode("podcast", episode.id),
      state = Download.State.Downloaded,
    ),
  )

  private val other = libraryItem(id = "other")
  private val otherDownload = Download(
    content = DownloadContent.Audiobook(other.id),
    state = Download.State.Downloaded,
  )

  @Test
  fun `lists what's downloaded`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)

    presenter.test {
      // Loading until the first row's item is looked up, never an empty list
      assertThat(awaitItem().downloads).isEqualTo(LoadState.Loading)
      assertThat(awaitItem().downloads).isEqualTo(loaded(DownloadEntry.Book(book, bookDownload)))
    }
  }

  @Test
  fun `shows nothing without downloads`() = runTest {
    presenter.test {
      assertThat(awaitItem().downloads).isEqualTo(LoadState.Loading)
      assertThat(awaitItem().downloads).isEqualTo(loaded())
    }
  }

  @Test
  fun `a download whose item can't be found still shows`() = runTest {
    // The repository has no item to give
    downloads.downloads.value = listOf(bookDownload)

    presenter.test {
      assertThat(awaitItem().downloads).isEqualTo(LoadState.Loading)
      assertThat(awaitItem().downloads)
        .isEqualTo(loaded(DownloadEntry.Unavailable(bookDownload, sizeInBytes = 0L)))
    }
  }

  @Test
  fun `clicking a download whose item can't be found opens nothing`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.DownloadClick(DownloadEntry.Unavailable(bookDownload, 0L)))

      navigator.expectNoGoToEvents()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `retrying a failed download starts it again`() = runTest {
    val failed = bookDownload.copy(state = Download.State.Failed)

    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.RetryDownload(DownloadEntry.Book(book, failed)))

      assertThat(downloads.invocations).containsExactly(Invocation.Download(listOf(failed.content)))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `clicking an episode opens it`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.DownloadClick(episodeEntry))

      assertThat(navigator.awaitNextScreen())
        .isEqualTo(LibraryItemScreen(libraryItemId = "podcast", episodeId = "ep_1"))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `choosing a kind lists only its downloads, under a summary of them all`() = runTest {
    libraryItemRepository.libraryItem = book
    val ebookDownload = Download(DownloadContent.Ebook(book.id), Download.State.Downloaded)
    downloads.downloads.value = listOf(bookDownload, ebookDownload)
    val audiobook = DownloadEntry.Book(book, bookDownload)
    val ebook = DownloadEntry.Ebook(book, ebookDownload)

    presenter.test {
      awaitLoaded().eventSink(DownloadsUiEvent.FilterChange(DownloadKind.Ebook))

      val filtered = awaitItem().downloads.dataOrNull!!
      assertThat(filtered.filter).isEqualTo(DownloadKind.Ebook)
      assertThat(filtered.sections).isEqualTo(listOf(ebook).asSections())
      assertThat(filtered.summary).isEqualTo(listOf(audiobook, ebook).summary())
    }
  }

  @Test
  fun `a kind whose last download is deleted stops being the filter`() = runTest {
    libraryItemRepository.libraryItem = book
    val ebookDownload = Download(DownloadContent.Ebook(book.id), Download.State.Downloaded)
    downloads.downloads.value = listOf(bookDownload, ebookDownload)
    val audiobook = DownloadEntry.Book(book, bookDownload)

    presenter.test {
      awaitLoaded().eventSink(DownloadsUiEvent.FilterChange(DownloadKind.Ebook))
      awaitItem().eventSink(DownloadsUiEvent.DeleteDownload(DownloadEntry.Ebook(book, ebookDownload)))

      assertThat(awaitItem().downloads).isEqualTo(loaded(audiobook))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `clicking a show opens the podcast`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.ShowClick(book))

      assertThat(navigator.awaitNextScreen()).isEqualTo(LibraryItemScreen(libraryItemId = book.id))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `playing a book or an episode starts it`() = runTest {
    presenter.test {
      val state = awaitItem()

      state.eventSink(DownloadsUiEvent.PlayClick(DownloadEntry.Book(book, bookDownload)))
      assertThat(playbackController.session).isInstanceOf<PlaybackControllerSession.Started>()
        .prop(PlaybackControllerSession.Started::itemId).isEqualTo(book.id)

      state.eventSink(DownloadsUiEvent.PlayClick(episodeEntry))
      assertThat(playbackController.session).isInstanceOf<PlaybackControllerSession.Started>()
        .prop(PlaybackControllerSession.Started::episodeId).isEqualTo("ep_1")
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `reading an ebook opens the reader`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.PlayClick(DownloadEntry.Ebook(book, bookDownload)))

      assertThat(navigator.awaitNextScreen()).isEqualTo(ReaderScreen(book.id))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a deleted download leaves the list, and is only removed once it can't be undone`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)
    val entry = DownloadEntry.Book(book, bookDownload)

    presenter.test {
      val listed = awaitLoaded()
      listed.eventSink(DownloadsUiEvent.DeleteDownload(entry))

      val pending = awaitItem()
      assertThat(pending.downloads).isEqualTo(loaded())
      assertThat(pending.pendingDelete).isEqualTo(entry)
      assertThat(downloads.invocations).isEmpty()

      pending.eventSink(DownloadsUiEvent.CommitDelete(entry))

      // Stays off the list while its download is being removed
      val committed = awaitItem()
      assertThat(committed.downloads).isEqualTo(loaded())
      assertThat(committed.pendingDelete).isNull()
      assertThat(downloads.invocations).containsExactly(Invocation.Delete(bookDownload.content))
    }
  }

  @Test
  fun `undoing a delete puts the download back and removes nothing`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)
    val entry = DownloadEntry.Book(book, bookDownload)

    presenter.test {
      awaitLoaded().eventSink(DownloadsUiEvent.DeleteDownload(entry))
      awaitItem().eventSink(DownloadsUiEvent.UndoDelete(entry))

      val undone = awaitItem()
      assertThat(undone.downloads).isEqualTo(loaded(entry))
      assertThat(undone.pendingDelete).isNull()
      assertThat(downloads.invocations).isEmpty()
    }
  }

  @Test
  fun `deleting another download removes the one before it`() = runTest {
    val first = DownloadEntry.Book(book, bookDownload)
    val second = DownloadEntry.Book(other, otherDownload)

    presenter.test {
      val state = awaitItem()
      state.eventSink(DownloadsUiEvent.DeleteDownload(first))
      state.eventSink(DownloadsUiEvent.DeleteDownload(second))

      assertThat(downloads.invocations).containsExactly(Invocation.Delete(bookDownload.content))
      var latest = awaitItem()
      while (latest.pendingDelete != second) latest = awaitItem()

      // Too late to undo the first
      latest.eventSink(DownloadsUiEvent.UndoDelete(first))
      expectNoEvents()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `deleting several downloads removes them at once, with the one waiting to be undone`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)
    val waiting = DownloadEntry.Book(other, otherDownload)
    val entry = DownloadEntry.Book(book, bookDownload)

    presenter.test {
      val state = awaitLoaded()
      state.eventSink(DownloadsUiEvent.DeleteDownload(waiting))
      state.eventSink(DownloadsUiEvent.DeleteDownloads(listOf(entry, episodeEntry)))

      var latest = awaitItem()
      while (latest.downloads != loaded() || latest.pendingDelete != null) latest = awaitItem()
      assertThat(downloads.invocations).containsExactly(
        Invocation.Delete(otherDownload.content),
        Invocation.Delete(bookDownload.content),
        Invocation.Delete(episodeEntry.download.content),
      )
      cancelAndIgnoreRemainingEvents()
    }

    // Nothing was left waiting, to be removed again on leaving
    assertThat(downloads.invocations.size).isEqualTo(3)
  }

  @Test
  fun `a downloaded book marked finished is among the finished books`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)
    mediaProgressRepository.allProgressFlow.value = listOf(
      mediaProgress(isFinished = true).copy(libraryItemId = book.id),
    )

    presenter.test {
      var content = awaitLoaded().downloads.dataOrNull
      while (content?.finishedBooks.isNullOrEmpty()) content = awaitItem().downloads.dataOrNull

      assertThat(content?.finishedBooks).isEqualTo(listOf(DownloadEntry.Book(book, bookDownload)))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the settings for downloads open from here`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.OpenSettings)

      assertThat(navigator.awaitNextScreen()).isEqualTo(SettingsScreen(SettingsScreen.Page.Downloads))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `leaving the screen removes a delete still waiting to be undone`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.DeleteDownload(DownloadEntry.Book(book, bookDownload)))
      cancelAndIgnoreRemainingEvents()
    }

    assertThat(downloads.invocations).containsExactly(Invocation.Delete(bookDownload.content))
  }

  @Test
  fun `deleting a download whose item can't be found removes everything of the item`() = runTest {
    val entry = DownloadEntry.Unavailable(bookDownload, 0L)

    presenter.test {
      val state = awaitItem()
      state.eventSink(DownloadsUiEvent.DeleteDownload(entry))
      state.eventSink(DownloadsUiEvent.CommitDelete(entry))
      userScope.testScheduler.runCurrent()

      assertThat(downloads.invocations).containsExactly(Invocation.DeleteAll(book.id))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `back leaves the screen`() = runTest {
    presenter.test {
      awaitItem().eventSink(DownloadsUiEvent.Back)

      navigator.awaitPop()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `selecting audiobook sort updates sort mode and seeds custom order`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)

    presenter.test {
      val loadedState = awaitLoaded()
      assertThat(loadedState.audiobookSortMode).isEqualTo(DownloadsSort.RecentlyPlayed)

      loadedState.eventSink(DownloadsUiEvent.SelectAudiobookSort(DownloadsSort.Custom))
      var customState = awaitItem()
      while (
        customState.audiobookSortMode != DownloadsSort.Custom ||
        customState.audiobookSortAscending != DownloadsSort.Custom.defaultAscending
      ) {
        customState = awaitItem()
      }
      assertThat(libraryViewSettings.downloadsCustomOrder).containsExactly(book.id)

      customState.eventSink(DownloadsUiEvent.ToggleAudiobookSortDirection)
      var toggledState = awaitItem()
      while (toggledState.audiobookSortAscending == DownloadsSort.Custom.defaultAscending) {
        toggledState = awaitItem()
      }
      assertThat(toggledState.audiobookSortAscending).isEqualTo(!DownloadsSort.Custom.defaultAscending)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `returning to downloads keeps loaded entries and filter immediately`() = runTest {
    libraryItemRepository.libraryItem = book
    val ebookDownload = Download(DownloadContent.Ebook(book.id), Download.State.Downloaded)
    downloads.downloads.value = listOf(bookDownload, ebookDownload)

    val registry = RetainedStateRegistry()
    var showing by mutableStateOf(true)

    moleculeFlow(RecompositionMode.Immediate) {
      withCompositionLocal(LocalRetainedStateRegistry provides registry) {
        if (showing) presenter.present() else null
      }
    }.test {
      var before = awaitItem()
      while (before == null || before.downloads !is LoadState.Loaded) {
        before = awaitItem()
      }

      before.eventSink(DownloadsUiEvent.FilterChange(DownloadKind.Ebook))
      var filtered = awaitItem()
      while (filtered == null || (filtered.downloads as? LoadState.Loaded)?.data?.filter != DownloadKind.Ebook) {
        filtered = awaitItem()
      }
      val expectedDownloads = filtered.downloads

      // Leaving for a book detail screen: retain state and remove presenter
      registry.saveAll()
      showing = false
      assertThat(expectMostRecentItem()).isNull()

      // Swiping back: the very first frame must keep the loaded list and filter
      showing = true
      val returned = awaitItem()!!
      assertThat(returned.downloads).isEqualTo(expectedDownloads)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `toggling continueSeriesAlternateView updates state alternateView and exposes progressByItemId`() = runTest {
    libraryItemRepository.libraryItem = book
    downloads.downloads.value = listOf(bookDownload)
    val bookProgress = mediaProgress(isFinished = false, progress = 0.5f).copy(libraryItemId = book.id)
    mediaProgressRepository.allProgressFlow.value = listOf(bookProgress)

    presenter.test {
      var state = awaitLoaded()
      assertThat(state.alternateView).isEqualTo(false)
      while (state.progressByItemId[book.id] != bookProgress) {
        state = awaitItem()
      }

      libraryViewSettings.continueSeriesAlternateView = true
      var enabledState = awaitItem()
      while (!enabledState.alternateView) {
        enabledState = awaitItem()
      }
      assertThat(enabledState.alternateView).isEqualTo(true)

      libraryViewSettings.continueSeriesAlternateView = false
      var disabledState = awaitItem()
      while (disabledState.alternateView) {
        disabledState = awaitItem()
      }
      assertThat(disabledState.alternateView).isEqualTo(false)
      cancelAndIgnoreRemainingEvents()
    }
  }

  /** The list loaded with [entries], every kind showing. */
  private fun loaded(vararg entries: DownloadEntry): LoadState<DownloadsContent> = LoadState.Loaded(
    DownloadsContent(
      entries = entries.toList(),
      summary = entries.toList().summary(),
      filter = null,
      sections = entries.toList().asSections(),
    ),
  )

  /** The first state with the list loaded. */
  private suspend fun ReceiveTurbine<DownloadsUiState>.awaitLoaded(): DownloadsUiState {
    var state = awaitItem()
    while (state.downloads !is LoadState.Loaded) state = awaitItem()
    return state
  }
}
