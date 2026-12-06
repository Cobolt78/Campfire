// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.settings.api

import app.campfire.core.model.LibraryItemId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.StateFlow

interface PlaybackSettings {

  var enableMp3IndexSeeking: Boolean
  fun observeMp3IndexSeeking(): StateFlow<Boolean>

  /**
   * When true (the default), Android hands supported audio to the device's audio hardware to decode
   * and play ("offload"), so the CPU can sleep while a book plays. Never while the equalizer is on.
   */
  var audioOffloadEnabled: Boolean
  fun observeAudioOffloadEnabled(): StateFlow<Boolean>

  var forwardTimeMs: Long
  var backwardTimeMs: Long
  fun observeForwardTimeMs(): StateFlow<Long>
  fun observeBackwardTimeMs(): StateFlow<Long>

  var trackResetThreshold: Duration
  fun observeTrackResetThreshold(): StateFlow<Duration>

  var playbackRates: List<Float>
  fun observePlaybackRates(): StateFlow<List<Float>>

  var playbackSpeed: Float

  /**
   * Per-item playback speed overrides, keyed by library item id. The presence of an entry means the
   * item has a per-item speed enabled, and its value is that item's saved speed. Items without an
   * entry use the global [playbackSpeed].
   */
  var itemPlaybackSpeeds: Map<LibraryItemId, Float>
  fun observeItemPlaybackSpeeds(): StateFlow<Map<LibraryItemId, Float>>

  /**
   * The effective playback speed for [itemId] — its per-item override if one is enabled,
   * otherwise the global [playbackSpeed].
   */
  fun playbackSpeedFor(itemId: LibraryItemId?): Float {
    return itemId?.let { itemPlaybackSpeeds[it] } ?: playbackSpeed
  }

  /**
   * Persist [speed] to [itemId]'s per-item override when one is enabled, otherwise to the
   * global [playbackSpeed].
   */
  fun setPlaybackSpeedFor(itemId: LibraryItemId?, speed: Float) {
    if (itemId != null && itemId in itemPlaybackSpeeds) {
      itemPlaybackSpeeds = itemPlaybackSpeeds + (itemId to speed)
    } else {
      playbackSpeed = speed
    }
  }

  /**
   * Action triggered by a double-press of the single headset button (wired / inline).
   */
  var singleButtonDoublePressAction: RemoteControlAction
  fun observeSingleButtonDoublePressAction(): StateFlow<RemoteControlAction>

  /**
   * Action triggered by a triple-press of the single headset button (wired / inline).
   */
  var singleButtonTriplePressAction: RemoteControlAction
  fun observeSingleButtonTriplePressAction(): StateFlow<RemoteControlAction>

  /**
   * Action triggered by a quadruple-press of the single headset button (wired / inline).
   */
  var singleButtonQuadruplePressAction: RemoteControlAction
  fun observeSingleButtonQuadruplePressAction(): StateFlow<RemoteControlAction>

  /**
   * Action triggered when the Next Track command is received (Bluetooth headphones, car stereos, etc.).
   */
  var nextButtonAction: RemoteControlAction
  fun observeNextButtonAction(): StateFlow<RemoteControlAction>

  /**
   * Action triggered when the Previous Track command is received (Bluetooth headphones, car stereos, etc.).
   */
  var previousButtonAction: RemoteControlAction
  fun observePreviousButtonAction(): StateFlow<RemoteControlAction>

  /**
   * When true, shows an Add Bookmark action button in the Android media notification & lock screen.
   */
  var notificationBookmarkButtonEnabled: Boolean
  fun observeNotificationBookmarkButtonEnabled(): StateFlow<Boolean>

  /**
   * When true, plays a confirmation audio tone when a bookmark is added via headset/remote/lockscreen.
   */
  var remoteBookmarkChimeEnabled: Boolean
  fun observeRemoteBookmarkChimeEnabled(): StateFlow<Boolean>

  /**
   * When true, briefly vibrates the phone when a bookmark is added via headset/remote/lockscreen.
   */
  var remoteBookmarkVibrateEnabled: Boolean
  fun observeRemoteBookmarkVibrateEnabled(): StateFlow<Boolean>

  /**
   * When true, plays distinct forward/backward tones when skipping via headset/remote/lockscreen.
   */
  var remoteSkipChimeEnabled: Boolean
  fun observeRemoteSkipChimeEnabled(): StateFlow<Boolean>

  /**
   * When true, remote control next/previous buttons skip to next/previous chapter.
   * When false, they seek forward/backward by the configured time.
   */
  var remoteNextPrevSkipsChapters: Boolean
  fun observeRemoteNextPrevSkipsChapters(): StateFlow<Boolean>

