// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.sessions.sync

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.sync.PlaybackSynchronizer
import app.campfire.core.di.AppScope
import app.campfire.core.di.ComponentHolder
import app.campfire.core.di.UserScope
import app.campfire.core.logging.Corked
import app.campfire.core.model.LibraryItemId
import app.campfire.core.time.FatherTime
import app.campfire.sessions.api.SessionsRepository
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@ContributesTo(UserScope::class)
interface LocalSessionComponent {
  val sessionsRepository: SessionsRepository
  val remoteSessionsUpdater: RemoteSessionsUpdater
}

@Inject
@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
class LocalSessionUpdateSynchronizer(
  private val fatherTime: FatherTime,
) : PlaybackSynchronizer {

  // FIXME: This is a hack to get around the AppScope -> UserScope issue.
  //  We need to find a better way to organize our user management and scoping to prevent this
  //  when we DON'T really need the separation for some of these operations
  private val component: LocalSessionComponent
    get() = ComponentHolder.component<LocalSessionComponent>()

  private val stateMutex = Mutex()
  private val lastPlayedTimes = mutableMapOf<LibraryItemId, Long>()
  private val lastCurrentTimeUpdateMsByItem = mutableMapOf<LibraryItemId, Long>()
  private val lastKnownOverallTimes = mutableMapOf<LibraryItemId, Duration>()

  private val positionThrottle = PositionSaveThrottle(fatherTime::nowInEpochMillis)

  override suspend fun onStateChanged(
    sessionId: Uuid,
    libraryItemId: LibraryItemId,
    state: AudioPlayer.State,
    previousState: AudioPlayer.State,
  ) {
    ibark { "onStateChanged: $state from $previousState" }

    // Leaving playback saves exactly where it stopped, ahead of the listening-time sync below
    val isPlaying = state == AudioPlayer.State.Playing || state == AudioPlayer.State.Buffering
    positionThrottle.onPlayingChanged(isPlaying)
    if (!isPlaying) {
      positionThrottle.flush(libraryItemId)?.let { position ->
        component.sessionsRepository.updateCurrentTime(libraryItemId, position)
      }
    }

    if (state == AudioPlayer.State.Playing) {
      val now = fatherTime.nowInEpochMillis()
      stateMutex.withLock {
        lastPlayedTimes[libraryItemId] = now
      }
      ibark { "Setting lastPlayedTime to $now" }
    } else if (
      state == AudioPlayer.State.Paused ||
      state == AudioPlayer.State.Disabled ||
      state == AudioPlayer.State.Finished
    ) {
      val (knownOverallTime, previousPlayedTime) = stateMutex.withLock {
        lastKnownOverallTimes[libraryItemId] to lastPlayedTimes.remove(libraryItemId)
      }
      knownOverallTime?.let { time ->
        component.sessionsRepository.updateCurrentTime(libraryItemId, time)
      }
      if (previousPlayedTime != null) {
        val elapsed = (fatherTime.nowInEpochMillis() - previousPlayedTime).milliseconds
        ibark { "Adding $elapsed time listening for ${sessionId.toHexDashString()})" }
        component.sessionsRepository.addTimeListening(libraryItemId, elapsed)
      }
      component.remoteSessionsUpdater.update(skipInterval = true)
    }

    // Update the sessions last "Played" time. This way we can keep track of when
    // the local session was last "Played" to compare against the current MediaProgress
    // from the backend. If the progress is newer than the last played time on the device
    // then the user might want to sync their progress, or enable auto-sync on new-sessions
    if (
      state == AudioPlayer.State.Playing ||
      (state == AudioPlayer.State.Paused && previousState == AudioPlayer.State.Playing)
    ) {
      component.sessionsRepository.updateLastPlayed(libraryItemId)
    }

    if (state == AudioPlayer.State.Disabled || state == AudioPlayer.State.Finished) {
      stateMutex.withLock {
        lastCurrentTimeUpdateMsByItem.remove(libraryItemId)
        lastKnownOverallTimes.remove(libraryItemId)
        lastPlayedTimes.remove(libraryItemId)
      }
    }
  }

  override suspend fun onOverallTimeChanged(libraryItemId: LibraryItemId, overallTime: Duration) {
    val now = fatherTime.nowInEpochMillis()
    val (elapsedToAdd, shouldUpdateCurrentTime) = stateMutex.withLock {
      lastKnownOverallTimes[libraryItemId] = overallTime

      val previousPlayedTime = lastPlayedTimes[libraryItemId]
      val elapsed = if (previousPlayedTime == null) {
        lastPlayedTimes[libraryItemId] = now
        null
      } else {
        val delta = (now - previousPlayedTime).milliseconds
        if (delta >= MAX_TIME_LISTENING_INTERVAL) {
          lastPlayedTimes[libraryItemId] = now
          delta
        } else {
          null
        }
      }

      val lastUpdateMs = lastCurrentTimeUpdateMsByItem[libraryItemId] ?: 0L
      val updateNow = now - lastUpdateMs >= CURRENT_TIME_UPDATE_INTERVAL_MS
      if (updateNow) {
        lastCurrentTimeUpdateMsByItem[libraryItemId] = now
      }
      elapsed to updateNow
    }

    if (positionThrottle.onPosition(libraryItemId, overallTime)) {
      component.sessionsRepository.updateCurrentTime(libraryItemId, overallTime)
    }

    // Check if its been too long since we synced listening time
    if (elapsedToAdd != null) {
      ibark { "Timeout adding $elapsedToAdd time listening)" }
      // The new listening time is what makes the next sync report in, so save the exact position
      // it should report alongside it
      positionThrottle.flush(libraryItemId)?.let { position ->
        component.sessionsRepository.updateCurrentTime(libraryItemId, position)
      }
      component.sessionsRepository.addTimeListening(libraryItemId, elapsedToAdd)
    }

    if (shouldUpdateCurrentTime) {
      component.sessionsRepository.updateCurrentTime(libraryItemId, overallTime)
      // Periodic sync while playing (throttled to 15s/60s-metered inside the updater).
      // This was disabled in #682 out of caution for multi-device sync, but the protection
      // was never write-avoidance: the MediaProgress source-of-truth freshness guard is what
      // keeps a device's own server echoes from clobbering fresher local state, and the
      // progress PATCH path pushed on this same cadence all along.
      component.remoteSessionsUpdater.update()
    }
  }

  companion object : Corked("LocalSessionUpdateSynchronizer") {
    private val MAX_TIME_LISTENING_INTERVAL = 15.seconds
    private const val CURRENT_TIME_UPDATE_INTERVAL_MS = 5_000L
  }
}
