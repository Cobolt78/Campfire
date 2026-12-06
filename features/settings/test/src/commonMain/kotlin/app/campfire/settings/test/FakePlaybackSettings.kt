// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.settings.test

import app.campfire.core.model.LibraryItemId
import app.campfire.settings.api.PendingResumeRewind
import app.campfire.settings.api.PlaybackSettings
import app.campfire.settings.api.RemoteControlAction
import app.campfire.settings.api.ResumeRewindConfig
import app.campfire.settings.api.StreamingMethod
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A simple in-memory [PlaybackSettings] fake backed by [MutableStateFlow]s for use in tests.
 */
class FakePlaybackSettings : PlaybackSettings {

  private val _enableMp3IndexSeeking = MutableStateFlow(false)
  override var enableMp3IndexSeeking: Boolean
    get() = _enableMp3IndexSeeking.value
    set(value) { _enableMp3IndexSeeking.value = value }
  override fun observeMp3IndexSeeking(): StateFlow<Boolean> = _enableMp3IndexSeeking.asStateFlow()

  private val _audioOffloadEnabled = MutableStateFlow(true)
  override var audioOffloadEnabled: Boolean
    get() = _audioOffloadEnabled.value
    set(value) { _audioOffloadEnabled.value = value }
  override fun observeAudioOffloadEnabled(): StateFlow<Boolean> = _audioOffloadEnabled.asStateFlow()

  private val _forwardTimeMs = MutableStateFlow(30_000L)
  override var forwardTimeMs: Long
    get() = _forwardTimeMs.value
    set(value) { _forwardTimeMs.value = value }
  override fun observeForwardTimeMs(): StateFlow<Long> = _forwardTimeMs.asStateFlow()

  private val _backwardTimeMs = MutableStateFlow(10_000L)
  override var backwardTimeMs: Long
    get() = _backwardTimeMs.value
    set(value) { _backwardTimeMs.value = value }
  override fun observeBackwardTimeMs(): StateFlow<Long> = _backwardTimeMs.asStateFlow()

  private val _trackResetThreshold = MutableStateFlow(5.seconds)
  override var trackResetThreshold: Duration
    get() = _trackResetThreshold.value
    set(value) { _trackResetThreshold.value = value }
  override fun observeTrackResetThreshold(): StateFlow<Duration> = _trackResetThreshold.asStateFlow()

  private val _playbackRates = MutableStateFlow(listOf(1f, 1.1f, 1.25f, 1.5f, 2f))
  override var playbackRates: List<Float>
    get() = _playbackRates.value
    set(value) { _playbackRates.value = value }
  override fun observePlaybackRates(): StateFlow<List<Float>> = _playbackRates.asStateFlow()

  override var playbackSpeed: Float = 1f

  private val _itemPlaybackSpeeds = MutableStateFlow(emptyMap<LibraryItemId, Float>())
  override var itemPlaybackSpeeds: Map<LibraryItemId, Float>
    get() = _itemPlaybackSpeeds.value
    set(value) { _itemPlaybackSpeeds.value = value }
  override fun observeItemPlaybackSpeeds(): StateFlow<Map<LibraryItemId, Float>> =
    _itemPlaybackSpeeds.asStateFlow()

  private val _singleButtonDoublePressAction = MutableStateFlow(RemoteControlAction.SKIP_FORWARD_TIME)
  override var singleButtonDoublePressAction: RemoteControlAction
    get() = _singleButtonDoublePressAction.value
    set(value) { _singleButtonDoublePressAction.value = value }
  override fun observeSingleButtonDoublePressAction(): StateFlow<RemoteControlAction> =
    _singleButtonDoublePressAction.asStateFlow()

  private val _singleButtonTriplePressAction = MutableStateFlow(RemoteControlAction.SKIP_BACKWARD_TIME)
  override var singleButtonTriplePressAction: RemoteControlAction
    get() = _singleButtonTriplePressAction.value
    set(value) { _singleButtonTriplePressAction.value = value }
  override fun observeSingleButtonTriplePressAction(): StateFlow<RemoteControlAction> =
    _singleButtonTriplePressAction.asStateFlow()

  private val _singleButtonQuadruplePressAction = MutableStateFlow(RemoteControlAction.ADD_BOOKMARK)
  override var singleButtonQuadruplePressAction: RemoteControlAction
    get() = _singleButtonQuadruplePressAction.value
    set(value) { _singleButtonQuadruplePressAction.value = value }
  override fun observeSingleButtonQuadruplePressAction(): StateFlow<RemoteControlAction> =
    _singleButtonQuadruplePressAction.asStateFlow()

