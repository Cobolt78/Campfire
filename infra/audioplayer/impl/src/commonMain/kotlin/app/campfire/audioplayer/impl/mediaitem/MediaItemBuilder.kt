// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.mediaitem

import app.campfire.core.extensions.formatHoursAndMinutes
import app.campfire.core.extensions.seconds
import app.campfire.core.logging.Corked
import app.campfire.core.model.AudioTrack
import app.campfire.core.model.Chapter
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.Media
import app.campfire.core.model.PodcastEpisode
import app.campfire.core.model.Session
import app.campfire.crashreporting.CrashReporter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

object MediaItemBuilder : Corked("MediaItemBuilders") {

  private val TrailingDurationRegex = Regex(
    """\s*[-–—•:]\s*(?:\d{1,2}:\d{2}(?::\d{2})?|\d+h(?:\s*\d+m)?\s*left|\d+m\s*left)\s*$|\s*[\(\[](?:\d{1,2}:\d{2}(?::\d{2})?|\d+h(?:\s*\d+m)?\s*left|\d+m\s*left)[\)\]]\s*$""",
    RegexOption.IGNORE_CASE,
  )

  fun cleanChapterTitle(rawTitle: String?): String {
    if (rawTitle.isNullOrBlank()) return ""
    val stripped = rawTitle.replace(TrailingDurationRegex, "").trim()
    return stripped.ifBlank { rawTitle }
  }

  fun formatDualProgressTitle(
    elapsedFormatted: String,
    remainingFormatted: String,
  ): String {
    return when {
      elapsedFormatted.isNotBlank() && remainingFormatted.isNotBlank() ->
        "$elapsedFormatted played • $remainingFormatted left"
      remainingFormatted.isNotBlank() ->
        "$remainingFormatted left"
      elapsedFormatted.isNotBlank() ->
        "$elapsedFormatted played"
      else -> ""
    }
  }

  fun formatChapterWithBookTitle(
    chapterTitle: String?,
    bookTitle: String?,
  ): String {
    val cleanChapter = cleanChapterTitle(chapterTitle)
    val cleanBook = bookTitle?.trim().orEmpty()
    if (cleanBook.isBlank()) return cleanChapter
    if (cleanChapter.isBlank() || cleanChapter.equals(cleanBook, ignoreCase = true)) return cleanBook

    // Defensive check: if chapter title already ends with the book title, do not repeat it
    if (cleanChapter.endsWith(" - $cleanBook", ignoreCase = true) ||
      cleanChapter.endsWith(" • $cleanBook", ignoreCase = true) ||
      cleanChapter.endsWith(": $cleanBook", ignoreCase = true)
    ) {
      return cleanChapter
    }

    return "$cleanChapter - $cleanBook"
  }

  fun formatChapterTitleWithCountdown(
    rawTitle: String?,
    remainingFormatted: String,
  ): String {
    val clean = cleanChapterTitle(rawTitle)
    return if (remainingFormatted.isNotBlank()) {
      if (clean.isNotBlank()) "$clean - $remainingFormatted left" else "$remainingFormatted left"
    } else {
      clean
    }
  }

  fun build(session: Session, playbackSpeed: Float = 1.0f): List<MediaItem> {
    val episode = session.episode
    if (episode != null) {
      return buildPodcastEpisode(session.libraryItem, episode, playbackSpeed)
    }
    // A routed HLS session plays as a single stream item: the playlist spans the whole
    // book, so chapter/track segmentation lives in seek math (ChapterTimeline), not the
    // queue. Clipping can't apply to a live-window-less VOD playlist anyway.
    session.hlsStreamUrl?.let { streamUrl ->
      return listOf(buildHlsStream(session, streamUrl, playbackSpeed))
    }
    return build(session.libraryItem, playbackSpeed)
  }

  /**
   * True when [session] plays as one media item spanning the whole book: a routed HLS stream,
   * or a single audio file segmented by multiple chapters. Chapter semantics for these queues
   * are derived from the absolute position rather than media-item boundaries.
   */
  fun isSingleItemQueue(session: Session): Boolean {
    if (session.episode != null) return false
    return session.hlsStreamUrl != null || isSingleFileWithChapters(session.libraryItem)
  }

  private fun isSingleFileWithChapters(item: LibraryItem): Boolean {
    return item.media.tracks.size == 1 && item.media.chapters.size > 1
  }

