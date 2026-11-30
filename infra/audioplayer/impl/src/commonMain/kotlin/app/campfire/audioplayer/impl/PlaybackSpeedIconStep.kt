// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import kotlin.math.roundToInt

internal const val MIN_SPEED_ICON_HUNDREDTHS = 50
internal const val MAX_SPEED_ICON_HUNDREDTHS = 300
internal const val SPEED_ICON_STEP_HUNDREDTHS = 5

/**
 * Maps any playback [speed] to the nearest `0.05x` increment in integer hundredths (`50..300`)
 * matching the bundled `ic_aa_speed_XXX` vector drawable set.
 */
internal fun speedToIconStepHundredths(speed: Float): Int {
  if (!speed.isFinite()) return 100
  val stepped = (speed * 20f).roundToInt() * SPEED_ICON_STEP_HUNDREDTHS
  return stepped.coerceIn(MIN_SPEED_ICON_HUNDREDTHS, MAX_SPEED_ICON_HUNDREDTHS)
}

/**
 * Whether audio chimes should play for a media session request from the given controller.
 * Suppresses chimes on Android Auto and the lock-screen / media notification so audio feedback
 * only fires for Bluetooth headsets, wired headsets, and external hardware remotes.
 */
internal fun shouldPlayRemoteChimeForController(
  hasController: Boolean,
  isMediaNotification: Boolean,
  isAuto: Boolean,
): Boolean {
  return hasController && !isMediaNotification && !isAuto
}