  private val _nextButtonAction = MutableStateFlow(RemoteControlAction.SKIP_FORWARD_TIME)
  override var nextButtonAction: RemoteControlAction
    get() = _nextButtonAction.value
    set(value) {
      _nextButtonAction.value = value
      _remoteNextPrevSkipsChapters.value = (value == RemoteControlAction.NEXT_CHAPTER)
    }
  override fun observeNextButtonAction(): StateFlow<RemoteControlAction> = _nextButtonAction.asStateFlow()

  private val _previousButtonAction = MutableStateFlow(RemoteControlAction.SKIP_BACKWARD_TIME)
  override var previousButtonAction: RemoteControlAction
    get() = _previousButtonAction.value
    set(value) {
      _previousButtonAction.value = value
    }
  override fun observePreviousButtonAction(): StateFlow<RemoteControlAction> = _previousButtonAction.asStateFlow()

  private val _notificationBookmarkButtonEnabled = MutableStateFlow(false)
  override var notificationBookmarkButtonEnabled: Boolean
    get() = _notificationBookmarkButtonEnabled.value
    set(value) { _notificationBookmarkButtonEnabled.value = value }
  override fun observeNotificationBookmarkButtonEnabled(): StateFlow<Boolean> =
    _notificationBookmarkButtonEnabled.asStateFlow()

  private val _remoteBookmarkChimeEnabled = MutableStateFlow(false)
  override var remoteBookmarkChimeEnabled: Boolean
    get() = _remoteBookmarkChimeEnabled.value
    set(value) { _remoteBookmarkChimeEnabled.value = value }
  override fun observeRemoteBookmarkChimeEnabled(): StateFlow<Boolean> =
    _remoteBookmarkChimeEnabled.asStateFlow()

  private val _remoteBookmarkVibrateEnabled = MutableStateFlow(false)
  override var remoteBookmarkVibrateEnabled: Boolean
    get() = _remoteBookmarkVibrateEnabled.value
    set(value) { _remoteBookmarkVibrateEnabled.value = value }
  override fun observeRemoteBookmarkVibrateEnabled(): StateFlow<Boolean> =
    _remoteBookmarkVibrateEnabled.asStateFlow()

  private val _remoteSkipChimeEnabled = MutableStateFlow(false)
  override var remoteSkipChimeEnabled: Boolean
    get() = _remoteSkipChimeEnabled.value
    set(value) { _remoteSkipChimeEnabled.value = value }
  override fun observeRemoteSkipChimeEnabled(): StateFlow<Boolean> =
    _remoteSkipChimeEnabled.asStateFlow()

  private val _remoteNextPrevSkipsChapters = MutableStateFlow(false)
  override var remoteNextPrevSkipsChapters: Boolean
    get() = _nextButtonAction.value == RemoteControlAction.NEXT_CHAPTER
    set(value) {
      _remoteNextPrevSkipsChapters.value = value
      _nextButtonAction.value = if (value) RemoteControlAction.NEXT_CHAPTER else RemoteControlAction.SKIP_FORWARD_TIME
      _previousButtonAction.value = if (value) RemoteControlAction.PREVIOUS_CHAPTER else RemoteControlAction.SKIP_BACKWARD_TIME
    }
  override fun observeRemoteNextPrevSkipsChapters(): StateFlow<Boolean> = _remoteNextPrevSkipsChapters.asStateFlow()

  private val _requeueOnSwitch = MutableStateFlow(true)
  override var requeueOnSwitch: Boolean
    get() = _requeueOnSwitch.value
    set(value) { _requeueOnSwitch.value = value }
  override fun observeRequeueOnSwitch(): StateFlow<Boolean> = _requeueOnSwitch.asStateFlow()

  private val _syncEnabled = MutableStateFlow(true)
  override var syncEnabled: Boolean
    get() = _syncEnabled.value
    set(value) { _syncEnabled.value = value }
  override fun observeSyncEnabled(): StateFlow<Boolean> = _syncEnabled.asStateFlow()

  private val _autoSyncEnabled = MutableStateFlow(true)
  override var autoSyncEnabled: Boolean
    get() = _autoSyncEnabled.value
    set(value) { _autoSyncEnabled.value = value }
  override fun observeAutoSyncEnabled(): StateFlow<Boolean> = _autoSyncEnabled.asStateFlow()

  private val _playbackHistoryEnabled = MutableStateFlow(true)
  override var playbackHistoryEnabled: Boolean
    get() = _playbackHistoryEnabled.value
    set(value) { _playbackHistoryEnabled.value = value }
  override fun observePlaybackHistoryEnabled(): StateFlow<Boolean> = _playbackHistoryEnabled.asStateFlow()

