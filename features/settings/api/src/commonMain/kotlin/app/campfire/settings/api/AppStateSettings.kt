// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.settings.api

import kotlinx.coroutines.flow.StateFlow

/**
 * What the app has already shown or offered the user, so it doesn't do so again.
 */
interface AppStateSettings {

  var hasShownWidgetPinning: Boolean
  fun observeHasShownWidgetPinning(): StateFlow<Boolean>

  var lastSeenVersion: String?
  fun observeLastSeenVersion(): StateFlow<String?>

  /**
   * The versionCode of the last app update the user dismissed from the update widget.
   * The widget stays hidden for that release but shows again for a different one.
   * `0` when no update has been dismissed.
   */
  var appUpdateDismissedVersionCode: Long
  fun observeAppUpdateDismissedVersionCode(): StateFlow<Long>

  /**
   * Timestamp in epoch milliseconds when the app last polled for updates.
   * Persisted on disk so 1-hour cooldowns survive background kills and restarts.
   */
  var lastAppUpdateCheckTimestamp: Long
  fun observeLastAppUpdateCheckTimestamp(): StateFlow<Long>

  /**
   * Cached update information persisted to disk across process deaths.
   */
  var cachedUpdateVersionCode: Long
  fun observeCachedUpdateVersionCode(): StateFlow<Long>

  var cachedUpdateVersionName: String?
  fun observeCachedUpdateVersionName(): StateFlow<String?>

  var cachedUpdateDownloadUrl: String?
  fun observeCachedUpdateDownloadUrl(): StateFlow<String?>

  var cachedUpdateReleaseNotes: String?
  fun observeCachedUpdateReleaseNotes(): StateFlow<String?>

  var cachedUpdateSizeBytes: Long
  fun observeCachedUpdateSizeBytes(): StateFlow<Long>

  var cachedUpdatePublishedAtEpochMs: Long
  fun observeCachedUpdatePublishedAtEpochMs(): StateFlow<Long>

  var cachedUpdateSha256: String?
  fun observeCachedUpdateSha256(): StateFlow<String?>

  var pendingInstalledUpdateVersionCode: Long
  fun observePendingInstalledUpdateVersionCode(): StateFlow<Long>

  var pendingInstalledUpdateVersionName: String?
  fun observePendingInstalledUpdateVersionName(): StateFlow<String?>
}
