// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.series.api

import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.model.Series

/**
 * Shared resolution output for a series that is eligible for "Continue Series":
 * paused between books (at least one book started or finished, no book currently
 * in progress, and at least one unfinished/unread book remaining).
 */
data class ResolvedContinueSeries(
  val series: Series,
  val nextUpBook: LibraryItem,
  val nextUpBookProgress: MediaProgress?,
  val totalBooks: Int,
  val completedBooks: Int,
  val lastReadTimestamp: Long,
)

/**
 * Resolves eligible "Continue Series" entries and their next-up unread book from
 * [seriesList] and [progressByItemId]. Used identically by both [HomePresenter] and
 * [ContinueSeriesPresenter] so the Home shelf and Continue Series screen never diverge.
 */
fun resolveContinueSeries(
  seriesList: List<Series>,
  progressByItemId: Map<LibraryItemId, MediaProgress>,
): List<ResolvedContinueSeries> {
  return seriesList.mapNotNull { series ->
    val books = series.books?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
    val total = books.size
    val completedCount = books.count { book -> progressByItemId[book.id]?.isFinished == true }

    val hasStartedAny = series.inProgress || books.any { book ->
      val p = progressByItemId[book.id]
      p != null && (p.isFinished || p.progress > 0 || p.currentTime > 0)
    }
    val hasActiveBook = books.any { book ->
      val p = progressByItemId[book.id]
      p != null && !p.isFinished && (p.progress > 0 || p.currentTime > 0)
    } || progressByItemId.values.any { p ->
      !p.isFinished && (p.progress > 0 || p.currentTime > 0) &&
        books.any { it.id == p.libraryItemId }
    }

    if (!hasStartedAny || (completedCount >= total && series.firstBookUnreadId == null) || hasActiveBook) {
      return@mapNotNull null
    }

    val nextUp = (series.firstBookUnreadId?.let { unreadId -> books.firstOrNull { it.id == unreadId } })
      ?: books.firstOrNull { book ->
        val p = progressByItemId[book.id]
        p == null || !p.isFinished
      } ?: books.first()

    val nextUpProgress = progressByItemId[nextUp.id]
    val lastReadTime = maxOf(
      series.bookInProgressLastUpdate ?: 0L,
      books.maxOfOrNull { progressByItemId[it.id]?.lastUpdate ?: 0L } ?: 0L,
      series.updatedAt,
    )

    ResolvedContinueSeries(
      series = series,
      nextUpBook = nextUp,
      nextUpBookProgress = nextUpProgress,
      totalBooks = total,
      completedBooks = completedCount,
      lastReadTimestamp = lastReadTime,
    )
  }
}
