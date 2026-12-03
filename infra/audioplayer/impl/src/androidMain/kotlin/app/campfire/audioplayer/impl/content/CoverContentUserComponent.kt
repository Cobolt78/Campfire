// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.content

import app.campfire.account.api.UrlHydrator
import app.campfire.audioplayer.offline.OfflineCoverStore
import app.campfire.core.di.AppScope
import app.campfire.core.di.UserScope
import dev.zacsweers.metro.ContributesTo

@ContributesTo(AppScope::class)
interface CoverContentAppComponent {
  val offlineCoverStore: OfflineCoverStore
}

@ContributesTo(UserScope::class)
interface CoverContentUserComponent {
  val urlHydrator: UrlHydrator
}
