// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.networking

import app.campfire.network.reachability.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class NetworkAutoResumeController(
  private val scope: CoroutineScope,
  private val networkMonitor: NetworkMonitor?,
  private val isWorkingOffline: () -> Boolean,
  private val onResume: () -> Unit,
  private val settleDelayMs: Long = DEFAULT_SETTLE_DELAY_MS,
  private val armTimeoutMs: Long = DEFAULT_ARM_TIMEOUT_MS,
  private val maxConsecutiveAttempts: Int = DEFAULT_MAX_CONSECUTIVE_ATTEMPTS,
) {
  private var watchJob: Job? = null
  private var settleJob: Job? = null
  private var consecutiveAttempts: Int = 0

  val isArmed: Boolean
    get() = watchJob?.isActive == true

  fun arm() {
    val monitor = networkMonitor ?: return
    if (!monitor.isSupported || isWorkingOffline()) return
    if (consecutiveAttempts >= maxConsecutiveAttempts) return

    disarm()
    val initialSnapshot = monitor.snapshot.value
    val failedNetworkId = initialSnapshot.id
    var sawDisconnect = !initialSnapshot.connected

    watchJob = scope.launch {
      withTimeoutOrNull(armTimeoutMs) {
        monitor.snapshot.collect { snapshot ->
          if (isWorkingOffline()) {
            disarm()
            return@collect
          }
          if (!snapshot.connected) {
            sawDisconnect = true
            settleJob?.cancel()
            settleJob = null
          } else if (sawDisconnect || snapshot.id != failedNetworkId) {
            settleJob?.cancel()
            settleJob = scope.launch {
              delay(settleDelayMs)
              if (!isWorkingOffline() && monitor.snapshot.value.connected) {
                consecutiveAttempts++
                val jobToCancel = watchJob
                watchJob = null
                settleJob = null
                jobToCancel?.cancel()
                onResume()
              }
            }
          }
        }
      }
      // Clean up references if the timeout elapsed without triggering resume
      settleJob?.cancel()
      settleJob = null
      watchJob = null
    }
  }

  fun disarm() {
    settleJob?.cancel()
    settleJob = null
    watchJob?.cancel()
    watchJob = null
  }

  fun onPlaybackRecovered() {
    consecutiveAttempts = 0
    disarm()
  }

  fun reset() {
    consecutiveAttempts = 0
    disarm()
  }

  companion object {
    const val DEFAULT_SETTLE_DELAY_MS = 1_000L
    const val DEFAULT_ARM_TIMEOUT_MS = 15 * 60 * 1_000L
    const val DEFAULT_MAX_CONSECUTIVE_ATTEMPTS = 3
  }
}
