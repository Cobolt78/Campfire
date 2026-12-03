// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.offline

import app.campfire.audioplayer.offline.OfflineCoverStore
import app.campfire.core.di.AppScope
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class NoOpOfflineCoverStore : OfflineCoverStore {
  override fun offlineCoverUriFor(libraryItemId: LibraryItemId): String? = null
  override fun prefetch(item: LibraryItem) = Unit
  override fun delete(libraryItemId: LibraryItemId) = Unit
}