  private fun buildHlsStream(
    session: Session,
    streamUrl: String,
    playbackSpeed: Float = 1.0f,
  ): MediaItem {
    val media = session.libraryItem.media
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1.0f
    val effectiveRemainingMs = (session.duration.inWholeMilliseconds / speed).toLong()
    val remainingFormatted = effectiveRemainingMs.milliseconds.formatHoursAndMinutes()
    val elapsedFormatted = 0L.milliseconds.formatHoursAndMinutes()
    val titleWithCountdown = formatDualProgressTitle(elapsedFormatted, remainingFormatted)
    val bookTitle = media.metadata.title
    val authorName = media.metadata.authorName ?: ""
    return MediaItem(
      id = "${media.id}_hls",
      uri = streamUrl,
      mimeType = "application/x-mpegURL",
      metadata = MediaItem.Metadata(
        id = 0,
        title = titleWithCountdown,
        artist = authorName.ifBlank { bookTitle },
        description = media.metadata.description ?: "",
        subtitle = media.metadata.subtitle ?: bookTitle,
        albumTitle = bookTitle,
        artworkUri = media.coverImageUrl,
        durationMs = session.duration.inWholeMilliseconds,
        libraryItemId = session.libraryItem.id,
      ),
    )
  }

  fun buildPodcastEpisode(
    item: LibraryItem,
    episode: PodcastEpisode,
    playbackSpeed: Float = 1.0f,
  ): List<MediaItem> {
    val track = episode.audioTrack ?: run {
      ebark { "Podcast episode ${episode.id} on ${item.id} has no audio track; cannot build MediaItem" }
      return emptyList()
    }
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1.0f
    val effectiveRemainingMs = (episode.durationInMillis / speed).toLong()
    val remainingFormatted = effectiveRemainingMs.milliseconds.formatHoursAndMinutes()
    val elapsedFormatted = 0L.milliseconds.formatHoursAndMinutes()
    val titleWithCountdown = formatDualProgressTitle(elapsedFormatted, remainingFormatted)
    val episodeWithPodcast = formatChapterWithBookTitle(episode.title, item.media.metadata.title)
    val podcastAuthor = item.media.metadata.author ?: item.media.metadata.title
    return listOf(
      MediaItem(
        id = "${item.media.id}_${episode.id}",
        uri = track.contentUrl,
        mimeType = track.mimeType,
        metadata = MediaItem.Metadata(
          id = 0,
          title = titleWithCountdown,
          artist = podcastAuthor,
          description = episode.description ?: "",
          subtitle = episode.title,
          albumTitle = item.media.metadata.title,
          artworkUri = item.media.coverImageUrl,
          durationMs = episode.durationInMillis,
          libraryItemId = item.id,
        ),
      ),
    )
  }

  /**
   * Builds one [MediaItem] per audio track, ignoring chapters entirely. This is the queue shape
   * used for remote (Cast) playback: clipped chapter items can't cross the cast boundary
   * (receivers don't honor clipping), so the remote queue is whole files and chapter semantics
   * are re-derived from the absolute position.
   */
  fun buildTracks(session: Session, playbackSpeed: Float = 1.0f): List<MediaItem> {
    val episode = session.episode
    if (episode != null) {
      return buildPodcastEpisode(session.libraryItem, episode, playbackSpeed)
    }
    return buildTracks(session.libraryItem, playbackSpeed)
  }

  fun buildTracks(item: LibraryItem, playbackSpeed: Float = 1.0f): List<MediaItem> = with(item) {
    media.tracks.map { track -> createMediaItem(track, media, id, playbackSpeed) }
  }

