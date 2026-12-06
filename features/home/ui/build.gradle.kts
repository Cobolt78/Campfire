// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

plugins {
  id("app.campfire.ui")
}

kotlin {
  sourceSets {
    commonMain {
      dependencies {
        api(projects.features.home.api)
        api(projects.features.libraries.api)
        api(projects.features.user.api)
        api(projects.infra.offline.api)
        api(projects.ui.appbar)
        api(projects.ui.navigation.api)

        implementation(projects.data.bookinfo.api)
        implementation(projects.features.discover.api)
        implementation(projects.features.series.api)
        implementation(projects.infra.audioplayer.api)
        implementation(projects.infra.updates.api)

        implementation(libs.compose.components.resources)
        implementation(libs.kotlinx.datetime)
      }
    }

    commonTest {
      dependencies {
        implementation(projects.common.test)
        implementation(projects.data.analytics.test)
        implementation(projects.data.bookinfo.test)
        implementation(projects.features.libraries.test)
        implementation(projects.features.series.test)
        implementation(projects.features.settings.test)
        implementation(projects.features.user.test)
        implementation(projects.infra.offline.test)
        implementation(libs.bundles.test.common)
        implementation(libs.bundles.test.ui)
      }
    }
  }
}
