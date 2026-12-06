package app.campfire.audioplayer.impl

internal data class SeekRolloverTarget(
  val itemIndex: Int,
  val positionMs: Long,
)

/**
 * Resolves a forward skip of [incrementMs] starting at ([startItemIndex], [startPositionMs])
 * across a playlist of items with durations from [itemDurationMs], crossing item boundaries
 * cleanly and clamping at the end of the final item when reached.
 */
internal fun resolveForwardSkipTarget(
  startItemIndex: Int,
  startPositionMs: Long,
  incrementMs: Long,
  itemCount: Int,
  itemDurationMs: (Int) -> Long,
): SeekRolloverTarget {
  if (itemCount <= 0) return SeekRolloverTarget(0, 0L)
  val clampedStartIndex = startItemIndex.coerceIn(0, itemCount - 1)
  val safeStartPos = startPositionMs.coerceAtLeast(0L)
  if (incrementMs <= 0L) return SeekRolloverTarget(clampedStartIndex, safeStartPos)

  var currentIndex = clampedStartIndex
  var currentPos = safeStartPos
  var remaining = incrementMs

  while (true) {
    val duration = itemDurationMs(currentIndex)
    if (duration <= 0L) {
      // Unknown item duration; advance within the current item as a best effort.
      return SeekRolloverTarget(currentIndex, currentPos + remaining)
    }
    val distanceToEnd = (duration - currentPos).coerceAtLeast(0L)
    if (remaining < distanceToEnd || currentIndex >= itemCount - 1) {
      return SeekRolloverTarget(
        itemIndex = currentIndex,
        positionMs = (currentPos + remaining).coerceAtMost(duration),
      )
    }
    remaining -= distanceToEnd
    currentIndex++
    currentPos = 0L
  }
}

/**
 * Resolves a backward skip of [incrementMs] starting at ([startItemIndex], [startPositionMs])
 * across a playlist of items with durations from [itemDurationMs], crossing into preceding items
 * and clamping at 0ms of item 0 when reached.
 */
internal fun resolveBackwardSkipTarget(
  startItemIndex: Int,
  startPositionMs: Long,
  incrementMs: Long,
  itemCount: Int,
  itemDurationMs: (Int) -> Long,
): SeekRolloverTarget {
  if (itemCount <= 0) return SeekRolloverTarget(0, 0L)
  val clampedStartIndex = startItemIndex.coerceIn(0, itemCount - 1)
  val safeStartPos = startPositionMs.coerceAtLeast(0L)
  if (incrementMs <= 0L) return SeekRolloverTarget(clampedStartIndex, safeStartPos)

  var currentIndex = clampedStartIndex
  var currentPos = safeStartPos
  var remaining = incrementMs

  while (true) {
    if (remaining <= currentPos) {
      return SeekRolloverTarget(currentIndex, currentPos - remaining)
    }
    if (currentIndex <= 0) {
      return SeekRolloverTarget(0, 0L)
    }
    remaining -= currentPos
    currentIndex--
    val prevDuration = itemDurationMs(currentIndex)
    if (prevDuration <= 0L) {
      // Unknown previous duration; clamp to start of the previous item.
      return SeekRolloverTarget(currentIndex, 0L)
    }
    currentPos = prevDuration
  }
}
