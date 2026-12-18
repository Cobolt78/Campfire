// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Process
import android.view.KeyEvent
import android.view.ViewConfiguration
import android.widget.Toast
import app.campfire.settings.api.RemoteControlAction
import kotlinx.coroutines.withContext
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.ConnectionResult.AcceptedResultBuilder
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import app.campfire.audioplayer.impl.browse.BrowseMediaId
import app.campfire.audioplayer.impl.browse.SuspendingMediaLibrarySessionCallback
import app.campfire.audioplayer.model.PlaybackTimer
import app.campfire.core.extensions.readableHundredths
import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import app.campfire.core.model.defaultBookmarkTitle
import app.campfire.infra.audioplayer.impl.R
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import app.campfire.audioplayer.impl.forwarding.isAutoController
import app.campfire.audioplayer.impl.forwarding.shouldPlayRemoteChime

@SuppressLint("UnsafeOptInUsageError")
internal class MediaSessionCallback(
  private val context: Context,
  private val serviceScope: CoroutineScope,
  private val player: ExoPlayerAudioPlayer,
  private val component: AudioPlayerComponent,
  private val userComponentProvider: () -> AudioPlayerUserComponent?,
  private val onEnsureSessionActive: () -> Unit = {},
) : SuspendingMediaLibrarySessionCallback(serviceScope) {

  private val cycleSpeedCommand = SessionCommand(WidgetSessionCommand.CYCLE_SPEED, Bundle.EMPTY)
  private val sleepTimerCommand = SessionCommand(WidgetSessionCommand.SET_SLEEP_TIMER, Bundle.EMPTY)
  private val clearSleepTimerCommand = SessionCommand(WidgetSessionCommand.CLEAR_SLEEP_TIMER, Bundle.EMPTY)
  private val addBookmarkCommand = SessionCommand(WidgetSessionCommand.ADD_BOOKMARK, Bundle.EMPTY)
  private val feedbackPlayer = RemoteFeedbackPlayer(context, serviceScope)

  private var headsetHookClickCount = 0
  private var headsetHookJob: Job? = null
  private var lastHeadsetHookDownTime = 0L
  private var isHeadsetHookLongPress = false
  private var consumedPlayOnDown = false

  fun bindSession(mediaSession: MediaSession) {
    player.setRemoteFeedbackHandlers(
      onRemoteSkip = { forward ->
        if (component.playbackSettings.remoteSkipChimeEnabled) {
          feedbackPlayer.playTone(
            if (forward) RemoteFeedbackTone.SKIP_FORWARD else RemoteFeedbackTone.SKIP_BACKWARD,
          )
        }
      },
      onRemoteAddBookmark = { createRemoteBookmark() },
    )
    serviceScope.launch {
      combine(
        combine(
          component.playbackSettings.observeNextButtonAction(),
          component.playbackSettings.observePreviousButtonAction(),
          component.playbackSettings.observeBackwardTimeMs(),
          component.playbackSettings.observeForwardTimeMs(),
          component.playbackSettings.observeNotificationBookmarkButtonEnabled(),
        ) { _, _, _, _, _ -> },
        combine(
          component.androidAutoSettings.observeSpeedButtonEnabled(),
          player.playbackSpeed,
          component.playbackSettings.observePlaybackRates(),
        ) { _, _, _ -> },
      ) { _, _ -> }
        .collect {
          mediaSession.setMediaButtonPreferences(createMediaButtonPreferences())
        }
    }
  }

  fun release() {
    feedbackPlayer.release()
  }

  internal fun createMediaButtonPreferences(): List<CommandButton> {
    val skipsChapters = component.playbackSettings.nextButtonAction == RemoteControlAction.NEXT_CHAPTER
    val skipBackIcon = when (component.playbackSettings.backwardTimeMs) {
      5_000L -> CommandButton.ICON_SKIP_BACK_5
      10_000L -> CommandButton.ICON_SKIP_BACK_10
      15_000L -> CommandButton.ICON_SKIP_BACK_15
      30_000L -> CommandButton.ICON_SKIP_BACK_30
      else -> CommandButton.ICON_SKIP_BACK
    }
    val skipForwardIcon = when (component.playbackSettings.forwardTimeMs) {
      5_000L -> CommandButton.ICON_SKIP_FORWARD_5
      10_000L -> CommandButton.ICON_SKIP_FORWARD_10
      15_000L -> CommandButton.ICON_SKIP_FORWARD_15
      30_000L -> CommandButton.ICON_SKIP_FORWARD_30
      else -> CommandButton.ICON_SKIP_FORWARD
    }

    val prevChapterButton = CommandButton.Builder(CommandButton.ICON_PREVIOUS)
      .setDisplayName(context.getString(R.string.exo_controls_skip_previous))
      .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
      .setSlots(if (skipsChapters) CommandButton.SLOT_BACK else CommandButton.SLOT_OVERFLOW)
      .build()

    val nextChapterButton = CommandButton.Builder(CommandButton.ICON_NEXT)
      .setDisplayName(context.getString(R.string.exo_controls_skip_next))
      .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
      .setSlots(if (skipsChapters) CommandButton.SLOT_FORWARD else CommandButton.SLOT_OVERFLOW)
      .build()

    val rewindButton = CommandButton.Builder(skipBackIcon)
      .setDisplayName(context.getString(R.string.exo_controls_skip_backward))
      .setPlayerCommand(Player.COMMAND_SEEK_BACK)
      .setSlots(if (!skipsChapters) CommandButton.SLOT_BACK else CommandButton.SLOT_OVERFLOW)
      .build()

    val fastForwardButton = CommandButton.Builder(skipForwardIcon)
      .setDisplayName(context.getString(R.string.exo_controls_skip_forward))
      .setPlayerCommand(Player.COMMAND_SEEK_FORWARD)
      .setSlots(if (!skipsChapters) CommandButton.SLOT_FORWARD else CommandButton.SLOT_OVERFLOW)
      .build()

    val addBookmarkButton = if (component.playbackSettings.notificationBookmarkButtonEnabled) {
      CommandButton.Builder(CommandButton.ICON_UNDEFINED)
        .setCustomIconResId(R.drawable.ic_notification_bookmark_add)
        .setDisplayName(context.getString(R.string.exo_controls_add_bookmark))
        .setSessionCommand(addBookmarkCommand)
        .setSlots(CommandButton.SLOT_OVERFLOW)
        .build()
    } else {
      null
    }

    val speedButton = if (component.androidAutoSettings.speedButtonEnabled) {
      val currentSpeed = player.playbackSpeed.value
      val speedLabel = currentSpeed.readableHundredths
      CommandButton.Builder(CommandButton.ICON_UNDEFINED)
        .setCustomIconResId(speedButtonIconRes(currentSpeed))
        .setDisplayName(context.getString(R.string.exo_controls_cycle_speed, speedLabel))
        .setSessionCommand(cycleSpeedCommand)
        .setSlots(CommandButton.SLOT_OVERFLOW)
        .build()
    } else {
      null
    }

    return buildList {
      if (skipsChapters) {
        add(prevChapterButton)
        add(nextChapterButton)
        if (addBookmarkButton != null) add(addBookmarkButton)
        if (speedButton != null) add(speedButton)
        add(rewindButton)
        add(fastForwardButton)
      } else {
        add(rewindButton)
        add(fastForwardButton)
        if (addBookmarkButton != null) add(addBookmarkButton)
        if (speedButton != null) add(speedButton)
        add(prevChapterButton)
        add(nextChapterButton)
      }
    }
  }

  override fun onConnect(
    session: MediaSession,
    controller: MediaSession.ControllerInfo,
  ): ConnectionResult {
    if (!isTrustedMediaController(session, controller)) {
      bark(LogPriority.WARN) {
        "Rejecting untrusted MediaSession controller: ${controller.packageName} (uid=${controller.uid})"
      }
      return ConnectionResult.reject()
    }

    AudioPlayerDebugHooks.Holder.hooks.onControllerConnected(session, controller)

    val availableCommands = ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
      .add(cycleSpeedCommand)
      .add(sleepTimerCommand)
      .add(clearSleepTimerCommand)
      .add(addBookmarkCommand)
      .build()

    if (
      session.isMediaNotificationController(controller) ||
      session.isAutoController(controller)
    ) {
      return AcceptedResultBuilder(session)
        .setAvailableSessionCommands(availableCommands)
        .setMediaButtonPreferences(createMediaButtonPreferences())
        .build()
    } else {
      return AcceptedResultBuilder(session)
        .setAvailableSessionCommands(availableCommands)
        .build()
    }
  }

  override fun onCustomCommand(
    session: MediaSession,
    controller: MediaSession.ControllerInfo,
    customCommand: SessionCommand,
    args: Bundle,
  ): ListenableFuture<SessionResult> {
    AudioPlayerDebugHooks.Holder.hooks.onCustomCommand(controller, customCommand.customAction, args)

    when (customCommand.customAction) {
      WidgetSessionCommand.CYCLE_SPEED -> {
        cycleNextPlaybackSpeed(
          rates = component.playbackSettings.playbackRates,
          currentSpeed = player.playbackSpeed.value,
        )?.let { nextSpeed ->
          player.setPlaybackSpeed(nextSpeed)
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
      }
      WidgetSessionCommand.SET_SLEEP_TIMER -> {
        val minutes = args.getInt(WidgetSessionCommand.ARG_TIMER_MINUTES, 15).minutes
        player.setTimer(PlaybackTimer.Epoch(minutes.inWholeMilliseconds))
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
      }
      WidgetSessionCommand.CLEAR_SLEEP_TIMER -> {
        player.clearTimer()
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
      }
      WidgetSessionCommand.ADD_BOOKMARK -> {
        createRemoteBookmark(playChime = session.shouldPlayRemoteChime(controller))
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
      }
      else -> return super.onCustomCommand(session, controller, customCommand, args)
    }
  }

  override suspend fun onPlaybackResumptionInternal(
    mediaSession: MediaSession,
    controller: MediaSession.ControllerInfo,
    isForPlayback: Boolean,
  ): MediaSession.MediaItemsWithStartPosition {
    bark(LogPriority.INFO) {
      "onPlaybackResumptionInternal(controller=${controller.packageName}, isForPlayback=$isForPlayback)"
    }

    // Resumption is often triggered from the background (Bluetooth / media button) where the
    // server may be unreachable. Resolving the session hits the repository layer, so guard it:
    // an exception escaping here would leave the freshly started foreground service without a
    // notification and Android would kill the process.
    try {
      val currentUserComponent = userComponentProvider()
      if (currentUserComponent == null) {
        bark(LogPriority.WARN) { "onPlaybackResumptionInternal: no active user session" }
        error("Deliberately not return here")
      }
      withContext(Dispatchers.Main) {
        onEnsureSessionActive()
      }
      currentUserComponent.sessionsRepository.getCurrentSession()?.let { session ->
        currentUserComponent.playbackSessionManager.startSession(
          libraryItemId = session.libraryItem.id,
          playImmediately = isForPlayback,
          episodeId = session.episodeId,
        )
      }
      withContext(Dispatchers.Main) {
        onEnsureSessionActive()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      bark(LogPriority.ERROR, throwable = e) { "Failed to resume playback from current session" }
    }

    // Return an error from this response as we've taken responsibility for starting playback and
    // resolving / setting the media item(s).
    error("Deliberately not return here")
  }

  override fun onMediaButtonEvent(
    session: MediaSession,
    controllerInfo: MediaSession.ControllerInfo,
    intent: Intent,
  ): Boolean {
    val keyEvent = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)

    bark(LogPriority.INFO) {
      "MediaSessionCallback.onMediaButtonEvent: keyCode=${keyEvent?.keyCode}, action=${keyEvent?.action}, repeat=${keyEvent?.repeatCount}, downTime=${keyEvent?.downTime}, eventTime=${keyEvent?.eventTime}, data=${intent.data}, pkg=${controllerInfo.packageName}"
    }

    if (keyEvent?.action == KeyEvent.ACTION_DOWN) {
      onEnsureSessionActive()
      AudioPlayerDebugHooks.Holder.hooks.onMediaButtonEvent(controllerInfo.packageName, keyEvent.keyCode)
    }

    // Record any skip-next / skip-previous package so unknown Bluetooth / remote control
    // senders can be surfaced in developer settings and added to the intercept list.
    if (keyEvent?.action == KeyEvent.ACTION_DOWN &&
      (
        keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT ||
          keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS
        )
    ) {
      component.devSettings.recordMediaButtonPackage(controllerInfo.packageName)
    }

    // Handle Bluetooth, wired headset, and external remote next/prev based on user settings.
    // Media3 routes media button key events through this callback before processing them,
    // allowing us to intercept and redirect next/prev to seek when the setting is disabled.
    val isAuto = session.isAutoController(controllerInfo)
    val isNotificationAction = isNotificationMediaButtonIntent(
      intentDataScheme = intent.data?.scheme,
      intentDataAuthority = intent.data?.authority,
    )
    val playChime = session.shouldPlayRemoteChime(controllerInfo) && !isNotificationAction

    if (keyEvent != null) {
      when (keyEvent.keyCode) {
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
        KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD,
        KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> {
          if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
            performRemoteSkipForward(playChime = playChime)
          }
          return true
        }
        KeyEvent.KEYCODE_MEDIA_REWIND,
        KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD,
        KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> {
          if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
            performRemoteSkipBackward(playChime = playChime)
          }
          return true
        }
        KeyEvent.KEYCODE_MEDIA_PLAY -> {
          if (!isAuto && !player.isPlaying) {
            if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
              headsetHookClickCount = 0
              headsetHookJob?.cancel()
              handleHeadsetPlayPause()
            }
            return true
          }
        }
        KeyEvent.KEYCODE_HEADSETHOOK,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
          if (!isAuto) {
            if (keyEvent.action == KeyEvent.ACTION_DOWN) {
              if (isNotificationAction) {
                // Media3 DefaultActionFactory / PlaybackPendingIntentBuilder notification PendingIntents
                // carry androidx://media3.session/<id> and fire a single ACTION_DOWN with no matching ACTION_UP.
                if (keyEvent.repeatCount == 0) {
                  headsetHookClickCount = 0
                  headsetHookJob?.cancel()
                  consumedPlayOnDown = false
                  handleHeadsetPlayPause()
                }
                return true
              }

              headsetHookJob?.cancel()
              if (keyEvent.repeatCount > 0 || keyEvent.isLongPress) {
                isHeadsetHookLongPress = true
                headsetHookClickCount = 0
                return super.onMediaButtonEvent(session, controllerInfo, intent)
              }
              if (!player.isPlaying) {
                consumedPlayOnDown = true
                headsetHookClickCount = 0
                handleHeadsetPlayPause()
                return true
              }
              consumedPlayOnDown = false
              lastHeadsetHookDownTime = keyEvent.eventTime
              return true
            } else if (keyEvent.action == KeyEvent.ACTION_UP) {
              if (consumedPlayOnDown) {
                consumedPlayOnDown = false
                return true
              }
              if (isHeadsetHookLongPress) {
                isHeadsetHookLongPress = false
                return super.onMediaButtonEvent(session, controllerInfo, intent)
              }
              val pressDuration = (keyEvent.eventTime - keyEvent.downTime).coerceAtLeast(0L)
              if (pressDuration >= ViewConfiguration.getLongPressTimeout()) {
                return super.onMediaButtonEvent(session, controllerInfo, intent)
              }

              if (!player.isPlaying) {
                // If playback is currently paused or stopped, resume immediately and synchronously.
                //
                // Under Android 12+ (API 31+), starting a Foreground Service from the background is
                // forbidden (ForegroundServiceStartNotAllowedException) unless executed during the
                // active MediaButtonReceiver broadcast transaction. Deferring resumption across a
                // 350ms delay in a background coroutine drops the broadcast window, causing Android
                // to reject startForeground(), leaving the service in the background where Samsung
                // Freecess and Android AppOps freeze/cut off audio after ~10 seconds.
                headsetHookClickCount = 0
                headsetHookJob?.cancel()
                handleHeadsetPlayPause()
                return true
              }

              headsetHookClickCount++
              headsetHookJob?.cancel()

              if (headsetHookClickCount >= 4) {
                headsetHookClickCount = 0
                dispatchRemoteAction(component.playbackSettings.singleButtonQuadruplePressAction)
              } else {
                headsetHookJob = serviceScope.launch(Dispatchers.Main) {
                  delay(HEADSET_MULTI_CLICK_TIMEOUT_MS)
                  val count = headsetHookClickCount
                  headsetHookClickCount = 0
                  when (count) {
                    1 -> handleHeadsetPlayPause()
                    2 -> dispatchRemoteAction(component.playbackSettings.singleButtonDoublePressAction)
                    3 -> dispatchRemoteAction(component.playbackSettings.singleButtonTriplePressAction)
                  }
                }
              }
              return true
            }
          }
        }
        KeyEvent.KEYCODE_MEDIA_NEXT -> {
          // For Android Auto and notification controls, skip to next chapter because their UIs have dedicated buttons.
          // For Bluetooth headsets, wired remotes, and car stereos, dispatch configured action:
          if (!isAuto && !isNotificationAction) {
            if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
              dispatchRemoteAction(component.playbackSettings.nextButtonAction)
            }
            return true
          }
        }
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
          if (!isAuto && !isNotificationAction) {
            if (keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
              dispatchRemoteAction(component.playbackSettings.previousButtonAction)
            }
            return true
          }
        }
      }
    }
    return super.onMediaButtonEvent(session, controllerInfo, intent)
  }

  private fun dispatchRemoteAction(action: RemoteControlAction) {
    bark(LogPriority.INFO) { "MediaSessionCallback.dispatchRemoteAction: action=$action" }
    when (action) {
      RemoteControlAction.SKIP_FORWARD_TIME -> performRemoteSkipForward()
      RemoteControlAction.SKIP_BACKWARD_TIME -> performRemoteSkipBackward()
      RemoteControlAction.NEXT_CHAPTER -> player.skipToNext()
      RemoteControlAction.PREVIOUS_CHAPTER -> player.skipToPrevious()
      RemoteControlAction.ADD_BOOKMARK -> createRemoteBookmark()
      RemoteControlAction.NONE -> Unit
    }
  }

  private fun performRemoteSkipForward(playChime: Boolean = true) {
    player.seekForward()
    if (playChime && component.playbackSettings.remoteSkipChimeEnabled) {
      feedbackPlayer.playTone(RemoteFeedbackTone.SKIP_FORWARD)
    }
  }

  private fun performRemoteSkipBackward(playChime: Boolean = true) {
    player.seekBackward()
    if (playChime && component.playbackSettings.remoteSkipChimeEnabled) {
      feedbackPlayer.playTone(RemoteFeedbackTone.SKIP_BACKWARD)
    }
  }

  private fun createRemoteBookmark(playChime: Boolean = true) {
    serviceScope.launch {
      try {
        val currentUserComponent = userComponentProvider() ?: return@launch
        val currentSession = player.preparedSession
          ?: currentUserComponent.sessionsRepository.getCurrentSession()
        val itemId = currentSession?.libraryItem?.id
        if (itemId != null) {
          val timestamp = player.overallTime.value
          val formattedTime = formatBookmarkTimestamp(timestamp)
          val title = defaultBookmarkTitle(
            chapterTitle = currentSession.chapterAt(timestamp)?.title,
            formattedTimestamp = formattedTime,
          )
          currentUserComponent.bookmarkRepository.createBookmark(
            libraryItemId = itemId,
            timestamp = timestamp,
            title = title,
          )
          if (playChime && component.playbackSettings.remoteBookmarkChimeEnabled) {
            feedbackPlayer.playTone(RemoteFeedbackTone.BOOKMARK_ADDED)
          }
          if (component.playbackSettings.remoteBookmarkVibrateEnabled) {
            feedbackPlayer.vibrateBookmarkConfirmation()
          }
          withContext(Dispatchers.Main) {
            Toast.makeText(
              context,
              context.getString(R.string.bookmark_added_toast, title),
              Toast.LENGTH_SHORT,
            ).show()
          }
        }
      } catch (e: Exception) {
        bark(LogPriority.ERROR, throwable = e) { "Failed to create bookmark from remote action" }
      }
    }
  }

  private fun formatBookmarkTimestamp(timestamp: Duration): String {
    val totalSeconds = timestamp.inWholeSeconds.coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
      "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
      "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
  }

  private fun handleHeadsetPlayPause() {
    bark(LogPriority.INFO) { "MediaSessionCallback.handleHeadsetPlayPause: preparedSession=${player.preparedSession != null}" }
    onEnsureSessionActive()
    if (player.preparedSession != null) {
      player.playPause()
      onEnsureSessionActive()
    } else {
      serviceScope.launch {
        try {
          val currentUserComponent = userComponentProvider() ?: return@launch
          currentUserComponent.sessionsRepository.getCurrentSession()?.let { session ->
            currentUserComponent.playbackSessionManager.startSession(
              libraryItemId = session.libraryItem.id,
              playImmediately = true,
              episodeId = session.episodeId,
            )
            withContext(Dispatchers.Main) {
              onEnsureSessionActive()
            }
          }
        } catch (e: Exception) {
          bark(LogPriority.ERROR, throwable = e) { "Failed to resume playback on headset click" }
        }
      }
    }
  }

  override fun onGetLibraryRoot(
    session: MediaLibrarySession,
    browser: MediaSession.ControllerInfo,
    params: LibraryParams?,
  ): ListenableFuture<LibraryResult<MediaItem>> {
    // Must return an already-completed future: Android Auto's legacy browser path blocks
    // the main thread on this result (see SuspendingMediaLibrarySessionCallback). The root
    // is a static item, so it can be built synchronously.
    return try {
      val currentUserComponent = userComponentProvider()
        ?: return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED))
      Futures.immediateFuture(LibraryResult.ofItem(currentUserComponent.mediaTree.root, params))
    } catch (e: Exception) {
      bark(LogPriority.ERROR, throwable = e) { "onGetLibraryRoot: ${browser.uid}" }
      Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
    }
  }

  override suspend fun onGetChildrenInternal(
    session: MediaLibrarySession,
    browser: MediaSession.ControllerInfo,
    parentId: String,
    page: Int,
    pageSize: Int,
    params: LibraryParams?,
  ): LibraryResult<ImmutableList<MediaItem>> {
    val currentUserComponent = userComponentProvider()
      ?: return LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED)
    val children = currentUserComponent.mediaTree.getChildren(parentId, page, pageSize)
    // An empty page past the first is a valid end-of-pagination signal, not an error.
    if (children.isNotEmpty() || page > 0) {
      return LibraryResult.ofItemList(children, params)
    }
    return LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
  }

  override suspend fun onGetItemInternal(
    session: MediaLibrarySession,
    browser: MediaSession.ControllerInfo,
    mediaId: String,
  ): LibraryResult<MediaItem> {
    val currentUserComponent = userComponentProvider()
      ?: return LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED)
    currentUserComponent.mediaTree.getItem(mediaId)?.let {
      return LibraryResult.ofItem(it, null)
    }
    return LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
  }

  override suspend fun onSearchInternal(
    session: MediaLibrarySession,
    browser: MediaSession.ControllerInfo,
    query: String,
    params: LibraryParams?,
  ): LibraryResult<Void> {
    val currentUserComponent = userComponentProvider()
      ?: return LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED)
    val results = currentUserComponent.mediaTree.search(query)
    session.notifySearchResultChanged(browser, query, results.size, params)
    return LibraryResult.ofVoid()
  }

  override suspend fun onGetSearchResultInternal(
    session: MediaLibrarySession,
    browser: MediaSession.ControllerInfo,
    query: String,
    page: Int,
    pageSize: Int,
    params: LibraryParams?,
  ): LibraryResult<ImmutableList<MediaItem>> {
    val currentUserComponent = userComponentProvider()
      ?: return LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED)
    return currentUserComponent.mediaTree.getSearchResults(query, page, pageSize).let {
      LibraryResult.ofItemList(it, params)
    }
  }

  override suspend fun onAddMediaItemsInternal(
    mediaSession: MediaSession,
    controller: MediaSession.ControllerInfo,
    mediaItems: MutableList<MediaItem>,
  ): MutableList<MediaItem> {
    return super.onAddMediaItemsInternal(mediaSession, controller, mediaItems)
  }

  override fun onSetMediaItems(
    mediaSession: MediaSession,
    controller: MediaSession.ControllerInfo,
    mediaItems: List<MediaItem>,
    startIndex: Int,
    startPositionMs: Long,
  ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
    if (mediaItems.isEmpty()) {
      return serviceScope.future {
        val currentUserComponent = userComponentProvider() ?: error("No active user session")
        currentUserComponent.sessionsRepository.getCurrentSession()?.let { session ->
          currentUserComponent.playbackSessionManager.startSession(
            libraryItemId = session.libraryItem.id,
            playImmediately = true,
            episodeId = session.episodeId,
          )
        }
        error("Deliberately not return here")
      }
    } else if (mediaItems.size == 1) {
      return serviceScope.future {
        val currentUserComponent = userComponentProvider() ?: error("No active user session")
        val item = mediaItems.first()
        val searchQuery = item.requestMetadata.searchQuery?.takeIf { it.isNotBlank() }
        val searchPrefix = if (item.mediaId.startsWith("search:")) {
          item.mediaId.removePrefix("search:").trim().takeIf { it.isNotBlank() }
        } else {
          null
        }
        val query = searchQuery ?: searchPrefix

        if (query != null) {
          bark(LogPriority.INFO) { "MediaSessionCallback: Voice search query received: '$query'" }
          val results = currentUserComponent.mediaTree.search(query)
          val playableItem = results.firstOrNull { it.mediaMetadata.isPlayable == true }
            ?: results.firstOrNull()

          if (playableItem != null) {
            val browseId = BrowseMediaId.decode(playableItem.mediaId)
            currentUserComponent.playbackSessionManager.startSession(
              libraryItemId = browseId.libraryItemId,
              playImmediately = true,
              episodeId = browseId.episodeId,
            )
          } else {
            bark(LogPriority.WARN) { "MediaSessionCallback: No results for voice query '$query', resuming current" }
            currentUserComponent.sessionsRepository.getCurrentSession()?.let { session ->
              currentUserComponent.playbackSessionManager.startSession(
                libraryItemId = session.libraryItem.id,
                playImmediately = true,
                episodeId = session.episodeId,
              )
            }
          }
        } else if (item.mediaId.isBlank() || item.mediaId == "root-campfire" || item.mediaId == "home-campfire") {
          currentUserComponent.sessionsRepository.getCurrentSession()?.let { session ->
            currentUserComponent.playbackSessionManager.startSession(
              libraryItemId = session.libraryItem.id,
              playImmediately = true,
              episodeId = session.episodeId,
            )
          }
        } else {
          // Podcast episode entries from the media tree encode their episode id into the
          // mediaId, so decode it to start the session against the right episode.
          val browseId = BrowseMediaId.decode(item.mediaId)
          currentUserComponent.playbackSessionManager.startSession(
            libraryItemId = browseId.libraryItemId,
            playImmediately = true,
            episodeId = browseId.episodeId,
          )
        }

        // Return an error from this response as we've taken responsibility for starting playback and
        // resolving / setting the media item(s).
        error("Deliberately not return here")
      }
    } else {
      return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
    }
  }

  override suspend fun onSetMediaItemsInternal(
    mediaSession: MediaSession,
    controller: MediaSession.ControllerInfo,
    mediaItems: List<MediaItem>,
    startIndex: Int,
    startPositionMs: Long,
  ): MediaSession.MediaItemsWithStartPosition {
    val currentUserComponent = userComponentProvider() ?: error("No active user session")
    val resolvedItems = mediaItems.flatMap { item ->
      if (item.localConfiguration == null) {
        currentUserComponent.mediaTree.resolveMediaItem(item.mediaId)
      } else {
        listOf(item)
      }
    }

    if (resolvedItems.none { it.localConfiguration == null }) {
      return MediaSession.MediaItemsWithStartPosition(resolvedItems, startIndex, startPositionMs)
    } else {
      error("Media items contain an unplayable item!")
    }
  }

  private fun isTrustedMediaController(
    session: MediaSession,
    controller: MediaSession.ControllerInfo,
  ): Boolean {
    if (controller.uid == Process.myUid() || controller.uid == Process.SYSTEM_UID) return true
    if (controller.isTrusted) return true
    if (
      session.isMediaNotificationController(controller) ||
      session.isAutoController(controller) ||
      session.isAutomotiveController(controller)
    ) {
      return true
    }
    if (controller.packageName in KNOWN_SYSTEM_MEDIA_PACKAGES) {
      return isSystemPackage(controller.packageName)
    }
    return false
  }

  private fun isSystemPackage(packageName: String): Boolean {
    return runCatching {
      val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
      (appInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
    }.getOrDefault(false)
  }

  internal companion object {
    private const val HEADSET_MULTI_CLICK_TIMEOUT_MS = 350L
    private const val MEDIA3_SESSION_SCHEME = "androidx"
    private const val MEDIA3_SESSION_AUTHORITY = "media3.session"
    private val KNOWN_SYSTEM_MEDIA_PACKAGES = setOf(
      "com.google.android.googlequicksearchbox",
      "com.android.bluetooth",
    )

    internal fun isNotificationMediaButtonIntent(
      intentDataScheme: String?,
      intentDataAuthority: String?,
    ): Boolean = intentDataScheme == MEDIA3_SESSION_SCHEME &&
      intentDataAuthority == MEDIA3_SESSION_AUTHORITY
  }
}
