// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_DEVICE_INFO_CHANGED
import androidx.media3.common.Player.EVENT_IS_PLAYING_CHANGED
import androidx.media3.common.Player.EVENT_MEDIA_ITEM_TRANSITION
import androidx.media3.common.Player.EVENT_PLAYBACK_STATE_CHANGED
import androidx.media3.common.Player.EVENT_PLAY_WHEN_READY_CHANGED
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import app.campfire.audioplayer.AudioPlayer
import app.campfire.audioplayer.OnFinishedListener
import app.campfire.audioplayer.PlaybackFailedException
import app.campfire.audioplayer.cast.CastController
import app.campfire.audioplayer.history.PlaybackHistoryRecorder
import app.campfire.audioplayer.impl.chapters.ChapterTimeline
import app.campfire.audioplayer.impl.equalizer.AudioEffectsController
import app.campfire.audioplayer.impl.forwarding.ChapterWindowForwardingPlayer
import app.campfire.audioplayer.impl.forwarding.PlaybackHistoryForwardingPlayer
import app.campfire.audioplayer.impl.forwarding.RemoteControlForwardingPlayer
import app.campfire.audioplayer.impl.mediaitem.MediaItemBuilder
import app.campfire.audioplayer.impl.networking.NetworkAutoResumeController
import app.campfire.audioplayer.impl.sleep.SleepTimerManager
import app.campfire.audioplayer.impl.sleep.VolumeFadeController
import app.campfire.audioplayer.impl.util.AUDIO_TAG
import app.campfire.audioplayer.impl.util.eventAsDebugLog
import app.campfire.audioplayer.impl.util.playbackStateAsDebugLog
import app.campfire.audioplayer.model.AudioOutputDiagnostics
import app.campfire.audioplayer.model.EqualizerState
import app.campfire.audioplayer.model.Metadata
import app.campfire.audioplayer.model.PlaybackTimer
import app.campfire.audioplayer.model.RunningTimer
import app.campfire.audioplayer.model.profileOrNull
import app.campfire.core.audio.EqualizerProfile
import app.campfire.core.extensions.formatHoursAndMinutes
import app.campfire.core.extensions.seconds
import app.campfire.core.logging.Cork
import app.campfire.core.logging.Corked
import app.campfire.core.model.Chapter
import app.campfire.core.model.Session
import app.campfire.core.model.loggableId
import app.campfire.core.toast.GlobalToaster
import app.campfire.core.toast.Toast
import app.campfire.crashreporting.CrashReporter
import app.campfire.infra.audioplayer.impl.R
import app.campfire.network.reachability.NetworkMonitor
import app.campfire.network.reachability.WorkOffline
import app.campfire.settings.api.EqualizerSettings
import app.campfire.settings.api.PlaybackSettings
import dev.zacsweers.metro.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

// The remote cast player surfaces no PlaybackException for receiver-side failures, so dead
// handoffs and vanished receivers are detected by deadline instead (see armCastWatchdog).
private const val CAST_HANDOFF_READY_TIMEOUT_MS = 20_000L
private const val CAST_STALL_TIMEOUT_MS = 30_000L
private const val CAST_FALLBACK_SWAP_TIMEOUT_MS = 5_000L

// Streaming buffer tuning: 5-minute ahead buffer capped at 24 MB RAM, 60s real back-buffer
// for instant offline rewinds, and fast 3s recovery after a rebuffer.
private const val STREAM_MIN_BUFFER_MS = 60_000
private const val STREAM_MAX_BUFFER_MS = 300_000
private const val STREAM_PLAYBACK_BUFFER_MS = 2_000
private const val STREAM_REBUFFER_MS = 3_000
private const val STREAM_BACK_BUFFER_MS = 60_000
private const val STREAM_MAX_BUFFER_BYTES = 24 * 1024 * 1024