  fun build(item: LibraryItem, playbackSpeed: Float = 1.0f): List<MediaItem> = with(item) {
    val chapters = media.chapters
    val audioTracks = media.tracks

    // If the library item doesn't have chapters then we'll want to best-guess create the media
    // items from its audio tracks.
    if (chapters.isEmpty()) {
      return audioTracks.map { track ->
        createMediaItem(track, media, id, playbackSpeed)
      }
    }

    // It's probably a safe assumption that if the # of chapters matches the # of audio tracks/files
    // then this item is file segmented by chapter, and we can assume a 1:1 relationship
    if (chapters.size == audioTracks.size) {
      return audioTracks.mapIndexed { index, track ->
        val chapter = chapters[index]
        createMediaItem(chapter, track, false, media, id, playbackSpeed)
      }
    }

    // If there is only one track, then this is the other common setup where one track (i.e. file)
    // is segmented by N-Chapters. Play the whole file as a single item: clipping it per chapter
    // restarts the audio pipeline at every chapter boundary for codecs whose samples aren't all
    // sync samples (e.g. xHE-AAC), which breaks gapless playback. Chapter semantics are derived
    // from the absolute position instead (see ChapterTimeline).
    if (isSingleFileWithChapters(item)) {
      val track = audioTracks.first()
      return listOf(
        MediaItem(
          id = "${media.id}_${track.index}",
          uri = track.contentUrl,
          mimeType = track.mimeType,
          metadata = createMediaMetadata(track, media, id, playbackSpeed),
        ),
      )
    }

    // If we have multiple tracks that are not the same # of chapters, then lets do our best
    // to slice them accordingly.
    return audioTracks.flatMap { track ->
      // Filter chapters that _start_ in this track
      val chaptersForTrack = chapters.filter { chapter ->
        val chapterStart = chapter.start.seconds
        val chapterEnd = chapter.end.seconds
        val trackStart = track.startOffset.seconds
        val trackEnd = (track.startOffset + track.duration).seconds

        chapterStart in trackStart.rangeTo(trackEnd) ||
          chapterEnd in trackStart.rangeTo(trackEnd)
      }

      if (chaptersForTrack.isNotEmpty()) {
        // Validate that chapters actually cover the track.
        val endOfChapters = chaptersForTrack.last().end.seconds
        val remainingTrackDuration = (track.startOffset + track.duration).seconds - endOfChapters
        if (remainingTrackDuration > RemainingTrackDurationThreshold) {
          // If the chapter fail to fully cover the track, then just return the track and let the user fix
          // their item on the server
          recordMediaItemException("Remaining track after last chapter is too long", item)
          listOf(createMediaItem(track, media, id, playbackSpeed))
        } else {
          // For each chapter filter to this track, cut a media item for each
          chaptersForTrack.map { chapter ->
            createMediaItem(chapter, track, true, media, id, playbackSpeed)
          }
        }
      } else {
        // Otherwise, if we are unable to associate chapter data to this track,
        // just create a media item of just the track. This way we ensure playback occurs
        recordMediaItemException("Unable to find any chapters for the track[${track.index}]", item)
        listOf(createMediaItem(track, media, id, playbackSpeed))
      }
    }
  }

  private val RemainingTrackDurationThreshold = 10.seconds

  internal fun computerChapterTrackDiffInSeconds(
    chapter: Chapter,
    track: AudioTrack,
  ): Float {
    val startDiff = abs(chapter.start - track.startOffset)
    val durationDiff = abs((chapter.end - chapter.start) - track.duration)
    return startDiff + durationDiff
  }

  private fun createMediaItem(
    chapter: Chapter,
    track: AudioTrack,
    clipAudio: Boolean,
    media: Media,
    libraryItemId: String,
    playbackSpeed: Float = 1.0f,
  ): MediaItem {
    val clipStartSeconds: Float?
    val clipEndSeconds: Float?
    if (clipAudio) {
      // There COULD be a scenario where the chapter starts before the track, but
      // ends in the track. Therefore, we can't clip a track BEFORE it starts so
      // make sure we start at either the chapter, or track start.
      // ClippingConfiguration positions are relative to the track's own file start (0ms).
      val absStartSeconds = max(chapter.start, track.startOffset)
      val absEndSeconds = min(chapter.end, track.startOffset + track.duration)
      clipStartSeconds = (absStartSeconds - track.startOffset).coerceAtLeast(0f)
      clipEndSeconds = (absEndSeconds - track.startOffset).coerceAtMost(track.duration)
    } else {
      clipStartSeconds = null
      clipEndSeconds = null
    }
    val baseMetadata = createMediaMetadata(chapter, media, libraryItemId, playbackSpeed)
    val metadata = if (clipStartSeconds != null && clipEndSeconds != null) {
      baseMetadata.copy(
        durationMs = ((clipEndSeconds - clipStartSeconds).coerceAtLeast(0f)).toDouble().seconds.inWholeMilliseconds,
      )
    } else {
      baseMetadata
    }
    return MediaItem(
      id = "${media.id}_${chapter.id}",
      uri = track.contentUrl,
      mimeType = track.mimeType,
      clipping = if (clipStartSeconds != null && clipEndSeconds != null) {
        MediaItem.Clipping(
          startMs = clipStartSeconds.toDouble().seconds.inWholeMilliseconds,
          endMs = clipEndSeconds.toDouble().seconds.inWholeMilliseconds,
        )
      } else {
        null
      },
      metadata = metadata,
    )
  }

  private fun createMediaItem(
    track: AudioTrack,
    media: Media,
    libraryItemId: String,
    playbackSpeed: Float = 1.0f,
  ): MediaItem {
    return MediaItem(
      id = "${media.id}_${track.index}",
      uri = track.contentUrl,
      mimeType = track.mimeType,
      metadata = createMediaMetadata(track, media, libraryItemId, playbackSpeed),
    )
  }

