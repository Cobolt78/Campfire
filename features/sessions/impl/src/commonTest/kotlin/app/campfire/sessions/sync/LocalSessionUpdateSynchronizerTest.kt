// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.sessions.sync

import app.campfire.audioplayer.AudioPlayer
import app.campfire.core.di.ComponentHolder
import app.campfire.core.time.FatherTime
import app.campfire.sessions.api.SessionsRepository
import app.campfire.sessions.test.FakeSessionsRepository
import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class LocalSessionUpdateSynchronizerTest {

  private var nowMs = 1_000L
  private val fatherTime = object : FatherTime {
    override fun now(): LocalDateTime = LocalDateTime(2026, 12, 29, 12, 0)
    override fun today(): LocalDate = LocalDate(2026, 12, 29)
    override fun nowInEpochMillis(): Long = nowMs
  }

  private val sessionsRepository = FakeSessionsRepository()
  private val remoteUpdater = object : RemoteSessionsUpdater {
    var calls = 0
    override suspend fun update(skipInterval: Boolean) {
      calls++
    }
  }

  private val component = object : LocalSessionComponent {
    override val sessionsRepository: SessionsRepository = this@LocalSessionUpdateSynchronizerTest.sessionsRepository
    override val remoteSessionsUpdater: RemoteSessionsUpdater = remoteUpdater
  }

  @BeforeTest
  fun setUp() {
    ComponentHolder.components += component
  }

  @AfterTest
  fun tearDown() {
    ComponentHolder.removeComponent(component)
  }

  @Test
  fun `finishing book A does not flush book A overall time into book B`() = runTest {
    val synchronizer = LocalSessionUpdateSynchronizer(fatherTime)
    val sessionA = Uuid.random()
    val sessionB = Uuid.random()

    synchronizer.onStateChanged(sessionA, "book-a", AudioPlayer.State.Playing, AudioPlayer.State.Disabled)
    synchronizer.onOverallTimeChanged("book-a", 3000.seconds)

    nowMs = 2_000L
    // Switch to book B and pause before book B emits any overallTime
    synchronizer.onStateChanged(sessionB, "book-b", AudioPlayer.State.Playing, AudioPlayer.State.Disabled)
    synchronizer.onStateChanged(sessionB, "book-b", AudioPlayer.State.Paused, AudioPlayer.State.Playing)

    val bookBTimeUpdates = sessionsRepository.invocations
      .filterIsInstance<FakeSessionsRepository.Invocation.UpdateCurrentTime>()
      .filter { it.libraryItemId == "book-b" }
    assertThat(bookBTimeUpdates).isEmpty()
  }

  @Test
  fun `finishing book A clears only book A tracked state`() = runTest {
    val synchronizer = LocalSessionUpdateSynchronizer(fatherTime)
    val sessionA = Uuid.random()
    val sessionB = Uuid.random()

    synchronizer.onOverallTimeChanged("book-a", 900.seconds)
    nowMs = 2_000L
    synchronizer.onOverallTimeChanged("book-b", 450.seconds)
    nowMs = 3_000L
    sessionsRepository.invocations.clear()

    synchronizer.onStateChanged(sessionA, "book-a", AudioPlayer.State.Finished, AudioPlayer.State.Playing)
    synchronizer.onStateChanged(sessionB, "book-b", AudioPlayer.State.Paused, AudioPlayer.State.Playing)

    val timeUpdates = sessionsRepository.invocations
      .filterIsInstance<FakeSessionsRepository.Invocation.UpdateCurrentTime>()
    assertThat(timeUpdates.first { it.libraryItemId == "book-a" }.currentTime).isEqualTo(900.seconds)
    assertThat(timeUpdates.first { it.libraryItemId == "book-b" }.currentTime).isEqualTo(450.seconds)
  }
}
