// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.networking

import androidx.media3.common.C
import androidx.media3.common.ParserException
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.CleartextNotPermittedException
import androidx.media3.datasource.HttpDataSource.HttpDataSourceException
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import java.io.FileNotFoundException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import sun.misc.Unsafe

class CampfireLoadErrorHandlingPolicyTest {

  private val dataSpec: DataSpec = run {
    val field = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }
    (field.get(null) as Unsafe).allocateInstance(DataSpec::class.java) as DataSpec
  }

  @Suppress("DEPRECATION")
  private fun errorInfo(exception: IOException, errorCount: Int): LoadErrorInfo = LoadErrorInfo(
    LoadEventInfo(0L, dataSpec, 0L),
    MediaLoadData(C.DATA_TYPE_MEDIA),
    exception,
    errorCount,
  )

  @Test
  fun `minimum loadable retry count matches network max retries`() {
    val policy = CampfireLoadErrorHandlingPolicy()
    assertThat(policy.getMinimumLoadableRetryCount(C.DATA_TYPE_MEDIA))
      .isEqualTo(CampfireLoadErrorHandlingPolicy.NETWORK_MAX_RETRIES)
    assertThat(CampfireLoadErrorHandlingPolicy.NETWORK_MAX_RETRIES).isEqualTo(11)
  }

  @Test
  fun `transient HttpDataSourceException backs off exponentially for 85s then stops`() {
    val policy = CampfireLoadErrorHandlingPolicy()
    val error = HttpDataSourceException(
      "Connection dropped",
      dataSpec,
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
      HttpDataSourceException.TYPE_READ,
    )

    val delays = (1..11).map { attempt -> policy.getRetryDelayMsFor(errorInfo(error, attempt)) }
    assertThat(delays).containsExactly(
      1_000L, 2_000L, 4_000L, 8_000L,
      10_000L, 10_000L, 10_000L, 10_000L, 10_000L, 10_000L, 10_000L,
    )
    assertThat(delays.sum()).isEqualTo(85_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 12))).isEqualTo(C.TIME_UNSET)
  }

  @Test
  fun `SocketTimeoutException and UnknownHostException use transient network backoff`() {
    val policy = CampfireLoadErrorHandlingPolicy()
    assertThat(policy.getRetryDelayMsFor(errorInfo(SocketTimeoutException("timeout"), 1))).isEqualTo(1_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(UnknownHostException("no dns"), 3))).isEqualTo(4_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(SocketTimeoutException("timeout"), 11))).isEqualTo(10_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(SocketTimeoutException("timeout"), 12))).isEqualTo(C.TIME_UNSET)
  }

  @Test
  fun `work offline fails immediately without retrying`() {
    val policy = CampfireLoadErrorHandlingPolicy(isWorkingOffline = { true })
    val error = SocketTimeoutException("offline")
    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 1))).isEqualTo(C.TIME_UNSET)
  }

  @Test
  fun `permanent HTTP 4xx errors fail immediately without retrying`() {
    val policy = CampfireLoadErrorHandlingPolicy(uriPathOf = { null })
    for (code in listOf(401, 403, 404)) {
      val error = InvalidResponseCodeException(code, null, null, emptyMap(), dataSpec, ByteArray(0))
      assertThat(policy.getRetryDelayMsFor(errorInfo(error, 1))).isEqualTo(C.TIME_UNSET)
    }
  }

  @Test
  fun `HLS 404 segment and playlist retries preserve existing policy`() {
    val error = InvalidResponseCodeException(404, null, null, emptyMap(), dataSpec, ByteArray(0))

    val segmentPolicy = CampfireLoadErrorHandlingPolicy(uriPathOf = { "/hls/session/seg_0.ts" })
    val segmentDelays = (1..6).map { attempt -> segmentPolicy.getRetryDelayMsFor(errorInfo(error, attempt)) }
    assertThat(segmentDelays).containsExactly(750L, 1_500L, 2_250L, 3_000L, 3_000L, 3_000L)
    assertThat(segmentPolicy.getRetryDelayMsFor(errorInfo(error, 7))).isEqualTo(C.TIME_UNSET)

    val playlistPolicy = CampfireLoadErrorHandlingPolicy(uriPathOf = { "/hls/session/output.m3u8" })
    assertThat(playlistPolicy.getRetryDelayMsFor(errorInfo(error, 1))).isEqualTo(750L)
    assertThat(playlistPolicy.getRetryDelayMsFor(errorInfo(error, 2))).isEqualTo(C.TIME_UNSET)
  }

  @Test
  fun `cleartext, parser, and file-not-found errors fail immediately`() {
    val policy = CampfireLoadErrorHandlingPolicy()
    val cleartext = CleartextNotPermittedException(IOException("cleartext"), dataSpec)
    val parser = ParserException.createForMalformedContainer("bad container", null)
    val notFound = FileNotFoundException("missing")

    assertThat(policy.getRetryDelayMsFor(errorInfo(cleartext, 1))).isEqualTo(C.TIME_UNSET)
    assertThat(policy.getRetryDelayMsFor(errorInfo(parser, 1))).isEqualTo(C.TIME_UNSET)
    assertThat(policy.getRetryDelayMsFor(errorInfo(notFound, 1))).isEqualTo(C.TIME_UNSET)
  }

  @Test
  fun `HTTP 503 uses capped fallback retry count`() {
    val policy = CampfireLoadErrorHandlingPolicy()
    val error = InvalidResponseCodeException(503, null, null, emptyMap(), dataSpec, ByteArray(0))

    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 1))).isEqualTo(0L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 2))).isEqualTo(1_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 3))).isEqualTo(2_000L)
    assertThat(policy.getRetryDelayMsFor(errorInfo(error, 4))).isEqualTo(C.TIME_UNSET)
  }
}
