// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import app.campfire.audioplayer.impl.forwarding.RemoteControlForwardingPlayer
import app.campfire.settings.api.RemoteControlAction
import app.campfire.settings.test.FakePlaybackSettings
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import java.lang.reflect.Proxy
import kotlin.test.Test

@UnstableApi
class MediaButtonRoutingTest {

  private val settings = FakePlaybackSettings()
  private val calls = mutableListOf<String>()
  private val delegate = RecordingPlayerProxy(calls)
  private var isRemote = true
  private var bookmarkCalls = 0
  private var seekForwardCalls = 0
  private var seekBackwardCalls = 0

  private val player = RemoteControlForwardingPlayer(
    player = delegate.proxy,
    settings = settings,
    appPackageName = "app.campfire.android",
  ).apply {
    isRemoteControllerOverride = { isRemote }
    onRemoteAddBookmark = { bookmarkCalls++ }
    onSeekForward = { seekForwardCalls++ }
    onSeekBackward = { seekBackwardCalls++ }
  }

  @Test
  fun `isNotificationMediaButtonIntent matches only androidx media3 session URIs`() {
    // Media3 DefaultActionFactory / PlaybackPendingIntentBuilder notification PendingIntents
    assertThat(
      MediaSessionCallback.isNotificationMediaButtonIntent(
        intentDataScheme = "androidx",
        intentDataAuthority = "media3.session",
      ),
    ).isTrue()

    // Bluetooth AVRCP (downTime=0, eventTime=0), wired headsets, and manifest MediaButtonReceiver
    assertThat(
      MediaSessionCallback.isNotificationMediaButtonIntent(
        intentDataScheme = null,
        intentDataAuthority = null,
      ),
    ).isFalse()

    assertThat(
      MediaSessionCallback.isNotificationMediaButtonIntent(
        intentDataScheme = "androidx",
        intentDataAuthority = "other",
      ),
    ).isFalse()

    assertThat(
      MediaSessionCallback.isNotificationMediaButtonIntent(
        intentDataScheme = "https",
        intentDataAuthority = "media3.session",
      ),
    ).isFalse()
  }

  @Test
  fun `remote next with SKIP_BACKWARD_TIME calls onSeekBackward`() {
    settings.nextButtonAction = RemoteControlAction.SKIP_BACKWARD_TIME

    player.seekToNext()
    player.seekToNextMediaItem()

    assertThat(seekBackwardCalls).isEqualTo(2)
    assertThat(seekForwardCalls).isEqualTo(0)
    assertThat(calls).isEmpty()
  }

  @Test
  fun `remote next with SKIP_FORWARD_TIME calls onSeekForward`() {
    settings.nextButtonAction = RemoteControlAction.SKIP_FORWARD_TIME

    player.seekToNext()
    player.seekToNextMediaItem()

    assertThat(seekForwardCalls).isEqualTo(2)
    assertThat(seekBackwardCalls).isEqualTo(0)
    assertThat(calls).isEmpty()
  }

  @Test
  fun `remote next with PREVIOUS_CHAPTER delegates to previous chapter`() {
    settings.nextButtonAction = RemoteControlAction.PREVIOUS_CHAPTER

    player.seekToNext()
    player.seekToNextMediaItem()

    assertThat(calls).containsExactly("seekToPrevious", "seekToPreviousMediaItem")
  }

  @Test
  fun `remote previous with NEXT_CHAPTER delegates to next chapter`() {
    settings.previousButtonAction = RemoteControlAction.NEXT_CHAPTER

    player.seekToPrevious()
    player.seekToPreviousMediaItem()

    assertThat(calls).containsExactly("seekToNext", "seekToNextMediaItem")
  }

  @Test
  fun `remote next and previous honor ADD_BOOKMARK and NONE`() {
    settings.nextButtonAction = RemoteControlAction.ADD_BOOKMARK
    settings.previousButtonAction = RemoteControlAction.NONE

    player.seekToNext()
    player.seekToPrevious()

    assertThat(bookmarkCalls).isEqualTo(1)
    assertThat(calls).isEmpty()
    assertThat(seekForwardCalls).isEqualTo(0)
    assertThat(seekBackwardCalls).isEqualTo(0)
  }

  @Test
  fun `non-remote controller always skips chapters regardless of remote actions`() {
    isRemote = false
    settings.nextButtonAction = RemoteControlAction.SKIP_BACKWARD_TIME
    settings.previousButtonAction = RemoteControlAction.NEXT_CHAPTER

    player.seekToNext()
    player.seekToNextMediaItem()
    player.seekToPrevious()
    player.seekToPreviousMediaItem()

    assertThat(calls).containsExactly(
      "seekToNext",
      "seekToNextMediaItem",
      "seekToPrevious",
      "seekToPreviousMediaItem",
    )
    assertThat(seekForwardCalls).isEqualTo(0)
    assertThat(seekBackwardCalls).isEqualTo(0)
    assertThat(bookmarkCalls).isEqualTo(0)
  }

  private class RecordingPlayerProxy(
    private val calls: MutableList<String>,
  ) {
    val proxy: Player = Proxy.newProxyInstance(
      Player::class.java.classLoader,
      arrayOf(Player::class.java),
    ) { _, method, _ ->
      when (method.name) {
        "seekToNext",
        "seekToNextMediaItem",
        "seekToPrevious",
        "seekToPreviousMediaItem",
        "seekForward",
        "seekBack",
        -> {
          calls += method.name
          null
        }
        else -> when (method.returnType) {
          java.lang.Boolean.TYPE -> false
          java.lang.Integer.TYPE -> 0
          java.lang.Long.TYPE -> 0L
          java.lang.Float.TYPE -> 0f
          else -> null
        }
      }
    } as Player
  }
}
