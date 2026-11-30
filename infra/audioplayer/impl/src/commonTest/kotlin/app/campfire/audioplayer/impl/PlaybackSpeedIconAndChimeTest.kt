// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class PlaybackSpeedIconAndChimeTest {

  @Test
  fun `speedToIconStepHundredths snaps to closest 0_05 increment and clamps`() {
    assertThat(speedToIconStepHundredths(1.0f)).isEqualTo(100)
    assertThat(speedToIconStepHundredths(1.1f)).isEqualTo(110)
    assertThat(speedToIconStepHundredths(1.25f)).isEqualTo(125)
    assertThat(speedToIconStepHundredths(1.5f)).isEqualTo(150)
    assertThat(speedToIconStepHundredths(2.0f)).isEqualTo(200)
    assertThat(speedToIconStepHundredths(1.23f)).isEqualTo(125)
    assertThat(speedToIconStepHundredths(1.22f)).isEqualTo(120)
    assertThat(speedToIconStepHundredths(0.2f)).isEqualTo(50)
    assertThat(speedToIconStepHundredths(3.8f)).isEqualTo(300)
    assertThat(speedToIconStepHundredths(Float.NaN)).isEqualTo(100)
  }

  @Test
  fun `shouldPlayRemoteChimeForController allows remote headsets and silences auto and notification`() {
    assertThat(
      shouldPlayRemoteChimeForController(
        hasController = true,
        isMediaNotification = false,
        isAuto = false,
      ),
    ).isTrue()

    assertThat(
      shouldPlayRemoteChimeForController(
        hasController = true,
        isMediaNotification = false,
        isAuto = true,
      ),
    ).isFalse()

    assertThat(
      shouldPlayRemoteChimeForController(
        hasController = true,
        isMediaNotification = true,
        isAuto = false,
      ),
    ).isFalse()

    assertThat(
      shouldPlayRemoteChimeForController(
        hasController = false,
        isMediaNotification = false,
        isAuto = false,
      ),
    ).isFalse()
  }
}
