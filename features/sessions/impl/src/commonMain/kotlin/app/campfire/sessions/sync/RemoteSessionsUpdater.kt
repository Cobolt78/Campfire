// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.sessions.sync

import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.AppScope
import app.campfire.core.di.UserScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.logging.Cork
import app.campfire.core.model.Session
import app.campfire.core.session.UserSession
import app.campfire.core.session.userId
import app.campfire.core.time.FatherTime
import app.campfire.network.ApiException
import app.campfire.network.AudioBookShelfApi
import app.campfire.sessions.db.SessionDataSource
import app.campfire.sessions.network.NetworkSessionMapper
import app.campfire.settings.api.PlaybackSettings
import dev.jordond.connectivity.Connectivity
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

interface RemoteSessionsUpdater {

  suspend fun update(skipInterval: Boolean = false)
}

@SingleIn(UserScope::class)
@ContributesBinding(UserScope::class)
@Inject
class NetworkRemoteSessionsUpdater(
  private val api: AudioBookShelfApi,
  private val sessionDataSource: SessionDataSource,
  private val networkSessionMapper: NetworkSessionMapper,
  private val serverSessionAttacher: ServerSessionAttacher,
  private val userSession: UserSession,
  private val connectivity: Connectivity,
  private val fatherTime: FatherTime,
  private val playbackSettings: PlaybackSettings,
  private val dispatcherProvider: DispatcherProvider,
  @ForScope(AppScope::class) private val applicationScope: CoroutineScope,
) : RemoteSessionsUpdater {

  @Volatile
  private var lastSyncTimeMs: Long = 0L

  @Volatile
  private var currentSyncJob: Job? = null

  @Volatile
  private var pendingSkipInterval: Boolean = false

  override suspend fun update(skipInterval: Boolean) {
    // Check for running jobs without blocking callers (e.g. local playback start)
    if (currentSyncJob?.isActive == true) {
      if (skipInterval) {
        pendingSkipInterval = true
      } else {
        wbark { "A sync job is already in progress, skipping" }
      }
      return
    }

    val unmeteredIntervalMs = playbackSettings.syncIntervalUnmetered.inWholeMilliseconds
    val meteredIntervalMs = playbackSettings.syncIntervalMetered.inWholeMilliseconds

    // Cheap throttle first: this is called from the 500ms playback tick, so bail on the
    // shorter of the two intervals before touching platform connectivity. The final
    // (possibly stricter) interval is re-checked against the actual connection below.
    val elapsedSinceSync = fatherTime.nowInEpochMillis() - lastSyncTimeMs
    if (elapsedSinceSync < minOf(unmeteredIntervalMs, meteredIntervalMs) && !skipInterval) return

    launchSync(
      skipInterval = skipInterval,
      unmeteredIntervalMs = unmeteredIntervalMs,
      meteredIntervalMs = meteredIntervalMs,
    )
  }

  private fun launchSync(
    skipInterval: Boolean,
    unmeteredIntervalMs: Long = playbackSettings.syncIntervalUnmetered.inWholeMilliseconds,
    meteredIntervalMs: Long = playbackSettings.syncIntervalMetered.inWholeMilliseconds,
  ) {
    currentSyncJob = applicationScope.launch(dispatcherProvider.computation) {
      var syncSucceeded = false
      var syncAttempted = false
      try {
        // Check for connectivity
        val status = connectivity.status()
        if (status.isConnected) {
          val elapsed = fatherTime.nowInEpochMillis() - lastSyncTimeMs
          val interval = when {
            status.isMetered -> meteredIntervalMs
            else -> unmeteredIntervalMs
          }

          if (elapsed >= interval || skipInterval) {
            syncAttempted = true
            ibark { "Starting session sync with $status connection" }
            syncSucceeded = syncLocalSessionsToServer()
          }
        } else {
          wbark { "Network is not currently connected deferring sync" }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        ebark { "Error syncing local sessions to the server: $e" }
      } finally {
        if (syncAttempted) {
          lastSyncTimeMs = fatherTime.nowInEpochMillis()
        }
        if (pendingSkipInterval) {
          pendingSkipInterval = false
          if (syncSucceeded) {
            launchSync(skipInterval = true)
          }
        }
      }
    }
  }

  private suspend fun syncLocalSessionsToServer(): Boolean {
    // Read local sessions from db
    val currentUserId = userSession.userId ?: return true

    // Sessions with an attach in flight are pending: exactly one sync path may ever report
    // a listening interval, so they wait for the attach to resolve to SERVER or LOCAL.
    val sessions = sessionDataSource.getSessions(currentUserId)
      .filterNot { serverSessionAttacher.isAttachPending(it.libraryItem.id) }

    val (serverOwned, localOwnedInitial) = sessions.partition { it.serverSessionId != null }
    val localOwned = localOwnedInitial.toMutableList()

    var allSucceeded = true
    serverOwned.forEach { session ->
      val outcome = syncServerSession(session)
      if (!outcome.succeeded) {
        allSucceeded = false
      }
      outcome.fallbackToLocal?.let(localOwned::add)
    }
    if (!syncLocalSessions(localOwned)) {
      allSucceeded = false
    }
    return allSucceeded
  }

  private data class ServerSyncOutcome(
    val succeeded: Boolean,
    val fallbackToLocal: Session? = null,
  )

  /**
   * Reports the unreported listening delta into the row's server session, advancing the
   * watermark on success. A 404 means the server lost the session (restart, idle reaper,
   * same-device supersession): the row detaches and falls back to the local path — where
   * the watermark ensures only the still-unreported remainder is ever uploaded.
   */
  private suspend fun syncServerSession(session: Session): ServerSyncOutcome {
    val serverSessionId = session.serverSessionId ?: return ServerSyncOutcome(succeeded = true)
    val delta = session.timeListening - session.reportedTimeListening
    val isEnded = session.isFinished || session.isDeleted || !session.isActive

    if (delta <= Duration.ZERO && !isEnded) return ServerSyncOutcome(succeeded = true)

    val result = if (isEnded) {
      // Close carries the final delta inline (or an empty body when there is none — a
      // zero-delta sync payload would plant a stray media progress write server-side)
      api.closePlaybackSession(
        sessionId = serverSessionId,
        currentTime = session.currentTime.asSecondsDouble(),
        timeListened = maxOf(delta, Duration.ZERO).asSecondsDouble(),
        duration = session.duration.asSecondsDouble(),
      )
    } else {
      api.syncPlaybackSession(
        sessionId = serverSessionId,
        currentTime = session.currentTime.asSecondsDouble(),
        timeListened = delta.asSecondsDouble(),
        duration = session.duration.asSecondsDouble(),
      )
    }

    var outcome = ServerSyncOutcome(succeeded = true)
    result
      .onSuccess {
        if (isEnded) {
          sessionDataSource.deleteSession(session.libraryItem.id)
          ibark { "Closed server session $serverSessionId and deleted its row" }
        } else {
          sessionDataSource.updateReportedTimeListening(
            libraryItemId = session.libraryItem.id,
            reported = session.reportedTimeListening + delta,
          )
          ibark { "Synced ${delta.inWholeSeconds}s (pos=${session.currentTime.inWholeSeconds}s) into server session $serverSessionId" }
        }
      }
      .onFailure { error ->
        if ((error as? ApiException)?.statusCode == 404) {
          wbark { "Server session $serverSessionId is gone; row falls back to local sync" }
          if (isEnded && delta <= 5.seconds && !session.isFinished) {
            sessionDataSource.deleteSession(session.libraryItem.id)
          } else {
            sessionDataSource.clearServerSession(session.libraryItem.id)
            outcome = ServerSyncOutcome(
              succeeded = true,
              fallbackToLocal = session.copy(serverSessionId = null),
            )
          }
        } else {
          outcome = ServerSyncOutcome(succeeded = false)
          ebark(error) { "Failed to sync server session $serverSessionId" }
        }
      }
    return outcome
  }

  private suspend fun syncLocalSessions(sessions: List<Session>): Boolean {
    // Filter out any with insufficient listening time, counting only what the local path
    // still owes: time already reported through a (now dead) server session must never be
    // re-uploaded — the server sums listening stats across session rows.
    val localSessions = sessions
      .map { session -> session.copy(timeListening = session.timeListening - session.reportedTimeListening) }
      .filter { session ->
        // Omit sessions that have < 5s of listening time. These could likely be errant, or restoration sessions
        // and we should hold off on uploading them until they have a significant amount of listening time
        session.timeListening > 5.seconds
      }

    var succeeded = true
    if (localSessions.isNotEmpty()) {
      val networkPlaybackSessions = localSessions.map { networkSessionMapper.map(it) }
      val result = api.syncLocalSessions(networkPlaybackSessions)
      result
        .onSuccess { r ->
          ibark { "Local Session Sync Successful!" }
          r.results.forEach { result ->
            dbark { "--> Sync Result $result" }
            if (!result.progressSynced) {
              // Not an error: the server's recency guard skipped the MediaProgress write
              // because another device wrote fresher progress (last-write-wins working)
              dbark { "Server skipped progress write for ${result.id} (fresher progress exists)" }
            }
            if (result.success) {
              // Check if session is a completed or deleted session
              val localSession = localSessions.find { it.id.toString() == result.id }
              if (localSession?.isFinished == true || localSession?.isDeleted == true || localSession?.isActive == false) {
                sessionDataSource.deleteSession(localSession.libraryItem.id)
                ibark { "Completed/Inactive Local Session Deleted!" }
              }
            }
          }
        }
        .onFailure { t ->
          succeeded = false
          ebark(t) { "Failed to sync for user" }
        }
    } else {
      dbark { "Local sessions empty, skipping sync" }
    }
    return succeeded
  }

  private fun Duration.asSecondsDouble(): Double = inWholeMilliseconds / 1000.0

  companion object : Cork {
    override val tag: String = "NetworkRemoteSessionsUpdater"
    override val enabled: Boolean = true
  }
}
