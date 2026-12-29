// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.session

import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.AudioPlayerHolder
import app.campfire.audioplayer.QueueOnStop
import app.campfire.audioplayer.history.PlaybackHistoryRecorder
import app.campfire.audioplayer.history.recordFinished
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.UserScope
import app.campfire.core.extensions.asSeconds
import app.campfire.core.extensions.epochMilliseconds
import app.campfire.core.extensions.progressOver
import app.campfire.core.logging.Corked
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.model.PlayMethod
import app.campfire.core.model.PodcastEpisodeId
import app.campfire.core.model.Session
import app.campfire.core.model.loggableId
import app.campfire.core.time.FatherTime
import app.campfire.core.time.GrandFatherTime
import app.campfire.offline.DownloadContent
import app.campfire.offline.Downloads
import app.campfire.offline.download
import app.campfire.sessions.api.SessionQueue
import app.campfire.sessions.api.SessionsRepository
import app.campfire.settings.api.DownloadSettings
import app.campfire.settings.api.PlaybackSettings
import app.campfire.user.api.MediaProgressRepository
import app.campfire.user.api.UserRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlinx.coroutines.withContext

@SingleIn(UserScope::class)
@ContributesBinding(UserScope::class)
@Inject
class DefaultPlaybackSessionManager(
  private val sessionsRepository: SessionsRepository,
  private val sessionQueue: SessionQueue,
  private val mediaProgressRepository: MediaProgressRepository,
  private val playbackHistoryRecorder: PlaybackHistoryRecorder,
  private val audioPlayerHolder: AudioPlayerHolder,
  private val playbackSettings: PlaybackSettings,
  private val downloads: Downloads,
  private val downloadSettings: DownloadSettings,
  private val userRepository: UserRepository,
  private val dispatcherProvider: DispatcherProvider,
  private val fatherTime: FatherTime = GrandFatherTime,
) : PlaybackSessionManager {

  override suspend fun startSession(
    libraryItemId: LibraryItemId,
    playImmediately: Boolean,
    chapterId: Int?,
    episodeId: PodcastEpisodeId?,
    methodOverride: PlayMethod?,
    requeueCurrent: Boolean,
  ) {
    startSessionInternal(
      libraryItemId = libraryItemId,
      playImmediately = playImmediately,
      chapterId = chapterId,
      episodeId = episodeId,
      methodOverride = methodOverride,
      requeueCurrent = requeueCurrent,
      flushCurrent = true,
    )
  }

  private suspend fun startSessionInternal(
    libraryItemId: LibraryItemId,
    playImmediately: Boolean,
    chapterId: Int?,
    episodeId: PodcastEpisodeId?,
    methodOverride: PlayMethod?,
    requeueCurrent: Boolean,
    flushCurrent: Boolean,
  ) {
    withContext(dispatcherProvider.io) {
      // Read before creating the new session, which deactivates every other one
      val current = sessionsRepository.getCurrentSession()
      if (flushCurrent && current != null && !current.isDeleted &&
        (current.libraryItem.id != libraryItemId || current.episodeId != episodeId)
      ) {
        flushOutgoingProgress(current)
      }
      val session = sessionsRepository.createSession(libraryItemId, episodeId, methodOverride)

      // eBook-only items have no audio to prepare. Guarded here (not just in the UI) so
      // media browser entry points like Android Auto can't hand the player an empty track list.
      if (session.libraryItem.isEbookOnly) {
        wbark { "Refusing playback session for ebook-only item ${libraryItemId.loggableId}" }
        sessionsRepository.markDeleted(libraryItemId, episodeId)
        return@withContext
      }

      ibark { "Preparing playback session for ${libraryItemId.loggableId}: ${session.id}" }

      val player = audioPlayerHolder.currentPlayer.value
        ?: throw IllegalStateException("There isn't a media player available, unable to prepare session")

      // Remove this item from the queue, if exists. Scope to the same episode for podcasts
      // so other queued episodes of the same podcast aren't clobbered.
      sessionQueue.remove(session.libraryItem.id, session.episodeId)

      if (requeueCurrent && playbackSettings.requeueOnSwitch) {
        current?.let { requeueDisplaced(it, replacement = session) }
      }
      downloadStartedEpisode(session, previous = current)

      player.prepare(session, playImmediately, chapterId) { libraryItemId ->
        // For podcast sessions, scope all the finishing operations to the playing episode
        // so siblings (other episodes' progress / history / sessions) aren't clobbered.
        mediaProgressRepository.markFinished(libraryItemId, session.episodeId)
        playbackHistoryRecorder.recordFinished(libraryItemId, session.duration, session.episodeId)

        // Check if we have an item next in the queue
        val nextItem = sessionQueue.pop()
        if (nextItem != null) {
          // Kick off the next item by calling this very function without flushing the
          // freshly finished session's progress back over markFinished().
          startSessionInternal(
            libraryItemId = nextItem.libraryItemId,
            playImmediately = true,
            chapterId = null,
            episodeId = nextItem.episodeId,
            methodOverride = null,
            requeueCurrent = false,
            flushCurrent = false,
          )
        } else {
          // If we don't have a next-of-queue, Mark the session as finished which maxes out its current time
          // and marks it as inactive so it can be sync'd and then deleted
          sessionsRepository.markFinished(session.libraryItem.id, session.episodeId)
        }

        // Last, so any next item has already taken the player off this one's file
        deleteFinishedDownload(session)
      }
    }
  }

  /**
   * Saves the outgoing session's live playback position to both the local session row and
   * [mediaProgressRepository] before switching away, so a seek performed while paused (or within
   * the periodic sync interval) is never lost on book switch.
   */
  private suspend fun flushOutgoingProgress(current: Session) {
    val livePlayer = audioPlayerHolder.currentPlayer.value ?: return
    if (livePlayer.preparedSession?.id != current.id) return
    val liveState = livePlayer.state.value
    if (
      liveState != AudioPlayer.State.Playing &&
      liveState != AudioPlayer.State.Paused &&
      liveState != AudioPlayer.State.Buffering
    ) {
      return
    }

    val outgoingTime = livePlayer.overallTime.value
    if (outgoingTime != current.currentTime) {
      sessionsRepository.updateCurrentTime(current.libraryItem.id, outgoingTime)
    }

    if (outgoingTime > Duration.ZERO || current.currentTime > Duration.ZERO) {
      val nowMs = fatherTime.nowInEpochMillis()
      val durationSec = current.duration.asSeconds()
      val progressFraction = outgoingTime.progressOver(current.duration)
      val isCompleted = durationSec > 0f && (
        outgoingTime >= current.duration ||
          progressFraction >= 0.99f ||
          outgoingTime.asSeconds() >= durationSec - 2f
        )
      val updatedProgress = MediaProgress(
        id = MediaProgress.UNKNOWN_ID,
        userId = current.userId,
        libraryItemId = current.libraryItem.id,
        episodeId = current.episodeId,
        mediaItemId = current.episodeId ?: current.libraryItem.media.id,
        mediaItemType = current.libraryItem.mediaType,
        duration = durationSec,
        progress = if (isCompleted) 1f else progressFraction,
        currentTime = if (isCompleted) 0f else outgoingTime.asSeconds(),
        isFinished = isCompleted,
        hideFromContinueListening = isCompleted,
        ebookLocation = null,
        ebookProgress = null,
        finishedAt = if (isCompleted) nowMs else null,
        lastUpdate = nowMs,
        startedAt = current.startedAt.epochMilliseconds,
        source = MediaProgress.Source.Local,
      )
      mediaProgressRepository.updateProgress(updatedProgress, force = true, skipUpload = false)
    }
  }

  override suspend fun stopSession(
    libraryItemId: LibraryItemId,
    queue: QueueOnStop,
    episodeId: PodcastEpisodeId?,
  ) {
    ibark { "Stopping playback session for ${libraryItemId.loggableId} ($queue)" }

    when (queue) {
      QueueOnStop.Clear -> {
        sessionsRepository.stopSession(libraryItemId, episodeId)
        sessionQueue.clear()
      }

      QueueOnStop.Keep -> sessionsRepository.stopSession(libraryItemId, episodeId)

      QueueOnStop.PlayNext -> playNextOrStop(libraryItemId, episodeId)
    }
  }

  private suspend fun playNextOrStop(
    libraryItemId: LibraryItemId,
    episodeId: PodcastEpisodeId?,
  ) {
    // Only the playing item (and the same episode for podcasts) hands over to the queue.
    val current = sessionsRepository.getCurrentSession()
    val isCurrent = current?.libraryItem?.id == libraryItemId &&
      current.episodeId == episodeId
    if (!isCurrent) return

    val nextItem = sessionQueue.pop()
    if (nextItem != null) {
      startSession(
        libraryItemId = nextItem.libraryItemId,
        playImmediately = true,
        episodeId = nextItem.episodeId,
        requeueCurrent = false,
      )
    } else {
      sessionsRepository.stopSession(libraryItemId, episodeId)
    }
  }

  /**
   * Moves the book or podcast episode [replacement] takes the player from to the front of the
   * queue, so it plays next instead of dropping out. Items marked finished or reset from their
   * screens (deleted sessions) stay out.
   */
  private suspend fun requeueDisplaced(displaced: Session, replacement: Session) {
    if (displaced.isDeleted) return
    if (displaced.isSameEntryAs(replacement)) return

    // An episode no longer on its podcast can't be queued; without it the podcast would be
    // queued as if it were a book
    val episode = displaced.episode
    if (displaced.episodeId != null && episode == null) return

    ibark { "Requeueing displaced session ${displaced.libraryItem.id.loggableId}" }
    sessionQueue.addFirst(displaced.libraryItem, episode)
  }

  /**
   * Downloads the podcast episode [started] begins playing, while "Download episodes you play or
   * queue" is on and the server lets the user download. Resuming the [previous] entry, as restoring
   * the player at launch does, downloads nothing, so a download removed mid-listen stays removed.
   * Books are never downloaded.
   */
  private fun downloadStartedEpisode(started: Session, previous: Session?) {
    val episodeId = started.episodeId ?: return
    if (previous?.isSameEntryAs(started) == true) return
    if (!downloadSettings.downloadEpisodesOnPlayOrQueue) return
    if (!userRepository.userFlow.value.canDownload) return

    ibark { "Downloading started episode ${episodeId.loggableId}" }
    downloads.download(DownloadContent.Episode(started.libraryItem.id, episodeId))
  }

  private fun Session.isSameEntryAs(other: Session): Boolean {
    return libraryItem.id == other.libraryItem.id && episodeId == other.episodeId
  }

  /**
   * Removes the download of the podcast episode [finished] played to the end, while "Remove
   * finished episodes" is on. Books keep theirs.
   */
  private fun deleteFinishedDownload(finished: Session) {
    val episodeId = finished.episodeId ?: return
    if (!downloadSettings.deleteFinishedEpisodes) return

    ibark { "Removing the download of finished episode ${episodeId.loggableId}" }
    downloads.delete(DownloadContent.Episode(finished.libraryItem.id, episodeId))
  }

  companion object : Corked("PlaybackSessionManager")
}
