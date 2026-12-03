// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.offline

import app.campfire.account.api.UserSessionManager
import app.campfire.core.app.AppInitializer
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.AppScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.logging.Corked
import app.campfire.core.model.LibraryItemId
import app.campfire.core.session.UserSession
import app.campfire.network.reachability.Reachability
import app.campfire.network.reachability.ServerReachability
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps `filesDir/offlineCovers` synchronized with [DownloadTracker]:
 * 1. Promotes cached covers or downloads missing high-resolution covers for all already-downloaded
 *    books/podcasts whenever the user is logged in and the server is reachable.
 * 2. Prunes orphaned offline covers once all downloads for an item have been deleted.
 */
@OptIn(FlowPreview::class)
@ContributesIntoSet(AppScope::class)
@Inject
class OfflineCoverSyncInitializer(
  private val downloadTracker: DownloadTracker,
  private val offlineCoverStore: AndroidOfflineCoverStore,
  private val userSessionManager: UserSessionManager,
  private val serverReachability: ServerReachability,
  private val dispatcherProvider: DispatcherProvider,
  @ForScope(AppScope::class) private val applicationScope: CoroutineScope,
) : AppInitializer {

  override val priority: Int = AppInitializer.LOWEST_PRIORITY

  override suspend fun onInitialize() {
    applicationScope.launch(dispatcherProvider.io) {
      // Wait for DownloadTracker to finish reading the DownloadIndex before pruning or backfilling,
      // otherwise trackedLibraryItemIds() would look temporarily empty at cold start.
      downloadTracker.isLoaded.first { it }

      val failedIds = mutableSetOf<LibraryItemId>()
      var lastServerUrl: String? = null
      var lastReachability: Reachability? = null

      combine(
        userSessionManager.observe(),
        downloadTracker.observeEvents().debounce(300.milliseconds),
        serverReachability.status,
      ) { session, _, reachability ->
        session to reachability
      }
        .conflate()
        .collect { (session, reachability) ->
          pruneOrphanedCovers()

          val completedIds = downloadTracker.completedLibraryItemIds()
          if (completedIds.isEmpty()) return@collect

          val loggedIn = session as? UserSession.LoggedIn ?: return@collect
          val baseServerUrl = loggedIn.user.serverUrl.trimEnd('/')
          if (baseServerUrl.isEmpty()) return@collect

          if (baseServerUrl != lastServerUrl ||
            (reachability == Reachability.Reachable && lastReachability != Reachability.Reachable)
          ) {
            failedIds.clear()
          }
          lastServerUrl = baseServerUrl
          lastReachability = reachability

          val canUseNetwork =
            reachability != Reachability.Unreachable && reachability != Reachability.OutOfRange

          for (itemId in completedIds) {
            if (offlineCoverStore.existingCoverFile(itemId) != null) continue
            val coverUrl = "$baseServerUrl/api/items/$itemId/cover"

            if (!canUseNetwork || itemId in failedIds) {
              // Still try zero-network promotion from Coil's disk cache if any size exists locally.
              offlineCoverStore.ensureCover(itemId, coverUrl, allowNetwork = false)
              continue
            }

            val saved = offlineCoverStore.ensureCover(itemId, coverUrl, allowNetwork = true)
            if (!saved) {
              failedIds += itemId
              val updatedReachability = serverReachability.status.value
              if (updatedReachability == Reachability.Unreachable ||
                updatedReachability == Reachability.OutOfRange
              ) {
                break
              }
            }
          }
        }
    }
  }

  private fun pruneOrphanedCovers() {
    val tracked = downloadTracker.trackedLibraryItemIds()
    val stored = offlineCoverStore.storedLibraryItemIds()
    for (itemId in stored) {
      if (itemId !in tracked) {
        dbark { "Pruning orphaned offline cover for $itemId" }
        offlineCoverStore.delete(itemId)
      }
    }
  }

  private companion object : Corked("OfflineCoverSyncInitializer")
}
