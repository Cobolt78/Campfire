// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.settings

import app.campfire.core.di.AppScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.settings.api.AppStateSettings
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalSettingsApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<AppStateSettings>())
@Inject
class AppStateSettingsImpl(
  @ForScope(AppScope::class) override val settings: ObservableSettings,
  @ForScope(AppScope::class) override val scope: CoroutineScope,
) : AppStateSettings, AppSettings() {

  private val hasShownWidgetPinningProperty = booleanSetting(KEY_SHOW_WIDGET_PINNING, false)
  override var hasShownWidgetPinning: Boolean by hasShownWidgetPinningProperty
  override fun observeHasShownWidgetPinning(): StateFlow<Boolean> = hasShownWidgetPinningProperty.observe()

  private val lastSeenVersionProperty = stringOrNullSetting(KEY_LAST_SEEN_WHATS_NEW)
  override var lastSeenVersion: String? by lastSeenVersionProperty
  override fun observeLastSeenVersion(): StateFlow<String?> = lastSeenVersionProperty.observe()

  private val appUpdateDismissedVersionCodeProperty = longSetting(KEY_APP_UPDATE_DISMISSED_VERSION_CODE, 0L)
  override var appUpdateDismissedVersionCode: Long by appUpdateDismissedVersionCodeProperty
  override fun observeAppUpdateDismissedVersionCode(): StateFlow<Long> =
    appUpdateDismissedVersionCodeProperty.observe()

  private val lastAppUpdateCheckTimestampProperty = longSetting(KEY_LAST_APP_UPDATE_CHECK_TIMESTAMP, 0L)
  override var lastAppUpdateCheckTimestamp: Long by lastAppUpdateCheckTimestampProperty
  override fun observeLastAppUpdateCheckTimestamp(): StateFlow<Long> =
    lastAppUpdateCheckTimestampProperty.observe()

  private val cachedUpdateVersionCodeProperty = longSetting(KEY_CACHED_UPDATE_VERSION_CODE, 0L)
  override var cachedUpdateVersionCode: Long by cachedUpdateVersionCodeProperty
  override fun observeCachedUpdateVersionCode(): StateFlow<Long> = cachedUpdateVersionCodeProperty.observe()

  private val cachedUpdateVersionNameProperty = stringOrNullSetting(KEY_CACHED_UPDATE_VERSION_NAME)
  override var cachedUpdateVersionName: String? by cachedUpdateVersionNameProperty
  override fun observeCachedUpdateVersionName(): StateFlow<String?> = cachedUpdateVersionNameProperty.observe()

  private val cachedUpdateDownloadUrlProperty = stringOrNullSetting(KEY_CACHED_UPDATE_DOWNLOAD_URL)
  override var cachedUpdateDownloadUrl: String? by cachedUpdateDownloadUrlProperty
  override fun observeCachedUpdateDownloadUrl(): StateFlow<String?> = cachedUpdateDownloadUrlProperty.observe()

  private val cachedUpdateReleaseNotesProperty = stringOrNullSetting(KEY_CACHED_UPDATE_RELEASE_NOTES)
  override var cachedUpdateReleaseNotes: String? by cachedUpdateReleaseNotesProperty
  override fun observeCachedUpdateReleaseNotes(): StateFlow<String?> = cachedUpdateReleaseNotesProperty.observe()

  private val cachedUpdateSizeBytesProperty = longSetting(KEY_CACHED_UPDATE_SIZE_BYTES, 0L)
  override var cachedUpdateSizeBytes: Long by cachedUpdateSizeBytesProperty
  override fun observeCachedUpdateSizeBytes(): StateFlow<Long> = cachedUpdateSizeBytesProperty.observe()

  private val cachedUpdatePublishedAtEpochMsProperty = longSetting(KEY_CACHED_UPDATE_PUBLISHED_AT_MS, 0L)
  override var cachedUpdatePublishedAtEpochMs: Long by cachedUpdatePublishedAtEpochMsProperty
  override fun observeCachedUpdatePublishedAtEpochMs(): StateFlow<Long> =
    cachedUpdatePublishedAtEpochMsProperty.observe()

  private val cachedUpdateSha256Property = stringOrNullSetting(KEY_CACHED_UPDATE_SHA256)
  override var cachedUpdateSha256: String? by cachedUpdateSha256Property
  override fun observeCachedUpdateSha256(): StateFlow<String?> = cachedUpdateSha256Property.observe()

  private val pendingInstalledUpdateVersionCodeProperty =
    longSetting(KEY_PENDING_INSTALLED_UPDATE_VERSION_CODE, 0L)
  override var pendingInstalledUpdateVersionCode: Long by pendingInstalledUpdateVersionCodeProperty
  override fun observePendingInstalledUpdateVersionCode(): StateFlow<Long> =
    pendingInstalledUpdateVersionCodeProperty.observe()

  private val pendingInstalledUpdateVersionNameProperty =
    stringOrNullSetting(KEY_PENDING_INSTALLED_UPDATE_VERSION_NAME)
  override var pendingInstalledUpdateVersionName: String? by pendingInstalledUpdateVersionNameProperty
  override fun observePendingInstalledUpdateVersionName(): StateFlow<String?> =
    pendingInstalledUpdateVersionNameProperty.observe()
}

internal const val KEY_SHOW_WIDGET_PINNING = "pref_show_widget_pinning"
internal const val KEY_LAST_SEEN_WHATS_NEW = "pref_last_seen_whats_new"
internal const val KEY_APP_UPDATE_DISMISSED_VERSION_CODE = "pref_app_update_dismissed_version_code"
internal const val KEY_LAST_APP_UPDATE_CHECK_TIMESTAMP = "pref_last_app_update_check_timestamp"
internal const val KEY_CACHED_UPDATE_VERSION_CODE = "pref_cached_update_version_code"
internal const val KEY_CACHED_UPDATE_VERSION_NAME = "pref_cached_update_version_name"
internal const val KEY_CACHED_UPDATE_DOWNLOAD_URL = "pref_cached_update_download_url"
internal const val KEY_CACHED_UPDATE_RELEASE_NOTES = "pref_cached_update_release_notes"
internal const val KEY_CACHED_UPDATE_SIZE_BYTES = "pref_cached_update_size_bytes"
internal const val KEY_CACHED_UPDATE_PUBLISHED_AT_MS = "pref_cached_update_published_at_ms"
internal const val KEY_CACHED_UPDATE_SHA256 = "pref_cached_update_sha256"
internal const val KEY_PENDING_INSTALLED_UPDATE_VERSION_CODE = "pref_pending_installed_update_version_code"
internal const val KEY_PENDING_INSTALLED_UPDATE_VERSION_NAME = "pref_pending_installed_update_version_name"
