// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.offline

import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId

/**
 * Persistent local storage for cover artwork belonging to offline-downloaded items.
 *
 * Unlike Coil's HTTP disk cache (which lives in the OS cache directory and is LRU-evicted), covers
 * stored here live alongside offline audio downloads and remain available offline at every
 * display size until the download is deleted.
 */
interface OfflineCoverStore {

  /**
   * Returns a local `file://` URI for the permanently stored cover of [libraryItemId] if present
   * on disk, or `null` otherwise.
   */
  fun offlineCoverUriFor(libraryItemId: LibraryItemId): String?

  /**
   * Asynchronously ensures the cover for [item] is saved into permanent offline storage.
   */
  fun prefetch(item: LibraryItem)

  /**
   * Removes any permanently stored offline cover for [libraryItemId].
   */
  fun delete(libraryItemId: LibraryItemId)
}