  private fun createBookMetadata(
    media: Media,
    libraryItemId: String,
    durationMs: Long,
  ): MediaItem.Metadata {
    return MediaItem.Metadata(
      id = 0,
      title = media.metadata.title,
      artist = media.metadata.authorName,
      description = media.metadata.description ?: "",
      subtitle = media.metadata.subtitle,
      albumTitle = media.metadata.title,
      artworkUri = media.coverImageUrl,
      durationMs = durationMs,
      libraryItemId = libraryItemId,
    )
  }

  internal fun createMediaMetadata(
    chapter: Chapter,
    media: Media,
    libraryItemId: String,
    playbackSpeed: Float = 1.0f,
  ): MediaItem.Metadata {
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1.0f
    val rawRemainingMs = (media.durationInMillis - chapter.start.seconds.inWholeMilliseconds).coerceAtLeast(0L)
    val effectiveRemainingMs = (rawRemainingMs / speed).toLong()
    val remainingFormatted = effectiveRemainingMs.milliseconds.formatHoursAndMinutes()
    val elapsedFormatted = chapter.start.seconds.inWholeMilliseconds.milliseconds.formatHoursAndMinutes()
    val titleWithCountdown = formatDualProgressTitle(elapsedFormatted, remainingFormatted)
    val authorName = media.metadata.authorName ?: media.metadata.title

    return MediaItem.Metadata(
      id = chapter.id,
      title = titleWithCountdown,
      artist = authorName,
      description = media.metadata.description ?: "",
      subtitle = chapter.title,
      albumTitle = media.metadata.title,
      artworkUri = media.coverImageUrl,
      durationMs = chapter.duration.inWholeMilliseconds,
      libraryItemId = libraryItemId,
    )
  }

  internal fun createMediaMetadata(
    track: AudioTrack,
    media: Media,
    libraryItemId: String,
    playbackSpeed: Float = 1.0f,
  ): MediaItem.Metadata {
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1.0f
    val rawRemainingMs = (media.durationInMillis - track.startOffset.seconds.inWholeMilliseconds).coerceAtLeast(0L)
    val effectiveRemainingMs = (rawRemainingMs / speed).toLong()
    val remainingFormatted = effectiveRemainingMs.milliseconds.formatHoursAndMinutes()
    val elapsedFormatted = track.startOffset.seconds.inWholeMilliseconds.milliseconds.formatHoursAndMinutes()
    val trackTitle = track.taggedTitle.ifBlank { "Track ${track.index}" }
    val titleWithCountdown = formatDualProgressTitle(elapsedFormatted, remainingFormatted)
    val authorName = media.metadata.authorName ?: media.metadata.title

    return MediaItem.Metadata(
      id = track.index,
      title = titleWithCountdown,
      artist = authorName,
      description = media.metadata.description ?: "",
      subtitle = trackTitle,
      albumTitle = media.metadata.title,
      artworkUri = media.coverImageUrl,
      durationMs = track.duration.seconds.inWholeMilliseconds,
      libraryItemId = libraryItemId,
    )
  }

  private fun recordMediaItemException(
    message: String,
    item: LibraryItem,
  ) {
    // Dump item state to logs
    ebark { "MediaItem Compute Exception" }
    ebark {
      """
        LibraryItem[
          chapters = [expected: ${item.media.numChapters}, actual: ${item.media.chapters.size}],
          tracks = [expected: ${item.media.numTracks}, actual: ${item.media.tracks.size}],
          audioFiles = [expected: ${item.media.numAudioFiles}, actual: ${item.media.audioFiles.size}],
          invalid = [audioFiles: ${item.media.numInvalidAudioFiles}, missing: ${item.media.numMissingParts}],
        ]
      """.trimIndent()
    }
    ebark {
      buildString {
        appendLine("Chapters[")
        item.media.chapters.forEachIndexed { index, chapter ->
          appendLine("  [$index::${chapter.id}]: ${chapter.start.seconds} --> ${chapter.end.seconds}")
        }
        append("]")
      }
    }
    ebark {
      buildString {
        appendLine("Tracks[")
        item.media.tracks.forEachIndexed { index, track ->
          appendLine(
            "  [$index::${track.index}]: ${track.startOffset.seconds} --> " +
              "${(track.startOffset + track.duration).seconds}",
          )
        }
        append("]")
      }
    }

    CrashReporter.record(MediaItemException(message, item))
  }
}
