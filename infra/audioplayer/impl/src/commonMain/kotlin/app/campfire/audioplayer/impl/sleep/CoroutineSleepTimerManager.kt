// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.sleep

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.model.PlaybackTimer
import app.campfire.audioplayer.model.RunningTimer
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.AppScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.logging.Cork
import app.campfire.core.time.FatherTime
import app.campfire.settings.api.SleepSettings
import app.campfire.shake.ShakeDetector
import app.campfire.shake.ShakeSensitivity
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus

@AssistedInject
class CoroutineSleepTimerManager(
  @Assisted private val player: AudioPlayer,
  private val sleepSettings: SleepSettings,
  private val shakeDetector: ShakeDetector,
  private val dispatcherProvider: DispatcherProvider,
  private val fatherTime: FatherTime,
  @ForScope(AppScope::class) private val applicationScope: CoroutineScope,
) : SleepTimerManager {

  @ContributesBinding(AppScope::class)
  @Inject
  class Factory(
    private val managerFactory: ManagerFactory,
  ) : SleepTimerManager.Factory {

    override fun create(player: AudioPlayer): SleepTimerManager {
      return managerFactory.create(player)
    }
  }

  @AssistedFactory
  fun interface ManagerFactory {
    fun create(player: AudioPlayer): CoroutineSleepTimerManager
  }

  override val runningTimer = MutableStateFlow<RunningTimer?>(null)

  private var playbackTimer: PlaybackTimer? = null
  private var lastPlaybackTimer: PlaybackTimer? = null
  private var canShakeToResumeAfterExpiry = false
  private var shakeSuppressedUntilMillis: Long = 0L
  private var countdownJob: Job? = null
  private var playbackStateJob: Job? = null
  private var fadeJob: Job? = null
  private var shakeDetectorJob: Job? = null
  private var shakeSettingsJob: Job? = null

  /**
   * Time left on the running [PlaybackTimer.Epoch] timer. Exact while the countdown is paused;
   * while it runs, the portion elapsed since [countdownResumedAt] still has to be subtracted.
   */
  private var remainingMillis = 0L
  private var countdownResumedAt: Long? = null

  init {
    restorePersistedTimer()
    observeShakeSettings()
  }

  private fun observeShakeSettings() {
    shakeSettingsJob?.cancel()
    shakeSettingsJob = applicationScope.launch(dispatcherProvider.main) {
      combine(
        sleepSettings.observeShakeToResetEnabled(),
        sleepSettings.observeShakeSensitivity(),
      ) { enabled, sensitivity ->
        enabled to sensitivity
      }
        .distinctUntilChanged()
        .drop(1)
        .collect { (enabled, sensitivity) ->
          if (!enabled) {
            if (shakeDetector.isRunning) {
              dbark { "Shake to reset disabled, stopping ShakeDetector" }
              shakeDetector.stop()
            }
          } else if ((playbackTimer != null && isPlayerPlaying()) || canShakeToResumeAfterExpiry) {
            ibark { "Applying updated shake sensitivity: $sensitivity" }
            startShakeDetector(sensitivity.asShakeSensitivity())
          }
        }
    }
  }

  private fun restorePersistedTimer() {
    try {
      val persisted = sleepSettings.activeSleepTimer ?: return
      dbark { "Restoring persisted sleep timer: $persisted" }
      if (persisted.isEndOfChapter) {
        val timer = PlaybackTimer.EndOfChapter(isAutoSleepTimer = persisted.isAutoSleepTimer)
        playbackTimer = timer
        lastPlaybackTimer = timer
        startTimer(timer)
      } else {
        if (persisted.remainingMillis > 0L) {
          val timer = PlaybackTimer.Epoch(persisted.totalDurationMillis, isAutoSleepTimer = persisted.isAutoSleepTimer)
          playbackTimer = timer
          lastPlaybackTimer = timer
          startTimer(timer, initialRemainingMillis = persisted.remainingMillis)
        } else {
          dbark { "Persisted sleep timer has 0 remaining millis; clearing" }
          sleepSettings.activeSleepTimer = null
        }
      }
    } catch (e: Exception) {
      dbark { "Failed to restore persisted sleep timer: ${e.message}; clearing" }
      try {
        sleepSettings.activeSleepTimer = null
      } catch (_: Exception) {}
    }
  }

  private fun persistTimer(timer: PlaybackTimer, remainingMillis: Long) {
    sleepSettings.activeSleepTimer = when (timer) {
      is PlaybackTimer.EndOfChapter -> SleepSettings.PersistedSleepTimer(
        isEndOfChapter = true,
        totalDurationMillis = 0L,
        remainingMillis = 0L,
        isAutoSleepTimer = timer.isAutoSleepTimer,
      )
      is PlaybackTimer.Epoch -> SleepSettings.PersistedSleepTimer(
        isEndOfChapter = false,
        totalDurationMillis = timer.epochMillis,
        remainingMillis = remainingMillis,
        isAutoSleepTimer = timer.isAutoSleepTimer,
      )
    }
  }

  override fun onSessionStart() {
    if (!sleepSettings.autoSleepTimerEnabled) return
    val windowKey = currentAutoSleepWindowKey()
    if (windowKey == null) {
      if (sleepSettings.dismissedAutoSleepWindow != null) {
        sleepSettings.dismissedAutoSleepWindow = null
      }
      return
    }
    if (playbackTimer != null) return
    if (sleepSettings.dismissedAutoSleepWindow == windowKey) {
      dbark { "Auto sleep timer dismissed for current window ($windowKey); skipping" }
      return
    }

    ibark { "Starting auto sleep timer" }
    val newTimer = when (val sleepTimer = sleepSettings.autoSleepTimer) {
      is SleepSettings.AutoSleepTimer.Epoch -> PlaybackTimer.Epoch(sleepTimer.millis, true)
      SleepSettings.AutoSleepTimer.EndOfChapter -> PlaybackTimer.EndOfChapter(true)
    }
    setTimer(newTimer)
  }

  private fun currentAutoSleepWindowKey(): String? {
    val nowDateTime = fatherTime.now()
    val now = nowDateTime.time
    val start = sleepSettings.autoSleepStart
    val end = sleepSettings.autoSleepEnd

    val inZone = when {
      end > start -> now in start..end
      end < start -> now >= start || now <= end
      else -> now == start
    }
    if (!inZone) return null

    val windowStartDate = if (end < start && now <= end) {
      nowDateTime.date - DatePeriod(days = 1)
    } else {
      nowDateTime.date
    }
    return "$windowStartDate|$start|$end"
  }

  override fun setTimer(timer: PlaybackTimer) {
    ibark { "setTimer($timer)" }
    canShakeToResumeAfterExpiry = false
    shakeDetectorJob?.cancel()
    shakeDetectorJob = null
    clearTimerInternal()
    // A timer set (or reset via shake) mid-fade supersedes the fade, so keep listening
    cancelFade()
    playbackTimer = timer
    lastPlaybackTimer = timer
    startTimer(timer)
    persistTimer(
      timer = timer,
      remainingMillis = when (timer) {
        is PlaybackTimer.Epoch -> timer.epochMillis
        is PlaybackTimer.EndOfChapter -> 0L
      },
    )
  }

  override fun adjustTimer(deltaMillis: Long) {
    val current = playbackTimer as? PlaybackTimer.Epoch ?: return
    val now = fatherTime.nowInEpochMillis()
    val resumedAt = countdownResumedAt
    val currentRemaining = if (resumedAt != null) {
      (remainingMillis - (now - resumedAt)).coerceAtLeast(0L)
    } else {
      remainingMillis
    }
    // Clamp to at least 1 minute (never increasing an already sub-minute timer on minus taps)
    val minFloor = if (deltaMillis < 0) minOf(currentRemaining, 60_000L) else 60_000L
    val newRemaining = (currentRemaining + deltaMillis).coerceAtLeast(minFloor)
    val newTotal = maxOf(current.epochMillis, newRemaining)
    val updatedTimer = current.copy(epochMillis = newTotal)

    playbackTimer = updatedTimer
    lastPlaybackTimer = updatedTimer
    remainingMillis = newRemaining

    if (resumedAt != null) {
      countdownResumedAt = null
      countdownJob?.cancel()
      resumeCountdown()
    } else {
      persistTimer(updatedTimer, newRemaining)
      publishRunningTimer(updatedTimer, reference = now, pausedAt = now)
    }
  }

  private fun isPlayerPlaying(): Boolean {
    return try {
      player.state.value == AudioPlayer.State.Playing
    } catch (_: Exception) {
      false
    }
  }

  private fun startShakeDetectorIfNeeded() {
    if (sleepSettings.shakeToResetEnabled && !shakeDetector.isRunning) {
      ibark { "Shake to reset enabled, starting shake detector" }
      startShakeDetector(sleepSettings.shakeSensitivity.asShakeSensitivity())
    } else if (sleepSettings.shakeToResetEnabled && shakeDetector.isRunning) {
      dbark { "Shake detector already running, skipping" }
    } else if (!sleepSettings.shakeToResetEnabled && shakeDetector.isRunning) {
      dbark { "Shake detector running, and not enabled. Stopping" }
      shakeDetector.stop()
    }
  }

  private fun pauseShakeDetector() {
    canShakeToResumeAfterExpiry = false
    shakeDetectorJob?.cancel()
    shakeDetectorJob = null
    if (shakeDetector.isRunning) {
      dbark { "Playback paused, stopping ShakeDetector" }
      shakeDetector.stop()
    }
  }

  private fun startShakeDetector(sensitivity: ShakeSensitivity) {
    shakeDetector.start(
      sensitivity = sensitivity,
      listener = {
        dbark { "<~> Shake Detected!" }
        resetTimer()
      },
    )
  }

  override fun suppressShakeFor(durationMillis: Long) {
    shakeSuppressedUntilMillis = maxOf(
      shakeSuppressedUntilMillis,
      fatherTime.nowInEpochMillis() + durationMillis,
    )
  }

  private fun resetTimer() {
    val timerToReset = lastPlaybackTimer ?: return
    val canReset = (playbackTimer != null && isPlayerPlaying()) || canShakeToResumeAfterExpiry
    if (!canReset) {
      dbark { "Ignoring shake outside active playback or post-expiry window" }
      return
    }
    if (fatherTime.nowInEpochMillis() < shakeSuppressedUntilMillis) {
      dbark { "Ignoring shake during manual-seek suppression window" }
      return
    }
    dbark { "resetTimer(lastTimer=$timerToReset, canResume=$canShakeToResumeAfterExpiry)" }
    val allowResume = canShakeToResumeAfterExpiry
    canShakeToResumeAfterExpiry = false
    shakeDetectorJob?.cancel()
    shakeDetectorJob = null

    setTimer(timerToReset)

    // Only resume playback if the timer just expired during the grace window
    if (allowResume && player.state.value == AudioPlayer.State.Paused) {
      player.playPause()
    }
  }

  override fun clearTimer() {
    val clearingTimer = playbackTimer ?: runningTimer.value?.timer
    ibark { "clearTimer(current=$clearingTimer)" }
    if (clearingTimer?.isAutoSleepTimer == true) {
      val windowKey = currentAutoSleepWindowKey()
      if (windowKey != null) {
        ibark { "Auto sleep timer cleared manually; suppressing re-trigger for window $windowKey" }
        sleepSettings.dismissedAutoSleepWindow = windowKey
      }
    }
    canShakeToResumeAfterExpiry = false
    clearTimerInternal()
    cancelFade()
    stopShakeDetector(clearLastTimer = true)
  }

  override fun release() {
    dbark { "release()" }
    shakeSettingsJob?.cancel()
    shakeSettingsJob = null
    canShakeToResumeAfterExpiry = false
    countdownJob?.cancel()
    countdownJob = null
    playbackStateJob?.cancel()
    playbackStateJob = null
    fadeJob?.cancel()
    fadeJob = null
    stopShakeDetector(clearLastTimer = true)
  }

  private fun clearTimerInternal() {
    dbark { "clearTimerInternal()" }
    countdownJob?.cancel()
    countdownJob = null
    playbackStateJob?.cancel()
    playbackStateJob = null
    countdownResumedAt = null
    remainingMillis = 0L
    playbackTimer = null
    runningTimer.value = null
    sleepSettings.activeSleepTimer = null
  }

  private fun cancelFade() {
    fadeJob?.let {
      dbark { "Cancelling in-progress fade" }
      it.cancel()
    }
    fadeJob = null
  }

  private fun endTimer() {
    val endedTimer = playbackTimer ?: return
    ibark { "endTimer($endedTimer)" }

    // If the autoRewind and timer are enabled and the playbackTimer that just finished
    // then rewind by the configured amount. Captured now because the timer is cleared below,
    // long before a fade finishes.
    val onPauseComplete: () -> Unit = {
      if (
        endedTimer.isAutoSleepTimer &&
        sleepSettings.autoRewindEnabled &&
        sleepSettings.autoSleepTimerEnabled
      ) {
        val newTime = (player.overallTime.value - sleepSettings.autoRewindAmount).coerceAtLeast(kotlin.time.Duration.ZERO)
        player.seekTo(newTime, play = false)
        dbark { "Auto-sleep timer ended with rewind enabled, seeking to $newTime" }
      }
    }

    // Clear before pausing so the countdown's own playback-state observer doesn't react to the pause
    clearTimerInternal()

    if (endedTimer is PlaybackTimer.EndOfChapter) {
      player.pause()
      onPauseComplete()
    } else {
      // Fade playback out over the configured duration, then pause
      cancelFade()
      val fade = player.fadeToPause(duration = sleepSettings.fadeOutDuration)
      fadeJob = fade
      fade.invokeOnCompletion { cause ->
        // Only a fade that ran to completion actually put the listener to sleep
        if (cause == null) onPauseComplete()
      }
      cancelFadeIfPlaybackResumes(fade)
    }

    lastPlaybackTimer = endedTimer
    stopShakeDetector(withDelay = true)
  }

  private fun stopShakeDetector(withDelay: Boolean = false, clearLastTimer: Boolean = !withDelay) {
    shakeDetectorJob?.cancel()
    shakeDetectorJob = null
    if (!withDelay || lastPlaybackTimer == null) {
      canShakeToResumeAfterExpiry = false
      if (shakeDetector.isRunning) {
        dbark { "Stopping ShakeDetector without delay" }
        shakeDetector.stop()
      } else {
        dbark { "ShakeDetector is not running" }
      }
      if (clearLastTimer) {
        lastPlaybackTimer = null
      }
    } else {
      canShakeToResumeAfterExpiry = sleepSettings.shakeToResetEnabled
      if (!sleepSettings.shakeToResetEnabled) {
        if (shakeDetector.isRunning) {
          shakeDetector.stop()
        }
        lastPlaybackTimer = null
        return
      }
      startShakeDetectorIfNeeded()
      dbark { "--> Launching delayed shake detector stop" }
      shakeDetectorJob = applicationScope.launch {
        delay(30_000L) // 30s
        canShakeToResumeAfterExpiry = false
        if (playbackTimer == null || !isPlayerPlaying()) {
          shakeDetector.stop()
        }
        if (playbackTimer == null) {
          lastPlaybackTimer = null
        }
        dbark { "<-- ShakeDetector stopped!" }
      }
    }
  }

  override fun endOfChapter(): Boolean {
    if (playbackTimer is PlaybackTimer.EndOfChapter) {
      dbark { "endOfChapter($playbackTimer)" }
      endTimer()
      return true
    }
    return false
  }

  /**
   * A listener who pauses and then presses play while the fade is still running wants to keep
   * listening: cancel the fade so the volume comes back instead of it pausing again moments later.
   * Only a Paused -> Playing transition counts, so buffering hiccups mid-fade are ignored.
   */
  private fun cancelFadeIfPlaybackResumes(fade: Job) {
    val watcher = applicationScope.launch(dispatcherProvider.main) {
      var previous = player.state.value
      player.state.collect { state ->
        if (previous == AudioPlayer.State.Paused && state == AudioPlayer.State.Playing) {
          ibark { "Playback resumed mid-fade, cancelling the fade" }
          fade.cancel()
        }
        previous = state
      }
    }
    fade.invokeOnCompletion {
      watcher.cancel()
      if (fadeJob === fade) fadeJob = null
    }
  }

  private fun startTimer(timer: PlaybackTimer, initialRemainingMillis: Long? = null) {
    if (timer !is PlaybackTimer.Epoch) {
      runningTimer.value = RunningTimer(timer, fatherTime.nowInEpochMillis(), sleepSettings.shakeToResetEnabled)
      playbackStateJob = applicationScope.launch(dispatcherProvider.main) {
        try {
          player.state.collect { state ->
            when (state) {
              AudioPlayer.State.Playing -> {
                canShakeToResumeAfterExpiry = false
                startShakeDetectorIfNeeded()
              }
              AudioPlayer.State.Buffering,
              AudioPlayer.State.Initializing,
              -> Unit
              AudioPlayer.State.Paused,
              AudioPlayer.State.Finished,
              AudioPlayer.State.Disabled,
              -> pauseShakeDetector()
            }
          }
        } catch (e: Exception) {
          dbark { "Failed observing player state for sleep timer: ${e.message}" }
        }
      }
      return
    }

    remainingMillis = initialRemainingMillis ?: timer.epochMillis
    countdownResumedAt = null

    val isPlaying = isPlayerPlaying()
    if (initialRemainingMillis != null && !isPlaying) {
      val now = fatherTime.nowInEpochMillis()
      publishRunningTimer(timer, reference = now, pausedAt = now)
    }

    // The countdown only counts listening time: it runs while audio is playing, freezes when playback
    // pauses (or is still preparing) and picks back up on resume.
    playbackStateJob = applicationScope.launch(dispatcherProvider.main) {
      try {
        player.state.collect { state ->
          when (state) {
            AudioPlayer.State.Playing -> resumeCountdown()
            AudioPlayer.State.Buffering,
            AudioPlayer.State.Initializing,
            -> pauseCountdown(isUserPause = false)
            AudioPlayer.State.Paused -> pauseCountdown(isUserPause = true)
            AudioPlayer.State.Finished,
            AudioPlayer.State.Disabled,
            -> {
              pauseShakeDetector()
              pauseCountdown(isUserPause = false)
            }
          }
        }
      } catch (e: Exception) {
        dbark { "Failed observing player state for sleep timer: ${e.message}" }
      }
    }
  }

  private fun resumeCountdown() {
    val activeTimer = playbackTimer as? PlaybackTimer.Epoch ?: return
    canShakeToResumeAfterExpiry = false
    startShakeDetectorIfNeeded()
    if (countdownResumedAt != null) return
    val now = fatherTime.nowInEpochMillis()
    countdownResumedAt = now
    publishRunningTimer(activeTimer, reference = now, pausedAt = null)
    persistTimer(activeTimer, remainingMillis)

    val remaining = remainingMillis
    countdownJob?.cancel()
    countdownJob = applicationScope.async(dispatcherProvider.computation) {
      dbark { "--> Starting Epoch Timer (${remaining}ms remaining)" }
      delay(remaining)
      dbark { "<-- Epoch Timer Ended" }
      withContext(dispatcherProvider.main) {
        endTimer()
      }
    }
  }

  private fun pauseCountdown(isUserPause: Boolean = true) {
    val activeTimer = playbackTimer as? PlaybackTimer.Epoch ?: return
    if (isUserPause) {
      pauseShakeDetector()
    }
    val now = fatherTime.nowInEpochMillis()
    val resumedAt = countdownResumedAt
    if (resumedAt != null) {
      countdownResumedAt = null
      countdownJob?.cancel()
      countdownJob = null
      cancelFade()
      if (isUserPause && sleepSettings.resetTimerOnPause) {
        dbark { "Playback paused with reset-on-pause enabled, resetting sleep timer to ${activeTimer.epochMillis}ms" }
        remainingMillis = activeTimer.epochMillis
      } else {
        dbark { "Playback paused/buffering (isUserPause=$isUserPause), freezing sleep timer" }
        remainingMillis = (remainingMillis - (now - resumedAt)).coerceAtLeast(0L)
      }
      persistTimer(activeTimer, remainingMillis)
    } else if (isUserPause && sleepSettings.resetTimerOnPause && remainingMillis != activeTimer.epochMillis) {
      // If we transitioned Playing -> Buffering -> Paused, resumedAt was already cleared on Buffering;
      // apply the reset-on-pause now that the player actually entered Paused.
      dbark { "Playback transitioned from buffering to paused with reset-on-pause enabled, resetting sleep timer" }
      remainingMillis = activeTimer.epochMillis
      persistTimer(activeTimer, remainingMillis)
    }
    publishRunningTimer(activeTimer, reference = now, pausedAt = now)
  }

  /**
   * Consumers derive time left as `epochMillis - (reference - startedAt)`, so [RunningTimer.startedAt]
   * is back-dated by whatever has already elapsed rather than being the instant the timer was set.
   */
  private fun publishRunningTimer(timer: PlaybackTimer.Epoch, reference: Long, pausedAt: Long?) {
    runningTimer.value = RunningTimer(
      timer = timer,
      startedAt = reference - (timer.epochMillis - remainingMillis),
      isShakeToRestartEnabled = sleepSettings.shakeToResetEnabled,
      pausedAt = pausedAt,
    )
  }

  companion object : Cork {
    override val tag: String = "CoroutineSleepTimerManager"
    override val enabled: Boolean = true
  }
}

fun SleepSettings.ShakeSensitivity.asShakeSensitivity(): ShakeSensitivity {
  return when (this) {
    SleepSettings.ShakeSensitivity.VeryLow -> ShakeSensitivity.VeryLow
    SleepSettings.ShakeSensitivity.Low -> ShakeSensitivity.Low
    SleepSettings.ShakeSensitivity.Medium -> ShakeSensitivity.Medium
    SleepSettings.ShakeSensitivity.High -> ShakeSensitivity.High
    SleepSettings.ShakeSensitivity.VeryHigh -> ShakeSensitivity.VeryHigh
  }
}

val LocalTime.Companion.Midnight: LocalTime
  get() = LocalTime(23, 59, 59)

val LocalTime.Companion.Zero: LocalTime
  get() = LocalTime(0, 0, 0)