  private val _syncIntervalUnmetered = MutableStateFlow(15.seconds)
  override var syncIntervalUnmetered: Duration
    get() = _syncIntervalUnmetered.value
    set(value) { _syncIntervalUnmetered.value = value }
  override fun observeSyncIntervalUnmetered(): StateFlow<Duration> = _syncIntervalUnmetered.asStateFlow()

  private val _syncIntervalMetered = MutableStateFlow(60.seconds)
  override var syncIntervalMetered: Duration
    get() = _syncIntervalMetered.value
    set(value) { _syncIntervalMetered.value = value }
  override fun observeSyncIntervalMetered(): StateFlow<Duration> = _syncIntervalMetered.asStateFlow()

  private val _streamingMethod = MutableStateFlow(StreamingMethod.DIRECT_PLAY_ONLY)
  override var streamingMethod: StreamingMethod
    get() = _streamingMethod.value
    set(value) { _streamingMethod.value = value }
  override fun observeStreamingMethod(): StateFlow<StreamingMethod> = _streamingMethod.asStateFlow()

  private val _autoRewindOnResumeEnabled = MutableStateFlow(false)
  override var autoRewindOnResumeEnabled: Boolean
    get() = _autoRewindOnResumeEnabled.value
    set(value) { _autoRewindOnResumeEnabled.value = value }
  override fun observeAutoRewindOnResumeEnabled(): StateFlow<Boolean> = _autoRewindOnResumeEnabled.asStateFlow()

  private val _resumeRewindConfig = MutableStateFlow(ResumeRewindConfig.Default)
  override var resumeRewindConfig: ResumeRewindConfig
    get() = _resumeRewindConfig.value
    set(value) { _resumeRewindConfig.value = value }
  override fun observeResumeRewindConfig(): StateFlow<ResumeRewindConfig> = _resumeRewindConfig.asStateFlow()

  private val _autoRewindStopAtChapterBoundary = MutableStateFlow(true)
  override var autoRewindStopAtChapterBoundary: Boolean
    get() = _autoRewindStopAtChapterBoundary.value
    set(value) { _autoRewindStopAtChapterBoundary.value = value }
  override fun observeAutoRewindStopAtChapterBoundary(): StateFlow<Boolean> =
    _autoRewindStopAtChapterBoundary.asStateFlow()

  override var pendingResumeRewind: PendingResumeRewind? = null

  private val _bookTimeInPlaybackUi = MutableStateFlow(false)
  override var bookTimeInPlaybackUi: Boolean
    get() = _bookTimeInPlaybackUi.value
    set(value) { _bookTimeInPlaybackUi.value = value }
  override fun observeBookTimeInPlaybackUi(): StateFlow<Boolean> =
    _bookTimeInPlaybackUi.asStateFlow()

  private val _playbackWavyScrubber = MutableStateFlow(true)
  override var playbackWavyScrubber: Boolean
    get() = _playbackWavyScrubber.value
    set(value) { _playbackWavyScrubber.value = value }

  override fun observePlaybackWavyScrubber(): StateFlow<Boolean> =
    _playbackWavyScrubber.asStateFlow()

  private val _scrollingTitles = MutableStateFlow(true)
  override var scrollingTitles: Boolean
    get() = _scrollingTitles.value
    set(value) { _scrollingTitles.value = value }

  override fun observeScrollingTitles(): StateFlow<Boolean> =
    _scrollingTitles.asStateFlow()

  private val _speedStepperAlternateView = MutableStateFlow(false)
  override var speedStepperAlternateView: Boolean
    get() = _speedStepperAlternateView.value
    set(value) { _speedStepperAlternateView.value = value }

  override fun observeSpeedStepperAlternateView(): StateFlow<Boolean> =
    _speedStepperAlternateView.asStateFlow()

  private val _speedStepperFineStep = MutableStateFlow(false)
  override var speedStepperFineStep: Boolean
    get() = _speedStepperFineStep.value
    set(value) { _speedStepperFineStep.value = value }

  override fun observeSpeedStepperFineStep(): StateFlow<Boolean> =
    _speedStepperFineStep.asStateFlow()

  private val _bookmarkEditorAlternateView = MutableStateFlow(false)
  override var bookmarkEditorAlternateView: Boolean
    get() = _bookmarkEditorAlternateView.value
    set(value) { _bookmarkEditorAlternateView.value = value }

  override fun observeBookmarkEditorAlternateView(): StateFlow<Boolean> =
    _bookmarkEditorAlternateView.asStateFlow()
}
