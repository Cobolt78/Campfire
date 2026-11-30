// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import androidx.annotation.DrawableRes
import app.campfire.infra.audioplayer.impl.R

/**
 * Returns the Android Auto / Media3 vector drawable resource representing [speed] (snapped to the
 * closest `0.05x` step between `0.50x` and `3.00x`).
 */
@DrawableRes
internal fun speedButtonIconRes(speed: Float): Int {
  return when (speedToIconStepHundredths(speed)) {
    50 -> R.drawable.ic_aa_speed_050
    55 -> R.drawable.ic_aa_speed_055
    60 -> R.drawable.ic_aa_speed_060
    65 -> R.drawable.ic_aa_speed_065
    70 -> R.drawable.ic_aa_speed_070
    75 -> R.drawable.ic_aa_speed_075
    80 -> R.drawable.ic_aa_speed_080
    85 -> R.drawable.ic_aa_speed_085
    90 -> R.drawable.ic_aa_speed_090
    95 -> R.drawable.ic_aa_speed_095
    100 -> R.drawable.ic_aa_speed_100
    105 -> R.drawable.ic_aa_speed_105
    110 -> R.drawable.ic_aa_speed_110
    115 -> R.drawable.ic_aa_speed_115
    120 -> R.drawable.ic_aa_speed_120
    125 -> R.drawable.ic_aa_speed_125
    130 -> R.drawable.ic_aa_speed_130
    135 -> R.drawable.ic_aa_speed_135
    140 -> R.drawable.ic_aa_speed_140
    145 -> R.drawable.ic_aa_speed_145
    150 -> R.drawable.ic_aa_speed_150
    155 -> R.drawable.ic_aa_speed_155
    160 -> R.drawable.ic_aa_speed_160
    165 -> R.drawable.ic_aa_speed_165
    170 -> R.drawable.ic_aa_speed_170
    175 -> R.drawable.ic_aa_speed_175
    180 -> R.drawable.ic_aa_speed_180
    185 -> R.drawable.ic_aa_speed_185
    190 -> R.drawable.ic_aa_speed_190
    195 -> R.drawable.ic_aa_speed_195
    200 -> R.drawable.ic_aa_speed_200
    205 -> R.drawable.ic_aa_speed_205
    210 -> R.drawable.ic_aa_speed_210
    215 -> R.drawable.ic_aa_speed_215
    220 -> R.drawable.ic_aa_speed_220
    225 -> R.drawable.ic_aa_speed_225
    230 -> R.drawable.ic_aa_speed_230
    235 -> R.drawable.ic_aa_speed_235
    240 -> R.drawable.ic_aa_speed_240
    245 -> R.drawable.ic_aa_speed_245
    250 -> R.drawable.ic_aa_speed_250
    255 -> R.drawable.ic_aa_speed_255
    260 -> R.drawable.ic_aa_speed_260
    265 -> R.drawable.ic_aa_speed_265
    270 -> R.drawable.ic_aa_speed_270
    275 -> R.drawable.ic_aa_speed_275
    280 -> R.drawable.ic_aa_speed_280
    285 -> R.drawable.ic_aa_speed_285
    290 -> R.drawable.ic_aa_speed_290
    295 -> R.drawable.ic_aa_speed_295
    else -> R.drawable.ic_aa_speed_300
  }
}
