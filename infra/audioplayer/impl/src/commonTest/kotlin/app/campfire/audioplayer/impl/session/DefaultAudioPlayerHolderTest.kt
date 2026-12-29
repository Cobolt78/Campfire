// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.session

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.sync.PlaybackSynchronizer
import app.campfire.audioplayer.test.FakeAudioPlayer
import app.campfire.common.test.session
import app.campfire.core.model.LibraryItemId
import app.campfire.home.ui.libraryItem
import assertk.assertThat
import assertk.assertions.containsExactly
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

class DefaultAudioPlayerHolderTest {

  private class RecordingSynchronizer : PlaybackSynchronizer {
    data class StateEvent(
      val sessionId: Uuid,
      val libraryItemId: LibraryItemId,
      val state: AudioPlayer.State,
      val previousState: AudioPlayer.State,
    )

    data class TimeEvent(
      val libraryItemId: LibraryItemId,
      val overallTime: Duration,
    )

    val stateEvents = mutableListOf<StateEvent>()
    val timeEvents = mutableListOf<TimeEvent>()

    override suspend fun onStateChanged(
      sessionId: Uuid,
      libraryItemId: LibraryItemId,
      state: AudioPlayer.State,
      previousState: AudioPlayer.State,
    ) {
      stateEvents += StateEvent(sessionId, libraryItemId, state, previousState)
    }

    override suspend fun onOverallTimeChanged(libraryItemId: LibraryItemId, overallTime: Duration) {
      timeEvents += TimeEvent(libraryItemId, overallTime)
    }
  }

  private class SessionAwareFakeAudioPlayer(
    private val delegate: FakeAudioPlayer = FakeAudioPlayer(),
  ) : AudioPlayer by delegate {
    override var preparedSession: app.campfire.core.model.Session?
      get() = delegate.preparedSession
      set(value) {
        delegate.preparedSession = value
      }

    private val _sessionState = MutableStateFlow(AudioPlayer.SessionState(null, AudioPlayer.State.Disabled))
    override val sessionState: StateFlow<AudioPlayer.SessionState> = _sessionState

    private val _sessionOverallTime = MutableStateFlow(AudioPlayer.SessionTime(null, Duration.ZERO))
    override val sessionOverallTime: StateFlow<AudioPlayer.SessionTime> = _sessionOverallTime

    fun emitSessionState(session: app.campfire.core.model.Session?, state: AudioPlayer.State) {
      _sessionState.value = AudioPlayer.SessionState(session, state)
    }

    fun emitSessionTime(libraryItemId: LibraryItemId?, time: Duration) {
      _sessionOverallTime.value = AudioPlayer.SessionTime(libraryItemId, time)
    }
  }

  @Test
  fun `state events use atomic session identity even after preparedSession switches`() = runTest(UnconfinedTestDispatcher()) {
    val bookA = session(libraryItem = libraryItem(id = "book-a"))
    val bookB = session(libraryItem = libraryItem(id = "book-b"))
    val synchronizer = RecordingSynchronizer()
    val player = SessionAwareFakeAudioPlayer()
    val holder = DefaultAudioPlayerHolder(scope = this, synchronizer = synchronizer)

    holder.setCurrentPlayer(player)
    player.preparedSession = bookA
    player.emitSessionState(bookA, AudioPlayer.State.Playing)

    // Switch preparedSession to bookB, then emit a state belonging to bookA
    player.preparedSession = bookB
    player.emitSessionState(bookA, AudioPlayer.State.Finished)
    // Next state for bookB must see previousState = Disabled, not bookA's Finished
    player.emitSessionState(bookB, AudioPlayer.State.Initializing)

    assertThat(synchronizer.stateEvents).containsExactly(
      RecordingSynchronizer.StateEvent(bookA.id, "book-a", AudioPlayer.State.Playing, AudioPlayer.State.Disabled),
      RecordingSynchronizer.StateEvent(bookA.id, "book-a", AudioPlayer.State.Finished, AudioPlayer.State.Playing),
      RecordingSynchronizer.StateEvent(bookB.id, "book-b", AudioPlayer.State.Initializing, AudioPlayer.State.Disabled),
    )

    holder.release()
  }

  @Test
  fun `overallTime events use atomic libraryItemId even after preparedSession switches`() = runTest(UnconfinedTestDispatcher()) {
    val bookA = session(libraryItem = libraryItem(id = "book-a"))
    val bookB = session(libraryItem = libraryItem(id = "book-b"))
    val synchronizer = RecordingSynchronizer()
    val player = SessionAwareFakeAudioPlayer()
    val holder = DefaultAudioPlayerHolder(scope = this, synchronizer = synchronizer)

    holder.setCurrentPlayer(player)
    player.preparedSession = bookB
    player.emitSessionTime("book-a", 500.seconds)
    player.emitSessionTime("book-b", 42.seconds)

    assertThat(synchronizer.timeEvents).containsExactly(
      RecordingSynchronizer.TimeEvent("book-a", 500.seconds),
      RecordingSynchronizer.TimeEvent("book-b", 42.seconds),
    )

    holder.release()
  }
}
