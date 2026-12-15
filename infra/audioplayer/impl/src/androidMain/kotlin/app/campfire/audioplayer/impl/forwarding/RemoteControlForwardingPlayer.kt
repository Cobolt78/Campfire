// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.forwarding

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import app.campfire.audioplayer.impl.shouldPlayRemoteChimeForController
import app.campfire.settings.api.PlaybackSettings
import app.campfire.settings.api.RemoteControlAction

/**
 * A [androidx.media3.common.ForwardingPlayer] that intercepts next/previous media item commands from external controllers
 * (e.g., car stereos with their own package) and redirects them based on the
 * [app.campfire.settings.api.PlaybackSettings.remoteNextPrevSkipsChapters] setting.
 *
 * When [remoteNextPrevSkipsChapters] is true (default), external next/prev commands skip chapters.
 * When false, they seek forward/backward by the configured time instead.
 *
 * Note: Bluetooth is handled separately via onMediaButtonEvent in MediaSessionCallback since Media3
 * routes Bluetooth key events through the app's own package. Media notification and Android Auto
 * always use chapter skip because they have dedicated custom seek buttons in their layout.
 */
@UnstableApi
class RemoteControlForwardingPlayer(
  player: Player,
  private val settings: PlaybackSettings,
  private val appPackageName: String,
) : ForwardingPlayer(player) {

  /**
   * Reference to the MediaSession, set after session creation.
   * Used to identify the source of commands via [androidx.media3.session.MediaSession.controllerForCurrentRequest].
   */
  var session: MediaSession? = null
  var onRemoteSkip: (forward: Boolean) -> Unit = {}
  var onRemoteAddBookmark: () -> Unit = {}
  var onSeekForward: (() -> Unit)? = null
  var onSeekBackward: (() -> Unit)? = null
  internal var isRemoteControllerOverride: (() -> Boolean)? = null

  /**
   * Determines if the current command is from a remote controller.
   *
   * A command is considered "remote" if it comes from a different package (e.g., car stereo).
   *
   * Note: Bluetooth controllers are handled separately via onMediaButtonEvent in
   * MediaSessionCallback, since Media3 routes their events through the app's own package.
   * Media notification and Android Auto are NOT remote because they have custom seek buttons.
   */
  private fun isRemoteController(): Boolean {
    return isRemoteControllerOverride?.invoke() ?: session.isRemoteControllerRequest(appPackageName)
  }

  private inline fun handleRemoteNextCommand(
    nextChapterAction: () -> Unit,
    prevChapterAction: () -> Unit,
  ) {
    if (isRemoteController()) {
      when (settings.nextButtonAction) {
        RemoteControlAction.SKIP_FORWARD_TIME -> seekForward()
        RemoteControlAction.SKIP_BACKWARD_TIME -> seekBack()
        RemoteControlAction.NEXT_CHAPTER -> nextChapterAction()
        RemoteControlAction.PREVIOUS_CHAPTER -> prevChapterAction()
        RemoteControlAction.NONE -> Unit
        RemoteControlAction.ADD_BOOKMARK -> onRemoteAddBookmark()
      }
    } else {
      nextChapterAction()
    }
  }

  private inline fun handleRemotePrevCommand(
    nextChapterAction: () -> Unit,
    prevChapterAction: () -> Unit,
  ) {
    if (isRemoteController()) {
      when (settings.previousButtonAction) {
        RemoteControlAction.SKIP_FORWARD_TIME -> seekForward()
        RemoteControlAction.SKIP_BACKWARD_TIME -> seekBack()
        RemoteControlAction.NEXT_CHAPTER -> nextChapterAction()
        RemoteControlAction.PREVIOUS_CHAPTER -> prevChapterAction()
        RemoteControlAction.NONE -> Unit
        RemoteControlAction.ADD_BOOKMARK -> onRemoteAddBookmark()
      }
    } else {
      prevChapterAction()
    }
  }

  override fun seekForward() {
    onSeekForward?.invoke() ?: super.seekForward()
    if (session.shouldPlayRemoteChime()) {
      onRemoteSkip(true)
    }
  }

  override fun seekBack() {
    onSeekBackward?.invoke() ?: super.seekBack()
    if (session.shouldPlayRemoteChime()) {
      onRemoteSkip(false)
    }
  }

  override fun seekToNextMediaItem() {
    handleRemoteNextCommand(
      nextChapterAction = { super.seekToNextMediaItem() },
      prevChapterAction = { super.seekToPreviousMediaItem() },
    )
  }

  override fun seekToPreviousMediaItem() {
    handleRemotePrevCommand(
      nextChapterAction = { super.seekToNextMediaItem() },
      prevChapterAction = { super.seekToPreviousMediaItem() },
    )
  }

  override fun seekToNext() {
    handleRemoteNextCommand(
      nextChapterAction = { super.seekToNext() },
      prevChapterAction = { super.seekToPrevious() },
    )
  }

  override fun seekToPrevious() {
    handleRemotePrevCommand(
      nextChapterAction = { super.seekToNext() },
      prevChapterAction = { super.seekToPrevious() },
    )
  }
}

@UnstableApi
internal val AUTO_CONTROLLER_PACKAGES = setOf(
  "com.google.android.projection.gearhead",
  "com.google.android.apps.automotive.media",
  "com.android.car.media",
  "com.google.android.carassistant",
)

@UnstableApi
internal fun MediaSession.isAutoController(controller: MediaSession.ControllerInfo): Boolean {
  return isAutoCompanionController(controller) || controller.packageName in AUTO_CONTROLLER_PACKAGES
}

/**
 * Whether the session command currently being dispatched came from a *remote* controller —
 * e.g., Bluetooth device, wired headset, car stereo, or external media button. The media
 * notification and Android Auto are excluded: they have dedicated custom seek buttons in their layout,
 * so their next/prev buttons always perform chapter skips.
 */
@UnstableApi
internal fun MediaSession?.isRemoteControllerRequest(appPackageName: String): Boolean {
  val currentSession = this ?: return false
  val controller = currentSession.controllerForCurrentRequest

  if (controller != null && (
    currentSession.isMediaNotificationController(controller) ||
      currentSession.isAutoController(controller)
    )
  ) {
    return false
  }

  return true
}

/**
 * Whether audio chimes should play for the active MediaSession request (or [controller]).
 * Suppresses chimes for Android Auto and the system media / lock-screen notification.
 */
@UnstableApi
internal fun MediaSession?.shouldPlayRemoteChime(
  controller: MediaSession.ControllerInfo? = this?.controllerForCurrentRequest,
): Boolean {
  val currentSession = this ?: return false
  val activeController = controller ?: return false
  return shouldPlayRemoteChimeForController(
    hasController = true,
    isMediaNotification = currentSession.isMediaNotificationController(activeController),
    isAuto = currentSession.isAutoController(activeController),
  )
}
