// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.session

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.AudioPlayerHolder
import app.campfire.audioplayer.sync.PlaybackSynchronizer
import app.campfire.core.di.AppScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.scan

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultAudioPlayerHolder(
  @ForScope(AppScope::class) private val scope: CoroutineScope,
  private val synchronizer: PlaybackSynchronizer,
) : AudioPlayerHolder {

  private var synchronizerJobs: List<Job> = emptyList()

  override val currentPlayer = MutableStateFlow<AudioPlayer?>(null)

  override fun setCurrentPlayer(player: AudioPlayer?) {
    currentPlayer.value = player
    cancelSynchronizer()
    player?.let { registerSynchronizer(it) }
  }

  override fun release() {
    cancelSynchronizer()
    currentPlayer.value?.release()
    currentPlayer.value = null
  }

  private fun cancelSynchronizer() {
    synchronizerJobs.forEach { it.cancel() }
  }

  private data class TrackedState(
    val sessionId: Uuid?,
    val state: AudioPlayer.State,
  )

  private fun registerSynchronizer(player: AudioPlayer) {
    val stateFlow = player.sessionState ?: player.state.map { state ->
      AudioPlayer.SessionState(player.preparedSession, state)
    }
    synchronizerJobs += stateFlow
      .scan(TrackedState(player.preparedSession?.id, player.state.value)) { last, current ->
        val session = current.session ?: return@scan TrackedState(null, current.state)
        val previousState = if (last.sessionId == session.id) {
          last.state
        } else {
          AudioPlayer.State.Disabled
        }
        try {
          synchronizer.onStateChanged(
            sessionId = session.id,
            libraryItemId = session.libraryItem.id,
            state = current.state,
            previousState = previousState,
          )
        } catch (e: Exception) {
          if (e is CancellationException) throw e
          bark(LogPriority.ERROR, throwable = e) { "Unable to update with synchronizer" }
        }
        TrackedState(session.id, current.state)
      }
      .launchIn(scope)

    synchronizerJobs += player.currentTime
      .onEach { currentTime ->
        val libraryItemId = player.preparedSession?.libraryItem?.id ?: return@onEach
        synchronizer.onCurrentTimeChanged(libraryItemId, currentTime)
      }
      .launchIn(scope)

    synchronizerJobs += player.currentDuration
      .onEach { currentDuration ->
        val libraryItemId = player.preparedSession?.libraryItem?.id ?: return@onEach
        synchronizer.onCurrentDurationChanged(libraryItemId, currentDuration)
      }
      .launchIn(scope)

    val overallTimeFlow = player.sessionOverallTime ?: player.overallTime.map { overallTime ->
      AudioPlayer.SessionTime(player.preparedSession?.libraryItem?.id, overallTime)
    }
    synchronizerJobs += overallTimeFlow
      .onEach { sessionTime ->
        val libraryItemId = sessionTime.libraryItemId ?: return@onEach
        synchronizer.onOverallTimeChanged(libraryItemId, sessionTime.time)
      }
      .launchIn(scope)

    synchronizerJobs += player.currentMetadata
      .onEach { metadata ->
        val libraryItemId = player.preparedSession?.libraryItem?.id ?: return@onEach
        synchronizer.onMetadataChanged(libraryItemId, metadata)
      }
      .launchIn(scope)

    synchronizerJobs += player.playbackSpeed
      .onEach { speed ->
        val libraryItemId = player.preparedSession?.libraryItem?.id ?: return@onEach
        synchronizer.onPlaybackSpeedChanged(libraryItemId, speed)
      }
      .launchIn(scope)
  }
}
