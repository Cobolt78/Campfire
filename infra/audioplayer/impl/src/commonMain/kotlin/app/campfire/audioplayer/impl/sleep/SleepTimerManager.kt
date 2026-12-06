// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.sleep

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.model.PlaybackTimer
import app.campfire.audioplayer.model.RunningTimer
import kotlinx.coroutines.flow.StateFlow

interface SleepTimerManager {

  val runningTimer: StateFlow<RunningTimer?>

  fun onSessionStart()
  fun setTimer(timer: PlaybackTimer)
  fun adjustTimer(deltaMillis: Long)
  fun clearTimer()
  fun endOfChapter(): Boolean
  fun suppressShakeFor(durationMillis: Long) = Unit
  fun release()

  interface Factory {
    fun create(
      player: AudioPlayer,
    ): SleepTimerManager
  }
}
