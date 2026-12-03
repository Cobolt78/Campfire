// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.offline

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.net.toUri
import app.campfire.audioplayer.offline.OfflineCoverStore
import app.campfire.core.coroutines.DispatcherProvider
import app.campfire.core.di.AppScope
import app.campfire.core.di.qualifier.ForScope
import app.campfire.core.image.CoverUrls
import app.campfire.core.logging.Corked
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class AndroidOfflineCoverStore(
  private val application: Application,
  private val dispatcherProvider: DispatcherProvider,
  @ForScope(AppScope::class) private val applicationScope: CoroutineScope,
) : OfflineCoverStore {

  private val coversDir: File by lazy {
    File(application.filesDir, COVERS_DIR_NAME).apply { mkdirs() }
  }

  private val inFlight = ConcurrentHashMap<LibraryItemId, CompletableDeferred<Boolean>>()

  override fun offlineCoverUriFor(libraryItemId: LibraryItemId): String? {
    val file = existingCoverFile(libraryItemId) ?: return null
    return Uri.fromFile(file).toString()
  }

  internal fun existingCoverFile(libraryItemId: LibraryItemId): File? {
    val file = coverFileFor(libraryItemId)
    return file.takeIf { it.isFile && it.length() > 0L }
  }

  internal fun existingCoverFileForUri(uriString: String): File? {
    val path = uriString.toUri().path ?: return null
    return File(path).takeIf { it.isFile && it.length() > 0L }
  }

  internal fun storedLibraryItemIds(): Set<LibraryItemId> {
    val files = coversDir.listFiles() ?: return emptySet()
    return buildSet {
      for (file in files) {
        if (!file.isFile || !file.name.endsWith(COVER_EXT)) continue
        val encoded = file.name.removeSuffix(COVER_EXT)
        decodeKey(encoded)?.let(::add)
      }
    }
  }

  override fun prefetch(item: LibraryItem) {
    val coverUrl = item.media.coverImageUrl.takeIf { it.isNotBlank() } ?: return
    applicationScope.launch(dispatcherProvider.io) {
      ensureCover(item.id, coverUrl, allowNetwork = true)
    }
  }

  override fun delete(libraryItemId: LibraryItemId) {
    val file = coverFileFor(libraryItemId)
    if (file.exists()) {
      file.delete()
    }
  }

  /**
   * Ensures [libraryItemId] has a permanent cover file on disk.
   *
   * Checks Coil's disk cache first so already-cached high-res covers are promoted with zero network
   * traffic. When [allowNetwork] is true and no high-res cached rendition exists, fetches the
   * artwork once through Coil and saves the result permanently under `filesDir/offlineCovers`.
   */
  internal suspend fun ensureCover(
    libraryItemId: LibraryItemId,
    coverUrl: String,
    allowNetwork: Boolean = true,
  ): Boolean {
    if (existingCoverFile(libraryItemId) != null) return true
    if (coverUrl.isBlank()) return false

    val myDeferred = CompletableDeferred<Boolean>()
    val existingDeferred = inFlight.putIfAbsent(libraryItemId, myDeferred)
    if (existingDeferred != null) {
      return existingDeferred.await()
    }

    return try {
      val saved = withContext(dispatcherProvider.io) {
        fetchAndPersistCover(libraryItemId, coverUrl, allowNetwork)
      }
      myDeferred.complete(saved)
      saved
    } catch (t: Throwable) {
      myDeferred.complete(false)
      if (t is kotlinx.coroutines.CancellationException) throw t
      wbark(throwable = t) { "Failed to persist offline cover for $libraryItemId" }
      false
    } finally {
      inFlight.remove(libraryItemId, myDeferred)
    }
  }

  private suspend fun fetchAndPersistCover(
    libraryItemId: LibraryItemId,
    coverUrl: String,
    allowNetwork: Boolean,
  ): Boolean {
    if (existingCoverFile(libraryItemId) != null) return true

    val imageLoader = SingletonImageLoader.get(application)
    val diskCache = imageLoader.diskCache

    // Promote high-resolution cached renditions immediately without touching the network.
    if (diskCache != null && promoteFromDiskCache(libraryItemId, coverUrl, diskCache, HIGH_RES_BUCKETS)) {
      return true
    }

    if (!allowNetwork) {
      return diskCache != null && promoteFromDiskCache(libraryItemId, coverUrl, diskCache, ALL_BUCKETS)
    }

    val sizedUrl = CoverUrls.sized(coverUrl, CoverUrls.ARTWORK_WIDTH)
    val result = imageLoader.execute(
      ImageRequest.Builder(application)
        .data(sizedUrl)
        .size(CoverUrls.ARTWORK_WIDTH)
        .build(),
    )

    if (result !is SuccessResult) {
      return diskCache != null && promoteFromDiskCache(libraryItemId, coverUrl, diskCache, ALL_BUCKETS)
    }

    val resolvedData = result.request.data as? String
    if (diskCache != null && resolvedData != null && copySnapshot(diskCache, resolvedData, libraryItemId)) {
      return true
    }
    if (diskCache != null && promoteFromDiskCache(libraryItemId, coverUrl, diskCache, ALL_BUCKETS)) {
      return true
    }

    // Fallback when Coil satisfied the request purely from memory cache.
    return writeBitmapFallback(libraryItemId, result.image.toBitmap())
  }

  private fun promoteFromDiskCache(
    libraryItemId: LibraryItemId,
    coverUrl: String,
    diskCache: DiskCache,
    buckets: List<Int>,
  ): Boolean {
    val baseUrl = coverUrl.substringBefore('?').takeIf { it != coverUrl }
    val sourceUrls = listOfNotNull(coverUrl, baseUrl)
    val candidates = buildList {
      for (src in sourceUrls) {
        for (width in buckets) {
          add(CoverUrls.sized(src, width))
        }
        add(CoverUrls.raw(src))
        add(src)
      }
    }.distinct()

    for (key in candidates) {
      if (copySnapshot(diskCache, key, libraryItemId)) {
        return true
      }
    }
    return false
  }

  private fun copySnapshot(
    diskCache: DiskCache,
    cacheKey: String,
    libraryItemId: LibraryItemId,
  ): Boolean {
    val snapshot = diskCache.openSnapshot(cacheKey) ?: return false
    return snapshot.use { snap ->
      val sourceFile = snap.data.toFile()
      if (!sourceFile.isFile || sourceFile.length() <= 0L) return@use false
      copyToPermanentFile(sourceFile, coverFileFor(libraryItemId))
    }
  }

  private fun copyToPermanentFile(source: File, target: File): Boolean {
    coversDir.mkdirs()
    val tmp = File.createTempFile(target.nameWithoutExtension + ".", TMP_EXT, coversDir)
    return try {
      source.inputStream().use { input ->
        tmp.outputStream().use { output ->
          input.copyTo(output)
        }
      }
      if (tmp.length() <= 0L) {
        tmp.delete()
        false
      } else {
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
        target.isFile && target.length() > 0L
      }
    } catch (t: Throwable) {
      tmp.delete()
      false
    }
  }

  private fun writeBitmapFallback(libraryItemId: LibraryItemId, bitmap: Bitmap): Boolean {
    val target = coverFileFor(libraryItemId)
    coversDir.mkdirs()
    val tmp = File.createTempFile(target.nameWithoutExtension + ".", TMP_EXT, coversDir)
    return try {
      val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
      } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
      }
      tmp.outputStream().use { out ->
        if (!bitmap.compress(format, 92, out)) return false
      }
      if (tmp.length() <= 0L) {
        tmp.delete()
        false
      } else {
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
        target.isFile && target.length() > 0L
      }
    } catch (t: Throwable) {
      tmp.delete()
      false
    }
  }

  private fun coverFileFor(libraryItemId: LibraryItemId): File =
    File(coversDir, "${encodeKey(libraryItemId)}$COVER_EXT")

  private fun encodeKey(libraryItemId: LibraryItemId): String =
    Base64.encodeToString(
      libraryItemId.toByteArray(Charsets.UTF_8),
      Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )

  private fun decodeKey(encoded: String): LibraryItemId? =
    runCatching {
      Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        .toString(Charsets.UTF_8)
    }.getOrNull()

  private companion object : Corked("AndroidOfflineCoverStore") {
    const val COVERS_DIR_NAME = "offlineCovers"
    const val COVER_EXT = ".img"
    const val TMP_EXT = ".tmp"
    val HIGH_RES_BUCKETS = listOf(CoverUrls.ARTWORK_WIDTH, 1600, 800)
    val ALL_BUCKETS = listOf(CoverUrls.ARTWORK_WIDTH, 1600, 800, 600, 400, 300, 200)
  }
}
