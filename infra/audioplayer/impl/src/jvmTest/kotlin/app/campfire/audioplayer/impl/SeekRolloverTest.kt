package app.campfire.audioplayer.impl

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class SeekRolloverTest {

  private val durations = listOf(10_000L, 20_000L, 15_000L)

  @Test
  fun forwardWithinSameChapterStaysInCurrentItem() {
    val target = resolveForwardSkipTarget(
      startItemIndex = 1,
      startPositionMs = 5_000L,
      incrementMs = 10_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 1, positionMs = 15_000L))
  }

  @Test
  fun forwardAcrossExactBoundaryLandsAtStartOfNextItem() {
    val target = resolveForwardSkipTarget(
      startItemIndex = 0,
      startPositionMs = 7_000L,
      incrementMs = 3_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 1, positionMs = 0L))
  }

  @Test
  fun forwardAcrossMultipleChaptersCarriesRemainingTime() {
    val target = resolveForwardSkipTarget(
      startItemIndex = 0,
      startPositionMs = 8_000L,
      incrementMs = 25_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    // 2s left in item 0 + 20s in item 1 = 22s consumed -> 3s into item 2
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 2, positionMs = 3_000L))
  }

  @Test
  fun forwardPastEndOfBookClampsToEndOfLastItem() {
    val target = resolveForwardSkipTarget(
      startItemIndex = 1,
      startPositionMs = 15_000L,
      incrementMs = 30_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 2, positionMs = 15_000L))
  }

  @Test
  fun backwardWithinSameChapterStaysInCurrentItem() {
    val target = resolveBackwardSkipTarget(
      startItemIndex = 1,
      startPositionMs = 12_000L,
      incrementMs = 5_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 1, positionMs = 7_000L))
  }

  @Test
  fun backwardAcrossExactChapterStartLandsAtZero() {
    val target = resolveBackwardSkipTarget(
      startItemIndex = 1,
      startPositionMs = 5_000L,
      incrementMs = 5_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 1, positionMs = 0L))
  }

  @Test
  fun backwardAcrossMultipleChaptersRollsIntoPreviousChapters() {
    val target = resolveBackwardSkipTarget(
      startItemIndex = 2,
      startPositionMs = 2_000L,
      incrementMs = 25_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    // 2s in item 2 + 20s in item 1 = 22s -> 3s back from end of item 0 (10s - 3s = 7s)
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 0, positionMs = 7_000L))
  }

  @Test
  fun backwardPastBookStartClampsToZeroOfFirstItem() {
    val target = resolveBackwardSkipTarget(
      startItemIndex = 1,
      startPositionMs = 2_000L,
      incrementMs = 30_000L,
      itemCount = durations.size,
      itemDurationMs = durations::get,
    )
    assertThat(target).isEqualTo(SeekRolloverTarget(itemIndex = 0, positionMs = 0L))
  }
}
