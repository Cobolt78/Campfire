// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.sessions.sync

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.sync.PlaybackSynchronizer
import app.campfire.core.di.AppScope
import app.campfire.core.di.ComponentHolder
import app.campfire.core.di.UserScope
import app.campfire.core.extensions.asSeconds
import app.campfire.core.extensions.epochMilliseconds
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.time.FatherTime
import app.campfire.sessions.api.SessionsRepository
import app.campfire.user.api.MediaProgressRepository
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlin.uuid.Uuid
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDateTime

@ContributesTo(UserScope::class)
interface MediaProgressSynchronizerUserComponent {
  val sessionsRepository: SessionsRepository
  val mediaProgressRepository: MediaProgressRepository
}

@ContributesIntoSet(AppScope::class)
@Inject
class MediaProgressPlaybackSynchronizer(
  private val fatherTime: FatherTime,
) : PlaybackSynchronizer {

  private val component: MediaProgressSynchronizerUserComponent
    get() = ComponentHolder.component()

  // We want this to process last in the list of synchronizers so other synchros
  // have the chance to update the local database with the latest information. Synchronizers
  // run in ascending rank, so last is the lowest rank.
  override val rank: Int = PlaybackSynchronizer.RANK_LOWEST

  private val userPlayCache = mutableMapOf<String, Boolean>()
  private var lastSyncTimeMs = 0L

  // The session row each item's progress was last mirrored from, so a tick that didn't change the
  // row doesn't rewrite the progress row (which would re-run every query that reads it)
  private val mirroredMutex = Mutex()
  private val mirroredSessionUpdates = mutableMapOf<LibraryItemId, LocalDateTime>()

  override suspend fun onOverallTimeChanged(libraryItemId: LibraryItemId, overallTime: Duration) {
    if (userPlayCache[libraryItemId] ?: false) {
      val now = fatherTime.nowInEpochMillis()
      if (now - lastSyncTimeMs >= PROGRESS_UPDATE_INTERVAL_MS) {
        lastSyncTimeMs = now
        syncProgress(libraryItemId)
      }
    }
  }

  override suspend fun onStateChanged(
    sessionId: Uuid,
    libraryItemId: LibraryItemId,
    state: AudioPlayer.State,
    previousState: AudioPlayer.State,
  ) {
    if (
      state == AudioPlayer.State.Paused &&
      previousState == AudioPlayer.State.Playing
    ) {
      lastSyncTimeMs = fatherTime.nowInEpochMillis()
      syncProgress(libraryItemId, force = true)
    }

    // If the user has deliberately started playback, then we'll want
    // to mark the [libraryItemId] has having been played and allow it to sync media progress
    if (
      state == AudioPlayer.State.Playing &&
      (
        previousState == AudioPlayer.State.Paused ||
          previousState == AudioPlayer.State.Buffering
        )
    ) {
      userPlayCache[libraryItemId] = true
    }

    // Inversely, if the player finishes or loses state then we want to remove
    // the playback mark to avoid erroneous progress syncs. Do NOT call markFinished here:
    // DefaultPlaybackSessionManager's onFinished listener already marks the exact finished
    // session (scoped to episodeId for podcasts) finished without risking a cross-book race.
    if (state == AudioPlayer.State.Finished || state == AudioPlayer.State.Disabled) {
      userPlayCache.remove(libraryItemId)
      lastSyncTimeMs = 0L
    }
  }

  private suspend fun syncProgress(libraryItemId: LibraryItemId, force: Boolean = false) {
    val session = component.sessionsRepository.getSession(libraryItemId) ?: return
    val isNewRow = mirroredMutex.withLock {
      (mirroredSessionUpdates.put(libraryItemId, session.updatedAt) != session.updatedAt)
    }
    if (!force && !isNewRow) return

    val isCompleted = session.isFinished ||
      session.progress >= 0.99f ||
      (session.duration.asSeconds() > 0f && session.currentTime.asSeconds() >= session.duration.asSeconds() - 2f)

    val updatedProgress = MediaProgress(
      id = MediaProgress.UNKNOWN_ID,
      userId = session.userId,
      libraryItemId = session.libraryItem.id,
      episodeId = session.episodeId,
      // For podcast episodes the server keys progress by episodeId; mirror that locally
      // so round-tripped rows align. Books continue to use the media id.
      mediaItemId = session.episodeId ?: session.libraryItem.media.id,
      mediaItemType = session.libraryItem.mediaType,
      // session.duration is episode-aware (falls back to the parent item's duration only
      // when episodeId is null), so podcast episodes report the correct per-episode total.
      duration = session.duration.asSeconds(),
      progress = if (isCompleted) 1f else session.progress,
      currentTime = if (isCompleted) 0f else session.currentTime.asSeconds(),
      isFinished = isCompleted,
      hideFromContinueListening = isCompleted,
      ebookLocation = null,
      ebookProgress = null,
      finishedAt = if (isCompleted) {
        session.updatedAt.epochMilliseconds
      } else {
        null
      },
      lastUpdate = if (force) {
        session.updatedAt.epochMilliseconds
      } else {
        // While playing, the position is only saved every PositionSaveThrottle.SaveInterval, and
        // a server sync in between echoes this device's own (older) position back stamped with
        // the server's clock. Stamping the row as current until the next save keeps those echoes
        // from replacing it, as rewriting it on every tick used to. Stopping playback (force)
        // stamps the exact time.
        session.updatedAt.epochMilliseconds + PositionSaveThrottle.SaveInterval.inWholeMilliseconds
      },
      startedAt = session.startedAt.epochMilliseconds,
      source = MediaProgress.Source.Local,
    )

    // Re-enable direct progress sync (skipUpload = false):
    // ABS server's POST /api/session/local-all has a strict recency guard and only syncs if
    // timeListening > 5s. Direct unconditional PATCH /api/me/progress/{id} ensures "Continue Listening"
    // and playback position update immediately and reliably on the server for both local and
    // streamed playback.
    component.mediaProgressRepository.updateProgress(updatedProgress, force, skipUpload = false)
  }

  companion object {
    private const val PROGRESS_UPDATE_INTERVAL_MS = 15_000L
  }
}
