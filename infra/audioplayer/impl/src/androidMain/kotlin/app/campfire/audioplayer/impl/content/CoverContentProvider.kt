// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.content

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import app.campfire.account.api.UrlHydrator
import app.campfire.core.di.ComponentHolder
import app.campfire.core.image.CoverUrls
import app.campfire.core.logging.Corked
import app.campfire.core.logging.loggableUrl
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import coil3.imageLoader
import coil3.request.ImageRequest
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class CoverContentProvider : ContentProvider() {

  override fun onCreate(): Boolean = true

  override fun getType(uri: Uri): String = "image/*"

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    if (mode != "r") {
      throw SecurityException("CoverContentProvider only supports read mode, got '$mode' for $uri")
    }

    val ctx = context
      ?: throw FileNotFoundException("ContentProvider has no context")

    val (type, id) = parseCoverUriRequest(uri.pathSegments, uri.encodedQuery)
      ?: throw FileNotFoundException("Invalid cover URI: $uri")

    // A downloaded item's kept cover works offline, and survives the OS clearing the cache
    if (type == PATH_ITEMS) {
      offlineCover(id)?.let { path ->
        val file = File(path)
        if (file.isImageHeader()) {
          dbark { "Kept cover for $uri found" }
          return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
      }
    }

    // Verify the requested entity exists in the active user's local database before issuing any
    // authenticated network request via Coil.
    if (!entityExistsLocally(type, id)) {
      throw FileNotFoundException("Unknown cover entity for $uri")
    }

    // The app's image loader rewrites server cover URLs to request a sized rendition, and that rewritten
    // URL is the disk cache key — so look up (and warm) the same rendition it would produce.
    val url = resolveRemoteUrl(type, id)
      ?.let { CoverUrls.sized(it, CoverUrls.ARTWORK_WIDTH) }
      ?: throw FileNotFoundException("Unable to resolve remote URL for $uri")

    val loader = ctx.imageLoader
    val cache = loader.diskCache
      ?: throw FileNotFoundException("Coil disk cache is not configured")

    cache.openSnapshot(url)?.use { snapshot ->
      val file = snapshot.data.toFile()
      if (!file.isImageHeader()) {
        throw FileNotFoundException("Cached cover is not a valid image for $uri")
      }
      dbark { "Cover snapshot for ${url.loggableUrl} found" }
      return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    return runBlocking {
      dbark { "Requesting cover snapshot for ${url.loggableUrl}" }
      val warmed = withTimeoutOrNull(CoverFetchTimeout) {
        loader.execute(
          ImageRequest.Builder(ctx)
            .data(url)
            .size(CoverUrls.ARTWORK_WIDTH)
            .build(),
        )
      }
      if (warmed == null) {
        wbark { "Timeout warming cover for $uri" }
        throw FileNotFoundException("Timed out fetching cover for $uri")
      }
      cache.openSnapshot(url)?.use { snapshot ->
        val file = snapshot.data.toFile()
        if (!file.isImageHeader()) {
          throw FileNotFoundException("Fetched cover is not a valid image for $uri")
        }
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      } ?: throw FileNotFoundException("Cover not present in cache after fetch for $uri")
    }
  }

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor? = null

  override fun insert(uri: Uri, values: ContentValues?): Uri? = null

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int = 0

  override fun delete(
    uri: Uri,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int = 0

  private fun offlineCover(id: String): String? {
    val offlineCovers = ComponentHolder.maybeComponent<CoverContentUserComponent>()?.offlineCovers
      ?: return null
    return runBlocking { offlineCovers.get(id) }?.path?.takeIf { File(it).isFile }
  }

  private fun entityExistsLocally(type: String, id: String): Boolean {
    val db = ComponentHolder.maybeComponent<CoverContentUserComponent>()?.db ?: return false
    return runBlocking {
      when (type) {
        PATH_ITEMS -> db.libraryItemsQueries.selectMediaTypeForId(id).awaitAsOneOrNull() != null
        PATH_AUTHORS -> db.authorsQueries.selectForId(id).awaitAsOneOrNull() != null
        else -> false
      }
    }
  }

  private fun resolveRemoteUrl(type: String, id: String): String? {
    val hydrator = ComponentHolder.maybeComponent<CoverContentUserComponent>()?.urlHydrator
      ?: return null
    return runCatching { hydrator.hydrate(type, id) }.getOrNull()
  }

  private fun UrlHydrator.hydrate(type: String, id: String): String? = when (type) {
    PATH_ITEMS -> hydrateLibraryItem(id)
    PATH_AUTHORS -> hydrateAuthor(id)
    else -> null
  }

  internal companion object : Corked("CoverContentProvider") {
    val CoverFetchTimeout = 8.seconds
    private val VALID_COVER_ENTITY_ID = Regex("^[A-Za-z0-9_-]{1,128}$")

    internal fun parseCoverUriRequest(segments: List<String>, rawQuery: String?): Pair<String, String>? {
      if (!rawQuery.isNullOrEmpty()) return null
      if (segments.size != 2) return null
      val type = segments[0]
      val id = segments[1]
      if (type != PATH_ITEMS && type != PATH_AUTHORS) return null
      if (!VALID_COVER_ENTITY_ID.matches(id)) return null
      return type to id
    }

    internal fun hasValidImageMagic(header: ByteArray, length: Int): Boolean {
      if (length < 4) return false
      // JPEG: FF D8 FF
      if (
        header[0] == 0xFF.toByte() &&
        header[1] == 0xD8.toByte() &&
        header[2] == 0xFF.toByte()
      ) {
        return true
      }
      // PNG: 89 50 4E 47
      if (
        header[0] == 0x89.toByte() &&
        header[1] == 0x50.toByte() &&
        header[2] == 0x4E.toByte() &&
        header[3] == 0x47.toByte()
      ) {
        return true
      }
      // GIF: "GIF8"
      if (
        header[0] == 'G'.code.toByte() &&
        header[1] == 'I'.code.toByte() &&
        header[2] == 'F'.code.toByte() &&
        header[3] == '8'.code.toByte()
      ) {
        return true
      }
      // WebP: "RIFF" .... "WEBP"
      if (
        length >= 12 &&
        header[0] == 'R'.code.toByte() &&
        header[1] == 'I'.code.toByte() &&
        header[2] == 'F'.code.toByte() &&
        header[3] == 'F'.code.toByte() &&
        header[8] == 'W'.code.toByte() &&
        header[9] == 'E'.code.toByte() &&
        header[10] == 'B'.code.toByte() &&
        header[11] == 'P'.code.toByte()
      ) {
        return true
      }
      // ISO BMFF (AVIF/HEIC/HEIF): .... "ftyp"
      if (
        length >= 8 &&
        header[4] == 'f'.code.toByte() &&
        header[5] == 't'.code.toByte() &&
        header[6] == 'y'.code.toByte() &&
        header[7] == 'p'.code.toByte()
      ) {
        return true
      }
      return false
    }

    internal fun File.isImageHeader(): Boolean {
      if (!isFile || length() < 4L) return false
      return runCatching {
        FileInputStream(this).use { input ->
          val header = ByteArray(12)
          val read = input.read(header)
          hasValidImageMagic(header, read)
        }
      }.getOrDefault(false)
    }
  }
}
