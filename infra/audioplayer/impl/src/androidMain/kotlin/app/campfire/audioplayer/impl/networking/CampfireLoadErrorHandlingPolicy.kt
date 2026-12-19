// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.networking

import androidx.media3.common.C
import androidx.media3.common.ParserException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.HttpDataSource.CleartextNotPermittedException
import androidx.media3.datasource.HttpDataSource.HttpDataSourceException
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo
import androidx.media3.exoplayer.upstream.Loader.UnexpectedLoaderException
import java.io.FileNotFoundException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@UnstableApi
class CampfireLoadErrorHandlingPolicy(
  private val isWorkingOffline: () -> Boolean = { false },
  private val uriPathOf: (InvalidResponseCodeException) -> String? = { it.dataSpec.uri.path },
) : DefaultLoadErrorHandlingPolicy() {

  override fun getMinimumLoadableRetryCount(dataType: Int): Int = NETWORK_MAX_RETRIES

  override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorInfo): Long {
    if (isWorkingOffline()) {
      return C.TIME_UNSET
    }
    if (loadErrorInfo.isUnauthorized()) {
      return C.TIME_UNSET
    }
    if (loadErrorInfo.isRetryableHlsSegmentMiss()) {
      return (HLS_404_RETRY_BASE_DELAY_MS * loadErrorInfo.errorCount)
        .coerceAtMost(HLS_404_RETRY_MAX_DELAY_MS)
    }
    if (loadErrorInfo.isPermanentHttpClientError()) {
      return C.TIME_UNSET
    }
    if (loadErrorInfo.isTransientNetworkError()) {
      if (loadErrorInfo.errorCount > NETWORK_MAX_RETRIES) {
        return C.TIME_UNSET
      }
      val exponent = (loadErrorInfo.errorCount - 1).coerceIn(0, 4)
      return (NETWORK_RETRY_BASE_DELAY_MS shl exponent)
        .coerceAtMost(NETWORK_RETRY_MAX_DELAY_MS)
    }
    if (loadErrorInfo.errorCount > FALLBACK_MAX_RETRIES) {
      return C.TIME_UNSET
    }
    return super.getRetryDelayMsFor(loadErrorInfo)
  }

  /**
   * The audio player's HTTP client already refreshes the token and retries a request on a 401,
   * so one that reaches the player means the refresh failed and retrying can't recover it.
   */
  private fun LoadErrorInfo.isUnauthorized(): Boolean {
    val code = (exception as? InvalidResponseCodeException)?.responseCode ?: return false
    return code == HTTP_UNAUTHORIZED || code == HTTP_FORBIDDEN
  }

  private fun LoadErrorInfo.isPermanentHttpClientError(): Boolean {
    val code = (exception as? InvalidResponseCodeException)?.responseCode ?: return false
    return code in 400..499
  }

  private fun LoadErrorInfo.isTransientNetworkError(): Boolean {
    val ex = exception
    if (
      ex is ParserException ||
      ex is FileNotFoundException ||
      ex is CleartextNotPermittedException ||
      ex is UnexpectedLoaderException ||
      ex is InvalidResponseCodeException ||
      DataSourceException.isCausedByPositionOutOfRange(ex)
    ) {
      return false
    }
    if (ex is HttpDataSourceException) {
      return true
    }
    return generateSequence<Throwable>(ex) { it.cause }.any { cause ->
      cause is SocketException ||
        cause is SocketTimeoutException ||
        cause is UnknownHostException ||
        cause is ConnectException
    }
  }

  /**
   * A 404 on an ABS `/hls/` segment usually means ffmpeg hasn't produced it yet — the server
   * reacts to the miss by restarting the transcode at that position, so the segment appears
   * shortly after. The default policy treats 404 as fatal-ish (single quick retry chain);
   * these deserve patient, spaced retries instead.
   *
   * The playlist itself is the opposite case: it exists from the moment the session opens,
   * so a 404 there means the session is dead (server restarted, or replaced by the
   * per-device dedupe). Retry it only briefly — failing fast hands playback to the
   * direct-play fallback instead of stalling for seconds on a stream that can't recover.
   */
  private fun LoadErrorInfo.isRetryableHlsSegmentMiss(): Boolean {
    val exception = exception as? InvalidResponseCodeException ?: return false
    if (exception.responseCode != 404) return false
    val path = uriPathOf(exception) ?: return false
    if (!path.contains("/hls/")) return false
    val maxRetries = if (path.endsWith(".m3u8")) HLS_PLAYLIST_404_RETRY_COUNT else HLS_404_RETRY_COUNT
    return errorCount <= maxRetries
  }

  companion object {
    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403
    private const val HLS_404_RETRY_BASE_DELAY_MS = 750L
    private const val HLS_404_RETRY_MAX_DELAY_MS = 3_000L
    private const val HLS_404_RETRY_COUNT = 6
    private const val HLS_PLAYLIST_404_RETRY_COUNT = 1
    internal const val NETWORK_MAX_RETRIES = 11
    internal const val NETWORK_RETRY_BASE_DELAY_MS = 1_000L
    internal const val NETWORK_RETRY_MAX_DELAY_MS = 10_000L
    internal const val FALLBACK_MAX_RETRIES = 3
  }
}
