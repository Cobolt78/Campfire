// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.common.image

import app.campfire.core.image.CoverUrls
import coil3.intercept.Interceptor
import coil3.network.httpHeaders
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.size.pxOrElse
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

/**
 * Rewrites Audiobookshelf cover/author image requests to ask the server for a rendition sized to the
 * slot the image is being displayed in, instead of the server's 400px default for every surface.
 *
 * Coil resolves the target [coil3.size.Size] from the composable's measured bounds, so thumbnails in a
 * grid request a small width while the expanded player requests a large one — no call-site changes
 * needed. The rewritten URL becomes the memory/disk cache key, so each rendition is cached independently
 * and [CoverUrls.sized] is the single source of truth for anyone that needs to look an entry up directly.
 *
 * If the server fails to serve the requested sized/WebP rendition (e.g. sharp resize or cache file
 * corruption on the server for that specific width), it falls back gracefully to the un-sized default
 * request, and then to `raw=1` (bypassing server-side thumbnail generation completely).
 *
 * When network fails completely (e.g. offline, airplane mode, or data black spot), it performs a multi-tier
 * disk/memory cache fallback across all size buckets with network disabled, ensuring cached thumbnails
 * scale up rather than rendering blank covers.
 */
class CoverSizingInterceptor(
  private val offlineCoverUriProvider: (libraryItemId: String) -> String? = { null },
) : Interceptor {

  override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
    val url = chain.request.data as? String
    if (url == null || !CoverUrls.isServerImageUrl(url)) return chain.proceed()

    val offlineUri = CoverUrls.extractItemId(url)?.let(offlineCoverUriProvider)
    if (offlineUri != null) {
      val offlineRequest = chain.request.newBuilder()
        .data(offlineUri)
        .build()
      val offlineResult = chain.withRequest(offlineRequest).proceed()
      if (offlineResult is SuccessResult) return offlineResult
    }

    val widthPx = chain.size.width.pxOrElse { chain.size.height.pxOrElse { 0 } }.takeIf { it > 0 }
    val sizedUrl = CoverUrls.sized(url, widthPx)
    val headers = chain.request.httpHeaders.newBuilder()
      .set("Accept", ACCEPT_HEADER)
      .build()
    val request = chain.request.newBuilder()
      .data(sizedUrl)
      .httpHeaders(headers)
      .build()
    val result = chain.withRequest(request).proceed()
    if (result is SuccessResult) return result

    if (!result.isNetworkUnreachableFailure()) {
      // 1st Fallback: try un-sized original URL (handles server WebP or specific dimension cache failures)
      val defaultResult = chain.proceed()
      if (defaultResult is SuccessResult) return defaultResult

      // 2nd Fallback: request raw=1 to bypass server thumbnail cache / sharp resize failures
      if (!defaultResult.isNetworkUnreachableFailure()) {
        val rawUrl = CoverUrls.raw(url)
        if (rawUrl != url) {
          val rawRequest = chain.request.newBuilder()
            .data(rawUrl)
            .build()
          val rawResult = chain.withRequest(rawRequest).proceed()
          if (rawResult is SuccessResult) return rawResult
        }
      }
    }

    // 3rd Fallback (Offline / Disk Cache Resiliency):
    // When network fails (e.g. offline, server stopped, airplane mode, or data black spot), check if any other
    // rendition of this cover exists in Coil's disk/memory cache. Setting networkCachePolicy(CachePolicy.DISABLED)
    // instructs Coil to only read from disk/memory without making network requests.
    val targetWidth = widthPx ?: CoverUrls.ARTWORK_WIDTH
    findCachedFallback(
      chain = chain,
      originalUrl = url,
      sizedUrl = sizedUrl,
      targetWidth = targetWidth,
    )?.let { return it }

    return result
  }

  private suspend fun findCachedFallback(
    chain: Interceptor.Chain,
    originalUrl: String,
    sizedUrl: String,
    targetWidth: Int,
  ): ImageResult? {
    val candidateWidths = CoverUrls.WIDTH_BUCKETS
      .sortedWith(
        compareBy<Int> { if (it <= targetWidth) 0 else 1 }
          .thenByDescending { if (it <= targetWidth) it else -it },
      )
    val baseUrl = originalUrl.substringBefore('?').takeIf { it != originalUrl }
    val sourceUrls = listOfNotNull(originalUrl, baseUrl)

    val candidateKeys = buildList {
      for (src in sourceUrls) {
        for (bucket in candidateWidths) {
          add(CoverUrls.sized(src, bucket))
        }
        add(CoverUrls.raw(src))
        add(src)
      }
    }.distinct()

    for (candidateUrl in candidateKeys) {
      if (candidateUrl == sizedUrl) continue
      val cacheOnlyRequest = chain.request.newBuilder()
        .data(candidateUrl)
        .networkCachePolicy(CachePolicy.DISABLED)
        .build()
      val cachedResult = chain.withRequest(cacheOnlyRequest).proceed()
      if (cachedResult is SuccessResult) return cachedResult
    }
    return null
  }

  private fun ImageResult.isNetworkUnreachableFailure(): Boolean {
    val error = this as? ErrorResult ?: return false
    var current: Throwable? = error.throwable
    val visited = HashSet<Throwable>()
    while (current != null && visited.add(current)) {
      if (current is IOException || current is HttpRequestTimeoutException) {
        return true
      }
      current = current.cause
    }
    return false
  }

  internal companion object {
    /** Lets the server pick WebP (smaller renditions) when it can; falls back to JPEG otherwise. */
    const val ACCEPT_HEADER = "image/webp,image/*;q=0.8,*/*;q=0.5"
  }
}
