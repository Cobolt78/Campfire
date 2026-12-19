// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.networking

import app.campfire.network.reachability.NetworkMonitor
import app.campfire.network.reachability.NetworkSnapshot
import app.campfire.network.reachability.NetworkTransport
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkAutoResumeControllerTest {

  private class FakeNetworkMonitor(
    initial: NetworkSnapshot,
    override val isSupported: Boolean = true,
  ) : NetworkMonitor {
    val mutableSnapshot = MutableStateFlow(initial)
    override val snapshot: StateFlow<NetworkSnapshot> = mutableSnapshot
  }

  private fun connectedSnapshot(id: Long) = NetworkSnapshot(
    connected = true,
    metered = false,
    transports = setOf(NetworkTransport.Wifi),
    fingerprint = null,
    domain = null,
    id = id,
  )

  @Test
  fun `resumes once after disconnect and reconnect settle delay`() = runTest {
    val monitor = FakeNetworkMonitor(connectedSnapshot(1L))
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    assertThat(controller.isArmed).isTrue()
    runCurrent()

    monitor.mutableSnapshot.value = NetworkSnapshot.Disconnected
    runCurrent()
    advanceTimeBy(5_000L)
    assertThat(resumes).isEqualTo(0)

    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    runCurrent()
    advanceTimeBy(999L)
    assertThat(resumes).isEqualTo(0)

    advanceTimeBy(1L)
    runCurrent()
    assertThat(resumes).isEqualTo(1)
    assertThat(controller.isArmed).isFalse()

    // Further network changes do not trigger another resume while disarmed
    monitor.mutableSnapshot.value = NetworkSnapshot.Disconnected
    runCurrent()
    monitor.mutableSnapshot.value = connectedSnapshot(3L)
    advanceTimeBy(2_000L)
    assertThat(resumes).isEqualTo(1)
  }

  @Test
  fun `direct network switch without disconnect triggers resume`() = runTest {
    val monitor = FakeNetworkMonitor(connectedSnapshot(1L))
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    runCurrent()

    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    runCurrent()
    advanceTimeBy(1_000L)
    runCurrent()
    assertThat(resumes).isEqualTo(1)
  }

  @Test
  fun `staying on same connected network does not auto-resume`() = runTest {
    val monitor = FakeNetworkMonitor(connectedSnapshot(1L))
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    runCurrent()
    advanceTimeBy(60_000L)
    assertThat(resumes).isEqualTo(0)
    assertThat(controller.isArmed).isTrue()
  }

  @Test
  fun `disarm cancels pending resume before and during settle delay`() = runTest {
    val monitor = FakeNetworkMonitor(NetworkSnapshot.Disconnected)
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    runCurrent()
    controller.disarm()
    assertThat(controller.isArmed).isFalse()

    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    advanceTimeBy(2_000L)
    assertThat(resumes).isEqualTo(0)

    // Disarming mid-settle cancels the scheduled resume
    monitor.mutableSnapshot.value = NetworkSnapshot.Disconnected
    controller.arm()
    runCurrent()
    monitor.mutableSnapshot.value = connectedSnapshot(3L)
    runCurrent()
    advanceTimeBy(500L)
    controller.disarm()
    advanceTimeBy(1_000L)
    assertThat(resumes).isEqualTo(0)
  }

  @Test
  fun `work offline prevents arming and cancels pending resume when enabled`() = runTest {
    val monitor = FakeNetworkMonitor(NetworkSnapshot.Disconnected)
    var offline = true
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { offline },
      onResume = { resumes++ },
    )

    controller.arm()
    assertThat(controller.isArmed).isFalse()

    offline = false
    controller.arm()
    assertThat(controller.isArmed).isTrue()
    runCurrent()

    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    runCurrent()
    advanceTimeBy(500L)
    offline = true
    advanceTimeBy(1_000L)
    assertThat(resumes).isEqualTo(0)
  }

  @Test
  fun `caps consecutive attempts at 3 until playback recovers`() = runTest {
    val monitor = FakeNetworkMonitor(NetworkSnapshot.Disconnected)
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    repeat(3) { index ->
      monitor.mutableSnapshot.value = NetworkSnapshot.Disconnected
      controller.arm()
      runCurrent()
      monitor.mutableSnapshot.value = connectedSnapshot(index + 1L)
      runCurrent()
      advanceTimeBy(1_000L)
      runCurrent()
    }
    assertThat(resumes).isEqualTo(3)

    // 4th arm is refused until recovery resets the counter
    monitor.mutableSnapshot.value = NetworkSnapshot.Disconnected
    controller.arm()
    assertThat(controller.isArmed).isFalse()

    controller.onPlaybackRecovered()
    controller.arm()
    assertThat(controller.isArmed).isTrue()
    runCurrent()
    monitor.mutableSnapshot.value = connectedSnapshot(10L)
    runCurrent()
    advanceTimeBy(1_000L)
    runCurrent()
    assertThat(resumes).isEqualTo(4)
  }

  @Test
  fun `expires after 15 minute arm timeout without resuming`() = runTest {
    val monitor = FakeNetworkMonitor(NetworkSnapshot.Disconnected)
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    assertThat(controller.isArmed).isTrue()
    runCurrent()

    advanceTimeBy(NetworkAutoResumeController.DEFAULT_ARM_TIMEOUT_MS + 1L)
    runCurrent()
    assertThat(controller.isArmed).isFalse()

    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    advanceTimeBy(5_000L)
    assertThat(resumes).isEqualTo(0)
  }

  @Test
  fun `unsupported network monitor never arms or resumes`() = runTest {
    val monitor = FakeNetworkMonitor(NetworkSnapshot.Disconnected, isSupported = false)
    var resumes = 0
    val controller = NetworkAutoResumeController(
      scope = backgroundScope,
      networkMonitor = monitor,
      isWorkingOffline = { false },
      onResume = { resumes++ },
    )

    controller.arm()
    assertThat(controller.isArmed).isFalse()
    monitor.mutableSnapshot.value = connectedSnapshot(2L)
    advanceTimeBy(5_000L)
    assertThat(resumes).isEqualTo(0)
  }
}
