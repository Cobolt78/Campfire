// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

plugins {
  id("app.campfire.ui")
}

kotlin {
  sourceSets {
    commonMain {
      dependencies {
        implementation(projects.features.playlists.api)
        implementation(projects.features.search.api)
        implementation(projects.features.series.api)
        implementation(projects.features.user.api)
        implementation(projects.infra.offline.api)
        implementation(projects.ui.appbar)

        implementation(libs.compose.components.resources)

        implementation(libs.circuitx.overlays)
      }
    }

    commonTest {
      dependencies {
        implementation(projects.common.test)
        implementation(projects.data.analytics.test)
        implementation(projects.features.series.test)
        implementation(projects.features.user.test)
        implementation(projects.infra.audioplayer.test)
        implementation(projects.infra.offline.test)
        implementation(libs.molecule)
        implementation(libs.bundles.test.common)
        implementation(libs.bundles.test.ui)
      }
    }
  }
}