  /**
   * When true, starting a different book or episode moves the one that was playing to the front of
   * the queue. When false, it is dropped.
   */
  var requeueOnSwitch: Boolean
  fun observeRequeueOnSwitch(): StateFlow<Boolean>

  /**
   * When true, we will show sync opportunities to the user (or allow auto-sync if enabled)
   */
  var syncEnabled: Boolean
  fun observeSyncEnabled(): StateFlow<Boolean>

  /**
   * When true, a new session will use the media progress if it is newer than the previous session when resuming playback.
   * When false, it will continue to use the local session progress
   */
  var autoSyncEnabled: Boolean
  fun observeAutoSyncEnabled(): StateFlow<Boolean>

  /**
   * When true, playback actions (play, pause, seek, etc.) will be recorded to a local history.
   * When false, playback history is disabled and all existing history is cleared.
   */
  var playbackHistoryEnabled: Boolean
  fun observePlaybackHistoryEnabled(): StateFlow<Boolean>

  /**
   * The minimum interval between listening syncs to the server while on an unmetered
   * connection (Wi-Fi). Constrained to [SyncIntervalRange].
   */
  var syncIntervalUnmetered: Duration
  fun observeSyncIntervalUnmetered(): StateFlow<Duration>

  /**
   * The minimum interval between listening syncs to the server while on a metered
   * connection (mobile data). Constrained to [SyncIntervalRange].
   */
  var syncIntervalMetered: Duration
  fun observeSyncIntervalMetered(): StateFlow<Duration>

  /**
   * How streamed items are delivered — see [StreamingMethod]. Defaults to
   * [StreamingMethod.DIRECT_PLAY_ONLY] for now; intended to default to [StreamingMethod.AUTO]
   * once the HLS route has proven itself in the wild.
   */
  var streamingMethod: StreamingMethod
  fun observeStreamingMethod(): StateFlow<StreamingMethod>

  /**
   * When true, resuming playback after a pause rewinds by an amount that scales with how long playback was
   * paused, per the sliding window derived from [resumeRewindConfig].
   */
  var autoRewindOnResumeEnabled: Boolean
  fun observeAutoRewindOnResumeEnabled(): StateFlow<Boolean>

  /**
   * The configuration (min pause floor + rewind range) from which the auto-rewind sliding window is derived.
   * See [ResumeRewindConfig], [ResumeRewindConfig.tiers], and [rewindForPause].
   */
  var resumeRewindConfig: ResumeRewindConfig
  fun observeResumeRewindConfig(): StateFlow<ResumeRewindConfig>

  /**
   * When true, an auto-rewind on resume never crosses back past the start of the current chapter — if the
   * rewind would go before the chapter boundary, it stops at the boundary instead.
   */
  var autoRewindStopAtChapterBoundary: Boolean
  fun observeAutoRewindStopAtChapterBoundary(): StateFlow<Boolean>

  /**
   * Transient, persisted marker for a pause that may still owe a rewind on resume. Persisted so that a pause
   * interrupted by the app being killed still rewinds when playback resumes. Null when no pause is pending.
   */
  var pendingResumeRewind: PendingResumeRewind?

  /**
   * When true, the book's overall time will display in a progress bar in
   * in the playback ui.
   */
  var bookTimeInPlaybackUi: Boolean
  fun observeBookTimeInPlaybackUi(): StateFlow<Boolean>

  /**
   * When true, the playback slider will be wavy
   */
  var playbackWavyScrubber: Boolean
  fun observePlaybackWavyScrubber(): StateFlow<Boolean>

  /**
   * When true, chapter and book titles too long for the player scroll a few times; otherwise they
   * are ellipsized.
   */
  var scrollingTitles: Boolean
  fun observeScrollingTitles(): StateFlow<Boolean>

  /**
   * When true, the playback speed sheet shows classic round -/+ buttons with a persisted step toggle
   * instead of the connected dual-stage capsules.
   */
  var speedStepperAlternateView: Boolean
  fun observeSpeedStepperAlternateView(): StateFlow<Boolean>

  /**
   * In the playback speed alternate stepper view, when true -/+ adjusts by 0.01x; when false by 0.05x.
   */
  var speedStepperFineStep: Boolean
  fun observeSpeedStepperFineStep(): StateFlow<Boolean>

  /**
   * When true, the bookmark editor uses the compact 2-row controls layout without ±30s skip buttons.
   */
  var bookmarkEditorAlternateView: Boolean
  fun observeBookmarkEditorAlternateView(): StateFlow<Boolean>
}

/** The configurable bounds for the metered/unmetered listening-sync intervals. */
val SyncIntervalRange: ClosedRange<Duration> = 5.seconds..5.minutes