@OptIn(UnstableApi::class)
class ExoPlayerAudioPlayer(
  private val context: Context,
  private val settings: PlaybackSettings,
  private val equalizerSettings: EqualizerSettings,
  private val sleepTimerManagerFactory: SleepTimerManager.Factory,
  private val playbackHistoryRecorder: PlaybackHistoryRecorder,
  private val castController: CastController,
  private val mediaSourceFactory: MediaSource.Factory = DefaultMediaSourceFactory(context),
  private val remotePlayerFactory: RemotePlayerFactory = RemotePlayerFactory.NoOp,
  private val streamingCacheEvictor: StreamingCacheEvictor = StreamingCacheEvictor { },
  private val networkMonitor: NetworkMonitor? = null,
  private val workOffline: WorkOffline? = null,
) : AudioPlayer, Player.Listener, Cork {

  override val tag: String = AUDIO_TAG
  override val enabled: Boolean = true

  // Re-enable to emit verbose logging around Player.Listener events for
  // debugging.
  private val eventLogger = Corked("Player.Listener.Event", enabled = false)

  @Inject
  class Factory(
    private val settings: PlaybackSettings,
    private val equalizerSettings: EqualizerSettings,
    private val mediaSourceFactory: MediaSource.Factory,
    private val sleepTimerManagerFactory: SleepTimerManager.Factory,
    private val playbackHistoryRecorder: PlaybackHistoryRecorder,
    private val castController: CastController,
    private val streamingCacheEvictor: StreamingCacheEvictor,
    private val networkMonitor: NetworkMonitor,
    private val workOffline: WorkOffline,
    // Defaults to NoOp when the optional :infra:audioplayer:cast module isn't in this build.
    private val remotePlayerFactory: RemotePlayerFactory = RemotePlayerFactory.NoOp,
  ) {

    fun create(context: Context): ExoPlayerAudioPlayer {
      return ExoPlayerAudioPlayer(
        context = context,
        settings = settings,
        equalizerSettings = equalizerSettings,
        mediaSourceFactory = mediaSourceFactory,
        playbackHistoryRecorder = playbackHistoryRecorder,
        sleepTimerManagerFactory = sleepTimerManagerFactory,
        castController = castController,
        remotePlayerFactory = remotePlayerFactory,
        streamingCacheEvictor = streamingCacheEvictor,
        networkMonitor = networkMonitor,
        workOffline = workOffline,
      )
    }
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private val networkAutoResume = NetworkAutoResumeController(
    scope = scope,
    networkMonitor = networkMonitor,
    isWorkingOffline = { workOffline?.isOffline() == true },
    onResume = ::attemptAutoResumeAfterNetworkError,
  )

  private val exoPlayer = ExoPlayer.Builder(context)
    .setRenderersFactory(CampfireRenderersFactory(context))
    .setSeekForwardIncrementMs(settings.forwardTimeMs)
    .setSeekBackIncrementMs(settings.backwardTimeMs)
    .setHandleAudioBecomingNoisy(true)
    .setAudioAttributes(
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .setUsage(C.USAGE_MEDIA)
        .build(),
      true,
    )
    .setLoadControl(
      DefaultLoadControl.Builder()
        .setBufferDurationsMs(
          STREAM_MIN_BUFFER_MS,
          STREAM_MAX_BUFFER_MS,
          STREAM_PLAYBACK_BUFFER_MS,
          STREAM_REBUFFER_MS,
        )
        .setTargetBufferBytes(STREAM_MAX_BUFFER_BYTES)
        .setPrioritizeTimeOverSizeThresholds(false)
        .setBackBuffer(
          STREAM_BACK_BUFFER_MS,
          /* retainBackBufferFromKeyframe = */ false,
        )
        .build(),
    )
    .setBandwidthMeter(
      DefaultBandwidthMeter.Builder(context)
        .build(),
    )
    .setMediaSourceFactory(mediaSourceFactory)
    .build()
    .also { AudioPlayerDebugHooks.Holder.hooks.onExoPlayerCreated(it) }

  private val audioOffload = AudioOffloadController(context, exoPlayer)

  override val audioOutputDiagnostics: StateFlow<AudioOutputDiagnostics?> = audioOffload.diagnostics

  init {
    scope.launch {
      settings.observeAudioOffloadEnabled().collect { audioOffload.setSettingEnabled(it) }
    }
    // Follow skip-time changes made while this player is alive, not just the values at creation
    scope.launch {
      settings.observeForwardTimeMs().collect { exoPlayer.setSeekForwardIncrementMs(it) }
    }
    scope.launch {
      settings.observeBackwardTimeMs().collect { exoPlayer.setSeekBackIncrementMs(it) }
    }
    scope.launch {
      settings.observeMp3IndexSeeking().drop(1).collect {
        val session = preparedSession ?: return@collect
        val listener = finishedListener ?: return@collect
        val wasPlaying = player.isPlaying
        val currentPos = overallTime.value
        prepare(
          session = session,
          playImmediately = false,
          chapterId = null,
          onFinished = listener,
        )
        seekTo(currentPos, play = wasPlaying)
      }
    }
  }

  private val remotePlayer: Player? = remotePlayerFactory.create(context, exoPlayer)

  /**
   * A proxy accessor for the correct player client. All listener and access goes through the
   * [remotePlayer] (a CastPlayer when the cast module is present) which configures the
   * [exoPlayer] as the local player to use when a MediaRoute is not directed at remote
   * playback.
   */
  internal val internalPlayer: Player = (remotePlayer ?: exoPlayer).apply {
    addListener(this@ExoPlayerAudioPlayer)
  }

  /**
   * A wrapped version of the player that intercepts and records playback commands
   * for the user. Used directly by the in-app player UI.
   */
  private val playbackHistoryForwardingPlayer = PlaybackHistoryForwardingPlayer(
    player = internalPlayer,
    playbackSettings = settings,
    recorder = playbackHistoryRecorder,
    session = { preparedSession },
  )

  internal val player: Player get() = playbackHistoryForwardingPlayer

  /**
   * A wrapped version of the player that intercepts next/previous commands based on user settings.
   * This is used for MediaSession so remote control commands can seek instead of skipping chapters.
   */
  private val remoteControlForwardingPlayer = RemoteControlForwardingPlayer(
    player = playbackHistoryForwardingPlayer,
    settings = settings,
    appPackageName = context.packageName,
  ).apply {
    onSeekForward = { seekForward() }
    onSeekBackward = { seekBackward() }
  }

  /**
   * The player handed to the MediaSession. On top of the forwarding chain it projects
   * coarse single-item (HLS or single-file) playback as a virtual chapter playlist, so controller
   * consumers (media notification, Android Auto, external controllers) get the same
   * chapter-granular scrubber, titles, and next/prev semantics as the in-app UI.
   * Transparent for every other queue shape. In-app code keeps using [player] — its
   * positions and seeks are absolute.
   */
  internal val sessionPlayer: ChapterWindowForwardingPlayer = ChapterWindowForwardingPlayer(
    player = remoteControlForwardingPlayer,
    settings = settings,
    appPackageName = context.packageName,
    host = object : ChapterWindowForwardingPlayer.Host {
      override fun activeChapters(): List<Chapter>? = chapterTimeline
        ?.takeIf { queueShape == QueueShape.SINGLE && it.hasChapters }
        ?.chapters

      override fun seekToAbsolute(target: Duration) = seekTo(target, play = false)

      override fun skipToNextChapter() = skipToNext()

      override fun skipToPreviousChapter() = skipToPrevious()

      override fun seekForward() = this@ExoPlayerAudioPlayer.seekForward()

      override fun seekBackward() = this@ExoPlayerAudioPlayer.seekBackward()

      override fun remainingFormatted(): String = remainingBookTimeFormatted()
      override fun elapsedFormatted(): String = elapsedBookTimeFormatted()
      override fun bookTitle(): String = preparedSession?.libraryItem?.media?.metadata?.title.orEmpty()
      override fun authorName(): String = (preparedSession?.libraryItem?.media?.metadata?.authorName
        ?: preparedSession?.libraryItem?.media?.metadata?.author).orEmpty()
    },
  )

  /**
   * Binds the MediaSession to the forwarding players so they can identify the source of
   * commands (remote controllers vs. notification/Auto) and apply user settings.
   *
   * Must be called after the MediaSession is created.
   */
  internal fun bindSession(session: androidx.media3.session.MediaSession) {
    remoteControlForwardingPlayer.session = session
    sessionPlayer.session = session
  }

  internal fun setRemoteFeedbackHandlers(
    onRemoteSkip: (forward: Boolean) -> Unit,
    onRemoteAddBookmark: () -> Unit,
  ) {
    remoteControlForwardingPlayer.onRemoteSkip = onRemoteSkip
    remoteControlForwardingPlayer.onRemoteAddBookmark = onRemoteAddBookmark
    sessionPlayer.onRemoteSkip = onRemoteSkip
    sessionPlayer.onRemoteAddBookmark = onRemoteAddBookmark
  }

  private var progressJob: Job? = null
  private var fadeJob: Job? = null
  private var isRemotePlayback = false
  private var castWatchdogJob: Job? = null
  private var chapterTimeline: ChapterTimeline? = null
  private var lastBoundaryCheckTime: Duration? = null
  private var singleItemQueue = false
  private var hlsQueueActive = false
  private var hlsFallbackAttempted = false
  private var isPreparing = false

  // Not reset by prepare(), which the recovery itself calls: one eviction per item, so a file
  // that's genuinely damaged on the server fails normally instead of re-downloading in a loop
  private var cacheRecoveryItemId: String? = null

  /**
   * How the current queue's media items map onto the book:
   * - [QueueShape.CHAPTERS] — one (possibly clipped) item per chapter; item boundaries ARE
   *   chapter boundaries, so player-native transitions/seeks carry chapter semantics.
   * - [QueueShape.TRACKS] — one item per whole file (remote/Cast: receivers don't honor
   *   clipping); chapter semantics are re-derived from the absolute position.
   * - [QueueShape.SINGLE] — one item spanning the whole book (an HLS stream, or a single audio
   *   file segmented by chapters, played unclipped to keep chapter transitions gapless); every position is
   *   already absolute.
   * Cast takes precedence: handing off mid-HLS rebuilds the queue per-track.
   */
  private val queueShape: QueueShape
    get() = when {
      isRemotePlayback -> QueueShape.TRACKS
      singleItemQueue -> QueueShape.SINGLE
      else -> QueueShape.CHAPTERS
    }

  private enum class QueueShape { CHAPTERS, TRACKS, SINGLE }

  override var preparedSession: Session? = null
  private var finishedListener: OnFinishedListener? = null

  override val state = MutableStateFlow(AudioPlayer.State.Disabled)
  private val _sessionState = MutableStateFlow(AudioPlayer.SessionState(null, AudioPlayer.State.Disabled))
  override val sessionState: StateFlow<AudioPlayer.SessionState> = _sessionState

  private val _error = MutableStateFlow<Throwable?>(null)
  override val error: StateFlow<Throwable?> = _error
  override val overallTime = MutableStateFlow(0.seconds)
  private val _sessionOverallTime = MutableStateFlow(AudioPlayer.SessionTime(null, 0.seconds))
  override val sessionOverallTime: StateFlow<AudioPlayer.SessionTime> = _sessionOverallTime

  private fun publishState(newState: AudioPlayer.State, session: Session? = preparedSession) {
    _sessionState.value = AudioPlayer.SessionState(session, newState)
    state.value = newState
  }

  private fun publishOverallTime(newTime: Duration, session: Session? = preparedSession) {
    _sessionOverallTime.value = AudioPlayer.SessionTime(session?.libraryItem?.id, newTime)
    overallTime.value = newTime
  }
  override val currentTime = MutableStateFlow(0.seconds)
  override val currentDuration = MutableStateFlow(0.seconds)
  override val currentMetadata = MutableStateFlow(Metadata())
  override val playbackSpeed = MutableStateFlow(settings.playbackSpeed)

  private val audioEffects = AudioEffectsController()
  override val equalizer = MutableStateFlow<EqualizerState>(
    EqualizerState.Available(equalizerSettings.equalizerProfile),
  )

  private val currentEqualizerProfile: EqualizerProfile
    get() = equalizer.value.profileOrNull ?: equalizerSettings.equalizerProfile

  init {
    // Audio effects bind to the local audio session id, which only the underlying ExoPlayer
    // reports — the cast composite player doesn't forward audio-sink callbacks.
    exoPlayer.addListener(
      object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
          if (audioSessionId == C.AUDIO_SESSION_ID_UNSET) {
            audioEffects.release()
          } else {
            audioOffload.runWhenDecoded { audioEffects.attach(audioSessionId, currentEqualizerProfile) }
          }
        }
      },
    )
    if (exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
      audioEffects.attach(exoPlayer.audioSessionId, currentEqualizerProfile)
    }
  }

  private val sleepTimerManager = sleepTimerManagerFactory.create(this)

  override val runningTimer: StateFlow<RunningTimer?>
    get() = sleepTimerManager.runningTimer

  override suspend fun prepare(
    session: Session,
    playImmediately: Boolean,
    chapterId: Int?,
    onFinished: OnFinishedListener,
  ) = withContext(Dispatchers.Main) {
    preparedSession = session
    chapterTimeline = ChapterTimeline(session)
    lastBoundaryCheckTime = null
    singleItemQueue = MediaItemBuilder.isSingleItemQueue(session)
    hlsQueueActive = session.episode == null && session.hlsStreamUrl != null
    hlsFallbackAttempted = false
    finishedListener = onFinished
    playbackSpeed.value = settings.playbackSpeedFor(session.libraryItem.id)
    updateEqualizer(equalizerSettings.equalizerProfileFor(session.libraryItem.id))
    networkAutoResume.reset()
    _error.value = null
    publishState(AudioPlayer.State.Initializing, session)

    val mediaItems = MediaItemBuilder.build(session, playbackSpeed.value).asPlatformMediaItems(context)

    ibark {
      """
        Prepare Session(
          itemId = ${session.libraryItem.id.loggableId},
          playMethod = ${session.playMethod},
          mediaPlayer = ${session.mediaPlayer},
          currentTime = ${session.currentTime},
          chapterId = $chapterId,
          episodeId = ${session.episodeId},
        )
      """.trimIndent()
    }

    val podcastEpisode = session.episode

    player.run {
      isPreparing = true
      try {
        // Set the media list
        setMediaItems(mediaItems, true)

        // Set the playback speed and pitch
        val effectivePitch = if (currentEqualizerProfile.enabled) currentEqualizerProfile.pitchFactor else 1.0f
        setPlaybackParameters(PlaybackParameters(playbackSpeed.value, effectivePitch))

        // Seek the media player
        if (podcastEpisode != null) {
          // Podcast episodes are a single MediaItem at index 0; chapter/track logic
          // doesn't apply. Seek to the resume position within the episode if any.
          val resumeMs = session.currentTime
            .takeIf { it.isFinite() && it > 0.seconds }
            ?.inWholeMilliseconds
            ?: 0L
          seekTo(0, resumeMs)
          currentTime.value = resumeMs.milliseconds
          currentDuration.value = podcastEpisode.duration
          currentMetadata.value = Metadata(
            title = podcastEpisode.title,
            artworkUri = session.libraryItem.media.coverImageUrl,
          )
          publishOverallTime(resumeMs.milliseconds, session)
        } else if (singleItemQueue) {
          // Single stream item: every position is absolute, so both an explicit chapter and
          // a resume point reduce to one absolute seek on item 0.
          val resume = when {
            chapterId != null ->
              session.libraryItem.media.chapters.find { it.id == chapterId }?.start?.seconds
                ?: session.currentTime
            else -> session.currentTime
          }.takeIf { it.isFinite() && it > 0.seconds } ?: 0.seconds

          seekTo(0, resume.inWholeMilliseconds)
          publishOverallTime(resume, session)
          lastBoundaryCheckTime = resume

          val progress = chapterTimeline?.progressAt(resume)
          if (progress != null) {
            currentTime.value = progress.position
            currentDuration.value = progress.duration
            currentMetadata.value = Metadata(
              title = progress.chapter.title,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
          } else {
            currentTime.value = resume
            currentDuration.value = session.duration
            currentMetadata.value = Metadata(
              title = session.libraryItem.media.metadata.title,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
          }
        } else if (chapterId != null) {
          if (session.libraryItem.media.chapters.isNotEmpty()) {
            // If the Chapter Id is passed explicitly then we can take that intention as
            // starting playback directly at that chapter
            val chapter = session.libraryItem.media.chapters.find { it.id == chapterId }
              ?: error("Unable to find chapter to start")

            val overallProgressOfChapterMs = session.libraryItem.media.chapters.fold(0L) { acc, c ->
              if (c.id < chapterId) {
                acc + c.duration.inWholeMilliseconds
              } else {
                acc
              }
            }

            seekTo(chapterId)
            currentTime.value = 0.seconds
            currentDuration.value = chapter.duration
            currentMetadata.value = Metadata(
              title = chapter.title,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
            publishOverallTime(overallProgressOfChapterMs.milliseconds, session)
          } else if (session.libraryItem.media.tracks.isNotEmpty()) {
            // If the Chapter Id is passed explicitly then we can take that intention as
            // starting playback directly at that chapter
            val track = session.libraryItem.media.tracks.find { it.index == chapterId }
              ?: error("Unable to find audio track to start")

            seekTo(chapterId)
            currentTime.value = 0.seconds
            currentDuration.value = track.duration.seconds
            currentMetadata.value = Metadata(
              title = track.taggedTitle,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
            publishOverallTime(track.startOffset.seconds, session)
          } else {
            CrashReporter.record(
              InvalidPlaybackSessionException(
                session,
                "Chapter/Track Prepare Failed: No Chapters / Tracks",
              ),
            )
          }
        } else if (session.currentTime.isFinite() && session.currentTime > 0.seconds) {
          val chapter = session.chapter
          val track = session.audioTrack
          if (chapter != null) {
            val progressInChapterMs = (session.currentTime - chapter.start.seconds)
              .inWholeMilliseconds.coerceAtLeast(0L)
            seekTo(chapter.id, progressInChapterMs)

            // Hydrate the current states so the UI reflects appropriately
            currentTime.value = progressInChapterMs.milliseconds
            currentDuration.value = chapter.duration
            currentMetadata.value = Metadata(
              title = chapter.title,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
            publishOverallTime(session.currentTime, session)
          } else if (track != null) {
            val progressInTrackMs = (session.currentTime - track.startOffset.seconds)
              .inWholeMilliseconds.coerceAtLeast(0L)
            // AudioTrack indexes start at 1
            seekTo(track.index - 1, progressInTrackMs)

            // Hydrate the current states so the UI reflects appropriately
            currentTime.value = progressInTrackMs.milliseconds
            currentDuration.value = track.duration.seconds
            currentMetadata.value = Metadata(
              title = track.taggedTitle,
              artworkUri = session.libraryItem.media.coverImageUrl,
            )
            publishOverallTime(session.currentTime, session)
          } else {
            CrashReporter.record(
              InvalidPlaybackSessionException(
                session,
                "Session Time is > 0, unable to find chapter/track info",
              ),
            )
          }
        } else {
          currentTime.value = 0.seconds
          publishOverallTime(0.seconds, session)
        }
      } finally {
        isPreparing = false
      }

      if (playImmediately) {
        // Potentially trigger the auto sleep timer
        sleepTimerManager.onSessionStart()
      }

      // Set when to play, and prepare
      playWhenReady = playImmediately
      prepare()
      updatePlaylistMetadata()
    }
  }

  override fun release() {
    networkAutoResume.reset()
    sleepTimerManager.release()
    publishState(AudioPlayer.State.Disabled, session = preparedSession)
    preparedSession = null
    finishedListener = null
    audioEffects.release()
    scope.cancel()
  }

  override fun pause() {
    networkAutoResume.disarm()
    player.pause()
  }

  override fun fadeToPause(duration: Duration, tickRate: Long): Job {
    fadeJob?.cancel()
    audioOffload.setFadeActive(true)

    // Nothing else attenuates output here — there is no app-level volume on this platform, so
    // the fade's multiplier is the whole gain and it releases back to unity on its own.
    return VolumeFadeController.fade(
      scope = scope,
      duration = duration,
      tickRate = tickRate,
      setFade = { player.volume = it },
      onPause = { player.pause() },
    ).also { job ->
      fadeJob = job
      job.invokeOnCompletion {
        if (fadeJob === job) {
          audioOffload.setFadeActive(false)
        }
      }
    }
  }

  val isPlaying: Boolean
    get() = player.isPlaying

  override fun playPause() {
    if (player.isPlaying) {
      player.pause()
    } else {
      // Potentially trigger the auto sleep timer
      sleepTimerManager.onSessionStart()
      networkAutoResume.reset()

      if (player.playbackState == Player.STATE_IDLE && preparedSession != null) {
        _error.value = null
        player.prepare()
      }
      player.play()
    }
  }

  override fun stop() {
    networkAutoResume.reset()
    _error.value = null
    sleepTimerManager.release()
    publishState(AudioPlayer.State.Disabled, session = preparedSession)
    preparedSession = null
    chapterTimeline = null
    lastBoundaryCheckTime = null
    singleItemQueue = false
    hlsQueueActive = false
    hlsFallbackAttempted = false
    cacheRecoveryItemId = null
    finishedListener = null
    player.stop()
  }

  override fun seekTo(itemIndex: Int) {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (queueShape != QueueShape.CHAPTERS) {
      val absolute = chapterTimeline?.startOfLocalQueueIndex(itemIndex)
      if (absolute != null) {
        coarseSeekTo(absolute, play = true)
        return
      }
    }
    lastBoundaryCheckTime = null
    player.seekToDefaultPosition(itemIndex)
    player.play()
  }

  override fun seekTo(progress: Float) {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (queueShape != QueueShape.CHAPTERS) {
      val chapter = chapterTimeline?.chapterAt(overallTime.value)
      if (chapter != null) {
        coarseSeekTo(chapter.start.seconds + chapter.duration * progress.toDouble(), play = false)
        currentTime.value = chapter.duration * progress.toDouble()
        return
      }
    }
    val positionMs = (progress * player.duration).toLong()
    player.seekTo(positionMs)
    currentTime.value = positionMs.milliseconds
  }

  override fun seekTo(timestamp: Duration) {
    seekTo(timestamp, play = true)
  }

  override fun seekTo(timestamp: Duration, play: Boolean) {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (queueShape != QueueShape.CHAPTERS) {
      coarseSeekTo(timestamp, play)
      return
    }
    val timestampInMillis = timestamp.inWholeMilliseconds.coerceAtLeast(0L)
    var mediaItemOffsetMs = 0L
    val lastIndex = player.mediaItemCount - 1

    for (index in 0 until player.mediaItemCount) {
      val mediaItem = player.getMediaItemAt(index)
      val mediaItemDuration = mediaItem.mediaMetadata.durationMs ?: error("Media Metadata Corrupted")
      val mediaItemEnd = mediaItemOffsetMs + mediaItemDuration
      if (timestampInMillis in mediaItemOffsetMs until mediaItemEnd || index == lastIndex) {
        val progressInMediaItem = (timestampInMillis - mediaItemOffsetMs).coerceIn(0L, mediaItemDuration)
        player.seekTo(index, progressInMediaItem)
        currentTime.value = progressInMediaItem.milliseconds
        publishOverallTime((mediaItemOffsetMs + progressInMediaItem).milliseconds)
        lastBoundaryCheckTime = overallTime.value
        if (play) {
          player.play()
        }
        return
      }
      mediaItemOffsetMs = mediaItemEnd
    }
  }

  override fun skipToNext() {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (queueShape != QueueShape.CHAPTERS) {
      // Coarse queues (per-track, single stream/file) don't transition on chapters; skip by
      // chapter on the absolute timeline instead
      val target = chapterTimeline?.nextChapterStart(overallTime.value)
      if (target != null) {
        coarseSeekTo(target, play = false)
        return
      }
    }
    lastBoundaryCheckTime = null
    player.seekToNextMediaItem()
  }

  override fun skipToPrevious() {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (queueShape != QueueShape.CHAPTERS) {
      val target = chapterTimeline?.previousChapterTarget(overallTime.value, settings.trackResetThreshold)
      if (target != null) {
        coarseSeekTo(target, play = false)
        return
      }
    }
    lastBoundaryCheckTime = null
    if (player.currentPosition.milliseconds > settings.trackResetThreshold) {
      player.seekToDefaultPosition()
      player.play()
    } else {
      player.seekToPreviousMediaItem()
    }
  }

  override fun seekForward() {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (player.mediaItemCount <= 0) {
      player.seekForward()
      return
    }
    val currentIndex = player.currentMediaItemIndex
    val currentDuration = itemDurationMs(currentIndex)
    if (currentDuration <= 0L) {
      player.seekForward()
      lastBoundaryCheckTime = null
      return
    }
    val target = resolveForwardSkipTarget(
      startItemIndex = currentIndex,
      startPositionMs = player.currentPosition,
      incrementMs = player.seekForwardIncrement,
      itemCount = player.mediaItemCount,
      itemDurationMs = ::itemDurationMs,
    )
    if (target.itemIndex == currentIndex) {
      player.seekTo(target.positionMs)
    } else {
      player.seekTo(target.itemIndex, target.positionMs)
    }
    refreshProgress(player)
    lastBoundaryCheckTime = overallTime.value
  }

  override fun seekBackward() {
    settings.pendingResumeRewind = null
    sleepTimerManager.suppressShakeFor(1_500L)
    if (player.mediaItemCount <= 0) {
      player.seekBack()
      return
    }
    val currentIndex = player.currentMediaItemIndex
    val target = resolveBackwardSkipTarget(
      startItemIndex = currentIndex,
      startPositionMs = player.currentPosition,
      incrementMs = player.seekBackIncrement,
      itemCount = player.mediaItemCount,
      itemDurationMs = ::itemDurationMs,
    )
    if (target.itemIndex == currentIndex) {
      player.seekTo(target.positionMs)
    } else {
      player.seekTo(target.itemIndex, target.positionMs)
    }
    refreshProgress(player)
    lastBoundaryCheckTime = overallTime.value
  }

  private fun itemDurationMs(index: Int): Long {
    if (index !in 0 until player.mediaItemCount) return 0L
    val metadataDuration = player.getMediaItemAt(index).mediaMetadata.durationMs
    if (metadataDuration != null && metadataDuration > 0L) return metadataDuration
    if (index == player.currentMediaItemIndex) {
      val currentDuration = player.duration
      if (currentDuration != C.TIME_UNSET && currentDuration > 0L) return currentDuration
    }
    return 0L
  }

  override fun setPlaybackSpeed(speed: Float) {
    playbackSpeed.value = speed
    settings.setPlaybackSpeedFor(preparedSession?.libraryItem?.id, speed)
    val effectivePitch = if (currentEqualizerProfile.enabled) currentEqualizerProfile.pitchFactor else 1.0f
    player.setPlaybackParameters(PlaybackParameters(speed, effectivePitch))
    updatePlaylistMetadata()
  }

  override fun setEqualizer(profile: EqualizerProfile) {
    equalizerSettings.setEqualizerProfileFor(preparedSession?.libraryItem?.id, profile)
    updateEqualizer(profile)
  }

  /**
   * Publishes [profile] as the current equalizer state and pushes it to the audio effects
   * when audio is rendered locally. While casting the receiver renders the audio, so effects
   * cannot apply and the state is surfaced as [EqualizerState.Unavailable].
   */
  private fun updateEqualizer(profile: EqualizerProfile) {
    // The equalizer's effects can't process offloaded audio, so offload is off while it's on
    audioOffload.setEqualizerEnabled(profile.enabled)
    if (isRemotePlayback) {
      equalizer.value = EqualizerState.Unavailable(profile)
    } else {
      equalizer.value = EqualizerState.Available(profile)
      val effectivePitch = if (profile.enabled) profile.pitchFactor else 1.0f
      audioOffload.runWhenDecoded {
        audioEffects.apply(profile)
        player.setPlaybackParameters(PlaybackParameters(playbackSpeed.value, effectivePitch))
      }
    }
  }

  override fun setTimer(timer: PlaybackTimer) {
    sleepTimerManager.setTimer(timer)
  }

  override fun adjustTimer(deltaMillis: Long) {
    sleepTimerManager.adjustTimer(deltaMillis)
  }

  override fun clearTimer() {
    sleepTimerManager.clearTimer()
  }

  /*
   * Player Listener Callbacks
   */

  override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
    if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_LOCAL) {
      dbark { "onDeviceInfoChanged: Local Player" }
      isRemotePlayback = false
      updateEqualizer(currentEqualizerProfile)
      armCastWatchdog(null)
      updateProgress(player)
    } else if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE) {
      dbark { "onDeviceInfoChanged: Remote Player" }
      if (!isRemotePlayback) {
        isRemotePlayback = true
        updateEqualizer(currentEqualizerProfile)
        // The remote player surfaces no PlaybackException for receiver-side failures
        // (unreachable/unauthorized media, dead receiver) — a handoff that never reaches
        // READY is the only signal, so give it a deadline.
        armCastWatchdog(CAST_HANDOFF_READY_TIMEOUT_MS)
        updateProgress(player)
      }
    }
  }

  /**
   * (Re)arms the dead-cast watchdog with [timeoutMs], or cancels it when null. If the deadline
   * elapses before READY is observed, the cast session is ended and playback falls back to the
   * local player, paused at the last known position.
   */
  private fun armCastWatchdog(timeoutMs: Long?) {
    castWatchdogJob?.cancel()
    castWatchdogJob = if (timeoutMs == null) {
      null
    } else {
      scope.launch {
        delay(timeoutMs)
        onCastPlaybackDead()
      }
    }
  }

  private suspend fun onCastPlaybackDead() {
    wbark { "Cast playback failed to reach READY in time; falling back to local playback" }
    val resumeTime = overallTime.value
    castController.disconnect()

    // The composite CastPlayer swaps back to the local player when the session ends
    withTimeoutOrNull(CAST_FALLBACK_SWAP_TIMEOUT_MS) {
      while (player.deviceInfo.playbackType != DeviceInfo.PLAYBACK_TYPE_LOCAL) {
        delay(100)
      }
    }
    // Sync from actual state rather than the listener event, which may not have landed yet —
    // the seek below must use local (chapter-queue) semantics
    isRemotePlayback = player.deviceInfo.playbackType != DeviceInfo.PLAYBACK_TYPE_LOCAL

    player.pause()
    seekTo(resumeTime, play = false)
    GlobalToaster.show(
      context.getString(R.string.cast_failed_resumed_locally),
      Toast.Duration.LONG,
    )
  }

  private fun attemptAutoResumeAfterNetworkError() {
    if (preparedSession == null || isRemotePlayback || workOffline?.isOffline() == true) return
    val currentError = _error.value as? PlaybackFailedException ?: return
    if (currentError.kind != PlaybackFailedException.Kind.Network) return
    ibark { "Network restored; auto-resuming streaming playback" }
    _error.value = null
    if (player.playbackState == Player.STATE_IDLE) {
      player.prepare()
    }
    player.play()
  }

  override fun onPlayerError(error: PlaybackException) {
    ebark { "Playback error: errorCode=${error.errorCode} message=${error.message}" }
    CrashReporter.record(error)

    // An HLS stream that dies (server restarted, ffmpeg reset, playlist gone) is recoverable:
    // the same session can always direct-play its tracks. One attempt only — if the rebuilt
    // direct queue also fails, the error surfaces normally.
    val session = preparedSession
    if (hlsQueueActive && !isRemotePlayback && !hlsFallbackAttempted && session != null) {
      hlsFallbackAttempted = true
      wbark { "HLS stream failed (errorCode=${error.errorCode}); rebuilding as direct play" }
      val resumeTime = overallTime.value
      val wasPlaying = player.playWhenReady
      val listener = finishedListener ?: { }
      scope.launch {
        prepare(
          session = session.copy(hlsStreamUrl = null, currentTime = resumeTime),
          playImmediately = wasPlaying,
          chapterId = null,
          onFinished = listener,
        )
        GlobalToaster.show(
          context.getString(R.string.hls_failed_switched_to_direct),
          Toast.Duration.LONG,
        )
      }
      return
    }

    // Before TruncationGuardHttpDataSource, a stream cut off mid-transfer was cached with the
    // truncated length as the file's length, failing every later play of that track until the
    // cache was cleared. Drop the session's streamed entries and replay once.
    if (
      !isRemotePlayback &&
      session != null &&
      cacheRecoveryItemId != session.libraryItem.id &&
      error.mayBeCorruptCache()
    ) {
      cacheRecoveryItemId = session.libraryItem.id
      wbark { "Stream unreadable (errorCode=${error.errorCode}); evicting cached media and retrying" }
      val cacheKeys = (0 until exoPlayer.mediaItemCount).mapNotNullTo(mutableSetOf()) { index ->
        exoPlayer.getMediaItemAt(index).localConfiguration
          ?.let { it.customCacheKey ?: it.uri.toString() }
      }
      val resumeTime = overallTime.value
      val wasPlaying = player.playWhenReady
      val listener = finishedListener ?: { }
      scope.launch {
        withContext(Dispatchers.IO) { streamingCacheEvictor.evict(cacheKeys) }
        prepare(
          session = session.copy(currentTime = resumeTime),
          playImmediately = wasPlaying,
          chapterId = null,
          onFinished = listener,
        )
      }
      return
    }

    val failure = error.asPlaybackFailure()
    _error.value = failure
    if (
      failure.kind == PlaybackFailedException.Kind.Network &&
      !isRemotePlayback &&
      preparedSession != null &&
      player.playWhenReady &&
      workOffline?.isOffline() != true
    ) {
      networkAutoResume.arm()
    }
  }

  override fun onPlaybackStateChanged(playbackState: Int) {
    if (isRemotePlayback) {
      when (playbackState) {
        // Receiver is healthy; a later stall (powered off, network drop) re-arms below
        Player.STATE_READY -> armCastWatchdog(null)
        // A receiver that vanishes mid-playback leaves the player buffering forever
        // (androidx/media #2182), so bound it
        Player.STATE_BUFFERING -> armCastWatchdog(CAST_STALL_TIMEOUT_MS)
        else -> Unit
      }
    }

    if (playbackState == Player.STATE_READY) {
      _error.value = null
      networkAutoResume.onPlaybackRecovered()
    }

    if (playbackState == Player.STATE_ENDED) {
      dbark { "Playback has ended! Mark the item as finished" }
      val finishedItemId = preparedSession?.libraryItem?.id
      val listener = finishedListener
      if (finishedItemId != null && listener != null) {
        scope.launch {
          listener(finishedItemId)
        }
      }
    } else if (
      playbackState == Player.STATE_READY &&
      player.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
    ) {
      // Ensure that our remote cast player has up-to-date playback speed set
      // See: https://github.com/androidx/media/issues/889
      player.setPlaybackSpeed(playbackSpeed.value)
    }
  }

  override fun onTimelineChanged(timeline: Timeline, reason: Int) {
    if (isPreparing) return
    if (queueShape != QueueShape.CHAPTERS) {
      refreshProgress(player)
      return
    }
    currentDuration.value = player.duration.milliseconds
  }

  override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
    if (isPreparing) return
    if (queueShape != QueueShape.CHAPTERS) {
      // Item metadata is stream/track-granular on coarse queues; chapter-relative
      // title/duration are derived from the absolute position in updateProgress instead
      currentMetadata.value = currentMetadata.value.copy(
        artworkUri = mediaMetadata.artworkUri?.toString()
          ?: currentMetadata.value.artworkUri,
      )
      refreshProgress(player)
      return
    }
    currentDuration.value = player.duration.milliseconds
    currentMetadata.value = Metadata(
      title = mediaMetadata.title?.toString(),
      artworkUri = mediaMetadata.artworkUri?.toString(),
    )
  }

  override fun onEvents(player: Player, events: Player.Events) {
    if (isPreparing) return
    eventLogger.vbark {
      buildString {
        appendLine("onEvents {")
        for (i in 0 until events.size()) {
          appendLine("  ${events.get(i).eventAsDebugLog()}")
        }
        appendLine("}")
      }
    }

    if (events.containsAny(
        EVENT_PLAYBACK_STATE_CHANGED,
        EVENT_PLAY_WHEN_READY_CHANGED,
        EVENT_IS_PLAYING_CHANGED,
      )
    ) {
      publishState(
        when (player.playbackState) {
          Player.STATE_BUFFERING -> AudioPlayer.State.Buffering
          Player.STATE_READY -> when {
            player.isPlaying -> AudioPlayer.State.Playing
            player.playWhenReady -> AudioPlayer.State.Buffering
            else -> AudioPlayer.State.Paused
          }

          Player.STATE_ENDED -> AudioPlayer.State.Finished

          else -> if (events.contains(EVENT_DEVICE_INFO_CHANGED)) {
            // This is likely due to changing media routes, i.e. Google Cast, and we should
            // just update the state as buffering and assume that future events will update the
            // state appropriately
            AudioPlayer.State.Buffering
          } else {
            AudioPlayer.State.Disabled
          }
        },
      )

      eventLogger.vbark { "PlaybackState[${player.playbackStateAsDebugLog}] Changed: ${state.value}" }

      if (events.contains(EVENT_PLAY_WHEN_READY_CHANGED) && !player.playWhenReady) {
        networkAutoResume.disarm()
      }

      if (player.isPlaying) {
        observeProgress(player)
      } else {
        progressJob?.cancel()
        // Settle on exactly where playback stopped; the loop only samples every half second
        refreshProgress(player)
      }
    }

    // A seek or skip moves the position outside the progress loop, which doesn't run at all while
    // paused. Publish it straight away, so the UI follows and the session saves where playback
    // will resume rather than where it was before the seek.
    if (events.contains(EVENT_POSITION_DISCONTINUITY)) {
      refreshProgress(player)
    }

    if (events.containsAny(EVENT_MEDIA_ITEM_TRANSITION)) {
      updatePlaylistMetadata()
    }
  }

  override fun onMediaItemTransition(
    mediaItem: androidx.media3.common.MediaItem?,
    reason: Int,
  ) {
    // Only automatic chapter-boundary advancement should stop an EndOfChapter sleep timer.
    // Manual seeks, skips, and playlist setup transitions must never trigger it.
    if (queueShape == QueueShape.CHAPTERS && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
      sleepTimerManager.endOfChapter()
    }
  }

  private fun observeProgress(player: Player) {
    progressJob?.cancel()
    progressJob = scope.launch {
      dbark { "Starting Progress Observer" }
      while (isActive) {
        updateProgress(player)
        delay(500L)
      }
    }
    progressJob?.invokeOnCompletion {
      dbark { "Finished Progress Observer" }
    }
  }

  /**
   * [updateProgress], once the player has media to report a position for. Before it is prepared
   * (or after it stops) it reads zero, which would be saved over the session's real position.
   */
  private fun refreshProgress(player: Player) {
    if (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING) {
      updateProgress(player)
    }
  }

  private fun updateProgress(player: Player) {
    val timeline = chapterTimeline
    val shape = queueShape
    if (shape != QueueShape.CHAPTERS && timeline != null) {
      val overall = when (shape) {
        // A single item spans the whole book, so the player position IS absolute
        QueueShape.SINGLE -> player.currentPosition.milliseconds
        else -> timeline.timeAtTrackPosition(player.currentMediaItemIndex, player.currentPosition.milliseconds)
      }
      if (overall != null) {
        detectChapterBoundary(timeline, overall)
        publishOverallTime(overall)
        updateCoarseChapterState(timeline, overall, player)
        if (shape == QueueShape.SINGLE) {
          // Chapter crossings mid-item produce no player event; the session projection
          // re-derives its virtual chapter window from this tick instead
          sessionPlayer.onChapterProgress()
        }
        return
      }
    }
    currentTime.value = player.currentPosition.milliseconds
    currentDuration.value = player.duration.milliseconds
    publishOverallTime(player.overallPosition.milliseconds)
    updatePlaylistMetadata()
  }

  /**
   * Coarse queues have no media-item transition at chapter boundaries, so the end-of-chapter
   * sleep timer is driven by detecting the crossing between progress ticks instead.
   */
  private fun detectChapterBoundary(timeline: ChapterTimeline, overall: Duration) {
    val previous = lastBoundaryCheckTime
    lastBoundaryCheckTime = overall
    if (previous != null && timeline.crossedChapterBoundary(previous, overall)) {
      sleepTimerManager.endOfChapter()
    }
  }

  /**
   * Coarse queues (per-track remote, single-item HLS or file) don't match the UI's chapter language:
   * re-derive chapter-relative time, duration, and title from the absolute position so the
   * playback UI matches chapter-granular queues exactly.
   */
  private fun updateCoarseChapterState(timeline: ChapterTimeline, overall: Duration, player: Player) {
    val progress = timeline.progressAt(overall)
    if (progress != null) {
      currentTime.value = progress.position
      currentDuration.value = progress.duration
      if (currentMetadata.value.title != progress.chapter.title) {
        currentMetadata.value = currentMetadata.value.copy(title = progress.chapter.title)
      }
    } else {
      currentTime.value = player.currentPosition.milliseconds
      currentDuration.value = player.duration.milliseconds
    }
  }

  /**
   * Seeks on a coarse queue by translating the absolute timestamp through the session's
   * track table (queue items may not carry our duration metadata across the cast boundary).
   */
  private fun coarseSeekTo(timestamp: Duration, play: Boolean) {
    if (queueShape == QueueShape.SINGLE) {
      // One stream item: the absolute timestamp needs no track translation
      player.seekTo(0, timestamp.inWholeMilliseconds)
    } else {
      val timeline = chapterTimeline ?: return
      val position = timeline.trackPositionAt(timestamp) ?: return
      player.seekTo(position.queueIndex, position.offset.inWholeMilliseconds)
    }
    publishOverallTime(timestamp)
    chapterTimeline?.let { updateCoarseChapterState(it, timestamp, player) }
    // A deliberate seek is not a chapter boundary crossing
    lastBoundaryCheckTime = timestamp
    if (play) {
      player.play()
    }
    updatePlaylistMetadata()
  }

  internal fun elapsedBookTimeFormatted(): String {
    val session = preparedSession ?: return ""
    val currentPositionMs = if (session.episode != null) player.currentPosition else player.overallPosition
    return currentPositionMs.milliseconds.formatHoursAndMinutes()
  }

  internal fun remainingBookTimeFormatted(): String {
    val session = preparedSession ?: return ""
    val media = session.libraryItem.media
    val speed = playbackSpeed.value.takeIf { it > 0f } ?: 1.0f

    val totalDurationMs = session.episode?.durationInMillis ?: media.durationInMillis
    val currentPositionMs = if (session.episode != null) player.currentPosition else player.overallPosition
    val rawRemainingMs = (totalDurationMs - currentPositionMs).coerceAtLeast(0L)
    val effectiveRemainingMs = (rawRemainingMs / speed).toLong()
    return effectiveRemainingMs.milliseconds.formatHoursAndMinutes()
  }

  internal fun updatePlaylistMetadata() {
    val remaining = remainingBookTimeFormatted()
    val elapsed = elapsedBookTimeFormatted()
    if (remaining.isBlank() && elapsed.isBlank()) return

    val currentItem = exoPlayer.currentMediaItem ?: return
    val session = preparedSession ?: return
    val bookTitle = session.libraryItem.media.metadata.title
    val authorName = (session.libraryItem.media.metadata.authorName
      ?: session.libraryItem.media.metadata.author).orEmpty()
    val rawChapterTitle = session.episode?.title
      ?: chapterTimeline?.chapterAt(overallTime.value)?.title
      ?: currentItem.mediaMetadata.subtitle?.toString()
      ?: currentItem.mediaMetadata.title?.toString()
      ?: ""

    val targetTitle = MediaItemBuilder.formatDualProgressTitle(elapsed, remaining)
    val targetArtist = MediaItemBuilder.formatChapterWithBookTitle(rawChapterTitle, bookTitle)

    if (currentItem.mediaMetadata.title?.toString() != targetTitle ||
      currentItem.mediaMetadata.artist?.toString() != targetArtist
    ) {
      val newMetadata = currentItem.mediaMetadata.buildUpon()
        .setTitle(targetTitle)
        .setArtist(targetArtist)
        .setSubtitle(targetArtist)
        .setAlbumTitle(authorName.ifBlank { bookTitle })
        .setAlbumArtist(authorName)
        .build()
      val newItem = currentItem.buildUpon()
        .setMediaMetadata(newMetadata)
        .build()
      val currentIndex = exoPlayer.currentMediaItemIndex
      if (currentIndex in 0 until exoPlayer.mediaItemCount) {
        exoPlayer.replaceMediaItem(currentIndex, newItem)
      }
    }
  }
}

/**
 * Helper property to compute the overall time in a library item that the playback is currently at.
 * Since we divvy chapters into individual mediaItems, the [Player.getCurrentPosition] returns the postion
 * relative to the current media item
 */
internal val Player.overallPosition: Long get() {
  var timelineOffsetMs = 0L
  val currentIndex = currentMediaItemIndex
  (0 until currentIndex).forEach { index ->
    timelineOffsetMs += getMediaItemAt(index)
      .mediaMetadata
      .durationMs
      ?: 0L
  }

  return timelineOffsetMs + currentPosition
}
