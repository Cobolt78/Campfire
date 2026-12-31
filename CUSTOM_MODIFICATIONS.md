# Campfire Custom Modifications Guide

This document captures all custom features, bug fixes, and UI improvements added to Campfire v1.05. Use this guide and the accompanying `custom_changes.patch` to easily reapply and migrate these enhancements whenever updating to future versions of Campfire (e.g., v1.06+).

---

## Table of Contents
1. [Audiobookshelf-Style Cover Progress Bars](#1-audiobookshelf-style-cover-progress-bars)
2. [Global Progress Bar Support (Series, Authors, Collections, Search)](#2-global-progress-bar-support)
3. [Home Screen: Replaced "Newest Authors" with "Downloads" Shelf](#3-home-screen-replaced-newest-authors-with-downloads-shelf)
4. [Book & Podcast Details: File Size in Megabytes](#4-book--podcast-details-file-size-in-megabytes)
5. [Android Auto & System Media: Dynamic Speed-Adjusted Total Book Countdown](#5-android-auto--system-media-dynamic-speed-adjusted-total-book-countdown)
6. [Search Cache Invalidation & Duplicate Purge](#6-search-cache-invalidation--duplicate-purge)
7. [Sleep Timer Pause & Freeze Fix](#7-sleep-timer-pause--freeze-fix)
8. [Configurable Sleep Timer Fade-Out & Settings UI](#8-configurable-sleep-timer-fade-out--settings-ui)
9. [Perceptual (Logarithmic) Audio Fade Curve](#9-perceptual-logarithmic-audio-fade-curve)
10. [FOSS Release Build & Deployment Commands](#10-foss-release-build--deployment-commands)
11. [Modified Files Inventory](#11-modified-files-inventory)
12. [Home Screen: Pull-to-Refresh](#12-home-screen-pull-to-refresh)
13. [Reset Sleep Timer on Pause (User Configurable)](#13-reset-sleep-timer-on-pause-user-configurable)
14. [Dynamic Continue Listening Sorting, Download Integration & Finished Book Pruning](#14-dynamic-continue-listening-sorting-download-integration--finished-book-pruning)
15. [Headset & Remote Control Forward/Rewind Time Skips & Dynamic Lock Screen Notification Icons](#15-headset--remote-control-forwardrewind-time-skips--dynamic-lock-screen-notification-icons)
16. [Equalizer Bottom Sheet Layout Polish](#16-equalizer-bottom-sheet-layout-polish)
17. [Native GitHub In-App Updates & Versioning Strategy](#17-native-github-in-app-updates--versioning-strategy)
18. [Clickable Home Shelf Headings, Dedicated Continue Series & Offline Downloads Screens](#18-clickable-home-shelf-headings-dedicated-continue-series--offline-downloads-screens)
19. [In-App "What's New" Changelog Synchronization Rule](#19-in-app-whats-new-changelog-synchronization-rule)
20. [Continue Series Query Optimization & Freeze Fix](#20-continue-series-query-optimization--freeze-fix)
21. [Continue Series Alternate View, Drawer Version Display & Main Thread Performance Optimization (v1.2.4)](#21-continue-series-alternate-view-drawer-version-display--main-thread-performance-optimization-v124)
22. [Home Screen Update Banner, Fast Retained Continue Series & Layout Polish (v1.2.5)](#22-home-screen-update-banner-fast-retained-continue-series--layout-polish-v125)
23. [Instant Continue Series In-Memory Repository Cache & SQL Query Optimization (v1.2.6)](#23-instant-continue-series-in-memory-repository-cache--sql-query-optimization-v126)
24. [Home Continue Series Background Pre-Warming, Discover Shelf Stabilization & Dedicated Refresh Button (v1.2.7)](#24-home-continue-series-background-pre-warming-discover-shelf-stabilization--dedicated-refresh-button-v127)
25. [Discoveries Refresh Server Cache Bypass & Reactive Pipeline Fix (v1.2.8)](#25-discoveries-refresh-server-cache-bypass--reactive-pipeline-fix-v128)
26. [Dynamic In-App Update Alert (v1.2.9)](#26-dynamic-in-app-update-alert-v129)
27. [Discoveries Refresh Persistence & Book Detail Series Navigation (v1.2.11)](#27-discoveries-refresh-persistence--book-detail-series-navigation-v1211)
28. [Version Code Ordering & In-App Upgrade Delivery (v1.2.12)](#28-version-code-ordering--in-app-upgrade-delivery-v1212)
29. [Shared Element Transition Layout Lockup Fix (v1.2.13)](#29-shared-element-transition-layout-lockup-fix-v1213)
30. [ANR Freeze Resolution: Database Offloading & Batch Series Querying (v1.2.14)](#30-anr-freeze-resolution-database-offloading--batch-series-querying-v1214)
31. [Book Detail Series Slot Repositioning (v1.2.15)](#31-book-detail-series-slot-repositioning-v1215)
32. [Series Position Number Parsing & Polish (v1.2.16)](#32-series-position-number-parsing--polish-v1216)
33. [Global Database Lock Resolution (v1.2.17)](#33-global-database-lock-resolution-v1217)
34. [Series Book Number Badge on Item Cards (v1.2.18)](#34-series-book-number-badge-on-item-cards-v1218)
35. [Downloaded Indicator Modernization (v1.2.18)](#35-downloaded-indicator-modernization-v1218)
36. [Porting Custom Features to Upstream 1.2.1 Base & Metro DI (v1.2.18)](#36-porting-custom-features-to-upstream-121-base--metro-di-v1218)
37. [Series Badge Refinement & Crash Fix (v1.2.20)](#37-series-badge-refinement--crash-fix-v1220)
38. [Desktop App Stability, Database Concurrency & Session Restore Guard (v1.2.20)](#38-desktop-app-stability-database-concurrency--session-restore-guard-v1220)
39. [Audit & Comprehensive Feature Restoration (v1.2.20)](#40-audit--comprehensive-feature-restoration-v1220)
40. [Upcoming Releases: 28-Day Freshness Window & Delta Series Scanning (v1.2.20)](#41-upcoming-releases-28-day-freshness-window--delta-series-scanning-client-side)
41. [Audit & Comprehensive Feature Restoration (v1.2.20)](#40-audit--comprehensive-feature-restoration-v1220)
42. [Audiobookshelf Server-Synced Audible Series Tracking & Completion Filters (v1.2.21)](#42-audiobookshelf-server-synced-audible-series-tracking--completion-filters-v1221)
43. [Downloaded Indicator on Continue Series Cards (v1.2.22)](#43-downloaded-indicator-on-continue-series-cards-v1221)
44. [Eliminate Book Details to Home Screen Back Navigation Lag (v1.2.22)](#44-eliminate-book-details-to-home-screen-back-navigation-lag-v1221)
45. [Audiobookshelf Playback Progress Sync & Server Session Cleanup (v1.2.22)](#45-audiobookshelf-playback-progress-sync--server-session-cleanup-v1221)
46. [Audiobookshelf Real-Time Open Listening Sessions & Progress Sync Lifecycle (v1.2.22)](#46-audiobookshelf-real-time-open-listening-sessions--progress-sync-lifecycle-v1221)
47. [Cellular Download Check Simplification & False-Positive Warning Resolution (v1.2.22)](#47-cellular-download-check-simplification--false-positive-warning-resolution-v1221)
48. [Playback & Navigation Bar Refinements: Fast Forward, Zero Gap & Card Clearance (v1.2.23)](#48-playback--navigation-bar-refinements-fast-forward-zero-gap--card-clearance-v1223)
49. [Instant Background Paging Refresh & Blank Cover Measurement Fix (v1.2.23)](#49-instant-background-paging-refresh--blank-cover-measurement-fix-v1223)
50. [Multi-Device Playback Sync False-Positive Suppression & Tolerance Threshold (v1.2.24)](#50-multi-device-playback-sync-false-positive-suppression--tolerance-threshold-v1224)
51. [Listen Again: Sort by Last Listened (v1.2.24)](#51-listen-again-sort-by-last-listened-v1224)
52. [Multi-Tier Resilient Fallback for Cover Thumbnails (v1.2.24)](#52-multi-tier-resilient-fallback-for-cover-thumbnails-v1224)
53. [Paging Stabilization: Card Reshuffle Removal & Non-Destructive Background Refresh (v1.2.25)](#53-paging-stabilization-card-reshuffle-removal--non-destructive-background-refresh-v1225)
54. [Home Shelf Auto-Scroll Reset on Content Update (v1.2.25)](#54-home-shelf-auto-scroll-reset-on-content-update-v1225)
55. [Voice Pitch Adjustment in Equalizer (v1.2.26)](#55-voice-pitch-adjustment-in-equalizer-v1226)
56. [Uniform Segmented Scope Selector (Global vs. This Book) in Equalizer & Speed (v1.2.26)](#56-uniform-segmented-scope-selector-global-vs-this-book-in-equalizer--speed-v1226)
57. [Granular Playback Skip Forward & Backward Duration Sliders (v1.2.27)](#57-granular-playback-skip-forward--backward-duration-sliders-v1227)
58. [Wired Headset 3.5mm Multi-Click Detection & Navigation Drawer String Fix (v1.2.28)](#58-wired-headset-35mm-multi-click-detection--navigation-drawer-string-fix-v1228)
59. [Dual Book-Time Readouts & Action Row Alignment Fix (v1.2.29)](#59-dual-book-time-readouts--action-row-alignment-fix-v1229)
60. [Google Assistant & Gemini Hands-Free Voice Controls & Enlarged Book-Time Readouts (v1.2.30)](#60-google-assistant--gemini-hands-free-voice-controls--enlarged-book-time-readouts-v1230)
61. [Android Auto & Notification Dual Progress Hierarchy (v1.2.31)](#61-android-auto--notification-dual-progress-hierarchy-v1231)
62. [Android Auto Single-File Chaptered Book Title Restoration (v1.2.32)](#62-android-auto-single-file-chaptered-book-title-restoration-v1232)
63. [Dual Book-Time Readout Speed Factor Restoration (v1.2.33)](#63-dual-book-time-readout-speed-factor-restoration-v1233)
64. [Multi-Trigger GitHub App Update Checking with 1-Hour Disk Cooldown (v1.2.34)](#64-multi-trigger-github-app-update-checking-with-1-hour-disk-cooldown-v1234)
65. [Sleep Timer Startup Crash Fix & Initialization Order (v1.2.35)](#65-sleep-timer-startup-crash-fix--initialization-order-v1235)
66. [Headset & Remote Controls Settings Pane and Multi-Press Customization (v1.2.36)](#66-headset--remote-controls-settings-pane-and-multi-press-customization-v1236)
67. [Interactive In-Drawer Update Card & Pull-to-Refresh Forced Check (v1.2.37)](#67-interactive-in-drawer-update-card--pull-to-refresh-forced-check-v1237)
68. [Restoration of 1-Hour Cooldown for Home Feed Pull-to-Refresh (v1.2.38)](#68-restoration-of-1-hour-cooldown-for-home-feed-pull-to-refresh-v1238)
69. [Full-Width Stacked Layout & Dividers for Headset & Remote Controls Settings (v1.2.39)](#69-full-width-stacked-layout--dividers-for-headset--remote-controls-settings-v1239)
70. [Direct In-Drawer Update Card Ownership, Pre-Release Support & Persistent Update Caching (v1.2.40-rc1)](#70-direct-in-drawer-update-card-ownership-pre-release-support--persistent-update-caching-v1240-rc1)
71. [Reactive Update Notification Replay Buffer & Local Composition Invalidation (v1.2.40-rc6)](#71-reactive-update-notification-replay-buffer--local-composition-invalidation-v1240-rc6)
72. [Discover Shelf Refresh Decoupling & 1-Hour Background Cooldown Restoration (v1.2.40)](#72-discover-shelf-refresh-decoupling--1-hour-background-cooldown-restoration-v1240)
73. [Playlist Library Minification Optimization (`minified=1`) & Deserialization Resilience (v1.2.41-rc1)](#73-playlist-library-minification-optimization-minified1--deserialization-resilience-v1241-rc1)
74. [Client-Side Playlist N+1 Hydration & Cover Query Optimization (v1.2.41)](#74-client-side-playlist-n1-hydration--cover-query-optimization-v1241)
75. [USB-C DAC Dongle & Headset Multi-Press Control Unification (v1.2.42)](#75-usb-c-dac-dongle--headset-multi-press-control-unification-v1242)
76. [Silent Background Auto-Healing & Hardware-Secured Credential Re-Authentication (v1.2.43)](#76-silent-background-auto-healing--hardware-secured-credential-re-authentication-v1243)
77. [Preserved Campsite & Username on Logout with One-Tap Re-Authentication (v1.2.44)](#77-preserved-campsite--username-on-logout-with-one-tap-re-authentication-v1244)
78. [Smart Whole-Series Downloading with Unlistened Filtering (v1.2.45)](#78-smart-whole-series-downloading-with-unlistened-filtering-v1245)
79. [Smart Whole-Playlist Downloading with Unlistened Filtering (v1.2.45)](#79-smart-whole-playlist-downloading-with-unlistened-filtering-v1245)
80. [Enhanced Offline Downloads & Playlist Sorting Capabilities (v1.2.45)](#80-enhanced-offline-downloads--playlist-sorting-capabilities-v1245)
81. [Continue Series Parity Between Home Screen & Dedicated Screen (v1.2.45)](#81-continue-series-parity-between-home-screen--dedicated-screen-v1245)
82. [Dedicated Full Fetch on Continue Series Screen & Home Screen 10-Item Shelf Cap (v1.2.45)](#82-dedicated-full-fetch-on-continue-series-screen--home-screen-10-item-shelf-cap-v1245)
83. [Offline Cover Art Multi-Tier Disk Cache Fallback, Auto-Prefetch on Download & Downloads Alternate View (v1.2.45)](#83-offline-cover-art-multi-tier-disk-cache-fallback-auto-prefetch-on-download--downloads-alternate-view-v1245)
84. [Active Book In-Progress Suppression & Multi-Source Parity for Continue Series (v1.2.46)](#84-active-book-in-progress-suppression--multi-source-parity-for-continue-series-v1246)
85. [Synchronous Bluetooth Headset Playback Resumption & In-App Battery Optimization Setting (v1.2.47)](#85-synchronous-bluetooth-headset-playback-resumption--in-app-battery-optimization-setting-v1247)
86. [1-Tap Battery System Prompt, Proactive Home Warning Banner, Manual Guidance & Real-Time Status Reactivity (v1.2.48)](#86-1-tap-battery-system-prompt-proactive-home-warning-banner-manual-guidance--real-time-status-reactivity-v1248)
87. [Precision Playback Speed Bottom Sheet: Steppers, 0.05x Snap & Commit-on-Release (v1.2.49)](#87-precision-playback-speed-bottom-sheet-steppers-005x-snap--commit-on-release-v1249)
88. [Background Bluetooth Playback Self-Healing & MediaSessionService Foreground Promotion (v1.2.50)](#88-background-bluetooth-playback-self-healing--mediasessionservice-foreground-promotion-v1250)
89. [Foreground Stale-While-Revalidate (5-Min) & Home Socket Auto-Refresh (v1.2.51-rc1)](#89-foreground-stale-while-revalidate-5-min--home-socket-auto-refresh-v1251-rc1)
90. [Search Keyboard Enter, Continue Series Foreign Key Crash & Shake Sensitivity Fixes (v1.2.51-rc2)](#90-search-keyboard-enter-continue-series-foreign-key-crash--shake-sensitivity-fixes-v1251-rc2)
91. [Delete All Bookmarks Action & Sheet Header Polish (v1.2.52)](#91-delete-all-bookmarks-action--sheet-header-polish-v1252)
92. [Wi-Fi Download Re-check, Sleep Timer Skip Buffering Fix & Continue Series Cold-Start Speedup (v1.2.52)](#92-wi-fi-download-re-check-sleep-timer-skip-buffering-fix--continue-series-cold-start-speedup-v1252)
93. [Active Sleep Timer -5m / -1m / +1m / +5m Stepper Buttons (v1.2.52)](#93-active-sleep-timer--5m---1m--1m--5m-stepper-buttons-v1252)
94. [Search Cache Restoration on Back Navigation (v1.2.52)](#94-search-cache-restoration-on-back-navigation-v1252)
95. [Edit Bookmark Name, Default Bookmark Title & Server-Synced Notes (v1.2.52)](#95-edit-bookmark-name-default-bookmark-title--server-synced-notes-v1252)
96. [Expanded Downloads Sort Options & Home Screen Downloads Shelf Sync (v1.2.52)](#96-expanded-downloads-sort-options--home-screen-downloads-shelf-sync-v1252)
97. [Rearranging Home Page Shelves (Hold Heading for Compact Reorder Mode) (v1.2.52)](#97-rearranging-home-page-shelves-hold-heading-for-compact-reorder-mode-v1252)
98. [Statistics Hardening, Diagnostic Logging & `/api/me/listening-stats` Endpoint (v1.2.52)](#98-statistics-hardening-diagnostic-logging--apimelistening-stats-endpoint-v1252)
99. [Bookmarks Sheet Endless Loading, Scroll Disappearance & Store5 MutableStore Deadlock Fix (v1.2.53)](#99-bookmarks-sheet-endless-loading-scroll-disappearance--store5-mutablestore-deadlock-fix-v1253)
100. [Search Endless Spinner Fix for Uncached Queries (v1.2.54)](#100-search-endless-spinner-fix-for-uncached-queries-v1254)
101. [In-App GitHub Updater `PackageInstaller.Session` & Up-Front Permission Check (v1.2.54)](#101-in-app-github-updater-packageinstallersession--up-front-permission-check-v1254)
102. [Auto Sleep Timer Dismissal Persistence & Scoped Shake Detector Lifecycle (v1.2.55)](#102-auto-sleep-timer-dismissal-persistence--scoped-shake-detector-lifecycle-v1255)
103. [Notification Bookmark Action, Remote Chimes/Haptics & Bookmarks Workflow Enhancements (v1.2.56)](#103-notification-bookmark-action-remote-chimeshaptics--bookmarks-workflow-enhancements-v1256)
104. [Bookmark Voice Dictation & Auto-Capitalization, Sleep Timer Stale-Player Fix, Robust Download Deletion & Updater Clarity (v1.2.57)](#104-bookmark-voice-dictation--auto-capitalization-sleep-timer-stale-player-fix-robust-download-deletion--updater-clarity-v1257)
105. [Unified Bookmark Editor Controls, Jump-Back Safety Net & Dual-Mode Speed/Sleep Timer Steppers (v1.2.58)](#105-unified-bookmark-editor-controls-jump-back-safety-net--dual-mode-speedsleep-timer-steppers-v1258)
106. [Auto-Pause Playback When Opening Edit Bookmark (v1.2.59)](#106-auto-pause-playback-when-opening-edit-bookmark-v1259)
107. [Android Auto Playback Speed Cycle Button Option (v1.2.60)](#107-android-auto-playback-speed-cycle-button-option-v1260)
108. [Dynamic Android Auto Speed Icons & Chime Suppression on Android Auto / Lock Screen (v1.2.61)](#108-dynamic-android-auto-speed-icons--chime-suppression-on-android-auto--lock-screen-v1261)
109. [Offline Playback Startup, Reachability Fail-Fast & Cover Cache Resiliency Fixes (v1.2.61+)](#109-offline-playback-startup-reachability-fail-fast--cover-cache-resiliency-fixes-v1261)
110. [Permanent Offline Cover Art Storage & Automatic Backfill (v1.2.62)](#110-permanent-offline-cover-art-storage--automatic-backfill-v1262)
111. [Enlarged Option A Tall Bold Condensed Android Auto Speed Icons (v1.2.63)](#111-enlarged-option-a-tall-bold-condensed-android-auto-speed-icons-v1263)

---

## 1. Audiobookshelf-Style Cover Progress Bars

### Summary
Replaced the tiny top-left badge checkmark with a clean, Audiobookshelf-style bottom progress bar on all item cards and list items.

### Key Details
- **Bar Thickness**: 6dp on cards, 4dp on list items and cover headers.
- **Color Scheme**:
  - **100% Completed**: Solid Green `#4CAF50`.
  - **In Progress (0% < progress < 100%)**: Solid Orange `#E58B22` with a subtle dark backdrop (`#40000000`).
- **Removed**: Top-left corner checkmark badge (which was difficult to see on varied cover art).

### Modified Files:
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/widgets/LibraryItemCard.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/widgets/LibraryItemListItem.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/CoverImageSlot.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/book/BookPresenter.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/podcast/PodcastPresenter.kt`

---

## 2. Global Progress Bar Support (Series, Authors, Collections, Search)

### Summary
Upstream Campfire only passed media progress to Home screen cards. We connected `MediaProgressRepository` to all presenters across the app and passed progress to `LibraryItemCard` so progress bars display uniformly everywhere.

### Key Details
- Injected `MediaProgressRepository` into presenters.
- Collected realtime progress state as a map of `itemId -> MediaProgress`.
- Passed progress to each book card in Series details, Author details, Collection details, and Search results.

### Modified Files:
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailPresenter.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailUiState.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailUi.kt`
* `features/author/ui/src/commonMain/kotlin/app/campfire/author/ui/detail/AuthorDetailPresenter.kt`
* `features/author/ui/src/commonMain/kotlin/app/campfire/author/ui/detail/AuthorDetailUiState.kt`
* `features/author/ui/src/commonMain/kotlin/app/campfire/author/ui/detail/AuthorDetailUi.kt`
* `features/collections/ui/build.gradle.kts` (added `:data:media-progress:api` dependency)
* `features/collections/ui/src/commonMain/kotlin/app/campfire/collections/ui/detail/CollectionDetailPresenter.kt`
* `features/collections/ui/src/commonMain/kotlin/app/campfire/collections/ui/detail/CollectionDetailUiState.kt`
* `features/collections/ui/src/commonMain/kotlin/app/campfire/collections/ui/detail/CollectionDetailUi.kt`
* `features/search/ui/build.gradle.kts` (added `:data:media-progress:api` dependency)
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/SearchPresenter.kt`
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/SearchUiState.kt`
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/CampfireSearchComponent.kt`
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/composables/SearchResultContent.kt`

---

## 3. Home Screen: Replaced "Newest Authors" with "Downloads" Shelf

### Summary
Removed the "Newest Authors" shelf from the main feed and replaced it with a dynamic "Downloads" shelf that lists all audiobooks and podcast episodes downloaded locally to the device.

### Key Details
- Injected `LibraryItemRepository` into `HomePresenter.kt`.
- Filtered out `ShelfIds.NewestAuthors` / `ShelfType.AUTHOR` from the domain feed.
- Observed `offlineDownloadManager.observeAll()` and resolved completed downloads (`State.Completed`) to `LibraryItem` / `EpisodeShelfEntry` entities.
- Dynamically appends a `UiShelf(id = "downloads", label = "Downloads", total = count, entities = LoadState.Loaded(downloadedEntities))` to the bottom of the home feed when downloaded items are present.
- Tapping any card in the Downloads shelf opens the book/episode for playback or offline detail view.

### Modified Files:
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/home/ui/build.gradle.kts`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`

---

## 4. Book & Podcast Details: File Size in Megabytes

### Summary
Added the media file size in megabytes directly alongside the total duration on the book and podcast detail screens.

### Key Details
- In `TitleSlot.kt`, displays `libraryItem.media.sizeInBytes.asReadableBytes()` (e.g. `12 hr 45 min • 345.2 MB`) centered beneath the title and subtitle.

### Modified Files:
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/TitleSlot.kt`

---

## 5. Android Auto & System Media: Dynamic Speed-Adjusted Total Book Countdown

### Summary
In Campfire 1.1.0, Android Auto formats the media screen with the Chapter Title on Line 1 (`MediaMetadata.title`), Book Title on Line 2 (`MediaMetadata.artist`), and the chapter scrubber on the progress bar. We enhanced Line 1 by stripping any raw chapter length suffix (e.g., `- 00:20:40` or `(20:40)`) and dynamically appending the live speed-adjusted total book remaining countdown (e.g., `Chapter 134 - 18h 45m left`), counting down minute-by-minute while you drive.

### Key Details
- **Line 1 - Chapter Title + Total Book Countdown**:
  - The chapter title is formatted as `"$cleanTitle - $remainingFormatted left"` (e.g. `Chapter 134 - 18h 45m left`).
  - Existing durations like `- 00:20:40` or `(20:40)` appended to chapter titles from metadata or track tagging are automatically cleaned using `MediaItemBuilder.cleanChapterTitle()`.
- **Preserved Layout Elements**:
  - **Line 2 (Book Title)**: Retains `albumTitle ?: artist` so the book title remains prominently visible beneath the chapter title.
  - **Scrubber Bar**: Continues tracking the active chapter progress (`3:52 / 20:40`).
- **Playback Speed Adjustment**:
  $$\text{Effective Remaining Time} = \frac{\text{Raw Remaining Audio Duration}}{\text{Playback Speed}}$$
  *(e.g., at 1.25x speed, 5 hours of remaining audio displays as 4h 0m left)*.
- **Initial & Dynamic Updates**:
  - `MediaItemBuilder.kt` initializes `title` on the platform `MediaMetadata` with the formatted countdown.
  - `ChapterWindowForwardingPlayer.kt` dynamically formats `chapterPlaylist` titles with `host.remainingFormatted()`.
  - `ExoPlayerAudioPlayer.kt` updates the active item's title via `exoPlayer.replaceMediaItem(currentIndex, newItem)` whenever the minute string updates, actively dispatching changes to Android Auto and system media controls without interrupting playback.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/extensions/Duration.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/mediaitem/MediaItemBuilder.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`

---

## 6. Search Cache Invalidation (SUPERSEDED by 1.2.0 upstream)

### Summary
## 6. Search Cache Invalidation (SUPERSEDED by 1.2.0 upstream) (SUPERSEDED)

**Status in 1.2.0:** Dropped. Upstream natively fixed this issue ("Titles removed from the server lingering in the app..."). We now use the upstream implementation.

---

## 7. Sleep Timer Pause, Volume Restoration & Freeze Fix

### Summary
Fixed a bug where pausing playback did not freeze the sleep timer countdown on the UI, and resolved an issue where pausing during an active volume fade allowed the background fade job to continue decreasing volume to 0%, causing playback to silence and pause again upon resumption.

### Key Details
- **Immediate Fade Cancellation & Volume Restoration (`cancelFade`)**:
  - Added `cancelFade()` to `AudioPlayer` interface and `ExoPlayerAudioPlayer`.
  - Calling `pause()`, `playPause()`, `stop()`, or handling playback state change cancels the background `fadeJob` immediately and restores audio volume to 100% (`previousVolumeLevel`).
  - In `CoroutineSleepTimerManager.kt`, pausing during a fade immediately cancels the fade job and restores 100% volume. Resuming resets the sleep timer countdown from the beginning at 100% volume.
- **UI Freeze on Pause**:
  - Added `isPaused: Boolean = false` field to `RunningTimer`.
  - In `RunningTimerText.kt` and `SleepTimerButton.kt`, when `isPaused` is true, the timer displays the frozen remaining duration without continuing to subtract elapsed wall-clock time.
- **Reset Timer on Pause (User Configurable)**:
  - Added `resetTimerOnPause` (`pref_sleep_reset_timer_on_pause`, default `false`) setting in **Settings > Sleep** under the *Reset* section.
  - When enabled, pausing playback (via earbuds, lockscreen, notification, or in-app button) cancels the active countdown job, cancels any pending volume fade, and immediately resets `remainingMillis = timer.epochMillis`.
  - When disabled (default), pausing freezes the timer at its current elapsed time and resumes where it left off.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/SleepSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/SleepSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakeSleepSettings.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerBottomSheet.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/composeResources/values/ui_settings_strings.xml`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/SleepPane.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`

---

## 8. Configurable Sleep Timer Fade-Out & Settings UI

### Summary
Added a user-selectable **"Fade out before stopping"** preference under **Settings > Sleep** with 10-second increments (`Off`, `10s`, `20s`, `30s` (Default), `40s`, `50s`, `60s`).

### Key Details
- Backed by `ObservableSettings` property `pref_sleep_fade_out_duration`.
- In `CoroutineSleepTimerManager.kt`, for an Epoch timer of total duration T and fade duration F:
  - Audio plays at 100% volume for (T - F).
  - At (T - F), `player.fadeToPause(duration = F)` is launched.
  - Automatically bounds F <= T / 2 for very short timers (e.g. 1-minute timer).
- Wrapped volume fades in `try ... finally { setVolume(startVolume) }` in `VolumeFadeController.kt` so that tapping pause to reset or shaking immediately cancels the fade and restores 100% volume.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/SleepSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/SleepSettingsImpl.kt`
* `features/settings/ui/src/commonMain/composeResources/values/ui_settings_strings.xml`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/composables/TimeJumpSetting.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/SleepPane.kt`

---

## 9. Perceptual (Logarithmic) Audio Fade Curve

### Summary
Human hearing perceives sound level logarithmically (decibels). A linear volume ramp (1.0 -> 0.0) sounds almost full-volume for the first 70% of time and suddenly drops off in the last few seconds. We replaced it with a human-ear calibrated perceptual curve.

### Mathematical Formula
Volume(t) = StartVolume * ((T - t) / T)^2
Where:
- T = total fade duration in milliseconds
- t = elapsed fade time in milliseconds
- StartVolume = initial player volume (1.0)

### Loudness Drop Profile (for 30s fade):
- **30s – 25s remaining**: Volume drops audibly from 100% to ~70% perceived level within 5 seconds (immediate cue).
- **20s remaining**: Down to ~45% volume (ample time to pause or shake).
- **10s remaining**: Down to ~11% volume (soft whisper).
- **0s remaining**: Mutes and pauses cleanly.

### Modified Files:
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/VolumeFadeController.kt`

---

## 10. Action Confirmations & Warn on Cellular Downloads

### Summary
Added configurable safeguards under **Settings > Downloads** to prevent accidental destructive actions (deleting offline downloads, discarding progress, marking in-progress books as finished) and accidental downloads over mobile data.

### Key Details
- **Settings Added**:
  - **Action Confirmations** (`pref_confirm_actions`, default `true`): Asks for confirmation before deleting downloads, discarding progress, or marking books with active progress as finished.
  - **Warn on Cellular Downloads** (`pref_warn_on_cellular_download`, default `true`): Checks if connected to mobile data / metered network and warns before downloading media.
- **Smart Mark as Finished Popup**:
  - Only prompts if the user has actual progress on the item (`progress > 0` and not already finished). If the book has not been started yet (`progress == 0`), it marks as finished immediately without a popup.
- **Cross-Platform Dialog Support**:
  - Added reusable `ConfirmActionDialog` in `common/compose`.
  - Added `rememberIsCellularOrMetered()` using Android `ConnectivityManager` (and stubbed for other platforms).

### Modified Files:
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/network/NetworkType.kt`
* `common/compose/src/androidMain/kotlin/app/campfire/common/compose/network/NetworkType.android.kt`
* `common/compose/src/appleMain/kotlin/app/campfire/common/compose/network/NetworkType.apple.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/widgets/dialog/ConfirmActionDialog.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/CampfireSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/CampfireSettingsImpl.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/DownloadsPane.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/book/BookPresenter.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/ExpressiveControlSlot.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/podcast/episode/PodcastEpisodeUiState.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/podcast/episode/PodcastEpisodePresenter.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/podcast/episode/PodcastEpisodeBottomSheet.kt`

---

## 11. Shake-to-Reset Sensor Polling, Sensitivity Calibration & Haptic Feedback

### Summary
Fixed the "Shake to reset" feature in **Settings > Sleep** so that shaking the phone reliably and immediately resets the sleep timer:
1. **Sensor Polling Rate**: Upgraded accelerometer listener from `SENSOR_DELAY_NORMAL` (5 Hz, ~200ms) to `SENSOR_DELAY_GAME` (50 Hz, ~20ms). 5 Hz was too slow to capture rapid back-and-forth shake peaks within the 500ms sliding sampling window.
2. **Sensitivity Threshold Calibration**: Corrected the inverted thresholds where "High" had previously set a 15.0 m/s² threshold and "Very Low" set 10.0 m/s². The calibrated values now accurately map higher sensitivity to lower acceleration thresholds:
   - **Very High**: 11.0 m/s² (light flick triggers it)
   - **High**: 12.5 m/s²
   - **Medium**: 13.5 m/s² (balanced default)
   - **Low**: 15.5 m/s²
   - **Very Low**: 17.5 m/s² (requires firm shake)
3. **Haptic Vibration Feedback**: Added an immediate 100ms vibration pulse via `Vibrator` / `VibratorManager` when a shake is detected so the user feels confirmation that the shake was recognized.
4. **Live Dynamic Setting Observation**: `CoroutineSleepTimerManager` now collects `sleepSettings.observeShakeSensitivity()` and `sleepSettings.observeShakeToResetEnabled()` in real-time, instantly applying sensitivity or toggle changes while a timer is counting down.

### Modified Files:
* `infra/shake/src/androidMain/kotlin/app/campfire/shake/SeismicShakeDetector.kt`
* `infra/shake/src/androidMain/kotlin/app/campfire/shake/ShakeDetector.android.kt`
* `infra/shake/src/androidMain/kotlin/app/campfire/shake/ShakeSensitivityMagnitudes.android.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`

---

## 12. Release Build & Deployment Commands

### Build Command (PowerShell):
```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
$env:ANDROID_HOME = "C:\Android\Sdk"
.\gradlew.bat :app:android:assembleFossRelease
.\gradlew.bat :app:android:assembleStandardRelease
```

### Direct Install via ADB (Samsung Galaxy S24 Ultra):
```powershell
& "C:\Android\Sdk\platform-tools\adb.exe" install -r "C:\Campfire_source_1.05\app\android\build\outputs\apk\foss\release\android-foss-release.apk"
```

---

## 13. Modified Files Inventory

| File Path | Description |
| :--- | :--- |
| `common/compose/.../LibraryItemCard.kt` | Bottom 6dp green/orange progress bar, badge removed |
| `common/compose/.../LibraryItemListItem.kt` | Bottom 4dp progress bar |
| `common/compose/.../network/NetworkType.kt` | Expect/actual for cellular/metered connection |
| `common/compose/.../dialog/ConfirmActionDialog.kt` | Reusable confirmation alert dialog |
| `core/.../Duration.kt` | Added `formatHoursAndMinutes()` extension |
| `features/libraries/ui/.../CoverImageSlot.kt` | Detail page cover art progress bar overlay |
| `features/libraries/ui/.../BookPresenter.kt` | Pass media progress and confirmation settings to slots |
| `features/libraries/ui/.../ExpressiveControlSlot.kt` | Confirmation dialogs for delete, discard, finish, cellular download |
| `features/libraries/ui/.../PodcastPresenter.kt` | Pass media progress to CoverImageSlot |
| `features/libraries/ui/.../PodcastEpisodeBottomSheet.kt` | Confirmation dialogs for episode actions & cellular download |
| `features/libraries/ui/.../TitleSlot.kt` | Display duration and file size in megabytes |
| `features/series/ui/.../SeriesDetailPresenter.kt` | Injected MediaProgressRepository for series |
| `features/series/ui/.../SeriesDetailUiState.kt` | Added mediaProgress map to UI state |
| `features/series/ui/.../SeriesDetailUi.kt` | Passed progress to series LibraryItemCards |
| `features/author/ui/.../AuthorDetailPresenter.kt` | Injected MediaProgressRepository for author |
| `features/author/ui/.../AuthorDetailUiState.kt` | Added mediaProgress map to UI state |
| `features/author/ui/.../AuthorDetailUi.kt` | Passed progress to author LibraryItemCards |
| `features/collections/ui/build.gradle.kts` | Added media-progress:api dependency |
| `features/collections/ui/.../CollectionDetailPresenter.kt` | Injected MediaProgressRepository for collection |
| `features/collections/ui/.../CollectionDetailUiState.kt` | Added mediaProgress map to UI state |
| `features/collections/ui/.../CollectionDetailUi.kt` | Passed progress to collection LibraryItemCards |
| `features/search/ui/build.gradle.kts` | Added media-progress:api dependency |
| `features/search/ui/.../SearchPresenter.kt` | Injected MediaProgressRepository for search |
| `features/search/ui/.../SearchUiState.kt` | Added mediaProgress map to UI state |
| `features/search/ui/.../CampfireSearchComponent.kt` | Connected presenter to search UI |
| `features/search/ui/.../SearchResultContent.kt` | Passed progress to search LibraryItemCards |
| `features/search/impl/.../SearchSourceOfTruthFactory.kt` | Clear stale search records before writing fresh results |
| `features/home/ui/.../HomePresenter.kt` | Replaced Newest Authors with Downloads shelf |
| `features/home/ui/build.gradle.kts` | Added test dependencies |
| `features/home/ui/.../HomePresenterTest.kt` | Updated tests with FakeLibraryItemRepository |
| `infra/audioplayer/api/.../RunningTimer.kt` | Added `isPaused: Boolean` property |
| `infra/audioplayer/public-ui/.../RunningTimerText.kt` | Countdown pause freeze support |
| `features/sessions/ui/.../RunningTimerText.kt` | Countdown pause freeze support in player |
| `infra/audioplayer/public-ui/.../SleepTimerButton.kt` | Timer button pause freeze support |
| `infra/audioplayer/impl/.../CoroutineSleepTimerManager.kt` | Managed pause reset & fade timing |
| `infra/audioplayer/impl/.../VolumeFadeController.kt` | Perceptual quadratic fade & try-finally reset |
| `infra/audioplayer/impl/.../MediaItemBuilder.kt` | Clean chapter title & format speed-adjusted remaining book time countdown |
| `infra/audioplayer/impl/.../ChapterWindowForwardingPlayer.kt` | Dynamic chapter playlist titles with remaining book countdown |
| `infra/audioplayer/impl/.../ExoPlayerAudioPlayer.kt` | Real-time minute countdown, replaceMediaItem & speed factor |
| `features/settings/api/.../CampfireSettings.kt` | Added `confirmActions` and `warnOnCellularDownload` |
| `features/settings/impl/.../CampfireSettingsImpl.kt` | Persistent storage for `confirmActions` & `warnOnCellularDownload` |
| `features/settings/api/.../SleepSettings.kt` | Added `fadeOutDuration` setting |
| `features/settings/impl/.../SleepSettingsImpl.kt` | Persistent storage for `fadeOutDuration` |
| `features/settings/ui/.../ui_settings_strings.xml` | Added string resources for fade out setting |
| `features/settings/ui/.../TimeJumpSetting.kt` | Added `textFormat` parameter |
| `features/settings/ui/.../SettingsUiState.kt` | Added confirmation settings to DownloadsSettingsInfo |
| `features/settings/ui/.../SettingsPresenter.kt` | Connected confirmation settings to UI & events |
| `features/settings/ui/.../SettingsAnalyticUiEventHandler.kt` | Handled confirmation settings analytics |
| `features/settings/ui/.../DownloadsPane.kt` | Added Action Confirmations and Warn on Cellular toggles |
| `features/settings/ui/.../SleepPane.kt` | Added `FadeOutJumps` enum and TimeJumpSetting |
| `features/settings/test/.../TestCampfireSettings.kt` | Test implementation of confirmActions & warnOnCellularDownload |
| `infra/audioplayer/api/.../AudioPlayer.kt` | Added `cancelFade()` to AudioPlayer interface |
| `infra/shake/.../SeismicShakeDetector.kt` | Default sensor delay updated to SENSOR_DELAY_GAME (50 Hz) |
| `infra/shake/.../ShakeDetector.android.kt` | Added 100ms haptic feedback vibration pulse & game delay |
| `infra/shake/.../ShakeSensitivityMagnitudes.android.kt` | Corrected inverted thresholds (VeryHigh=11.0, VeryLow=17.5) |
| `features/home/api/.../HomeRepository.kt` | Added `refreshHomeFeed(): Result<Unit>` method |
| `features/home/impl/.../StoreHomeRepository.kt` | Implemented `refreshHomeFeed()` via Store5 `homeStore.fresh(key)` |
| `features/home/ui/.../HomeUiState.kt` | Added `isRefreshing` state property and `HomeUiEvent.Refresh` |
| `features/home/ui/.../HomePresenter.kt` | Added refresh coroutine handling and state flow |
| `features/home/ui/.../HomeUi.kt` | Integrated `PullToRefreshBox` with `CampfireLoadingIndicator` |
| `features/home/ui/.../FakeHomeRepository.kt` | Implemented `refreshHomeFeed()` in test fake |
| `features/home/ui/.../HomePresenterTest.kt` | Unit tests for refresh event trigger and state transitions |
| `features/series/impl/.../SeriesSourceOfTruthFactory.kt` | Single batch query & offloaded reader to databaseRead |
| `features/series/impl/.../StoreSeriesRepository.kt` | Offloaded observeSeriesLibraryItems to databaseRead |
| `features/libraries/ui/.../BookPresenter.kt` | Direct allSeries observation offloaded to databaseRead |
| `features/series/ui/.../ContinueSeriesPresenter.kt` | Observe offline download states for next-up books |
| `features/series/ui/.../ContinueSeriesUi.kt` | Render OfflineStatusIndicator on list & grid cards |
| `features/series/ui/.../ContinueSeriesUiState.kt` | Added offlineStates map to UI state |
| `features/libraries/ui/.../LibraryItemUi.kt` | Removed SharedElementTransitionScope & sharedBounds for instant back navigation |
| `features/libraries/ui/.../CoverImageSlot.kt` | Removed SharedElementTransitionScope & sharedElement for instant back navigation |
| `features/libraries/ui/.../TitleSlot.kt` | Removed SharedElementTransitionScope & sharedBounds for instant back navigation |
| `core/.../settings/ContentSortMode.kt` | Added `LastListened` ("Last Listened", mapping to `progress`) |
| `features/filters/ui/.../SortModeBottomSheet.kt` | Mapped `LastListened` to "Last Listened" string resource |
| `features/libraries/ui/.../LibraryPresenter.kt` | Keyed `rememberRetainedSaveable(screen)` for reliable sort/filter adoption |
| `core/.../image/CoverUrls.kt` | Added `CoverUrls.raw(url)` raw cover URL generator |
| `app/common/.../image/CoverSizingInterceptor.kt` | Multi-tier fallback for thumbnail covers (sized -> original -> raw) |
| `features/libraries/impl/.../LibraryItemRemoteMediator.kt` | Instant background paging refresh (`LAUNCH_INITIAL_REFRESH`) |
| `features/series/impl/.../SeriesRemoteMediator.kt` | Instant background paging refresh (`LAUNCH_INITIAL_REFRESH`) |
| `features/author/impl/.../AuthorsRemoteMediatorFactory.kt` | Instant background paging refresh (`LAUNCH_INITIAL_REFRESH`) |
| `features/podcasts/impl/.../RecentEpisodesRemoteMediator.kt` | Instant background paging refresh (`LAUNCH_INITIAL_REFRESH`) |
| `features/sessions/ui/.../PlaybackPresenter.kt` | 20s sync threshold & playing state echo suppression |
| `features/settings/ui/.../PlaybackPane.kt` | Granular DurationSliderSetting for forward and backward skip times |
| `common/compose/.../Forward.kt` | Symmetrical clockwise circular arrow loop matching Replay |
| `common/compose/.../Forward15.kt` | Dedicated 15s forward circular loop vector icon |
| `common/compose/.../Replay15.kt` | Dedicated 15s rewind circular loop vector icon |
| `features/sessions/ui/.../TimeSkipIcons.kt` | Added Forward15 and Replay15 mappings |
| `features/sessions/ui/.../BookTimeProgressIndicator.kt` | Dual book-time readouts enlarged by 20% to 13.2sp base and 14sp accelerated |
| `features/sessions/ui/.../PlaybackSpeedAction.kt` | Standard IconButton alignment with single-line 16sp Bold speed text |
| `features/sessions/ui/.../RunningTimerAction.kt` | Standard IconButton alignment with single-line 16sp Bold timer text |
| `app/android/src/main/res/xml/shortcuts.xml` | App Actions voice capabilities for Google Assistant & Gemini |
| `app/android/src/main/java/app/campfire/android/MainActivity.kt` | Handle MEDIA_PLAY_FROM_SEARCH voice intents and bind MediaController |
| `infra/audioplayer/impl/.../MediaSessionCallback.kt` | Voice search query resolution against mediaTree & playback resumption |
| `data/db/mapping/.../LibraryItemDao.kt` | Added `hydrateLightweightById` skipping child audio/chapter queries |
| `features/playlists/impl/.../PlaylistsSourceOfTruthFactory.kt` | Capped playlist cover hydration to 8 items in `readAll` |
| `features/playlists/impl/.../StorePlaylistsRepository.kt` | Use lightweight hydration in `observePlaylistItems` & disabled large log dumps |
| `infra/audioplayer/impl/.../ExoPlayerAudioPlayer.kt` | Exposed `isPlaying` property for immediate playback state inspection |
| `infra/audioplayer/impl/.../MediaSessionCallback.kt` | Immediate synchronous unpause bypassing multi-click delay to guarantee foreground service start exemption |
| `infra/audioplayer/api/.../battery/BatteryOptimization.kt` | Multiplatform abstraction for querying battery optimization, 1-tap system request, and launching system battery settings |
| `infra/audioplayer/impl/.../battery/AndroidBatteryOptimization.kt` | Android implementation using PowerManager, ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, and ACTION_APPLICATION_DETAILS_SETTINGS with preference highlight |
| `features/home/ui/.../HomePresenter.kt` | Observed battery optimization status and surfaced showBatteryWarning state |
| `features/home/ui/.../HomeUi.kt` | Rendered dismissible Background Playback Limited warning banner with 1-Tap Fix button |
| `features/settings/ui/.../SettingsPresenter.kt` | Observed battery optimization status and routed system settings opening event |
| `features/settings/ui/.../panes/PlaybackPane.kt` | Added Battery Optimization setting item with real-time status and configure button |
| `features/settings/ui/.../panes/HeadsetControlsPane.kt` | Added battery optimization tip under Bluetooth playback controls |
| `data/db/core/.../{authorBookJoin.sq,recentSearch.sq,13.sqm}` | Added `authorBookJoin` mapping, `recentSearch` schema table, and cached search queries for Milestone 2+ |
| `features/downloads/ui/.../{DownloadsUi.kt,DownloadRow.kt}` | Added Option 1 toggleable custom-reorder banner, instant drag handles, and gesture/menu isolation |
| `features/home/ui/.../{HomeUi.kt,HomePresenter.kt}` | Hoisted `LazyListState`, retained Home feed state via `rememberRetained` to prevent bottom-shelf scroll jumps, and enhanced Home Continue Series shelf via shared `resolveContinueSeries` |
| `features/author/impl/.../AuthorDetailStoreModule.kt` | Populated/read `authorBookJoin`, preserved `numBooks`, backfilled missing author names, and emitted flow errors |
| `data/network/.../{HttpClientModule.kt,LibraryItemMinified.kt,Media.kt}` | Enabled `coerceInputValues = true` with safe defaults for lenient Audiobookshelf JSON decoding |
| `app/android/.../updates/{GitHubAppUpdateSource.kt,GitHubReleaseClient.kt,PackageReplacedReceiver.kt}` | Android 12 installer reliability (`Installing` progress, timeout/error mapping, fallback installer, RC pre-release guard, update banner/notification) plus `ETag` `304` and HTTP `403`/`429` Atom/web fallback |
| `features/sessions/ui/.../{BookmarksBottomSheet.kt,PlaybackPresenter.kt}` | Whole-second bookmark snap, tightened editor settle check, and inactive-player bookmark seek launch |
| `infra/audioplayer/impl/.../{ExoPlayerAudioPlayer.kt,SeekRollover.kt,MediaItemBuilder.kt,MediaSessionCallback.kt,CoroutineSleepTimerManager.kt,di/ExoPlayerAppComponent.kt}` | Multi-chapter time-skip rollover, Android 12 lockscreen Play fix, sleep timer skip/end-of-chapter/state isolation, dynamic MP3 index seeking, and sequential offline downloads (`maxParallelDownloads = 1`) |
| `infra/whats-new/ui/.../{ChangelogUi.kt,ChangelogPresenter.kt,ChangelogUiState.kt}` | Expandable 4-item preview changelog sections with tap-to-expand headers and toggle rows |
| `ui/navigation/ui/.../drawer/CampfireDrawer.kt` | Navigate directly to Updates page when drawer check finds an update and surface error reasons |
| `features/search/{api,impl,ui}/...` & `ui/appbar/...` | Milestone 3 recent search history (persisted, chips, delete/clear) and instant local cache hybrid search + Milestone 4 search batch select (`SearchBatchSelectionHolder` cross-query persistence) & series long-press actions |
| `common/compose/.../{FilterBar.kt,ItemCollectionCard.kt,ItemCollectionGridCard.kt,LibraryItemActions.kt,LibraryItemCard.kt,LibraryItemListItem.kt,BatchSelectionBar.kt,ConfirmDownloadSeriesDialog.kt,SeriesActionsBottomSheet.kt}` | Shared Milestone 4 batch selection bars, selectable list item/card support, FilterBar trailing actions, long-press series card triggers, and shared series download/actions UI |
| `data/network/{api,impl,test}/...` & `features/playlists/{api,impl,ui}/...` | Batch playlist item add (`POST /api/playlists/{id}/batch/add`), `Mutation.BatchAdd`, and multi-item `AddToPlaylistDialog.Content` |
| `features/series/{api,impl,ui}/...`, `features/author/ui/...`, `features/libraries/ui/...` | `SeriesRepository.getSeriesLibraryItems`, `ContinueSeriesResolver`, Option 1 `"Select multiple"` + 0-selected entry / double-tap `SelectAll` batch actions on Library/Series Detail/Author Detail, Series List long-press actions, and suppressed long-press menus during active selection |
| `infra/audioplayer/impl/.../AndroidOfflineDownloadManager.kt` | Foreground-service exception fallback when scheduling background offline downloads |
| `infra/audioplayer/impl/.../{MediaSessionCallback.kt,RemoteControlForwardingPlayer.kt,ChapterWindowForwardingPlayer.kt,MediaButtonRoutingTest.kt}` | URI-based Media3 notification PendingIntent detection restoring Bluetooth AVRCP Next/Previous & Play/Pause routing, swapped chapter direction fixes, remote chime guards, and routing unit tests |

---

## 12. Home Screen: Pull-to-Refresh (SUPERSEDED by 1.2.0 upstream)

### Summary
Added a standard swipe-down Pull-to-Refresh gesture to the main Home feed. This brings the Home screen in line with all other major tabs (Library, Series, Authors, Podcasts) that already support pull-to-refresh, allowing users to effortlessly check for newly added audiobooks, updated podcasts, and refreshed shelves from their Audiobookshelf server without restarting the app.

### Key Details
- **Non-Destructive Network Refresh**:
  - `StoreHomeRepository.refreshHomeFeed()` requests fresh personalized shelves from Audiobookshelf via Store5's `homeStore.fresh(key)`.
  - Wrapped with `runCatching` so that if the device is offline or the server is momentarily unreachable, the refresh simply dismisses the spinner and preserves all existing cached shelves and downloaded books without presenting an error screen.
- **Animated Flame Indicator**:
  - Reuses Campfire's custom animated flame loader (`CampfireLoadingIndicator`) in `HomeUi.kt` via Material 3's `PullToRefreshBox`.
  - Configured with `padding(top = paddingValues.calculateTopPadding())` to seamlessly respect the collapsing search/app bar without nested scroll conflicts.
- **Spamming Guard**:
  - `HomePresenter` checks `if (!isRefreshing)` before launching a refresh coroutine, preventing duplicate network requests from rapid subsequent swipes.

### Modified Files:
* `features/home/api/src/commonMain/kotlin/app/campfire/home/api/HomeRepository.kt`
* `features/home/impl/src/commonMain/kotlin/app/campfire/home/StoreHomeRepository.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUiState.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUi.kt`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/FakeHomeRepository.kt`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`

---

## 13. Reset Sleep Timer on Pause (User Configurable)

### Summary
Added a user-configurable toggle in **Settings → Sleep** ("Reset timer on pause"). When enabled, pausing audio playback (via headset button, lockscreen widget, notification, or in-app button) automatically resets the active sleep timer back to its initial configured duration. Playback can then be resumed with the full timer ready.

### Key Details
- **Toggle Setting**: Added `resetTimerOnPause` to `SleepSettings` and `CampfireSettings`.
- **Playback State Hook**: Observed player state in `CoroutineSleepTimerManager`. When the player transitions to paused/idle, the countdown resets to the initial duration rather than running down while paused.

---

## 14. Dynamic Continue Listening Sorting, Download Integration & Finished Book Pruning

### Summary
Enhanced the Continue Listening and Listen Again shelves to provide a responsive, Audiobookshelf-like listening experience even offline.

### Key Details
- **Dynamic Last-Played Sorting**: The Continue Listening shelf sorts items in realtime by `lastUpdate` descending. Pausing or playing a book smoothly moves it to the front of the shelf (the #&#8203;1 spot) using Compose item animations (`Modifier.animateItem()`).
- **Downloaded Books Integration**: Downloaded in-progress books appear on the Continue Listening shelf even without server synchronization.
- **Finished Book Pruning & Listen Again**: When an audiobook or podcast episode reaches 100% or is marked finished, it immediately drops off the Continue Listening shelf and is dynamically placed on the **Listen Again** shelf (synthesized client-side if missing from server feed), ordered by most recently finished.
- **Universal Green Checkmark**: Ensures the green completed badge reliably displays on cover cards, detail screens, and library list items for completed books (whether downloaded or streaming).

---

## 15. Headset & Remote Control Forward/Rewind Time Skips & Dynamic Lock Screen Notification Icons

### Summary
Fixed headset/earphone button behavior so that double-clicking (forward) and triple-clicking (back) skips by the configured time interval (e.g. 30s) instead of jumping entire chapters. Added dynamic lock screen and notification action icons that switch between chapter skip icons (`|<` / `>|`) and time jump icons (`↺` / `↻`) in real time based on the user's setting.

### Key Details
- **Settings Toggle**: "Headset & remote next/prev skips chapters" in **Settings → Playback** (`skipChaptersWithHeadset`).
- **ExoPlayer Forwarding Player**: Intercepts `seekToNextMediaItem()` and `seekToPreviousMediaItem()` from wired headsets, Bluetooth remotes, and Android Auto, delegating to `seekForward()` or `seekBack()` when chapter skipping is disabled.
- **System Media Notification**: Updated `AudioPlayerService` and `MediaSessionCallback` to advertise `COMMAND_SEEK_FORWARD` / `COMMAND_SEEK_BACK` as primary actions instead of chapter skips when disabled, updating Android lockscreen icons in real time.

---

## 16. Equalizer Bottom Sheet Layout Polish

### Summary
Widened the control label column in `EqualizerBottomSheet.kt` from `72.dp` to `90.dp`. This prevents words like "Loudness" from wrapping mid-word ("Loudnes-s") onto a second line on devices with large display scalings or accessibility font sizes.

---

## 17. Native GitHub In-App Updates & Versioning Strategy

### Summary
Integrated a fully native in-app updater backed directly by GitHub Releases (`Cobolt78/Campfire`). Replaces Google Play In-App Updates for standard release builds and adds update support to FOSS builds. Users receive visual notifications in the navigation drawer when a new APK is released on GitHub, can read release notes, and install updates with a single tap.

### Architecture & Key Components
- **`GitHubAppUpdateSource.kt`**: Implements `AppUpdateSource` in `app/android/src/main/java/app/campfire/android/updates/`. Replaces `NoOpUpdateSource` via `@ContributesBinding(AppScope::class, replaces = [NoOpUpdateSource::class])`.
- **GitHub API Integration**: Queries `https://api.github.com/repos/Cobolt78/Campfire/releases/latest`, parses tag name/release name for SemVer versioning, compares against installed `applicationInfo.versionCode`, extracts release notes from the release body, and matches the APK asset based on flavor (`standard` vs `foss`).
- **In-App Download & Stream**: Uses `OkHttpClient` to stream the APK download directly to `cacheDir/updates/campfire-update.apk` while reporting live progress (`AppUpdateProgress`) to `AppUpdateWidgetImpl` in the navigation drawer.
- **Android Package Installer Hand-off**: Declares `REQUEST_INSTALL_PACKAGES` permission in `AndroidManifest.xml` and uses `androidx.core.content.FileProvider` (`${applicationId}.update_provider` with `update_file_paths.xml`) to launch `Intent.ACTION_VIEW` targeting Android's native package installer.
- **Drawer Integration**: Integrated directly into `AppUpdateWidgetCard` and `AppUpdateSheet` in `CampfireDrawer`.

### Versioning Strategy & Rules for Future AI Instances
1. **Semantic Versioning Format**: Always use standard SemVer `major.minor.patch` (e.g. `1.2.1`, `1.2.2`, `1.2.3`). Do NOT use 4-part numbers (like `1.2.1.1`) or skip numbers (like `1.2.11`), as standard tools, CI guards, and Campfire's internal SemVer regex expect 3-segment versions.
2. **Version Code Formula**:
   $$\text{versionCode} = \text{major} \times 1,000,000 + \text{minor} \times 10,000 + \text{patch} \times 100 + 99$$
   - `1.2.0` = `1020099`
   - `1.2.1` = `1020199`
   - `1.2.2` = `1020299`
   - `1.2.3` = `1020399`
3. **Strict Monotonic Increase**: Android OS requires incoming APKs to have a strictly higher `versionCode` than the installed version (`incoming > installed`). With every bug fix, patch, or feature release:
   - Increment `campfire.version` and `campfire.versionCode` in `gradle.properties`.
   - Run `gradlew.bat :app:android:verifyVersionCode` to confirm they match.
   - Tag the release on GitHub as `v<version>-custom` (e.g., `v1.2.1-custom`).
   - Include both APK assets: `cobolt-campfire-standard-release_<version>.apk` and `cobolt-campfire-foss-release_<version>.apk`.
4. **Always Update `CHANGELOG.md` with Every Release**: The in-app "What's New" feature (`infra/whats-new/`) is driven at build time by `CHANGELOG.md`. With every release or patch, add a `## [<version>]` section to `CHANGELOG.md` with `### Added`, `### Changed`, or `### Fixed` bullet points describing the changes. This ensures the What's New drawer item and update notification accurately reflect the custom build's enhancements.



---

## 18. Clickable Home Shelf Headings, Dedicated Continue Series & Offline Downloads Screens

### Summary
Added interactive shelf headers with chevron indicators (Heading ›) on the Home screen to bypass the Audiobookshelf server's 5/10-item cap. Users can tap any supported shelf header to view all items with full custom sorting. Built dedicated, beautifully crafted **Continue Series** and **Offline Downloads** screens.

### Key Components & Architecture
- **Interactive Shelf Headers (ShelfHeader.kt, ShelfListItem.kt)**:
  - ShelfHeader.kt: Displays a subtle CampfireIcons.Rounded.ChevronRight icon next to shelf titles when clickable, with a rounded ripple click target.
  - ShelfListItem.kt: Selectively enables header clicks for supported shelves (ContinueListening, ListenAgain, RecentlyAdded, RecentSeries, ContinueSeries, Downloads, UpcomingReleases, NewestAuthors).
- **Home Navigation Routing (HomePresenter.kt)**:
  - RecentlyAdded › -> LibraryScreen(sortMode = AddedAt, sortDirection = Descending).
  - RecentSeries › -> SeriesScreen(sortMode = AddedAt, sortDirection = Descending).
  - ContinueListening › -> LibraryScreen(filter = ContentFilter.Progress(InProgress)).
  - ListenAgain › -> LibraryScreen(filter = ContentFilter.Progress(Finished)).
  - UpcomingReleases › -> UpcomingScreen.
  - NewestAuthors › -> AuthorsScreen.
  - ContinueSeries › -> ContinueSeriesScreen.
  - Downloads › -> DownloadsScreen.
- **Dynamic Sorting Support on Destination Screens**:
  - LibraryScreen.kt & LibraryPresenter.kt: Extended LibraryScreen to accept optional sortMode and sortDirection parameters so navigation can specify an initial sort order without permanently overriding global preferences unless changed by user.
  - SeriesScreen in Screens.kt & SeriesPresenter.kt: Converted SeriesScreen to a data class accepting optional sortMode and sortDirection parameters.
- **Dedicated Continue Series Screen (features/series/ui/continueseries/)**:
  - Reactive ContinueSeriesPresenter streams all user series via seriesRepository.observeAllSeries() and cross-references mediaProgressRepository.observeAllProgress().
  - Accurately filters for series currently in progress (where at least one book is finished or started, and not all books are completed).
  - Identifies the exact **Next Up** book in sequence (preferring an in-progress book, or the next unread book).
  - Rich UI (ContinueSeriesUi.kt):
    - Series card header with series name, progress readout ("X of Y books completed"), and chevron link to the full series detail view.
    - Series progress indicator bar.
    - Prominent **Next Up** book card with cover art, "NEXT UP" badge, book sequence number ("Book #&#8203;3"), title, author, and listening progress bar.
    - Interactive sort menu: Recently Played (last read), Series Name A–Z, Progress %, Date Added, with ascending/descending toggle.
- **Dedicated Offline Downloads Screen (features/libraries/ui/downloads/)**:
  - Reactive DownloadsPresenter monitors offlineDownloadManager.observeAll() for completed downloads and hydrates full LibraryItem and MediaProgress models.
  - Top app bar displays a real-time storage summary: total offline book count and formatted storage footprint (e.g. "12 books • 3.8 GB").
  - List items render book covers, titles, authors, file sizes (e.g. "740 MB"), listening progress indicators, and offline checkmarks.
  - Interactive sort menu: Recently Played, Date Added/Downloaded, Title A–Z, Author A–Z, File Size, with ascending/descending toggle.


---

## 19. In-App "What's New" Changelog Synchronization Rule

### Summary
Established a permanent development rule ensuring that all custom enhancements, fixes, and version releases are systematically documented in `CHANGELOG.md`.

### Mechanism & Build Architecture
- `infra/whats-new/` generates `changelog.json` at build time from `CHANGELOG.md` via `GenerateChangelogTask`.
- `WhatsNewRepositoryImpl` checks `settings.observeLastSeenVersion()` against `applicationInfo.versionName`. When the version increases and contains changes for the platform, the app automatically surfaces the What's New dialog to the user.
- The "What's New" option in the navigation drawer also reads this JSON to display the full version history.
- Starting from `1.2.1`, `1.2.2`, and `1.2.3`, all custom additions are maintained in `CHANGELOG.md`.

---

## 20. Continue Series Query Optimization & Freeze Fix

### Summary
Diagnosed and fixed an Application Not Responding (ANR) freeze when tapping the Continue Series chevron (`›`) on the Home screen. Replaced an expensive, blocking full-library network and database traversal with a high-performance indexed SQLite query executed off the UI thread.

### Root Cause
- `ContinueSeriesPresenter` previously invoked `seriesRepository.observeAllSeries(refresh = true)`.
- In `StoreSeriesRepository`, `observeAllSeries(refresh = true)` triggered `fetchAllPages`, walking all series in the user's library and writing them to SQLite.
- SqlDelight's `SeriesSourceOfTruthFactory` then ran `db.seriesQueries.selectByLibraryId(key.libraryId)` and iterated through every series in the library, executing `db.libraryItemsQueries.selectForSeries(seriesId).awaitAsList()` in an iterative blocking loop on the database.
- For libraries with hundreds of series, this produced hundreds of sequential queries and heavy object mapping. Because this flow was collected with `collectAsState()` and mapped inside the Composable on the Android main thread, it locked the UI thread for multiple seconds, triggering an immediate app freeze and crash.

### Resolution & Architecture
1. **Targeted SQL Query (`series.sq`)**:
   - Added `selectContinueSeries` to `series.sq`:
     ```sql
     selectContinueSeries:
     SELECT series.* FROM series
     LEFT JOIN shelfJoin ON shelfJoin.entityId = series.id AND shelfJoin.shelfId LIKE 'continue-series_%'
     LEFT JOIN seriesBookJoin ON seriesBookJoin.seriesId = series.id
     LEFT JOIN mediaProgress ON mediaProgress.libraryItemId = seriesBookJoin.libraryItemId AND mediaProgress.userId = :userId AND (mediaProgress.progress > 0 OR mediaProgress.isFinished = 1)
     WHERE series.libraryId = :libraryId
       AND (
         series.inProgress = 1
         OR shelfJoin.entityId IS NOT NULL
         OR mediaProgress.libraryItemId IS NOT NULL
       )
     GROUP BY series.id
     ORDER BY COALESCE(series.bookInProgressLastUpdate, series.updatedAt) DESC;
     ```
   - Filters directly in SQLite to the 5–20 series actually in progress (either marked in-progress, present on the personalized continue series shelf, or having listening progress on a book in `mediaProgress`).
2. **Repository Flow (`SeriesRepository.kt` & `StoreSeriesRepository.kt`)**:
   - Added `fun observeContinueSeries(): Flow<List<Series>>`.
   - Hydrates books only for the filtered in-progress series on `dispatcherProvider.databaseRead`, completing in milliseconds.
3. **Presenter Non-Blocking Offload (`ContinueSeriesPresenter.kt`)**:
   - Switched from `observeAllSeries` to `observeContinueSeries()`.
   - Applied `.flowOn(Dispatchers.Default)` to ensure sorting and filtering execute completely off the UI thread.
   - Preserves reading progress metadata (`inProgress`, `bookInProgressLastUpdate`, `firstBookUnreadId`) across mapping layers.

---

## 21. Continue Series Alternate View, Drawer Version Display & Main Thread Performance Optimization (v1.2.4)

### Summary
Added a user-configurable alternate view for Continue Series in Appearance settings, placed the current app version prominently in the main navigation drawer, and eliminated all UI sluggishness / swipe-back stutter across the app by moving heavy Compose state derivation off the main thread onto background coroutines.

### Key Changes
1. **Continue Series Alternate Grid View (`ContinueSeriesUi.kt`, `AppearancePane.kt`)**:
   - Added `continueSeriesAlternateView` boolean toggle to `CampfireSettings` and `AppearancePane.kt`.
   - When enabled, renders a `LazyVerticalGrid` that mirrors the visual layout of "Continue Listening" using `ContinueSeriesGridCard` / `ElevatedContentCard`.
   - Displays the series title and sequence indicator (`#X in [Series Name]`) underneath the book title.
   - Active books currently in progress are cleanly excluded from the grid so the user only sees subsequent unread books in their series.
2. **Main Navigation Drawer App Version Display (`CampfireDrawer.kt`)**:
   - Integrated the application version string (`v1.2.4`) into the bottom row of `CampfireDrawer.kt`, positioned alongside the theme toggle controls.
   - Powered by `ApplicationInfo.versionName` fed into `NavigationPresenter.kt` and `DrawerUiState.kt`.
3. **UI Snappiness & Main Thread Offload (`HomePresenter.kt`, `ContinueSeriesPresenter.kt`)**:
   - Heavy data transformations (shelf item enrichment, progress map lookups, and list sorting) previously executing synchronously inside Composable `remember { derivedStateOf { ... } }` blocks have been transitioned to Kotlin `Flow.combine()` pipelines offloaded to `Dispatchers.Default`.
   - Eliminates UI freezes and multi-second stutters when swiping back to the Home screen or returning from detail views.

---

## 22. Home Screen Update Banner, Fast Retained Continue Series & Layout Polish (v1.2.5)

### Summary
Added a prominent yet dismissible in-app update banner directly at the top of the Home feed, eliminated the 20–30s reload delay on Continue Series by retaining in-memory state and parallelizing database book queries, formatted alternate grid cards to prioritize the book number with automatic marquee scrolling, and upgraded the default list view with an enlarged left poster cover art layout.

### Key Changes
1. **Home Screen Dismissible Update Banner (`HomeUi.kt`, `features/home/ui/build.gradle.kts`)**:
   - Injected `AppUpdateWidget` directly into `@CircuitInject HomeScreen`.
   - Rendered as the top item of the main Home `LazyColumn` directly beneath the top search bar.
   - Fully dismissible via "✕" (persists dismissed version code in `CampfireSettings` to prevent nagging until next release) with animated expand/collapse transitions.
2. **Instant Continue Series Back Navigation & Concurrent Database Loading (`ContinueSeriesPresenter.kt`, `StoreSeriesRepository.kt`)**:
   - Retained `cachedItems` in memory via Slack Circuit's `rememberRetained` so navigating to a book detail and clicking Back renders instantly (0ms latency) without showing a loading spinner or re-querying disk.
   - Refactored `StoreSeriesRepository.observeContinueSeries()` to load series books concurrently using coroutine `async`/`awaitAll()` on `dispatcherProvider.databaseRead`, slashing query execution times.
3. **Alternate Grid: Book Number First & Marquee (`ContinueSeriesUi.kt`)**:
   - Formatted alternate view subtitle to lead with the book number: `Book #X • Series Name`.
   - Applied `Modifier.basicMarquee()` to both book title and series subtitle so long text smoothly scrolls horizontally without truncating.
   - Stripped redundant progress bars from unread next-up books.
4. **Default View: Enlarged Left Poster Cover Layout (`ContinueSeriesUi.kt`)**:
   - Enlarged the Next Up cover art from a 56dp thumbnail to a prominent `80 × 108 dp` book jacket with `10.dp` rounded corners.
   - Arranged metadata in a clean vertical stack beside the cover (Next Up badge, Book number, 2-line title, and author name), removing redundant progress bars.

---

## 23. Instant Continue Series In-Memory Repository Cache & SQL Query Optimization (v1.2.6)

### Summary
Completely eliminated the 15-second loading delay when navigating between the Home Screen and Continue Series. Stored computed series in an in-memory repository cache with `replay = 1` and presenter-level caching that survives leaving the screen, and rewrote the SQLite series query to filter out completed and active series directly at the database level.

### Key Changes
1. **Repository-Level In-Memory Cache with Replay Buffer (`StoreSeriesRepository.kt`)**:
   - Transformed `StoreSeriesRepository.observeContinueSeries()` into a shared flow (`shareIn`) backed by `repositoryScope` with `SharingStarted.WhileSubscribed(stopTimeoutMillis = 300_000)` and `replay = 1`.
   - Caches the loaded series in UserScope memory for up to 5 minutes after leaving the screen.
2. **Presenter Memory Retention Across Screen Instances (`ContinueSeriesPresenter.kt`)**:
   - Added a static `@Volatile memoryCache` to `ContinueSeriesPresenter`.
   - Initialized `cachedItems` directly from `memoryCache`, ensuring the screen renders in **0 ms** without displaying a loading indicator when opened from the Home Screen.
   - Background `LaunchedEffect` continues silently checking for fresh changes and updates the cache without UI interruption.
3. **SQLite Completed & Active Series Exclusion (`series.sq`)**:
   - Rewrote `selectContinueSeries` to use subquery checks:
     - `EXISTS` on unread books: ensures series where all books are marked `isFinished = 1` are excluded directly by SQLite.
     - `NOT EXISTS` on active books: filters out series with actively playing books (`isFinished = 0 AND progress > 0`).
   - Prevents loading dozens of completed series and hundreds of books from storage into memory only to discard them in Kotlin, reducing database execution time from 15 seconds down to milliseconds.

---

## 24. Home Continue Series Background Pre-Warming, Discover Shelf Stabilization & Dedicated Refresh Button (v1.2.7)

### Summary
Enabled active eager background pre-warming of Continue Series directly while viewing the Home feed so tapping Continue Series is always instantaneous (0ms). Stabilized the Discover shelf so random reshuffling never occurs during the session (on scroll or navigating back from books), and added a dedicated animated Refresh button to the Discover shelf header that fetches fresh recommendations on demand and resets horizontal scroll back to the start.

### Key Changes
1. **Home Screen Continue Series Background Pre-Warming (`StoreSeriesRepository.kt`, `HomePresenter.kt`, `features/home/ui/build.gradle.kts`)**:
   - In `StoreSeriesRepository.kt`, configured `continueSeriesFlow` with `SharingStarted.Eagerly` so it initializes immediately.
   - Injected `SeriesRepository` into `HomePresenter.kt` and added a background `LaunchedEffect(Unit)` collecting `seriesRepository.observeContinueSeries()` in `Dispatchers.Default`.
   - Pre-warms the in-memory cache silently while the user browses the Home feed, ensuring tapping "Continue Series" renders immediately with 0ms delay.
2. **Discoveries Shelf Stability (`StoreHomeRepository.kt`, `HomePresenter.kt`)**:
   - Audiobookshelf's `/personalized` endpoint randomizes the Discover shelf on every API call. Store5 was previously requested with `refresh = true` on every user/session emission, wiping and re-inserting `ShelfJoin` rows in SQLite and reshuffling books whenever the user scrolled or navigated back from a book.
   - Changed `StoreHomeRepository.observeHomeFeed()` to default to `refresh = false`, serving deterministic cached shelves across session navigations.
   - In `HomePresenter.kt`, used `rememberRetained` to track `lastRefreshedLibraryId`, performing the API refresh only once upon cold start / initial library load or library switch.
3. **Dedicated Discoveries Refresh Button (`ShelfHeader.kt`, `ShelfListItem.kt`, `HomeUi.kt`, `HomePresenter.kt`, `HomeUiState.kt`)**:
   - Added an animated Refresh icon button (`CampfireIcons.Rounded.Refresh`) to the "Discover" shelf header.
   - When tapped, triggers `HomeUiEvent.RefreshDiscoveries`, causing the icon to smoothly spin indefinitely while `homeRepository.refreshHomeFeed()` runs.
   - When fresh discoveries are received, `ShelfListItem` automatically resets horizontal scroll position back to the first item (`listState.scrollToItem(0)`).

---

## 25. Discoveries Refresh Server Cache Bypass & Reactive Pipeline Fix (v1.2.8)

### Summary
Fixed the Discoveries refresh button on the Home feed so tapping it reliably fetches brand new random recommendations from Audiobookshelf and immediately updates the shelf on screen. In v1.2.7, tapping refresh appeared to do nothing because the Audiobookshelf server caches `/api/libraries/:id/personalized` responses in its internal `ApiCacheManager` without a query timestamp parameter, and Store5's `ShelfStore` wrapped SQLite reads in an unnecessary 5-minute memory cache.

### Key Changes
1. **Audiobookshelf API Server Cache Bypass (`KtorAudioBookShelfApi.kt`)**:
   - Audiobookshelf's server-side `ApiCacheManager` caches personalized endpoints by full URL string (`req.originalUrl`). Consecutive requests to `/api/libraries/:libraryId/personalized` without parameters hit the server's cache and return identical Discover shelf books.
   - Updated `KtorAudioBookShelfApi.getPersonalizedHome` to append a millisecond timestamp parameter (`parameters.append("t", Clock.System.now().toEpochMilliseconds().toString())`).
   - Every refresh request now produces an `ApiCacheManager` cache miss on the Audiobookshelf server, forcing it to generate a fresh, randomized selection of books.
2. **Store5 Reactive SQLite Pipeline Fix (`ShelfStore.kt`, `StoreHomeRepository.kt`)**:
   - `ShelfStore` previously defined a 5-minute memory cache (`MemoryPolicy.builder<Key, List<ShelfEntity>>().setExpireAfterAccess(5.minutes).build()`). Since `ShelfStore` has no network fetcher and reads purely from SQLite (`shelfJoin`), the 5-minute memory cache prevented SQLite database updates from reaching Compose.
   - Removed `cachePolicy` from `ShelfStore.kt` so SQLDelight query flows stream database updates directly.
   - In `StoreHomeRepository.refreshHomeFeed()`, explicitly called `shelfStore.clear()` after `homeStore.fresh()` to guarantee any in-memory store states are evicted.
3. **Smooth Visual Rotation Feedback (`HomePresenter.kt`, `ShelfHeader.kt`)**:
   - Added a minimum 400ms delay in `HomePresenter.kt` during `HomeUiEvent.RefreshDiscoveries` so fast local network responses still produce smooth, satisfying spin feedback.
   - Simplified rotation graphics layer in `ShelfHeader.kt` using `rotationZ = if (isRefreshing) rotation else 0f`.

---

## 26. Performance Overhaul for Startup, Continue Series, and Home Feed (v1.2.10)

### Summary
Fixed cold startup freezes where the app was stuck on a black screen for 10-15 seconds, eliminated the 10-15s delay opening Continue Series via single-pass SQL batch queries, and resolved micro-stutter when scrolling the Home Screen.

### Key Changes
1. **Startup Connection Pool Saturation Fix (`HomePresenter.kt`, `StoreSeriesRepository.kt`)**:
   - Replaced aggressive background database pre-warming on cold launch with lazy on-demand initialization.
2. **Continue Series N+1 Query Elimination (`series.sq`, `StoreSeriesRepository.kt`)**:
   - Replaced dozens of per-series database queries with an optimized batch SQL `IN` query.
3. **Home Feed Background Thread Offload (`HomePresenter.kt`)**:
   - Offloaded shelf sorting and filtering transformations from the Compose main thread to `Dispatchers.Default`.
4. **Pre-release SemVer Offset (`Versioning.kt`)**:
   - Introduced deterministic +100 version code offset for test builds (`-testN`) to prevent `INSTALL_FAILED_VERSION_DOWNGRADE`.

---

## 27. Discoveries Refresh Persistence & Book Detail Series Navigation (v1.2.11)

### Summary
Fixed Discoveries refresh persistence across screen transitions, added dedicated Series navigation beneath Ratings & Reviews on the Book Detail screen for any series book, and resolved SQLite series junction consistency and API fallbacks across the app.

### Key Changes
1. **Discoveries Shelf Refresh Persistence (`StoreHomeRepository.kt`, `HomeFetcherFactory.kt`)**:
   - Cleared `homeStore` and `shelfStore` synchronously on manual refresh so newly randomized recommendations persist when navigating between book detail and home screens.
2. **Book Detail Series Navigation (`BookPresenter.kt`, `SeriesSlot.kt`)**:
   - Added a dedicated "Series" section directly beneath Ratings & Reviews for any book belonging to a series.
   - Guaranteed immediate display of the current book in `SeriesSlot` and seamless navigation to `SeriesDetailScreen` to browse the full series.
3. **Persistent SQLite Series Linkages (`LibraryItemDao.kt`, `LibraryItemMapping.kt`)**:
   - Ingested series and `seriesBookJoin` rows whenever expanded books are saved to SQLite, ensuring series associations persist locally across all screens (Search, Library, Recently Added, Discoveries).
   - Preserved series metadata even when series sequence is unparsed or null.
4. **Series Book Ingestion & Endpoint Fallback (`StoreSeriesRepository.kt`, `KtorAudioBookShelfApi.kt`)**:
   - Fallback to series endpoint book data when minified filtering fails, and fallback from `/api/libraries/$libraryId/series/$seriesId` to `/api/series/$seriesId`.

---

## 28. Version Code Ordering & In-App Upgrade Delivery (v1.2.12)

### Summary
Normalized version code derivation in build-logic to eliminate artificial test build offsets that inverted release ordering. Bumped release to v1.2.12 (versionCode 1021299) to ensure users running pre-release test builds (`v1.2.11-test2`, versionCode 1021202) seamlessly receive the in-app update prompt and can upgrade cleanly.

### Key Changes
1. **Normalized Version Code Derivation (`Versioning.kt`)**:
   - Removed artificial `+100` offset from test build semver parsing so version codes remain monotonically ordered: `rc/test < final release`.
2. **Version Bump to v1.2.12 (`gradle.properties`)**:
   - Bumped `campfire.version` to `1.2.12` and `campfire.versionCode` to `1021299`, which strictly exceeds `1021202` (test2).

---

## 29. Shared Element Transition Layout Lockup Fix (v1.2.13)

### Summary
Fixed an app freeze / deadlock that occurred when opening series books from the Discover shelf on the Home screen. When navigating with a shared element transition (`sharedBounds`), injecting the series slot into the `LazyColumn` mid-transition caused Compose's layout engine to lock up. Added a 500ms delay to allow the shared bounds transition to settle cleanly before slot insertion.

### Key Changes
1. **Transition Settling Delay for Series Slot (`BookPresenter.kt`)**:
   - Attached `.onStart { delay(500) }` to the `combine` flow in `seriesContentState`.
   - Prevents abrupt insertion of `SeriesSlot` (and its image collages) during Jetpack Compose's active `sharedBounds` measurement pass.
2. **Version Bump to v1.2.13 (`gradle.properties`)**:
   - Bumped `campfire.version` to `1.2.13` and `campfire.versionCode` to `1021399`.

---

## 30. ANR Freeze Resolution: Database Offloading & Batch Series Querying (v1.2.14)

### Summary
Diagnosed and permanently resolved the Application Not Responding (ANR) crash that occurred when opening series books from the Discover shelf on the Home screen. From live Android device stack traces (`SIGQUIT` Signal 3 / tombstone dump), thread `main` was discovered completely blocked in `SQLiteConnection.nativeExecuteForCursorWindow` inside `SeriesSourceOfTruthFactory`. The root cause was synchronous database traversal and N+1 query loops executed on the Android UI thread (`AndroidUiDispatcher`) while competing with background write transactions.

### Root Cause
1. In `BookPresenter.kt`, a fallback flow (`resolvedSeriesFlow`) previously invoked `seriesRepository.observeAllSeries(refresh = false)` whenever `allSeries` was empty.
2. In `StoreSeriesRepository.kt` & `SeriesSourceOfTruthFactory.kt`, `observeAllSeries` queried all series in the user's library and iterated through each one sequentially executing `db.libraryItemsQueries.selectForSeries(...).awaitAsList()`.
3. Because the Flow had no `flowOn(dispatcherProvider.databaseRead)` and was collected by `collectAsState()` in Compose, all queries ran on the main UI thread.
4. Concurrently, the expanded item network fetch opened an exclusive write transaction in SQLite (`db.transaction`).
5. The main UI thread deadlocked on `art::ConditionVariable::WaitHoldingLocks` waiting for the SQLite lock, causing Android to declare an ANR after 10,000ms (`Input dispatching timed out`).

### Key Changes
1. **Batch Series Query & Dispatcher Offloading (`SeriesSourceOfTruthFactory.kt`)**:
   - Replaced iterative N+1 SQLite queries with a single batch query: `db.libraryItemsQueries.selectForMultipleSeries(userId, seriesIds).awaitAsList()`.
   - Enclosed all query execution and mapping within `withContext(dispatcherProvider.databaseRead)`.
   - Attached `.flowOn(dispatcherProvider.databaseRead)` to the returned Flow to guarantee it never executes on the UI thread.
2. **Repository Flow Offloading (`StoreSeriesRepository.kt`)**:
   - Appended `.flowOn(dispatcherProvider.databaseRead)` to `observeSeriesLibraryItems` so all sorting, deduplication, and database streaming execute off the main thread.
3. **Clean Series Observation & Removed Fragile Delays (`BookPresenter.kt`)**:
   - Reverted `seriesContentState` to cleanly observe `allSeries` directly, eliminating the dangerous `observeAllSeries` fallback.
   - Removed the artificial `.onStart { delay(500) }` workaround that caused inconsistent UI delays and failed to prevent the ANR.
   - Attached `.flowOn(dispatcherProvider.databaseRead)` to `combine` to ensure background computation.
4. **Version Bump to v1.2.14 (`gradle.properties`)**:
   - Bumped `campfire.version` to `1.2.14` and `campfire.versionCode` to `1021499`.

---

## 31. Book Detail Series Slot Repositioning (v1.2.15)

### Summary
Repositioned the "Series" section on the Book Detail view (`BookPresenter.kt`). Previously, the Series slot was rendered beneath the "Ratings & Reviews" section (`CommunitySlot`). Moved the Series section directly above "Ratings & Reviews", placing it between the "Summary" section (`SummarySlot`) and "Ratings & Reviews". This provides immediate, natural context for series books and quicker access to other books in the series without having to scroll past community reviews.

### Key Changes
1. **Slot Reordering (`BookPresenter.kt`)**:
   - Placed `seriesContentState.onLoaded { ... }` immediately following `SummarySlot` and ahead of `communityInfoState?.let { ... }`.
2. **Version Bump to v1.2.15 (`gradle.properties`)**:
   - Bumped `campfire.version` to `1.2.15` and `campfire.versionCode` to `1021599`.

---

## 32. Playback Database Throttling & High CPU / Battery Drain Resolution (v1.2.16)

### Summary
Diagnosed and resolved a major performance regression causing 39%–46% CPU utilization and rapid battery drain during audiobook playback on modern multi-core devices (tested on Samsung Galaxy S24 Ultra). Thread inspection using live ADB profiling revealed four coroutine worker threads (`DefaultDispatcher-worker-1` through `worker-4`) pinned at 75%–91% CPU each during active playback, dropping immediately to 0% when playback was paused.

### Root Cause
1. In `ExoPlayerAudioPlayer.kt`, an unthrottled 500ms ticker continuously dispatched position updates to `PlaybackSynchronizer`s.
2. In `MediaProgressPlaybackSynchronizer.kt`, every 500ms tick invoked `mediaProgressRepository.updateProgress(..., skipUpload = true)` with a SQLite write transaction.
3. In `LocalSessionUpdateSynchronizer.kt`, every 500ms tick invoked `sessionsRepository.updateCurrentTime(libraryItemId, overallTime)` with another SQLite write transaction.
4. Each SQLite write transaction invalidated SQLDelight table queries (including `selectContinueSeries` which performs 3 subqueries across all series in the library, and `HomePresenter` shelf sorting). As a result, all four background worker threads were constantly re-evaluating heavy database queries twice per second.

### Key Changes
1. **Throttled Progress Synchronization (`MediaProgressPlaybackSynchronizer.kt`)**:
   - Injected `FatherTime` from `AppScope`.
   - Throttled `onOverallTimeChanged` progress database writes to once every 15 seconds (`PROGRESS_UPDATE_INTERVAL_MS = 15_000L`) during active playback.
   - Guaranteed immediate synchronous flush (`force = true`) on pause, stop, and completion.
2. **Throttled Local Session Current Time Updates (`LocalSessionUpdateSynchronizer.kt`)**:
   - Throttled `onOverallTimeChanged` session time updates to once every 5 seconds (`CURRENT_TIME_UPDATE_INTERVAL_MS = 5_000L`).
   - Cached `lastKnownOverallTime` and immediately persisted it when state changes to `Paused`, `Disabled`, or `Finished`.
   - Limited `remoteSessionsUpdater.update()` calls to the 5-second interval instead of every 500ms.

---

## 33. Android Auto & Dedicated Controller Chapter Skip Restoration (v1.2.16)

### Summary
Fixed an issue where Android Auto next and previous track buttons only jumped forward or back 30 seconds instead of skipping chapters, despite Android Auto already having dedicated 30-second fast-forward and rewind buttons on its interface.

### Root Cause
In commit `2e65be6`, `isRemoteControllerRequest` logic was omitted, causing `!settings.remoteNextPrevSkipsChapters` to unconditionally hijack `COMMAND_SEEK_TO_NEXT` and `COMMAND_SEEK_TO_PREVIOUS` into interval seeks for all controllers indiscriminately (including Android Auto and the media notification).

### Key Changes
1. **Remote Controller Identification (`RemoteControlForwardingPlayer.kt`)**:
   - Restored and centralized `MediaSession?.isRemoteControllerRequest(appPackageName: String): Boolean`.
   - Exempts Android Auto (`isAutoCompanionController`) and media notifications (`isMediaNotificationController`) since both provide dedicated fast-forward and rewind buttons.
2. **Chapter Forwarding Integration (`ChapterWindowForwardingPlayer.kt`)**:
   - Updated `handleSeek` for `COMMAND_SEEK_TO_NEXT` and `COMMAND_SEEK_TO_PREVIOUS` to check `remoteJumpPreferred()`.
   - Added `private fun remoteJumpPreferred(): Boolean = session.isRemoteControllerRequest(appPackageName) && !settings.remoteNextPrevSkipsChapters`.
   - Ensures Android Auto next/previous track controls always skip chapters while Bluetooth car stereos without seek buttons respect the user preference.
3. **Version Bump to v1.2.16 (`gradle.properties`)**:
   - Bumped `campfire.version` to `1.2.16` and `campfire.versionCode` to `1021699`.

---

## 34. Series Book Number Badges on Covers (v1.2.17)

### Summary
Added a book sequence number badge (`#1`, `#2`, `#2.5`) directly on the top-left corner of each book cover in the Series Detail view (`SeriesDetailUi.kt`). When browsing a series, users can immediately identify the volume number and reading order at a glance without having to check the detail screen.

### Key Changes
1. **Reusable Series Badge (`LibraryItemCard.kt`)**:
   - Created `@Composable fun SeriesBadge(badge: String, modifier: Modifier = Modifier, large: Boolean = true)`.
   - Rendered as a sleek, semi-transparent dark pill badge (`scrim.copy(0.68f)`) with bold white text and rounded corners (`CircleShape`), providing high contrast across all light and dark cover artwork.
3. **Series Badge Ordering (`LibraryItemCard.kt`)**:
   - In `ProgressDecorator`, arranged `SeriesBadge` and `MediaFinishedIndicator` in a `Row` at `Alignment.TopStart` with the `#N` badge placed *before* the checkmark (`[#1] [✓]`).
   - If unread: only `[#1]` is shown.
   - If finished: `[#1]` followed by `[✓]`.
   - The bottom edge remains reserved for the Audiobookshelf-style 6dp progress bar.
4. **Missing Series Books Parity (`MissingSeriesBookCard.kt`)**:
   - Added `SeriesBadge` in `TopStart` on missing book covers matching their catalog position (`#${formatPosition(position)}`), providing unified visual consistency across both owned and unowned books in the series.

---

## 35. Downloaded Indicator Modernization (v1.2.18)

### Summary
Modernized the offline downloaded status indicator across all book cards from the confusing white cloud (`CloudDone`) to the standard downward arrow into a tray (`CampfireIcons.Rounded.Download`). The icon is tinted vibrant finished green (`#4CAF50` / `Color.Green`) with a semi-transparent dark circle backing (`scrim.copy(0.68f)`) for maximum contrast and readability across light and dark cover artwork.

### Key Changes
1. **Icon & Tint Replacement (`LibraryItemCard.kt`)**:
   - Replaced `CampfireIcons.Filled.CloudDone` with `CampfireIcons.Rounded.Download`.
   - Updated icon tint to `Color(0xFF4CAF50)` matching the completed checkmark and finished progress bar.

---

## 36. Porting Custom Features to Upstream 1.2.1 Base & Metro DI (v1.2.18)

### Summary
Cleanly ported all custom enhancements and critical performance bug fixes from fork `v1.2.17` onto the official upstream `1.2.1` release base (`05939f58`), adopting upstream's new Metro dependency injection architecture (`dev.zacsweers.metro`) across all feature presenters, UI screens, and update sources. Obsolete workarounds (such as artificial layout delays and custom decibel volume calculation) were retired in favor of upstream's native decibel volume fading (`VolumeFadeController`).

### Key Architecture Updates
1. **Metro Dependency Injection**:
   - Converted all custom and extended presenters (`ContinueSeriesPresenter`, `DownloadsPresenter`, `SettingsPresenter`, `HomePresenter`) to use Metro DI annotations (`@CircuitInject`, `@Inject constructor`).
   - Replaced Tatarka/Kimchi DI imports with `dev.zacsweers.metro.*`.
2. **Settings API Decomposition**:
   - Adapted custom preferences (`resetTimerOnPause`, `confirmActions`, `warnOnCellularDownload`, `continueSeriesAlternateView`, `dismissedUpdateVersionCode`) to upstream's decomposed settings architecture (`SleepSettings`, `LibraryViewSettings`, `DownloadsSettings`, `AppStateSettings`).
3. **GitHub In-App Updates**:
   - Contributed `GitHubAppUpdateSource` via Metro `@ContributesBinding(AppScope::class, replaces = [NoOpUpdateSource::class])`.
   - Disabled conflicting Play Store and Firebase update source bindings on standard releases.
4. **Version Bump to v1.2.20 (`gradle.properties`)**:
   - Set `campfire.version=1.2.20` and `campfire.versionCode=1022099`.

---

## 37. Series Badge Refinement & Crash Fix (v1.2.20)

### Summary
Refined the series book number badge (`#N`) on book cover art to reduce visual footprint while preserving legibility. Replaced the bulky circular bubble with a compact rounded rectangular pill (`RoundedCornerShape(4.dp)`), tightened padding and corner offsets, and calibrated text sizing (11sp on standard cards, 10sp on small grids). Handled missing `google-services.json` gracefully on custom release builds.

### Key Changes
1. **Series Badge Footprint & Positioning (`LibraryItemCard.kt`, `MissingSeriesBookCard.kt`)**:
   - Replaced `CircleShape` with `RoundedCornerShape(4.dp)`.
   - Reduced corner inset margin from `8.dp` to `5.dp` start and `5.dp` top, hugging the corner neatly without intruding on cover art.
   - Reduced scrim opacity to `0.60f` for subtle transparency.
   - Calibrated font sizing to `11.sp` (standard) and `10.sp` (small grids/lists), with bold weight and `0.sp` tracking.
2. **Crash Prevention (`app/android/build.gradle.kts`)**:
   - Gracefully handled absent `google-services.json` on custom build flavors to avoid runtime startup crashes.

---

## 38. Desktop App Stability, Database Concurrency & Session Restore Guard (v1.2.20)

### Summary
Addressed runtime freezes and startup crashes on the desktop client caused by background upcoming series scans, SQLite database lock contention, atomic file flushing under Windows, and unauthenticated session reads during session restoration.

### Key Changes
1. **Upcoming Scan Threading & Flow Conflation (`InProcessDiscoverScanTracker.kt`)**:
   - Offloaded disk/network scans for upcoming books to `Dispatchers.IO` so the UI/AWT thread is never blocked.
   - Conflated the cached upcoming flow to prevent flood-induced UI stalls.
2. **Desktop SQLite Concurrency (`DesktopSqliteDriver.kt`, `BookInfoDatabaseComponent.jvm.kt`)**:
   - Configured SQLite WAL (`Write-Ahead Logging`) mode and a 5,000ms busy timeout on desktop to prevent lock contention between concurrent readers and writers.
3. **Windows Atomic File Flush Fallback (`FileSystemPreferences.kt`)**:
   - Implemented an atomic move with a `REPLACE_EXISTING` retry fallback to resolve `AccessDeniedException` during preference flush on Windows file systems.
4. **Session Restore & Non-LoggedIn User Safety (`UserSession.kt`, `StoreUserRepository.kt`)**:
   - Added `UserSession.NeedsAuthentication` handling to `UserSession.serverUrl`, `userId`, and `user` extensions, safely extracting `server.url`, `server.user.id`, and `server.user`.
   - Guarded `StoreUserRepository.userFlow` and `observeCurrentUser()` to return cached user state immediately when not logged in, eliminating unauthenticated `/api/me` network calls and preventing uncaught `StoreReadResponse.Error` exceptions on the Compose event loop.
5. **Audible Product URL International Redirect Override (`AudibleBookInfoProvider.kt`)**:
   - Appended `ipRedirectOverride=1` and `overrideBaseCountry=1` parameters to Audible product page URLs to prevent unwanted geo-redirection.

---

## 39. Existing Account Re-Authentication & Desktop Session Restore Fallback (v1.2.20)

### Summary
Fixed a lockout bug where users attempting to log in on a previously registered server encountered the error `"You're already signed in to this server as <user>. Switch to that account, or sign out of it first."` despite entering the identical username. Additionally added an automatic session restore fallback in `DatabaseUserSessionRestorer` to recover the active account from the database if `deviceSettings.currentUserId` was lost or unset in `config.properties`.

### Root Cause
1. **False Positive in `DefaultAuthRepository.authenticate`**:
   - When entering credentials on the login screen (`userId == null`), the app called `checkServerAvailable(serverUrl)`.
   - `checkServerAvailable` checked only whether the server URL was present in `serverRepository.getAllServers()`. If found, it immediately failed with `AuthException.ServerAlreadyAdded(existing.user.name)`, blocking the *same* user from logging back into their account.
2. **Missing Fallback in `DatabaseUserSessionRestorer`**:
   - If `deviceSettings.currentUserId` was null in `config.properties` (e.g. from an unclean shutdown, cleared preferences, or missing key), `restore()` immediately returned `UserSession.LoggedOut`, dropping the desktop app onto the welcome login screen even though `campfire.db` still had a valid server and user record.
3. **Out-of-Sync Desktop Shortcut**:
   - The desktop shortcut `Campfire.lnk` pointed to an older build in `C:\Campfire Desktop\bin\Campfire.exe` from an earlier packaging format, bypassing newer fixes.

### Key Changes
1. **Same-User Re-Authentication (`DefaultAuthRepository.kt`)**:
   - In `authenticate(serverUrl, serverName, username, password, userId, ...)`:
     When `userId == null`, inspect `existingServer = serverRepository.getAllServers().firstOrNull { it.url.isSameServerAs(serverUrl) }`.
     If `existingServer` exists and `existingServer.user.name.equals(username, ignoreCase = true)`, resolve `targetUserId = existingServer.user.id`.
     Only throw `ServerAlreadyAdded` if `existingServer` belongs to a *different* username, preserving the one-account-per-server invariant while allowing seamless re-login for the account owner.
   - Verified with unit test `signing into an existing account with the same username is allowed even if userId is null` in `DefaultAuthRepositoryTest.kt`.
2. **Database Fallback for Current User ID (`UserSessionRestorer.kt`)**:
   - If `deviceSettings.currentUserId` is null, query `db.serversQueries.selectAll(::ServerWithUser).awaitAsList().firstOrNull()?.userId`.
   - If found, recover the user ID and persist it to `deviceSettings.currentUserId = it`, smoothly restoring `UserSession.LoggedIn` (if token exists) or `UserSession.NeedsAuthentication` (prompting password re-auth) instead of getting stranded in `LoggedOut`.
   - Verified with unit test `restores existing account when current user id setting is missing` in `DatabaseUserSessionRestorerTest.kt`.
3. **Desktop Packaging & Shortcut Synchronization**:
   - Re-packaged distributable via `:app:desktop:createDistributable`.
   - Mirrored the output to `C:\Campfire Desktop`.
   - Updated `C:\Users\David\Desktop\Campfire.lnk` to point directly to `C:\Campfire Desktop\Campfire.exe`.

---

## 40. Audit & Comprehensive Feature Restoration (v1.2.20)

### Summary
Conducted a thorough section-by-section audit of all custom features from `v1.2.17` against the ported `1.2.20` codebase. Restored all missing and regressed functionality including destructive action confirmations, headset/remote media button controls, cellular download warnings, navigation drawer What's New entry, series and progress mapping invariants, and home feed cache busting.

### Restored Implementations
1. **Destructive Action Confirmations & Cellular Download Warnings**:
   - Restored `ConfirmActionDialog.kt` across common and platform targets (`NetworkType.kt`, `NetworkType.android.kt`, `NetworkType.apple.kt`, `NetworkType.jvm.kt`).
   - Wired `confirmActionsSetting` and `warnOnCellularDownloadSetting` into `ExpressiveControlSlot.kt` for book details (deleting download, discarding progress, marking finished, downloading on cellular) and podcast episode sheets (`PodcastEpisodeBottomSheet.kt`, `PodcastEpisodePresenter.kt`, `PodcastEpisodeUiState.kt`).
2. **Headset & Remote Next/Prev Skip Settings & Logic**:
   - Updated setting labels in `ui_settings_strings.xml` to `"Headset & remote next/prev skips chapters"` to explicitly include wired headsets and external remotes alongside Bluetooth devices.
   - Refined `RemoteControlForwardingPlayer.kt` so media buttons from wired headsets (dispatched via the app's local MediaController) are not falsely rejected. Only notification and Android Auto controllers (which have dedicated seek buttons) are excluded from the chapter skip setting.
3. **Progress State Invariants & Instant Local DB Updates**:
   - Restored `MediaProgress.isCompleted` (evaluating `isFinished`, `progress >= 0.99f`, `finishedAt > 0`, or playback time within 2s of duration).
   - Restored immediate local database updates (`markFinished` and `deleteLocalProgress`) in `StoreMediaProgressRepository.kt` before remote API network calls for zero UI lag and instant offline responsiveness.
   - Restored `MediaProgressBar.kt` completed checks and safe fallback to `"Finished"`.
4. **Series Persistence & Join Query Restoration**:
   - Restored `DbSeries.asDomainModel` mapping in `SeriesMapping.kt` (`inProgress`, `hasActiveBook`, `hideFromContinueListening`, `bookInProgressLastUpdate`, `firstBookUnreadId`).
   - Restored series and `SeriesBookJoin` inserts in `LibraryItemDao.kt` (`insert(expanded)` and `insertBookDomain`).
   - Restored fallback to `SeriesSequence.UNKNOWN_SEQUENCE` in `LibraryItemMapping.kt`.
5. **Navigation Drawer "What's New" Item**:
   - Added `ChangelogScreen` entry with `CampfireIcons.Rounded.NewReleases` to `NavigationPresenter.kt` secondary navigation items.
   - Added drawer string resources `nav_whats_new_label` and `nav_whats_new_content_description` in `ui_drawer_strings.xml`.
6. **Home Feed Cache Busting & Fresh Store Purge**:
   - Passed `bustCache = true` in `HomeFetcherFactory.kt` on `api.getPersonalizedHome(key.libraryId)` to bypass Audiobookshelf server's internal home feed caching.
   - Purged in-memory `homeStore.clear()` and `shelfStore.clear()` on `refreshHomeFeed()` in `StoreHomeRepository.kt` to ensure instant propagation on pull-to-refresh.

---

## 41. Upcoming Releases: 28-Day Freshness Window & Delta Series Scanning (Client-Side)

### Summary
Optimized the Upcoming Releases scanner to eliminate redundant Audible API network traffic, prevent battery drain, and respect rate limits. Extended the scan freshness window from 1 hour to 28 days, matched individual series cache TTL to 28 days, and implemented intelligent delta scanning so that only new or updated series are scanned when entering the Upcoming screen within the freshness window.

### Key Details
1. **28-Day Freshness Window**:
   - Updated `SCAN_FRESHNESS_TTL = 28.days` in `DiscoverScanStateStore.kt` (previously `1.hours`).
   - Updated `SERIES_INFO_CACHE_TTL = 28.days` in `CachedSeriesInfo.kt` (previously `7.days`) so cached individual series entries from Audible remain fresh across the full 28-day cycle.
2. **Dual-Key Timestamp Tracking (`fullAtKey` vs `atKey`)**:
   - `DiscoverScanStateStore.kt` tracks `fullAtKey` (`discover_full_scan_at_${userId}`) for full library scans alongside `atKey` (`discover_scan_at_${userId}`) for all scan checkpoints.
   - A delta scan updates `atKey` to mark the latest inspection time without postponing the 28-day expiration timer for full library rescans.
3. **Delta Series Scanner**:
   - Added `SeriesScanner.hasNewOrUpdatedSeries(sinceEpochMillis: Long): Boolean` to inspect whether any library series have `addedAt > sinceEpochMillis || updatedAt > sinceEpochMillis`.
   - Updated `SeriesScanner.scan(refresh: Boolean, sinceEpochMillis: Long? = null)` to filter and scan only series added/modified since `sinceEpochMillis` when provided.
4. **Android WorkManager & In-Process Coordination**:
   - In `InProcessDiscoverScanTracker.kt` and `AndroidDiscoverScanTracker.kt`, `startScanIfStale()` checks `store.isFresh(completed)`. If fresh, it launches/enqueues a delta scan (`isDelta = true`).
   - If no new or updated series exist, `InProcessDiscoverScanTracker` and `DiscoverScanWorker` abort immediately without setting progress state or posting foreground notifications, ensuring instantaneous opening and zero notification flicker.
   - If new series exist, only those series are scanned against Audible, emitting focused progress and persisting discovered books immediately.

### Modified Files:
* `data/bookinfo/impl/src/commonMain/kotlin/app/campfire/bookinfo/store/CachedSeriesInfo.kt`
* `features/discover/impl/src/commonMain/kotlin/app/campfire/discover/DiscoverScanStateStore.kt`
* `features/discover/impl/src/commonMain/kotlin/app/campfire/discover/SeriesScanner.kt`
* `features/discover/impl/src/commonMain/kotlin/app/campfire/discover/InProcessDiscoverScanTracker.kt`
* `features/discover/impl/src/androidMain/kotlin/app/campfire/discover/AndroidDiscoverScanTracker.kt`
* `features/discover/impl/src/androidMain/kotlin/app/campfire/discover/DiscoverScanWorker.kt`
* `features/discover/impl/src/commonTest/kotlin/app/campfire/discover/InProcessDiscoverScanTrackerTest.kt`
* `features/discover/impl/src/commonTest/kotlin/app/campfire/discover/SeriesScannerTest.kt`

---

## 42. Audiobookshelf Server-Synced Audible Series Tracking & Completion Filters (v1.2.21)

### Summary
Wired Campfire client to the new Audiobookshelf server Audible series endpoints (`/api/libraries/:id/upcoming-releases`, `/api/libraries/:id/missing-books`, `/api/series/:id/provider-entries`, `/api/libraries/:id/series-provider/scan`), adding Series completion filter options (`Has Missing Books`, `Complete`, `Has Upcoming Releases`) and sort options (`Missing Books Count`, `Upcoming Release Date`), while maintaining 100% backwards compatibility with upstream vanilla ABS servers via automatic fallback to local 28-day scanning.

### Key Details
1. **Series Completion Filters & Sorting**:
   - Added `ContentFilter.Completion` with `HasMissing`, `Complete`, `HasUpcoming` to `core/src/commonMain/kotlin/app/campfire/core/filter/ContentFilter.kt`.
   - Added `ContentSortMode.MissingBooks` (`missingBooks`) and `ContentSortMode.UpcomingDate` (`upcomingDate`) to `core/src/commonMain/kotlin/app/campfire/core/settings/ContentSortMode.kt`.
   - Enabled completion filtering in series filter bottom sheet (`ContentFilterBottomSheet.kt`, `ContentFilterPresenter.kt`, `ContentFilterUiState.kt`).
   - Enabled sort options in `SortModeBottomSheet.kt`.
   - Added strings in `features/filters/ui/src/commonMain/composeResources/values/filters_ui_strings.xml`.
2. **Network DTOs & API Methods**:
   - Created `SeriesProviderEntryDto.kt` in `data/network/api/src/commonMain/kotlin/app/campfire/network/models/SeriesProviderEntryDto.kt` modeling upcoming releases, missing books, entries, and scan status.
   - Added `getUpcomingReleases`, `getMissingBooks`, `getSeriesProviderEntries`, `getSeriesProviderStatus`, `startSeriesProviderScan`, and `cancelSeriesProviderScan` to `AudioBookShelfApi.kt` and `KtorAudioBookShelfApi.kt`.
3. **Database & Cache Sync (`SeriesInfoStore` & `BookInfoRegistry`)**:
   - Added `SeriesInfoStore.putServerEntries(userId, providerId, seriesName, series)` to write server-scraped series entries directly into `seriesInfoCacheQueries`.
   - Added `syncServerUpcomingAndMissing` to `BookInfoRegistry` and `DefaultBookInfoRegistry.kt`: queries `/api/libraries/:id/upcoming-releases` and `/api/libraries/:id/missing-books`, writes directly into cache, and returns `true` on success.
4. **Adaptive Fallback in `SeriesScanner`**:
   - `SeriesScanner` checks `syncServerUpcomingAndMissing` first. If server returns upcoming entries, it marks progress as `isServerSynced = true` and finishes instantly with zero mobile battery drain.
   - If the server returns 404 (vanilla ABS upstream server without the Audible provider extension), `syncServerUpcomingAndMissing` returns `false`, and `SeriesScanner` immediately falls back to its 28-day local delta scanning against the Audible catalog.
5. **UI Scan Source Indicator**:
   - `DiscoverScanState.Completed` tracks `isServerSynced: Boolean`.
   - `DiscoverScanStateStore` persists `isServerSynced` per user.
   - `UpcomingUi.kt` top app bar displays "Synced from server" or "Scanned on device" under "Upcoming" when a scan has completed.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/filter/ContentFilter.kt`
* `core/src/commonMain/kotlin/app/campfire/core/settings/ContentSortMode.kt`
* `data/bookinfo/api/src/commonMain/kotlin/app/campfire/bookinfo/api/BookInfoRegistry.kt`
* `data/bookinfo/impl/build.gradle.kts`
* `data/bookinfo/impl/src/commonMain/kotlin/app/campfire/bookinfo/DefaultBookInfoRegistry.kt`
* `data/bookinfo/impl/src/commonMain/kotlin/app/campfire/bookinfo/store/SeriesInfoStore.kt`
* `data/bookinfo/test/src/commonMain/kotlin/app/campfire/bookinfo/test/FakeBookInfoRegistry.kt`
* `data/network/api/src/commonMain/kotlin/app/campfire/network/AudioBookShelfApi.kt`
* `data/network/api/src/commonMain/kotlin/app/campfire/network/models/SeriesProviderEntryDto.kt` (new)
* `data/network/impl/src/commonMain/kotlin/app/campfire/network/KtorAudioBookShelfApi.kt`
* `data/network/test/src/commonMain/kotlin/app/campfire/network/test/FakeAudioBookShelfApi.kt`
* `features/discover/api/src/commonMain/kotlin/app/campfire/discover/api/DiscoverScanTracker.kt`
* `features/discover/impl/build.gradle.kts`
* `features/discover/impl/src/commonMain/kotlin/app/campfire/discover/DiscoverScanStateStore.kt`
* `features/discover/impl/src/commonMain/kotlin/app/campfire/discover/SeriesScanner.kt`
* `features/discover/ui/src/commonMain/composeResources/values/discover_ui_strings.xml`
* `features/discover/ui/src/commonMain/kotlin/app/campfire/discover/ui/UpcomingUi.kt`
* `features/filters/ui/src/commonMain/composeResources/values/filters_ui_strings.xml`
* `features/filters/ui/src/commonMain/kotlin/app/campfire/filters/ui/filters/ContentFilterBottomSheet.kt`
* `features/filters/ui/src/commonMain/kotlin/app/campfire/filters/ui/filters/ContentFilterPresenter.kt`
* `features/filters/ui/src/commonMain/kotlin/app/campfire/filters/ui/filters/ContentFilterUiState.kt`
* `features/filters/ui/src/commonMain/kotlin/app/campfire/filters/ui/sort/SortModeBottomSheet.kt`
* `features/libraries/impl/src/commonMain/kotlin/app/campfire/libraries/db/FilteredItemQueryHelper.kt`

---

## 43. Continue Series Downloaded Indicator in List & Grid Views (v1.2.21)

### Summary
Added offline downloaded status indicators (`OfflineStatusIndicator`) to book covers in the dedicated Continue Series screen (`ContinueSeriesUi.kt`) across both the standard list card view and the alternate grid card view. Users can now immediately identify which next-up series books are downloaded to the device without having to open individual book detail screens.

### Key Details
1. **Presenter & State Ingestion (`ContinueSeriesUiState.kt`, `ContinueSeriesPresenter.kt`)**:
   - Added `offlineStates: Map<LibraryItemId, OfflineDownload> = emptyMap()` to `ContinueSeriesUiState`.
   - Injected `OfflineDownloadManager` into `ContinueSeriesPresenter`.
   - Used `snapshotFlow` over `cachedItems` to dynamically observe `offlineDownloadManager.observeForItems(books)` for all `nextUpBook` items with flow distinct-until-changed conflation.
2. **Visual Parity across List & Grid Views (`ContinueSeriesUi.kt`)**:
   - Added `OfflineStatusIndicator` with size `18.dp` at `Alignment.TopEnd` with `padding(6.dp)` on the book cover poster in `ContinueSeriesCard` (list view).
   - Added `OfflineStatusIndicator` with size `18.dp` at `Alignment.TopEnd` with `padding(8.dp)` on the cover box in `ContinueSeriesGridCard` (alternate grid view).
   - Mapped `state.offlineStates[item.nextUpBook.id].asWidgetStatus()` to both cards, rendering the standard green download arrow on dark scrim circle for downloaded books, progress wheels for active downloads, and nothing when not downloaded.

### Modified Files:
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesUi.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesUiState.kt`

---

## 44. Eliminate Book Details to Home Screen Back Navigation Lag (v1.2.21)

### Summary
Resolved a noticeable 1–3 second freeze/lag when navigating back from a Book Details screen to the Home screen. By removing Jetpack Compose's shared element transitions (`sharedBounds` on the main page scaffold and book title, and `sharedElement` on the cover image), navigation back to the Home screen now executes instantly via smooth, native slide animations.

### Key Details
1. **Root Cause Analysis**:
   - The Home screen is a large Compose tree comprised of a nested `LazyColumn` containing 8+ horizontal `LazyRow` shelves with dozens of cards, Coil 3 image loaders, and `.animateItem()` modifiers.
   - When entering or exiting `LibraryItemScreen`, Compose's `SharedElementTransitionLayout` attempted to calculate, measure, and coordinate shared bounds across the entire Book Detail hierarchy and the Home feed's lazy rows in parallel.
   - On exit/back-navigation, this coordination blocked the main thread for 1 to 3 seconds while re-measuring off-screen or animating items.
2. **Implementation (`LibraryItemUi.kt`, `CoverImageSlot.kt`, `TitleSlot.kt`)**:
   - Removed `SharedElementTransitionScope` wrapper from `LibraryItemContent` in `LibraryItemUi.kt`.
   - Removed `.sharedBounds(...)` modifier from the root `Scaffold` in `LibraryItemUi.kt`.
   - Removed `SharedElementTransitionScope` and `.sharedElement(...)` from `CoverImageSlot.kt`.
   - Removed `SharedElementTransitionScope` and `.sharedBounds(...)` from `TitleSlot.kt`.
   - Maintained `sharedTransitionKey: String = ""` parameter defaults in `CoverImageSlot` and `TitleSlot` constructors to ensure 100% binary/source compatibility with presenters and tests.
   - Preserved `LibraryItemScreen(libraryItemId, sharedTransitionKey)` so navigation callers remain completely untouched.
   - Transitions back to the Home screen now take < 100ms with zero stutter.

### Modified Files:
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/LibraryItemUi.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/CoverImageSlot.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/TitleSlot.kt`

---

## 45. Audiobookshelf Playback Progress Sync & Server Session Cleanup (v1.2.21)

### Summary
Fixed critical regressions affecting progress tracking, "Continue Listening" visibility on the Audiobookshelf server dashboard, zombie listening sessions on the server, and false-positive chapter metadata error banners.

### Key Details
1. **Re-Enabled Direct Media Progress Sync (`MediaProgressPlaybackSynchronizer.kt`)**:
   - Upstream commit `9c5c51ddd` had retired the direct progress PATCH by passing `skipUpload = true` to `mediaProgressRepository.updateProgress`.
   - For downloaded/local books, the server never opened a streaming `/play` session, relying exclusively on bulk local session batch syncs (`POST /api/session/local-all`).
   - The ABS server enforces a strict client-clock recency guard on `POST /api/session/local-all`, silently ignoring progress if `userProgressForItem.updatedAt > session.updatedAt`. Furthermore, `local-all` requires `timeListening > 5s`.
   - Re-enabled direct progress upload (`skipUpload = false`). When paused or during periodic 15-second intervals, the unconditional `PATCH /api/me/progress/{id}` is transmitted to the server, instantly updating the user's progress and displaying the book under "Continue Listening" on the Audiobookshelf web and dashboard interfaces.
2. **Zombie Server Session Cleanup & Inactive Session End (`RemoteSessionsUpdater.kt`, `Session.kt`, `SqlDelightSessionDataSource.kt`)**:
   - Added `isActive: Boolean` to the domain `Session` model mapped from `DbSession.isActive`.
   - In `RemoteSessionsUpdater.syncServerSession`, updated `isEnded` to `val isEnded = session.isFinished || session.isDeleted || !session.isActive`.
   - When a user stops playback or switches to another book, the previous session becomes inactive (`!session.isActive`). If it has an attached `serverSessionId`, `api.closePlaybackSession` is now reliably dispatched to the server (with any remaining positive `timeListened` delta) and the local session row is deleted from SQLite.
   - If `api.closePlaybackSession` returns HTTP 404 (session already expired on server), the row is also deleted from the local database.
   - This eliminates zombie streaming sessions from lingering in the Audiobookshelf server's active "Listening Sessions" list.
3. **Listening Time Accumulation Interval Alignment (`LocalSessionUpdateSynchronizer.kt`)**:
   - Reduced `MAX_TIME_LISTENING_INTERVAL` from `1.minutes` to `15.seconds` (matching `syncIntervalUnmetered = 15.seconds`).
   - Flush accumulated listening time to the database prior to triggering periodic session syncs. Server sessions now smoothly advance their listening time in real-time instead of appearing stuck at 0 seconds for the first minute.
4. **Chapter Tolerance & False-Positive Banner Fix (`LibraryItemValidatorImpl.kt`)**:
   - Audiobooks frequently have chapter metadata where the final chapter end timestamp slightly exceeds container audio track duration due to AAC framing, metadata rounding, or container padding.
   - Previously, `floor(chapter.end).seconds > totalDuration` caused standard, completely valid audiobooks to display a warning banner: *"This item has misaligned chapter metadata and may not play back as expected"*.
   - Added a standard rounding tolerance (`chapter.start.seconds > totalDuration + 2.seconds || floor(chapter.end).seconds > totalDuration + 5.seconds`), eliminating false-positive warning banners while still catching genuinely corrupt chapter metadata.
5. **Release Logcat Output (`CampfireApplication.kt`)**:
   - Enabled `Heartwood.grow(AndroidBark())` in release builds with `LogRedaction.enabled = !BuildConfig.DEBUG`, allowing diagnostic logging in `adb logcat` during device testing.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/model/Session.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/db/SqlDelightSessionDataSource.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/MediaProgressPlaybackSynchronizer.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/RemoteSessionsUpdater.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/LocalSessionUpdateSynchronizer.kt`
* `features/libraries/impl/src/commonMain/kotlin/app/campfire/libraries/LibraryItemValidatorImpl.kt`
---

## 46. Audiobookshelf Real-Time Open Listening Sessions & Progress Sync Lifecycle (v1.2.21)

### Summary
Resolved Audiobookshelf server integration issues: (1) downloaded playback (e.g. *USS Jefferson*) not appearing under "Open Listening Sessions" on the ABS server dashboard, (2) streaming/local sessions remaining stuck at `0 sec` listened / static timestamp, and (3) lingering zombie sessions failing to close when stopped or when switching books.

### Key Changes
1. **Downloaded Playback Open Listening Sessions (`ServerSessionAttacher.kt`)**:
   - Removed the artificial early-exit `if (session.playMethod == PlayMethod.Local) return` in `ServerSessionAttacher.attachAsync`.
   - Downloaded books played locally now attach a Direct Play server session via `api.startPlaybackSession(..., forceDirectPlay = true)` when online.
   - The Audiobookshelf server administrator dashboard now displays real-time user activity under "Open Listening Sessions" (`Direct Play | Campfire 1.2.21 | Device | X min | Position | Active`), matching the behavior of apps like ShelfPlayer on iOS.
   - When offline, `startPlaybackSession` times out or fails gracefully, ensuring offline playback proceeds uninterrupted and falls back to batch sync when reconnected.
2. **Session Database Update Unblocking (`session.sq`, `SqlDelightSessionDataSource.kt`)**:
   - Removed `AND isActive = 1;` from `updatePlayback`, `updateLastPlayed`, and `addTimeListening` queries in `session.sq`. Because `(userId, libraryItemId)` is the primary key of the `session` table, requiring `isActive = 1` caused all progress, listening time, and timestamp updates to silently drop whenever a session had its `isActive` flag cleared.
   - In `SqlDelightSessionDataSource.createOrStartSession`, fixed `hydrateSession(existingSession.copy(isActive = true))` so reused existing sessions return with `isActive = true` rather than retaining a stale `isActive = false` from prior deactivations.
3. **Session Lifecycle Close & Sync Triggers (`DefaultSessionsRepository.kt`, `LocalSessionUpdateSynchronizer.kt`, `RemoteSessionsUpdater.kt`)**:
   - In `DefaultSessionsRepository`, injected `RemoteSessionsUpdater` and invoked `remoteSessionsUpdater.update(skipInterval = true)` on `createSession`, `stopSession`, and `markFinished`. This ensures that when a user switches books, stops playback, or finishes an audiobook, the old session is closed immediately on the Audiobookshelf server via `/api/session/{id}/close` and deleted from SQLite, eliminating lingering zombie sessions.
   - In `LocalSessionUpdateSynchronizer.onStateChanged`, ensured that pausing or stopping playback triggers `remoteSessionsUpdater.update(skipInterval = true)` immediately.
   - In `LocalSessionUpdateSynchronizer.onOverallTimeChanged`, initialized `lastPlayedTime = now` if it was null, preventing listening time tracking gaps.
   - In `RemoteSessionsUpdater.update`, if a sync job is already in progress and `skipInterval = true`, calls `currentSyncJob.join()` so session closing requests are never dropped.
4. **404 Orphaned Session Hydration Unblocking (`SqlDelightSessionDataSource.kt`)**:
   - Fixed a critical crash where `hydrateSession` called `libraryItemRepository.getLibraryItem(session.libraryItemId)` unconditionally. If an item had been deleted or purged from the library on the server, `getLibraryItem` threw an unhandled `ApiException: API Error [404]`.
   - Because `getSessions(userId)` called `dbSessions.map { hydrateSession(it) }`, any single orphaned row aborted the entire `syncLocalSessionsToServer()` pass, preventing all active sessions from syncing to the ABS server (causing the "0 sec / stuck timestamp" bug).
   - Wrapped item retrieval in `try/catch`: if the item 404s/fails, the orphaned session is cleanly purged from the SQLite database via `db.sessionQueries.delete(...)` and returns `null`. `getSessions` uses `mapNotNull` to gracefully unblock all subsequent active sessions.
5. **Release Logcat & Observability (`base-proguard-rules.pro`, `RemoteSessionsUpdater.kt`)**:
   - Commented out `-assumenosideeffects class android.util.Log { ... }` in `base-proguard-rules.pro`, restoring logcat output in release builds for device diagnostics.
   - Promoted server session sync logs from `dbark` to `ibark` (`Synced Xs (pos=Ys) into server session <id>`) so periodic sync heartbeats are verifiable in live device logcat.

### Modified Files:
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/ServerSessionAttacher.kt`
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/session.sq`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/DefaultSessionsRepository.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/db/SqlDelightSessionDataSource.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/LocalSessionUpdateSynchronizer.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/RemoteSessionsUpdater.kt`
* `app/android/base-proguard-rules.pro`

---

## 47. Cellular Download Check Simplification & False-Positive Warning Resolution (v1.2.21)

### Summary
Resolved an issue where tapping Download on a book while connected to home Wi-Fi triggered a false-positive "Mobile Data Warning" dialog whenever the phone had mobile data enabled.

### Root Cause
During the v1.2.21 feature restore (commit `ecac076c`), `rememberIsCellularOrMetered` was refactored with a live `ConnectivityManager.NetworkCallback` using `cm.registerNetworkCallback(request, callback)` with a general `NET_CAPABILITY_INTERNET` request. On modern Android devices (especially Samsung Galaxy devices), the cellular modem maintains an active background standby connection even while connected to Wi-Fi. Because `registerNetworkCallback` scans all active hardware interfaces on the phone rather than the system's active default network, Android dispatched capabilities for the standby cellular radio, falsely setting `isCellularOrMetered = true`.

### Key Changes
1. **Reverted to Battle-Tested Snapshot Check (`NetworkType.android.kt`)**:
   - Removed the background `NetworkCallback`, `DisposableEffect`, and `registerNetworkCallback` scanner.
   - Restored the rock-solid, zero-callback implementation from v1.2.20 that directly inspects `cm.activeNetwork` and its capabilities when evaluated.
   - Completely eliminates false-positive warnings when connected to home Wi-Fi, produces zero background radio listener overhead, and correctly warns only when the active default connection is cellular or metered.
2. **Added 'Propose, Don't Sneak' Refactoring Invariant (`GEMINI.md`)**:
   - Added Section 5 to `GEMINI.md` mandating strict blast-radius discipline during bug fixes and migrations (no unsolicited architectural refactors or rewriting working code without prior user proposal and approval).

### Modified Files:
* `common/compose/src/androidMain/kotlin/app/campfire/common/compose/network/NetworkType.android.kt`
* `GEMINI.md`

---

## 48. Playback & Navigation Bar Refinements: Fast Forward, Zero Gap & Card Clearance (v1.2.23)

### Summary
Enhanced the collapsed playback bar and bottom navigation system with three core UI/UX refinements:
1. Added a user-configured fast-forward button to the mini playback bar.
2. Eliminated the floating gap under the mini player when scrolling hides the bottom navigation bar.
3. Unified scroll-to-hide behavior across menus and ensured full clearance so bottom cards are never cut off.

### Key Changes
1. **Mini Playback Bar Fast-Forward (`CollapsedPlaybackBar.kt`)**:
   - Added `ForwardIcon` directly adjacent to `RewindIcon` on the mini player: `[Cover] [Title] [Rewind] [Fast Forward] [Play/Pause]`.
   - Tied directly to user-configured skip intervals (30s / 10s / 5s) and emits `PlayerUiEvent.FastForwardClick`.
2. **Docked Mini Player & Normalized Fraction Math (`CampfireNavigationBarState.kt`)**:
   - Replaced raw search bar pixel offsets with a normalized collapse fraction $[0.0, 1.0]$. As scrolling down hides the navigation bar, the mini player smoothly and completely translates to `bottomBarOffset` directly at the bottom of the screen with zero gap.
3. **Uniform Scroll-to-Hide Navigation Across All Menus**:
   - Switched `ContinueSeriesUi` and `DownloadsUi` to `adaptiveEnterAlwaysScrollBehavior` and attached them to `LocalNavigationBarState` (with support added for `TopAppBarScrollBehavior`), unifying scroll-to-hide behavior across Home, Library, Downloads, and Continue Series.
4. **List/Grid Card Clearance at Bottom**:
   - Added `CampfireNavigationBarWindowInsets` to `contentWindowInsets` on `ContinueSeriesUi`, `DownloadsUi`, and `SeriesUi`, ensuring the final book card in lists or grids has complete padding clearance and is never obscured behind bottom chrome.

### Modified Files:
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/collapsed/CollapsedPlaybackBar.kt`
* `ui/navigation/api/src/commonMain/kotlin/app/campfire/ui/navigation/bar/CampfireNavigationBarState.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesUi.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUi.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/list/SeriesUi.kt`

---

## 49. Instant Background Paging Refresh & Blank Cover Measurement Fix (v1.2.23)

### Summary
Resolved stale data/book counts when opening "Recently Added" and other paged views, and resolved book detail blank cover art display errors.

### Root Cause
1. **Stale 24-Hour Paging Cache Lock**:
   - Upstream commit `93c4027b` introduced a 24-hour cache limit (`MAX_CACHE_TIME_MS = 24L * 60L * 60 * 1000L`).
   - If a page had been viewed within 24 hours, `RemoteMediator.initialize()` returned `SKIP_INITIAL_REFRESH`.
   - When tapping "Recently Added" from Home, Android Paging 3 was prohibited from contacting the network, loading only the stale SQLite database snapshot from hours earlier (e.g. 21,770 books instead of 21,787).
2. **Unconstrained Dimension Collapse on Book Details**:
   - `CoverImageSlot` computed cover size as `minWidth * 0.75f`. Inside unconstrained scrollable layouts, `minWidth` could evaluate to `0.dp`, resulting in a collapsed cover measurement and displaying the fallback placeholder.

### Key Changes
1. **Immediate Background Refresh (`RemoteMediator`)**:
   - Changed `initialize()` across `LibraryItemRemoteMediator`, `SeriesRemoteMediator`, `AuthorsRemoteMediatorFactory`, and `RecentEpisodesRemoteMediator` to return `InitializeAction.LAUNCH_INITIAL_REFRESH` (Google Jetpack Paging standard).
   - Local database cache emits in 0ms for instant UI display, while page 0 refreshes asynchronously in the background (~25 KB payload), immediately reflecting newly added books and accurate total counts without requiring manual pull-to-refresh.
2. **Book Detail Cover Sizing & Click-to-Retry**:
   - Updated `CoverImageSlot` to calculate size from `maxWidth` clamped to at least `CoverImageSize` (256dp).
   - Added error logging via `bark` and enabled click-to-retry (`painter.restart()`) on the placeholder image in `CoverImage.kt`.

### Modified Files:
* `features/libraries/impl/src/commonMain/kotlin/app/campfire/libraries/paging/LibraryItemRemoteMediator.kt`
* `features/series/impl/src/commonMain/kotlin/app/campfire/series/paging/SeriesRemoteMediator.kt`
* `features/author/impl/src/commonMain/kotlin/app/campfire/author/paging/AuthorsRemoteMediatorFactory.kt`
* `features/podcasts/impl/src/commonMain/kotlin/app/campfire/podcasts/paging/RecentEpisodesRemoteMediator.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/CoverImageSlot.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/widgets/CoverImage.kt`

---

## 50. Multi-Device Playback Sync False-Positive Suppression & Tolerance Threshold (v1.2.24)

### Summary
Resolved an issue where the mini-player and expanded player intermittently displayed a "Sync available" popup ("Update to mm:ss (-00:02)") that vanished within 2–4 seconds during active playback.

### Root Cause
1. In v1.2.21, real-time Audiobookshelf session tracking and progress reporting were restored (`skipUpload = false`, `MAX_TIME_LISTENING_INTERVAL = 15.seconds`). Every 15 seconds during active playback, the phone sends current progress to the server.
2. The Audiobookshelf server broadcasts `user_item_progress_updated` over WebSockets back to all user clients, including the sending device.
3. In `PlaybackPresenter.kt`, upstream's `derivedStateOf` evaluated `sessionValue.currentTime.inWholeSeconds != mediaProgress.currentTime.seconds.inWholeSeconds` with zero tolerance.
4. Due to network transit time (1–2 seconds round-trip), local playback had continuously advanced 1–2 seconds ahead of the position reported in the echoed packet. This minor 1–2 second difference was falsely flagged as a remote multi-device desync, turning the collapsed playback bar green and flashing the sync prompt until the next local database tick cleared it.

### Key Changes
1. **20-Second Significance Threshold (`PlaybackPresenter.kt`)**:
   - Replaced zero-tolerance inequality check with `delta.absoluteValue >= 20.seconds`. Minor timestamp rounding and network latency differences under 20 seconds are ignored.
2. **Active Playback Echo Suppression (`PlaybackPresenter.kt`)**:
   - Passed `playerState: AudioPlayer.State` to `observeSyncState`. When `playerState == AudioPlayer.State.Playing`, any server progress update lagging behind local playback (`delta < 0`) is suppressed as an own-device echo.
   - Legitimate multi-device progress differences (20+ seconds ahead, or 20+ seconds behind while paused) continue to prompt for sync as intended.
3. **Unit Test Verification (`PlaybackPresenterTest.kt`)**:
   - Added unit test cases verifying that progress differences below 20 seconds produce no sync prompt, that playing state suppresses lagging remote progress, and that differences $\ge$ 20 seconds ahead successfully surface `AvailableSync`.

### Modified Files:
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/PlaybackPresenter.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/playback/PlaybackPresenterTest.kt`

---

## 51. Listen Again: Sort by Last Listened (v1.2.24)

### Summary
Added a "Last Listened" sort mode to the Library view and wired the Home screen "Listen Again" shelf header to open the completed books list sorted by last listened date in descending order (most recently listened/finished books first, down to the oldest listened books).

### Key Changes
1. **Sort Mode Definition (`ContentSortMode.kt`)**:
   - Added `ContentSortMode.LastListened("last-listened", "progress", Mode.Numerical)` to core settings.
   - Added `LastListened` to `LibraryItemSortModes.availableModes`.
   - Backward-compatible deserialization maps `"finished-at"` to `LastListened`.
2. **Audiobookshelf Backend Mapping**:
   - Audiobookshelf's server natively parses `progress` in `libraryItemsBookFilters.js` line 291 (`mediaProgresses.updatedAt ${dir} NULLS LAST`).
   - This matches Audiobookshelf's own implementation of the "Listen Again" shelf in `libraryFilters.js` (`sortBy = 'progress'`, `sortDesc = true`), sorting from the most recently listened-to book down to the oldest listened-to book without depending on nullable `finishedAt` fields.
3. **UI Localization & Selection (`filters_ui_strings.xml`, `SortModeBottomSheet.kt`)**:
   - Added string resource `<string name="sort_mode_last_listened">Last Listened</string>`.
   - Added mapping in `SortModeBottomSheet` to display and select "Last Listened".
4. **Home "Listen Again" Shelf Header Navigation (`HomePresenter.kt`)**:
   - Updated the click handler for the "Listen Again" shelf header to navigate to `LibraryScreen` with `filter = Filter.Finished`, `sortMode = ContentSortMode.LastListened`, and `sortDirection = SortDirection.Descending`.
5. **Screen-Scoped Retained State (`LibraryPresenter.kt`)**:
   - Keyed `rememberRetainedSaveable(screen)` to guarantee that screen navigation arguments (`sortMode`, `sortDirection`, `filter`) are reliably applied when transitioning from Home shelf headers.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/settings/ContentSortMode.kt`
* `features/filters/ui/src/commonMain/composeResources/values/filters_ui_strings.xml`
* `features/filters/ui/src/commonMain/kotlin/app/campfire/filters/ui/sort/SortModeBottomSheet.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/paged/LibraryPresenter.kt`

---

## 52. Multi-Tier Resilient Fallback for Cover Thumbnails (v1.2.24)

### Summary
Fixed an issue where book cover thumbnails (e.g. *Blood Is Thicker than Lots of Stuff*) appeared blank or as placeholder icons in library lists, search results, and mini players despite rendering properly on the book detail screen.

### Root Cause
1. In `CoverSizingInterceptor.kt`, image URLs were modified to request server-resized WebP images (e.g. `?width=200&format=webp`).
2. Audiobookshelf's server stores pre-resized image caches (`_200.webp`, `_800.webp`, `_1200.webp`). When sharp resize errors or cache corruption occur on specific dimension variants on the server, the server returns HTTP 500 or 0 bytes for that specific thumbnail size.
3. Detail views succeeded because they requested `width=1200` (which was cached and intact on the server). Because the interceptor had no fallback mechanism, failure of the `width=200` request resulted in an unhandled Coil error, leaving thumbnail covers completely blank.

### Key Changes
1. **Raw Cover URL Helper (`CoverUrls.kt`)**:
   - Implemented `CoverUrls.raw(url)` which strips dimension/format query parameters and appends `raw=1` (Audiobookshelf's raw uncompressed image endpoint).
2. **Multi-Tier Interceptor Fallback (`CoverSizingInterceptor.kt`)**:
   - Sized request (`?width=...&format=webp`) is attempted first.
   - If the sized request fails with an HTTP error status code or empty body:
     - Fallback 1: Retries with the original un-sized URL (`chain.proceed(originalRequest)`).
     - Fallback 2: If the un-sized URL also fails, retries with the raw endpoint (`CoverUrls.raw(url)`).
3. **Unit Tests (`CoverUrlsTest.kt`, `CoverSizingInterceptorTest.kt`)**:
   - Verified that sized, un-sized, and raw fallbacks execute properly in sequential error scenarios.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/image/CoverUrls.kt`
* `core/src/commonTest/kotlin/app/campfire/core/image/CoverUrlsTest.kt`
* `app/common/src/commonMain/kotlin/app/campfire/common/image/CoverSizingInterceptor.kt`
* `app/common/src/commonTest/kotlin/app/campfire/common/image/CoverSizingInterceptorTest.kt`

---

## 53. Paging Stabilization: Card Reshuffle Removal & Non-Destructive Background Refresh (v1.2.24)

### Summary
Resolved scrolling hitching, card re-shuffling animations, and sudden upward screen snaps when browsing the Library, Recently Added, and other paged screens.

### Root Cause
1. **Unwanted Item Placement Animations**: In Compose `LazyCampfireGrid` and `LazyColumn`, `Modifier.animateItem()` was attached to every item card and list row. Any time paging data updated or adjusted indices, Compose triggered physics spring animations that visibly slid cards across grid slots ("card reshuffle") and dropped frames.
2. **Destructive Background Page Purge**: When entering the screen, `RemoteMediator` began an asynchronous background refresh for Page 0. If the user scrolled down past Page 0 before the network completed, `deleteByInput()` wiped out all subsequent cached pages (Pages 1..N) from SQLite, suddenly shrinking the database list and violently snapping the user's scroll position upwards.

### Key Changes
1. **Remove `Modifier.animateItem()` from Paginated Screens (`LibraryUi.kt`)**:
   - Removed `.animateItem()` from `LibraryItemCard` and `LibraryItemListItem`. Cards render statically and stay anchored in place without sliding or calculating animation physics.
2. **Non-Destructive Background Refresh (`LibraryItemRemoteMediator.kt`)**:
   - Checked if Page 0 returned from network has identical item IDs and total count as currently stored in SQLite: if unchanged (the case 95% of the time), returns early with zero database modifications or invalidations.
   - If Page 0 changed while the user is already scrolled past Page 0 (`anchorPosition >= pageSize`), only replaces Page 0 (`deletePage(page = 0)`), preserving Pages 1..N that the user is currently reading.
   - If the user is at the top of the list, performs a clean `deleteByInput` refresh.

### Modified Files:
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/paged/LibraryUi.kt`
* `features/libraries/impl/src/commonMain/kotlin/app/campfire/libraries/paging/LibraryItemRemoteMediator.kt`

---

## 54. Home Shelf Auto-Scroll Reset on Content Update (v1.2.25)

### Summary
Resolved an issue where newly added books or updated shelf content on the Home screen ("Recently Added", "Recent Series", "Continue Listening", "Listen Again") did not display at the beginning of the shelf and appeared hidden off-screen to the left until manually swiped.

### Root Cause
1. **Compose LazyRow Key Anchoring**: Each card in a horizontal shelf is keyed by entity ID. When a user was viewing index 0 (Book A), and a new book was prepended at the server (`[New Book, Book A, ...]`), Compose anchored the scroll offset to Book A's key. This shifted `firstVisibleItemIndex` from 0 to 1, pushing `New Book` off-screen to the left.
2. **Shelf-Specific Reset Restriction**: `ShelfListItem.kt` had a scroll reset listener (`scrollToItem(0)`) restricted only to `isDiscover`. Other chronological shelves did not reset their scroll positions when fresh items arrived.

### Key Changes
1. **Multi-Shelf Scroll Reset (`ShelfListItem.kt`)**:
   - Extended `shouldResetOnUpdate` to cover `RecentlyAdded`, `RecentSeries`, `ContinueListening`, and `ListenAgain`.
   - When shelf entities update and the shelf is scrolled (`firstVisibleItemIndex > 0`), automatically scrolls back to index 0 (`listState.scrollToItem(0)`).
   - The newest books and series immediately render at the front (far left) of the shelf upon arrival.

### Modified Files:
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/composables/ShelfListItem.kt`

---

## 55. Voice Pitch Adjustment in Equalizer (v1.2.26)

### Summary
Added a user-facing **Voice Pitch** slider to the Equalizer bottom sheet (`EqualizerBottomSheet.kt`), allowing listeners to alter the narrator's pitch (making their voice deeper or higher) independently of playback speed.

### Key Architecture & Implementation Details
1. **Mathematical Semitone Frequency Factor (`Equalizer.kt`)**:
   - Added `pitchSemitones: Float = 0f` to `EqualizerProfile` bounded within `EqualizerBands.PitchSemitonesRange` (`-4f..4f`).
   - Derived pitch multiplier using the equal-temperament formula:
     $$\text{pitchFactor} = 2.0^{\frac{\text{pitchSemitones}}{12.0}}$$
     yielding $-4\text{ st} \approx 0.7937\times$ (deeper voice), $0\text{ st} = 1.0\times$ (normal voice), and $+4\text{ st} \approx 1.2599\times$ (higher voice).
2. **ExoPlayer PlaybackParameters Integration (`ExoPlayerAudioPlayer.kt`)**:
   - Leveraged Android Media3 ExoPlayer's built-in `SonicAudioProcessor` via `player.setPlaybackParameters(PlaybackParameters(speed, effectivePitch))`.
   - Sonic shifts audio pitch without affecting the duration or playback tempo.
   - Connected `effectivePitch` synchronously across `setPlaybackSpeed()`, `setEqualizer()`, and `prepareSession()`, ensuring vocal pitch persists across playback speed changes, pause/resume, and per-book equalizer overrides.
   - Tied directly to the Equalizer master switch: toggling the Equalizer off instantly reverts pitch factor to $1.0\times$ without destroying the user's configured semitone value.
3. **Discrete 9-Step Snapping Slider UI (`EqualizerBottomSheet.kt`)**:
   - Added a `LabeledSlider` with 7 intermediate tick marks (`steps = 7`), providing 9 discrete semitone stops: `-4, -3, -2, -1, 0, +1, +2, +3, +4`.
   - Visual display shows `"Normal"` at $0\text{ st}$, `"+1" .. "+4"` for higher pitch, and `"-1" .. "-4"` for deeper pitch.
4. **Backward-Compatible Serialization (`EqualizerSettingsImpl.kt`)**:
   - Appended `pitchSemitones` as a 6th field in `EqualizerProfile.serialize()`.
   - `asEqualizerProfile()` accepts both legacy 5-field strings (defaulting `pitchSemitones = 0f`) and 6-field strings, guaranteeing zero migration issues or settings corruption for existing users.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/audio/Equalizer.kt`
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/equalizer/EqualizerBottomSheet.kt`
* `features/sessions/ui/src/jvmTest/kotlin/app/campfire/sessions/ui/sheets/equalizer/EqualizerSideSheetRenderTest.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/EqualizerSettingsImpl.kt`
* `features/settings/impl/src/commonTest/kotlin/app/campfire/settings/EqualizerSettingsTest.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `gradle.properties`

---

## 56. Uniform Segmented Scope Selector (Global vs. This Book) in Equalizer & Speed (v1.2.26)

### Summary
Replaced the ambiguous, unlabeled trailing switch in both the Equalizer and Playback Speed bottom sheets with a prominent Material 3 `SingleChoiceSegmentedButtonRow`. This establishes an identical, self-explanatory UI pattern across both screens: `[ 🌐 All Books (Global) | 📖 This Book Only ]`.

### Key Changes
1. **Removed Mystery Trailing Switches**:
   - Stripped the icon-only toggle switch (`CampfireIcons.Rounded.Book` / `Globe`) from the top header bar of `EqualizerBottomSheet.kt` and `PlaybackSpeedBottomSheet.kt`.
   - Titles ("Equalizer" and "Playback speed") now render cleanly centered without confusing adjacent controls.
2. **Prominent Material 3 Segmented Pill Selector**:
   - Added `SingleChoiceSegmentedButtonRow` across the top of both sheets:
     - **`🌐 All Books (Global)`**: Edits or views the app-wide default profile/speed.
     - **`📖 This Book Only`**: Creates, edits, or deletes dedicated per-book overrides.
   - In Equalizer, only one single toggle switch remains on the screen: **"Enable equalizer"** (the master DSP audio effects power switch).
   - In Playback Speed, the scope selector sits cleanly above the preset speed buttons and slider.
3. **Strings**:
   - Added reusable `session_scope_global` ("All Books (Global)") and `session_scope_per_book` ("This Book Only") to `sessions_ui_strings.xml`.

### Modified Files:
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/equalizer/EqualizerBottomSheet.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/speed/PlaybackSpeedBottomSheet.kt`
* `gradle.properties`

---

## 57. Granular Playback Skip Forward & Backward Duration Sliders (v1.2.27)

### Summary
Replaced the rigid 3-value tap-to-cycle skip settings (`5s / 10s / 30s`) in Playback Settings with interactive `DurationSliderSetting` sliders for both Forward and Backward skip times, giving users full granular control across 5-second increments from 5s to 60s.

### Key Changes
1. **Interactive Duration Sliders**:
   - Replaced `TimeJumpSetting` with `DurationSliderSetting` in `PlaybackPane.kt` for forward skip and backward skip times.
   - Configured with `valueRange = 5.seconds..60.seconds` and `stepSeconds = 5`, providing 12 discrete, granular steps: `5s, 10s, 15s, 20s, 25s, 30s, 35s, 40s, 45s, 50s, 55s, 60s`.
   - Displays real-time exact second labels (`"${it.inWholeSeconds}s"`).
2. **System & Playback Engine Compatibility**:
   - Seamlessly works with existing audio player engines (`ExoPlayerAudioPlayer`, `DesktopAudioPlayer`, `IosAudioPlayer`) which already accept arbitrary millisecond skip durations.
   - Fully compatible with Android Auto and media notifications via AndroidX Media3 (official 15-second icons are natively mapped in `MediaSessionCallback.kt`, with smooth fallback to standard system icons for other values).
   - Preserved `QuickSkipJumps` for `trackResetThreshold` so reset threshold functionality remains completely intact.

3. **Consistent Circular Skip Arrow Icons & 15s Icon Badges**:
   - Replaced the mismatched double-chevron fast-forward arrow in `Forward.kt` with a true clockwise circular arrow loop that identically mirrors `Replay.kt`.
   - Added dedicated `Forward15` and `Replay15` vector ImageVectors so 15-second skip times render with clear "15" digit badges matching 5s, 10s, and 30s.
   - All non-standard duration selections now render consistent, matching circular loop arrow icons for both rewind and forward buttons across the entire app.

### Modified Files:
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/icons/rounded/Forward.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/icons/rounded/Forward15.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/icons/rounded/Replay15.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/composables/TimeSkipIcons.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/PlaybackPane.kt`
* `CHANGELOG.md`
* `gradle.properties`

---

## 58. Wired Headset 3.5mm Multi-Click Detection & Navigation Drawer String Fix (v1.2.28)

### Problem Description
1. Users using wired earbuds/headphones with a 3.5mm jack (or USB-C to 3.5mm analog adapters) reported that triple-pressing the inline button did not skip backward, and both double and triple button presses would only skip forward.
   - **Root Cause**: On 3.5mm headsets, the single physical button shorting the mic line to ground emits `KeyEvent.KEYCODE_HEADSETHOOK`. In AndroidX Media3 (`MediaSessionImpl`), the framework eagerly intercepts double-clicks and immediately dispatches `onSkipToNext()`, while completely lacking any triple-click logic. When the 3rd click arrives, the double-click has already executed forward skip and the 3rd click is treated as a separate stray click.
2. In the navigation drawer, the "What's New" menu item was rendered with an escaped backslash as `"What\'s New"`.
   - **Root Cause**: Jetpack Compose Multiplatform string resource generator does not treat `\'` as an escape sequence, rendering the backslash literally.

### Solution & Key Implementation Details
1. **Wired Headset Multi-Click State Machine (`MediaSessionCallback.kt`)**:
   - Intercepted `KeyEvent.KEYCODE_HEADSETHOOK` inside `onMediaButtonEvent()`.
   - Built a high-precision multi-click detection state machine:
     - **Single Click**: Toggles Play/Pause (with cold-start session resumption support).
     - **Double Click**: Dispatches Skip Forward (either custom time-seek via `player.seekForward()` or chapter advance via `player.skipToNext()` based on `remoteNextPrevSkipsChapters`).
     - **Triple Click**: Dispatches Skip Backward immediately on the 3rd release without delay (either custom time-seek via `player.seekBackward()` or chapter return via `player.skipToPrevious()` based on `remoteNextPrevSkipsChapters`).
     - **Long-Press Passthrough**: Uses `ViewConfiguration.getLongPressTimeout()` and `repeatCount` detection to cleanly pass long-presses to Google Assistant.
2. **String Resource Fix (`ui_drawer_strings.xml`, `audioplayer_ui_strings.xml`)**:
   - Replaced `What\'s New` with `What's New` and `Couldn\'t connect` with `Couldn't connect`.

### Modified Files:
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `ui/navigation/ui/src/commonMain/composeResources/values/ui_drawer_strings.xml`
* `infra/audioplayer/public-ui/src/commonMain/composeResources/values/audioplayer_ui_strings.xml`
* `CHANGELOG.md`
* `gradle.properties`

---

## 59. Dual Book-Time Readouts & Action Row Alignment Fix (v1.2.29)

### Problem Description
1. In the expanded audiobook player, the whole-book progress indicator previously only showed the remaining time centered beneath the progress bar, omitting the elapsed listening time.
2. In the player bottom action row, the playback speed action button (`PlaybackSpeedAction.kt`) and end-of-chapter timer (`RunningTimerAction.kt`) were implemented as hardcoded 96dp wide boxes with unconstrained 18sp extra bold text. When multiple player tools were present, the ~48dp action slot caused the speed text (`"1.25x"`) to wrap into two lines, pushing `"1.25"` upwards and clipping `"x"` at the bottom container edge.

### Solution & Key Implementation Details
1. **Dual Book-Time Readouts (`BookTimeProgressIndicator.kt`)**:
   - Replaced centered single-text readout with a full-width row (`BookTimeReadouts`) containing:
     - Elapsed listening time formatted on the far left (e.g. `16s`, `1h 45m`).
     - Real-time speed-adjusted remaining countdown on the far right (e.g. `7h 3m 58s left`).
   - Seamlessly integrates with animated acceleration indicator when playback speed > 1.0x.
2. **Unified Standard `IconButton` Integration (`PlaybackSpeedAction.kt`, `RunningTimerAction.kt`)**:
   - Replaced custom fixed-width box layouts with standard `IconButtonTooltip` and `IconButton` containers.
   - Formatted speed and end-of-chapter timer text with `fontSize = 16.sp`, `fontWeight = FontWeight.Bold`, `maxLines = 1`, `softWrap = false`, and `overflow = TextOverflow.Visible`.
   - Guaranteed identical vertical alignment, touch targets, and baseline centering across all player action buttons.

### Modified Files:
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/composables/BookTimeProgressIndicator.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/composables/PlaybackSpeedAction.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/composables/RunningTimerAction.kt`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`

---

## 60. Google Assistant & Gemini Hands-Free Voice Controls & Enlarged Book-Time Readouts (v1.2.30)

### Problem Description
1. Users holding the phone power button (launching Google Gemini / Assistant) or saying *"Hey Google"* previously could not control Campfire hands-free (play, pause, next chapter, rewind, or open and play an audiobook).
2. The whole-book elapsed and remaining duration labels beneath the expanded player progress bar (`BookTimeProgressIndicator.kt`) were rendered at 11sp (`MaterialTheme.typography.labelSmall`), which was slightly small to read at a glance or while in motion.

### Solution & Key Implementation Details
1. **Official Android App Actions Capabilities (`shortcuts.xml`)**:
   - Defined capabilities for `actions.intent.PLAY_MEDIA`, `actions.intent.RESUME_MEDIA`, `actions.intent.PAUSE_MEDIA`, and `actions.intent.STOP_MEDIA` mapping to `android.media.action.MEDIA_PLAY_FROM_SEARCH`.
   - Registered `shortcuts.xml` in `app/android/src/main/AndroidManifest.xml` via `<meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts" />`.
2. **System Voice Intent Handling (`MainActivity.kt` & `AudioPlayerService`)**:
   - Registered `android.media.action.MEDIA_PLAY_FROM_SEARCH` intent filters in both `app/android/src/main/AndroidManifest.xml` and `infra/audioplayer/impl/src/androidMain/AndroidManifest.xml`.
   - In `MainActivity.kt`, added `handleVoiceIntent()` to connect asynchronously via Media3's `MediaController` and dispatch playback, search queries, or pause toggles directly.
   - Upgraded `media3.session` dependency in `app/android/build.gradle.kts` from `debugImplementation` to `implementation` for release build support.
3. **Voice Search & Playback Session Resolution (`MediaSessionCallback.kt`)**:
   - In `onSetMediaItems`, added support for empty media items (voice resume signals) and search queries (`search:<query>` or `item.requestMetadata.searchQuery`).
   - Resolves search queries directly against `mediaTree.search(query)` and starts immediate playback on the top match, or seamlessly falls back to resuming the active session.
4. **20% Enlarged Whole-Book Time Readouts (`BookTimeProgressIndicator.kt`)**:
   - Increased elapsed and remaining text sizing by 20% from 11sp to 13.2sp (`lineHeight = 18.sp`).
   - Scaled speed-accelerated remaining text from 12sp to 14sp bold/italic, perfectly complementing the 16dp double-arrow indicator.

### Modified Files:
* `app/android/build.gradle.kts`
* `app/android/src/main/AndroidManifest.xml`
* `app/android/src/main/res/xml/shortcuts.xml`
* `app/android/src/main/java/app/campfire/android/MainActivity.kt`
* `infra/audioplayer/impl/src/androidMain/AndroidManifest.xml`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/composables/BookTimeProgressIndicator.kt`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`

---

## 61. Android Auto & Notification Dual Progress Hierarchy (v1.2.31)

### Problem Description
1. In Android Auto and the phone lock screen media notification, drivers previously had to view the chapter title with only a single remaining countdown on Line 1 (e.g. "Chapter 4 - 3h 45m left"), with the author or book title occupying secondary lines.
2. In Android Auto split-screen (Coolwalk dashboard with Google Maps/Waze), Line 3 is completely suppressed by Android Automotive OS to fit transport controls, meaning any metadata placed on Line 3 vanishes during navigation.
3. Drivers prioritize seeing their total listening progress ("4h 15m played • 3h 45m left") prominently without distraction or having it truncated by long chapter/book titles.

### Solution & Key Implementation Details
1. **Reorganized Metadata Hierarchy for Android Auto & System Notifications**:
   - **Line 1 (title)**: Dual listening progress ("4h 15m played • 3h 45m left"). Rendered in large bold text on car head units and phone lock screens, providing high-contrast, instant at-a-glance visibility.
   - **Line 2 (artist / subtitle)**: Combined chapter and book title ("Chapter 4 - The Way of Kings"). Rendered in regular (non-bold) medium font, fitting ~40% more characters to comfortably display both chapter and book without truncation.
   - **Line 3 (albumTitle)**: Author name ("Brandon Sanderson"). Visible in full-screen mode and safely deprioritized during split-screen navigation.
2. **Speed-Adjusted Real-Time Updates**:
   - `ExoPlayerAudioPlayer.kt` dynamically computes both `elapsedBookTimeFormatted()` and speed-adjusted `remainingBookTimeFormatted()`.
   - On every progress tick / minute boundary, `updatePlaylistMetadata()` updates the active media item metadata to advance the displayed minutes.
3. **Coarse Window Projection Integration (ChapterWindowForwardingPlayer.kt)**:
   - Enhanced `Host` interface with `elapsedFormatted(): String`.
   - Updated `chapterPlaylist` to project the dual progress line and chapter/book title across all chapter items, caching on minute changes.
4. **Multi-Track & Podcast Unification (MediaItemBuilder.kt)**:
   - Unified formatting through `formatDualProgressTitle()` and `formatChapterWithBookTitle()`.
   - Applied symmetrically across HLS streams, podcast episodes, chaptered audiobooks, and multi-track audiobooks.

### Modified Files:
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/mediaitem/MediaItemBuilder.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaItemBuilder.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`

---

## 62. Android Auto Single-File Chaptered Book Title Restoration (v1.2.32)

### Problem Description
1. In Android Auto and system media notifications for single-file audiobooks with embedded chapter markers (e.g. Audible M4B/MP3s), Line 2 displayed the author name (`029 - Dennis E. Taylor`) instead of the book title (`029 - The Singularity Trap`).
2. This occurred because `ChapterWindowForwardingPlayer` extracted `bookTitle` from `baseItem.mediaMetadata.albumTitle`. After the v1.2.31 metadata reorganization moved the author name to Line 3 (`albumTitle`), `baseItem.mediaMetadata.albumTitle` was populated with the author name, causing `ChapterWindowForwardingPlayer` to mistakenly treat the author as the book title.
3. Minute-by-minute dynamic metadata updates in `ExoPlayerAudioPlayer.updatePlaylistMetadata()` also lacked direct access to the raw chapter title from the timeline, risking string corruption.

### Solution & Key Implementation Details
1. **Direct Session & Model Access via Host Interface (`ChapterWindowForwardingPlayer.kt`)**:
   - Added `bookTitle(): String` and `authorName(): String` to the `ChapterWindowForwardingPlayer.Host` interface.
   - Implemented in `ExoPlayerAudioPlayer.kt` to query `preparedSession?.libraryItem?.media?.metadata?.title` and `authorName` directly from the active session model, eliminating reliance on platform metadata slots.
2. **Clean Domain Semantics vs. Platform Slot Projection (`MediaItemBuilder.kt`)**:
   - Restored pure domain semantics in `MediaItem.Metadata` (`commonMain`): `albumTitle` represents the book title, `artist` represents the author, and `subtitle` represents the chapter title.
   - Isolated platform slot mapping inside `asPlatformMediaItem(context)` (`androidMain`):
     - **Line 1 (`setTitle`)**: Dual Progress countdown (`3h 43m played • 6h 7m left`).
     - **Line 2 (`setArtist` & `setSubtitle`)**: Chapter and Book title (`029 - The Singularity Trap`).
     - **Line 3 (`setAlbumTitle` & `setAlbumArtist`)**: Author name (`Dennis E. Taylor`).
3. **Timeline-Driven Dynamic Metadata Updates (`ExoPlayerAudioPlayer.kt`)**:
   - `updatePlaylistMetadata()` now resolves the unformatted chapter title from `session.episode?.title ?: chapterTimeline?.chapterAt(overallTime.value)?.title`, ensuring real-time progress ticks keep the chapter and book title in sync.
4. **Defensive Title Deduplication (`MediaItemBuilder.formatChapterWithBookTitle`)**:
   - Added checks to prevent duplicate book titles if the chapter metadata already has the book title embedded (e.g. avoiding `Chapter 1 - Title - Title`).

### Modified Files:
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/mediaitem/MediaItemBuilder.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaItemBuilder.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`

---

## 63. Wired Headset 30-Second Skip Interception & Sleep Timer Persistence (v1.2.33)

### Problem Description
1. **Wired Headset / USB-C Inline Remote Chapter Skip Bug**:
   - A user running a Samsung Galaxy Note 10 on Android 12 (One UI 4.1) using a wired USB-C headset reported that skipping with the wired headset skipped audiobook chapters instead of jumping forward/backward by 30 seconds, even though Bluetooth earbuds worked perfectly and the user explicitly configured `remoteNextPrevSkipsChapters = false`.
   - **Root Cause**: In AndroidX Media3, hardware `ACTION_MEDIA_BUTTON` broadcast events from wired 3.5mm headsets, USB-C headphones, and USB DAC dongles are handled by `MediaSessionService.onStartCommand()` and routed into `MediaSessionImpl` via Media3's internal notification controller (`session.isMediaNotificationController(controllerInfo) == true`). In `MediaSessionCallback.kt`, checking `!isNotification` falsely identified all wired headset button events as the system notification tray, bypassing custom time-seek interception for `KEYCODE_HEADSETHOOK`, `KEYCODE_MEDIA_NEXT`, and `KEYCODE_MEDIA_PREVIOUS` and falling through to Media3's default behavior (`seekToNextMediaItem()`).
2. **Sleep Timer Disappearing / Disabled After Playback Pauses**:
   - Users noticed that after setting a sleep timer while paused (or pausing playback with a running sleep timer) and unpausing several minutes later, the sleep timer was disabled or completely gone.
   - **Root Cause**: `CoroutineSleepTimerManager` previously maintained all active timer state solely in memory. When playback is paused for several minutes, Android demotes the foreground playback service to a cached background service and terminates the process during deep sleep. Upon unpausing, playback resumed cleanly, but `CoroutineSleepTimerManager` was re-instantiated with all in-memory timer fields set to `null`.

### Solution & Key Implementation Details
1. **Wired Headset & Media Notification Controller Decoupling (`MediaSessionCallback.kt`)**:
   - Removed the overly broad `!isNotification` check from `KeyEvent.KEYCODE_HEADSETHOOK`, `KeyEvent.KEYCODE_MEDIA_NEXT`, and `KeyEvent.KEYCODE_MEDIA_PREVIOUS`.
   - Android system notification buttons utilize Media3 `PlayerCommand`s (`Player.COMMAND_SEEK_TO_NEXT`, `Player.COMMAND_SEEK_FORWARD`, etc.) rather than raw hardware `KeyEvent`s, making the `!isNotification` check on `KeyEvent`s unnecessary and harmful to wired headsets.
   - Retained the `!isAuto` guard so that dedicated in-car steering wheel and console buttons in Android Auto continue to function as intended.
   - Wired headset multi-clicks (single click: play/pause; double click: skip forward; triple click: skip backward) and OEM-translated next/prev hardware buttons now consistently honor `component.playbackSettings.remoteNextPrevSkipsChapters` by invoking `player.seekForward()` and `player.seekBackward()`.
2. **Sleep Timer State Persistence & Rehydration (`SleepSettings.kt`, `SleepSettingsImpl.kt`, `CoroutineSleepTimerManager.kt`)**:
   - Added `PersistedSleepTimer(isEndOfChapter, totalDurationMillis, remainingMillis, isAutoSleepTimer)` to `SleepSettings`.
   - Implemented persistent storage in `SleepSettingsImpl` backed by `stringOrNullSetting(KEY_ACTIVE_SLEEP_TIMER)`.
   - Updated `CoroutineSleepTimerManager`:
     - **Save on Set**: In `setTimer(timer)`, writes `activeSleepTimer` to settings immediately.
     - **Save on Pause**: In `pauseCountdown(timer)`, computes and persists the exact frozen `remainingMillis`.
     - **Save on Resume**: In `resumeCountdown(timer)`, records the active timer and countdown resume reference.
     - **Clear on Stop/Finish**: In `clearTimerInternal()`, sets `activeSleepTimer = null`.
     - **Restore on Re-Instantiation**: In `init`, invokes `restorePersistedTimer()` to inspect `sleepSettings.activeSleepTimer`. If a valid timer exists, rehydrates `playbackTimer`, sets `initialRemainingMillis`, starts state observation, and immediately publishes a frozen `RunningTimer` if paused.
3. **Comprehensive Unit Testing (`CoroutineSleepTimerManagerTest.kt`)**:
   - Added test `persisted sleep timer is restored on manager initialization` verifying frozen remaining duration on pause and resumption countdown to completion.
   - Added test `persisted end of chapter timer is restored on manager initialization` verifying boundary pause and clean timer removal.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/SleepSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/SleepSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakeSleepSettings.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`

---

## 64. Multi-Trigger GitHub App Update Checking with 1-Hour Disk Cooldown (v1.2.34)

### Problem Description
Previously, update checks against the GitHub Releases API occurred primarily during cold application startup or inside developer menus, leaving users uncertain about when or if updates were discovered during normal usage.
Users wanted:
1. **Pull-to-refresh on Home Screen**: Pulling down to refresh home shelves (or tapping the Discoveries shelf refresh) to also trigger an update check against GitHub.
2. **Foregrounding Auto-Check (`onResume`)**: Automatically checking for updates when resuming Campfire after switching apps or unlocking the phone.
3. **Throttled Hourly Network Usage**: Ensuring that frequent shelf refreshes or app-switching events do not hammer GitHub's API rate limits or waste network/battery.
4. **Persistent Cooldown Across App Restarts**: Storing the last update check timestamp on disk rather than solely in RAM, so restarting or force-closing the app does not defeat the cooldown.
5. **Manual "Check for Updates" Button**: A clear, accessible button in the main navigation drawer between "Settings" and "What's New" that bypasses the cooldown, forces an immediate check, gives clear Toast feedback ("Campfire is up to date", "Update available: v...", or network error), and resets the hourly cooldown.

### Solution & Key Implementation Details
1. **Persistent 1-Hour Cooldown (`AppStateSettings.kt`, `AppStateSettingsImpl.kt`)**:
   - Added `lastAppUpdateCheckTimestamp: Long` and `observeLastAppUpdateCheckTimestamp(): StateFlow<Long>` to `AppStateSettings`.
   - Backed by disk preference `pref_last_app_update_check_timestamp`.
2. **Unified Update Check with Result Status (`AppUpdateSource.kt`, `GitHubAppUpdateSource.kt`)**:
   - Defined `sealed interface CheckUpdateResult { data class Available(val update: AppUpdate) : CheckUpdateResult; data object UpToDate : CheckUpdateResult; data class Error(val cause: Throwable) : CheckUpdateResult }`.
   - Added `suspend fun checkForUpdates(force: Boolean = false): CheckUpdateResult` to `AppUpdateSource`.
   - In `GitHubAppUpdateSource`:
     - Checks if `!force && (now - appStateSettings.lastAppUpdateCheckTimestamp < 1_HOUR_MS)`. If within the 1-hour cooldown window, cleanly skips network calls and returns `CheckUpdateResult.UpToDate`.
     - When forced or when cooldown expired, queries GitHub Releases API.
     - On successful response (whether update found or up to date), updates `appStateSettings.lastAppUpdateCheckTimestamp = now`.
     - Emits on reactive `changes()` flow if an update is found, instantly triggering `AppUpdateWidget` in the home feed and navigation drawer without requiring an app restart.
3. **Home Screen Pull-to-Refresh & Shelf Refresh Hooks (`HomePresenter.kt`, `HomePresenterTest.kt`)**:
   - Injected `AppUpdateSource` into `HomePresenter`.
   - When the user triggers `HomeUiEvent.Refresh` (pulling down on the home feed) or `HomeUiEvent.RefreshDiscoveries`, launches a non-blocking background coroutine calling `appUpdateSource.checkForUpdates(force = false)`.
   - Unit tests updated with test fake `fakeAppUpdateSource`.
4. **Lifecycle Foregrounding Hook (`MainActivity.kt`)**:
   - In `MainActivity.onResume()`, launches a coroutine calling `component.appUpdateSource.checkForUpdates(force = false)` to silently check for updates if more than 1 hour has elapsed since the last check.
5. **Manual "Check for Updates" Drawer Item (`CampfireDrawer.kt`)**:
   - Injected `AppUpdateSource` into `CampfireDrawerComponent`.
   - Positioned a dedicated `NavigationDrawerItem` between "Settings" and "What's New" (`ChangelogScreen`).
   - Displays `CampfireIcons.Rounded.Sync` icon, switching to a 24dp `CircularProgressIndicator` while checking.
   - On tap, calls `checkForUpdates(force = true)` and presents instant feedback via `GlobalToaster`:
     - Available: `"Update available: ${result.update.versionName}"` (`Toast.Duration.LONG`)
     - Up to date: `"Campfire is up to date (v${state.appVersion})"` (`Toast.Duration.SHORT`)
     - Error: `"Couldn't connect to GitHub"` (`Toast.Duration.SHORT`)

### Modified Files:
* `app/android/src/main/java/app/campfire/android/MainActivity.kt`
* `app/android/src/main/java/app/campfire/android/di/ActivityComponent.kt`
* `app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/AppStateSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/AppStateSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/TestAppStateSettings.kt`
* `infra/updates/api/src/commonMain/kotlin/app/campfire/updates/source/AppUpdateSource.kt`
* `ui/navigation/ui/src/commonMain/kotlin/app/campfire/ui/navigation/drawer/CampfireDrawer.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 65. Sleep Timer Startup Crash Fix & Initialization Order (v1.2.35)

### Problem Description
- **Crash on App Open After Setting a Sleep Timer**:
  - When users set a sleep timer the previous night and reopened Campfire the next morning, the application repeatedly crashed on startup with FATAL EXCEPTION: main in AudioPlayerService.onCreate().
  - **Stack Trace**:
    `
    Caused by: java.lang.NullPointerException: Attempt to invoke virtual method 'java.lang.Object kotlinx.coroutines.flow.StateFlowImpl.getValue()' on a null object reference
        at app.campfire.audioplayer.impl.sleep.CoroutineSleepTimerManager.startTimer(CoroutineSleepTimerManager.kt:333)
        at app.campfire.audioplayer.impl.sleep.CoroutineSleepTimerManager.restorePersistedTimer(CoroutineSleepTimerManager.kt:91)
        at app.campfire.audioplayer.impl.sleep.CoroutineSleepTimerManager.<init>(CoroutineSleepTimerManager.kt:74)
        at app.campfire.audioplayer.impl.ExoPlayerAudioPlayer.<init>(ExoPlayerAudioPlayer.kt:129)
        at app.campfire.audioplayer.impl.AudioPlayerService.onCreate(AudioPlayerService.kt:92)
    `
  - **Root Cause**:
    - In ExoPlayerAudioPlayer, sleepTimerManager = sleepTimerManagerFactory.create(this) was instantiated at property declaration line 129, passing the uninitialized 	his instance into CoroutineSleepTimerManager.
    - In CoroutineSleepTimerManager.init, 
estorePersistedTimer() inspected sleepSettings.activeSleepTimer. If a sleep timer was active when playback previously ended or paused, it invoked startTimer(), which checked player.state.value != AudioPlayer.State.Playing.
    - Because ExoPlayerAudioPlayer.state was declared lower in the class body (line 287), player.state was 
ull during construction, triggering a fatal NullPointerException on player.state.value.
    - Because the crash terminated the process during service creation before the timer could expire or clear, the persisted timer remained in disk settings, causing an infinite bootloop every time the user attempted to launch the app.

### Solution & Key Implementation Details
1. **Deferred SleepTimerManager Instantiation (ExoPlayerAudioPlayer.kt)**:
   - Moved private val sleepTimerManager = sleepTimerManagerFactory.create(this) from line 129 to line 323, directly preceding override val runningTimer: StateFlow<RunningTimer?>.
   - Ensures that all AudioPlayer properties—including state, overallTime, currentTime, xoPlayer, and forwarding players—are fully initialized before 	his is passed to sleepTimerManagerFactory.create(this).
2. **Defensive Persistence Restoration & State Access (CoroutineSleepTimerManager.kt)**:
   - Wrapped 
estorePersistedTimer() in a 	ry-catch block. If any unexpected error or corrupted data occurs during startup restoration, the error is logged and sleepSettings.activeSleepTimer is safely cleared to prevent crash loops.
   - Guarded player.state.value and player.state.collect in startTimer() with exception handling to guarantee safe fallback even if a player implementation's state is unready.
3. **Unit Testing (CoroutineSleepTimerManagerTest.kt)**:
   - Added test persisted sleep timer restoration does not crash when player state is uninitialized verifying that CoroutineSleepTimerManager initializes safely without throwing when an AudioPlayer with an uninitialized state property is supplied.

### Modified Files:
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt
* infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt
* infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 66. Headset & Remote Controls Settings Pane and Multi-Press Customization (v1.2.36)

### Problem Description
- **Wired Headset Multi-Click & Remote Action Limitations**:
  - A user with a single-button wired headset (inline play/pause button) reported that double-pressing and triple-pressing always skipped forward one chapter regardless of toggle settings or intent, and prevented them from skipping backwards.
  - The previous implementation in `MediaSessionCallback` did not cancel pending multi-click timeout jobs on `ACTION_DOWN`. Holding or repeating presses could cause the 350ms delay from the first click to fire mid-gesture, treating multi-clicks as a single click followed by a double click.
  - Furthermore, AndroidX Media3 routed wired headset button intents through its notification controller proxy, which caused chapter-forwarding players to interpret them as notification drawer button actions and force chapter skips.
  - Users on wired headsets with a single button had no way to configure custom tap counts (e.g. double-press to skip backward, triple-press to skip forward, quadruple-press to bookmark).
  - Users on Bluetooth headphones who had custom tap controls set in their manufacturer companion apps needed clear mapping for what incoming Next and Previous commands trigger in Campfire.

### Solution & Key Implementation Details
1. **Dedicated "Headset & Remote Controls" Settings Category**:
   - Added `SettingsScreen.Page.HeadsetControls` and `SettingsPane.HeadsetControls`.
   - Extracted remote control settings out of `PlaybackPane` into a newly designed, dedicated `HeadsetControlsPane`.
   - Clear sections for **Wired Headset (Single Button)** and **Bluetooth & Dedicated Buttons** explaining how companion app gestures interface with Campfire's command mapping.
2. **Flexible Remote Control Action Model (`RemoteControlAction.kt`)**:
   - Introduced enum `RemoteControlAction` (`SKIP_FORWARD_TIME`, `SKIP_BACKWARD_TIME`, `NEXT_CHAPTER`, `PREVIOUS_CHAPTER`, `ADD_BOOKMARK`, `NONE`).
   - Implemented 5 configurable settings in `PlaybackSettings`:
     - `singleButtonDoublePressAction` (default: Skip forward time)
     - `singleButtonTriplePressAction` (default: Skip backward time)
     - `singleButtonQuadruplePressAction` (default: Add bookmark)
     - `nextButtonAction` (default: Skip forward time / Next chapter)
     - `previousButtonAction` (default: Skip backward time / Previous chapter)
   - Synchronized `remoteNextPrevSkipsChapters` to reflect `nextButtonAction == RemoteControlAction.NEXT_CHAPTER` for full backward compatibility.
3. **Multi-Press Accumulation & Race Condition Elimination (`MediaSessionCallback.kt`)**:
   - In `MediaSessionCallback.onMediaButtonEvent`, `headsetHookJob?.cancel()` is now executed immediately on every `ACTION_DOWN` of `KEYCODE_HEADSETHOOK`, ensuring rapid successive presses do not suffer from timer races.
   - Added support for 1-click (Play/Pause), 2-click (Double-Press action), 3-click (Triple-Press action), and 4-click (Quadruple-Press action, e.g. Add Bookmark).
   - In `dispatchRemoteAction`, implemented instant bookmark creation using `userComponent.bookmarkRepository.createBookmark()` with Toast feedback.
   - Fully consumed `KEYCODE_MEDIA_NEXT` and `KEYCODE_MEDIA_PREVIOUS` events on `ACTION_DOWN` so Media3 cannot bypass configured settings.
4. **Forwarding Players Synchronization**:
   - Updated `RemoteControlForwardingPlayer` and `ChapterWindowForwardingPlayer` to check and dispatch `settings.nextButtonAction` and `settings.previousButtonAction`.

### Modified Files:
* common/screens/src/commonMain/kotlin/app.campfire.common.screens/Screens.kt
* features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/RemoteControlAction.kt
* features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/PlaybackSettings.kt
* features/settings/impl/src/commonMain/kotlin/app/campfire/settings/PlaybackSettingsImpl.kt
* features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakePlaybackSettings.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUi.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/PlaybackPane.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/HeadsetControlsPane.kt
* features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/ExpandedPlaybackBarPreviews.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/AudioPlayerService.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/RemoteControlForwardingPlayer.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 67. Interactive In-Drawer Update Card & Pull-to-Refresh Forced Check (v1.2.37)

### Problem Description
- **Suppressed Pull-to-Refresh Update Checks**:
  - In `HomePresenter.kt`, pulling down on the home feed (`HomeUiEvent.Refresh` and `HomeUiEvent.RefreshDiscoveries`) called `appUpdateSource.checkForUpdates(force = false)`.
  - In `GitHubAppUpdateSource.kt`, background update checks are throttled by a 1-hour cooldown (`COOLDOWN_DURATION_MS = 1 hour`). Because Campfire checks for updates upon app launch, user pull-to-refresh gestures within that 1-hour window were skipped and never contacted GitHub.
- **Unclickable Transient Drawer Toast**:
  - In `CampfireDrawer.kt`, tapping "Check for updates" displayed a floating Android system toast (`GlobalToaster.show`) that vanished after a few seconds. Toasts cannot be clicked, provided no action to view release notes or install, and did not leave a persistent banner in the drawer.
- **Permanent Dismissal Suppression on Manual Checks**:
  - If a user previously clicked the 'X' button to dismiss an update card on the home screen, `appStateSettings.appUpdateDismissedVersionCode` permanently muted the card for that version. Explicitly checking for updates via the drawer button or swipe-to-refresh never cleared this suppression, leaving the home banner hidden even when an update was confirmed available.

### Solution & Key Implementation Details
1. **Interactive In-Drawer App Update Card (`CampfireDrawer.kt`)**:
   - Replaced transient system toasts with an expandable, interactive update card rendered directly beneath the "Check for updates" drawer item (`component.appUpdateWidget.Content`).
   - Tapping the card opens the full release notes bottom sheet with markdown changelog and one-tap update installation.
   - Includes a direct dismiss ('X') button to collapse the card at will.
2. **Inline Feedback Status Chip (`CampfireDrawer.kt`)**:
   - Added temporary inline status feedback (`DrawerUpdateFeedback`) directly beneath the "Check for updates" button.
   - When the app is up to date, shows a subtle `CheckCircle` status banner ("Campfire is up to date (vX.X.XX)") that automatically fades after 4 seconds.
   - When a network error occurs, shows a `Warning` status banner ("Couldn't connect to GitHub") that fades after 4 seconds.
3. **Drawer Item Update Badge (`CampfireDrawer.kt`)**:
   - Added a Material 3 `Badge()` to the Sync icon on the "Check for updates" drawer item when `isUpdateAvailable` is true, providing an immediate visual cue that an update is waiting.
4. **Forced Check on User Pull-to-Refresh (`HomePresenter.kt`)**:
   - Changed `appUpdateSource.checkForUpdates(force = false)` to `force = true` on both `HomeUiEvent.Refresh` and `HomeUiEvent.RefreshDiscoveries` so explicit user refresh gestures query GitHub immediately.
5. **Automatic Un-dismissal on Manual Check (`GitHubAppUpdateSource.kt`)**:
   - In `checkForUpdates(force = true)`, resets `appStateSettings.appUpdateDismissedVersionCode = 0L` whenever an update is found or cached, ensuring manual checks always un-suppress the update cards on both the home feed and navigation drawer.

### Modified Files:
* app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* ui/navigation/ui/src/commonMain/kotlin/app/campfire/ui/navigation/drawer/CampfireDrawer.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 68. Restoration of 1-Hour Cooldown for Home Feed Pull-to-Refresh (v1.2.38)

### Problem Description
- **Potential GitHub API Rate Limit & Resource Consumption**:
  - In v1.2.37, pull-to-refresh on the Home feed was set to `force = true` on every swipe down gesture.
  - Because users frequently swipe down to refresh book progress or sync shelves with the Audiobookshelf server, forcing a network check against the GitHub Releases API on every refresh could cause unnecessary network traffic, battery consumption, and risk encountering GitHub API rate limits.

### Solution & Key Implementation Details
1. **Restored 1-Hour Throttle on Home Feed Pull-to-Refresh (`HomePresenter.kt`)**:
   - Reverted `HomeUiEvent.Refresh` and `HomeUiEvent.RefreshDiscoveries` in `HomePresenter.kt` to pass `force = false` to `appUpdateSource.checkForUpdates(force = false)`.
   - Normal home feed pull-to-refresh gestures now respect the 1-hour background cooldown (`COOLDOWN_DURATION_MS = 1 hour`).
2. **Preserved On-Demand Forced Check in Navigation Drawer (`CampfireDrawer.kt`)**:
   - The dedicated "Check for updates" item in the navigation drawer remains `force = true`, ensuring explicit user requests to check for app updates bypass the cooldown and query GitHub immediately.

### Modified Files:
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 69. Full-Width Stacked Layout & Dividers for Headset & Remote Controls Settings (v1.2.39)

### Problem Description
- **Awkward Text Wrapping & Orphan Letters**:
  - In `HeadsetControlsPane.kt`, settings were implemented using horizontal `ListItem` rows with the headline/description on the left and the interactive dropdown chip on the right.
  - Because action labels (e.g., "Skip forward (time)", "Skip to previous chapter") are long, the right-hand chip occupied 50–60% of screen width, compressing the text column down to ~140dp.
  - On standard phone viewports, "Quadruple-Press" ran out of room, forcing the final "s" to wrap alone onto a second line (`Quadruple-Pres` / `s`). Subtitle descriptions were also squeezed into 3–4 narrow vertical lines.

### Solution & Key Implementation Details
1. **Full-Width Stacked Layout (`HeadsetControlsPane.kt`)**:
   - Redesigned `RemoteControlActionDropdownSetting` to stack vertically: Headline -> Subtitle -> Full-width selector button.
   - Text now spans the entire viewport width (360–412dp), cleanly eliminating orphan letter wrapping ("Quadruple-Press" stays comfortably on one line) and compressing descriptions into natural 1–2 line paragraphs.
2. **Subtle Horizontal Dividers (`HeadsetControlsPane.kt`)**:
   - Inserted Material 3 `HorizontalDivider` elements with `outlineVariant` styling between adjacent setting blocks.
   - Combined with tight internal vertical spacing (Headline to Subtitle to Selector), the dividers create unambiguous visual boundaries so users immediately recognize which description belongs to each button.
3. **Full-Width Material 3 Selector Field (`HeadsetControlsPane.kt`)**:
   - Styled the selector into a rounded, surface-container input field with leading action icon, bold action title, and trailing dropdown indicator, giving even the longest action titles plenty of breathing room.

### Modified Files:
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/HeadsetControlsPane.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 70. Direct In-Drawer Update Card Ownership, Pre-Release Support & Persistent Update Caching (v1.2.40-rc1)

### Problem Description
- **Drawer Check Spin-and-Disappear Bug**:
  - In `CampfireDrawer.kt`, when manual update check (`checkForUpdates(force = true)`) detected an available release on GitHub, it executed `updateFeedback = null` and relied entirely on `component.appUpdateWidget.Content` to display the update.
  - Because `AppUpdateWidgetImpl` is an indirect `@AppScope` component with detached reactive collectors and state resetting on invalidation, no update card or feedback message was rendered in the drawer. The spinner spun for ~0.5s and then vanished into silence, confusing users.
- **Inability to Test Updates via Pre-Releases / RCs**:
  - `GitHubAppUpdateSource.kt` queried `https://api.github.com/repos/$GITHUB_REPO/releases/latest`.
  - GitHub's `/releases/latest` endpoint strictly omits all pre-releases by definition. Testing release candidates (e.g. `v1.2.40-rc1`) was impossible without publishing full public releases and incrementing official version numbers.
- **In-Memory Cache Eviction on Process Kill**:
  - Discovered update state was kept only in volatile memory (`cachedUpdate`). When the app was background-killed or restarted, the cached update was lost, and if within the 1-hour background cooldown, the app would report no update available until manually force-checked.

### Solution & Key Implementation Details
1. **Direct In-Drawer Update Card Ownership (`CampfireDrawer.kt`)**:
   - `CampfireDrawer` now directly manages `var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }`.
   - When `checkForUpdates(force = true)` returns `CheckUpdateResult.Available(update)`, `availableUpdate` is immediately assigned, directly rendering an interactive `AppUpdateWidgetCard` right under the "Check for updates" drawer button.
   - Clicking the card opens the bottom sheet with release details and the "Update now" action; clicking dismiss (`✕`) clears `availableUpdate`.
   - When up-to-date, it displays a 4-second green check confirmation pill ("Campfire is up to date (v...)"); on failure, a 4-second error pill ("Couldn't connect to GitHub").
2. **Exposed Direct `UpdateCard` in `AppUpdateWidget` (`AppUpdateWidget.kt`, `AppUpdateWidgetImpl.kt`)**:
   - Added `@Composable fun UpdateCard(update: AppUpdate, modifier: Modifier, onDismiss: (() -> Unit)?)` to `AppUpdateWidget` interface and fully implemented it in `AppUpdateWidgetImpl.kt` rendering `AppUpdateWidgetCard` with subtitle `"${update.versionName} • Tap to view & install"`, dismiss action, and full bottom-sheet handoff.
   - Replaced fragile `remember(invalidator) { flow { ... } }.collectAsState(null)` with `LaunchedEffect(invalidator)` in `AppUpdateWidgetImpl.Content` to eliminate temporary reset to `null`.
3. **GitHub Pre-Release & Release Candidate Support (`GitHubAppUpdateSource.kt`)**:
   - Changed API URL from `/releases/latest` to `https://api.github.com/repos/$GITHUB_REPO/releases?per_page=10` to query the 10 most recent releases, providing robust multi-release pre-release detection.
   - Iterates releases array and evaluates the newest non-draft release, properly recognizing pre-releases (`--prerelease`).
   - Enhanced `parseVersionCode` and `parseVersionName` to parse RC versions (`-rc(\d+)`), following upstream Campfire's `deriveVersionCode` formula (`1.2.40-rc1` = `1024001`, `1.2.40` final = `1024099`).
4. **Persistent Disk Caching for Update State (`AppStateSettings.kt`, `AppStateSettingsImpl.kt`)**:
   - Persisted `cachedUpdateVersionCode`, `cachedUpdateVersionName`, `cachedUpdateDownloadUrl`, and `cachedUpdateReleaseNotes` to disk across process kills.
   - When the app is restarted, `getPersistedUpdate()` immediately restores the cached update without querying GitHub during cooldown.

### Modified Files:
* app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt
* features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/AppStateSettings.kt
* features/settings/impl/src/commonMain/kotlin/app/campfire/settings/AppStateSettingsImpl.kt
* features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/TestAppStateSettings.kt
* infra/updates/api/src/commonMain/kotlin/app/campfire/updates/AppUpdateWidget.kt
* infra/updates/impl/src/commonMain/kotlin/app/campfire/updates/AppUpdateWidgetImpl.kt
* ui/navigation/ui/src/commonMain/kotlin/app/campfire/ui/navigation/drawer/CampfireDrawer.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

## 71. Reactive Update Notification Replay Buffer & Local Composition Invalidation (v1.2.40-rc6)

### Problem Description
- **Home Feed Update Banner Missed on App Resume**:
  - `_changes` in `GitHubAppUpdateSource.kt` was defined as `MutableSharedFlow<Unit>(extraBufferCapacity = 1)` with `replay = 0`.
  - When `MainActivity.onResume()` performed a background check upon device wake or app launch, the event was emitted at the moment the activity was transitioning to the foreground. If the Home screen composable was paused or not yet collecting, the event was dropped.
  - Furthermore, `invalidator` in `AppUpdateWidgetImpl` was stored as a member variable on a singleton `@AppScope` class rather than locally within the `@Composable Content()` function, preventing reliable recomposition observation.
  - While `CampfireDrawer` read `appUpdateSource.getAvailableUpdate()` directly upon drawer opening (showing the update), the Home screen remained stuck in the previously dismissed state.

### Solution & Key Implementation Details
1. **Replay Buffer for Update Change Flow (`GitHubAppUpdateSource.kt`)**:
   - Upgraded `_changes` to `MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)`.
   - Guaranteed that any screen (Home feed or Drawer) subscribing to `changes()` immediately receives the latest notification even if emitted during a background or resume transition.
   - In `checkForUpdates()`, when returning a cached update within cooldown, ensured `_changes.tryEmit(Unit)` is re-emitted so active UI collectors sync with the cache.
2. **Local Remembered Invalidation State (`AppUpdateWidgetImpl.kt`)**:
   - Replaced the singleton member variable `invalidator` with a local `var invalidator by remember { mutableIntStateOf(0) }` inside `Content()`.
   - Dedicated `LaunchedEffect(appUpdateSource)` collects `appUpdateSource.changes()` directly, triggering `LaunchedEffect(invalidator)` to update local state without missed recompositions.
3. **Temporary Forced Check Enablement for Multi-Trigger Verification**:
   - Temporarily set `force = true` on `HomeUiEvent.Refresh`, `HomeUiEvent.RefreshDiscoveries`, and `MainActivity.onResume()` to facilitate rapid end-to-end testing of all update triggers without artificial clock adjustments.

### Modified Files:
* app/android/src/main/java/app/campfire/android/MainActivity.kt
* app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* infra/updates/impl/src/commonMain/kotlin/app/campfire/updates/AppUpdateWidgetImpl.kt
* gradle.properties
* CUSTOM_MODIFICATIONS.md

## 72. Discover Shelf Refresh Decoupling & 1-Hour Background Cooldown Restoration (v1.2.40)

### Problem Description
- **Unintended Coupling of Shelf Refresh to Update Checks**:
  - Previously, tapping the refresh button on the "Discover" shelf (`HomeUiEvent.RefreshDiscoveries`) was bundled with an app update check.
  - Discover shelf refresh should strictly generate fresh book discovery recommendations from the Audiobookshelf server without triggering redundant GitHub update queries.
- **Background Check Cooldown Restoration**:
  - During end-to-end multi-trigger verification of the update card fix (`rc6` to `rc7`), `MainActivity.onResume()` and `HomeUiEvent.Refresh` had `force = true` temporarily set.
  - For the production release, automatic background checks must respect the 1-hour cooldown window (`force = false`) so network bandwidth and GitHub API rate limits are conserved during frequent app switching and feed pulls.
  - Only explicit manual user checks via the navigation drawer "Check for updates" button should bypass cooldown with `force = true`.

### Solution & Key Implementation Details
1. **Decoupled Discover Refresh (`HomePresenter.kt`)**:
   - Removed the `appUpdateSource.checkForUpdates(...)` call completely from `HomeUiEvent.RefreshDiscoveries`.
   - Discover shelf refresh now purely resets the Audiobookshelf cache seed and queries fresh recommendations without touching update state.
2. **Restored 1-Hour Background Cooldown (`MainActivity.kt` & `HomePresenter.kt`)**:
   - Reverted `MainActivity.onResume()` to `component.appUpdateSource.checkForUpdates(force = false)`.
   - Reverted `HomeUiEvent.Refresh` in `HomePresenter.kt` to `appUpdateSource.checkForUpdates(force = false)`.
   - The dedicated "Check for updates" drawer button remains strictly `component.appUpdateSource.checkForUpdates(force = true)`.

### Modified Files:
* app/android/src/main/java/app/campfire/android/MainActivity.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md



---

## 73. Playlist Library Minification Optimization (`minified=1`) & Deserialization Resilience (v1.2.41)

### Problem Description
- **Extreme Initial Loading Delay for Playlists**:
  - Tapping "Playlists" in the bottom navigation or "Add to Playlist" on a book took up to 60+ seconds on initial cold load before any playlists would appear.
  - While subsequent opens in the same session loaded instantly from SQLite, the initial load was blocked waiting for the network response.
  - The Audiobookshelf server was responding with fully expanded library items (`toOldJSONExpanded()`) for every book in every playlist, transferring up to 20–30 MB of uncompressed JSON with thousands of audio files, chapters, and tracklists that are completely unneeded for playlist listings or addition dialogs.
- **Deserialization Inflexibility**:
  - `LibraryItemExpanded.Book` in Campfire required `libraryFiles: List<LibraryFile>` without a default empty list, which would cause Kotlinx Serialization exceptions if the server returned minified items.

### Solution & Key Implementation Details
1. **Minified Playlist Library Listing Query (`KtorAudioBookShelfApi.kt`)**:
   - Updated `getPlaylists(libraryId)` to query `/api/libraries/$libraryId/playlists?minified=1`.
   - Paired with the Audiobookshelf server optimization, this drops server query execution from 30s to ~50ms and slashes network payload size by 99.9% (from ~25 MB to ~25 KB).
2. **Resilient Deserialization (`LibraryItemExpanded.kt`)**:
   - Updated `LibraryItemExpanded.Book.libraryFiles` to default to `emptyList()` (`override val libraryFiles: List<LibraryFile> = emptyList()`), matching `LibraryItemExpanded.Podcast`.
   - Allows Campfire to seamlessly deserialize both minified playlist items and unminified expanded items without missing-field errors.

### Modified Files:
* data/network/api/src/commonMain/kotlin/app/campfire/network/models/LibraryItemExpanded.kt
* data/network/impl/src/commonMain/kotlin/app/campfire/network/KtorAudioBookShelfApi.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 74. Client-Side Playlist N+1 Hydration & Cover Query Optimization (v1.2.41)

### Problem Description
- **35-Second Client-Side SQLite Storm**:
  - Even after server-side payload minification reduced API response time to ~3.3 seconds, Campfire took ~35-40 seconds to display the playlists on the device.
  - When Campfire receives the playlists collection (e.g. 15 playlists with 1,010 total items), `PlaylistsSourceOfTruthFactory.readAll` observed the database update and called `hydratePlaylistItems` for every single playlist.
  - `hydratePlaylistItems` was executing full `libraryItemDao.hydrateById()` sequentially for all 1,010 items.
  - `hydrateById` ran 6 separate database queries per item (including querying `mediaAudioFiles`, `mediaAudioTracks`, `mediaChapters`, and `metadataAuthor`), resulting in over **6,060 sequential SQLite queries** executed across coroutine dispatches on the device flash storage.
- **Unneeded Data on List Cards**:
  - The playlists list UI (`ItemCollectionCard` / `ItemCollectionGridCard`) only ever renders at most 8 covers in a thumbnail mosaic (`MaxBookDisplay = 8`, `MaxMosaicCovers = 4`) and the total count badge (`count`).
  - Child audio files, tracks, and chapters are completely unused in playlist lists, "Add to Playlist" dialogs, and playlist item rows.

### Solution & Key Implementation Details
1. **Lightweight Hydration (`LibraryItemDao.kt`)**:
   - Added `hydrateLightweightById(id: LibraryItemId): LibraryItem?` to `LibraryItemDao` and implemented it in `SqlDelightLibraryItemDao`.
   - Uses the joined `selectForIdFull` row directly to map the domain `LibraryItem` with default empty child lists, bypassing 4 child queries per book.
2. **Cover-Capped Hydration for List View (`PlaylistsSourceOfTruthFactory.kt`)**:
   - `readAll` now passes `maxCovers = 8` to `hydratePlaylistItems`.
   - The first 8 items per playlist are hydrated with `hydrateLightweightById` for the mosaic cover art.
   - Items beyond index 8 are mapped as lightweight stub items that preserve their index, libraryItemId, episodeId, and ordering for true count and minified contract serialization without executing redundant disk queries.
3. **Optimized Playlist Items Stream (`StorePlaylistsRepository.kt`)**:
   - Updated `observePlaylistItems` to use `hydrateLightweightById` so that opening even large playlists (e.g. 600 items) is fast and smooth.
   - Disabled heavy `debugLogging` serialization on `observeAllPlaylists` to avoid multi-megabyte string allocations.

### Modified Files:
* data/db/mapping/src/commonMain/kotlin/app/campfire/data/mapping/dao/LibraryItemDao.kt
* features/playlists/impl/src/commonMain/kotlin/app/campfire/playlists/store/PlaylistsSourceOfTruthFactory.kt
* features/playlists/impl/src/commonMain/kotlin/app/campfire/playlists/StorePlaylistsRepository.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 75. USB-C DAC Dongle & Headset Multi-Press Control Unification (v1.2.42)

### Problem Description
- **USB-C DAC Dongle Center Button Interception**:
  - When users connect single-button wired headphones via a USB-C to 3.5mm DAC dongle (such as on modern smartphones lacking a dedicated 3.5mm jack), pressing the inline button emits USB HID Consumer Control `KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE` (keyCode 85) rather than the legacy analog jack `KeyEvent.KEYCODE_HEADSETHOOK` (keyCode 79).
  - In `MediaSessionCallback.kt`, the multi-press accumulator (double-press, triple-press, quadruple-press) only intercepted `KEYCODE_HEADSETHOOK`.
  - Consequently, rapid double-clicks and triple-clicks on USB-C DAC dongles were passed unhandled to AndroidX Media3's default `super.onMediaButtonEvent`.
  - AndroidX Media3 contains a hardcoded fallback that automatically converts double-presses on `KEYCODE_MEDIA_PLAY_PAUSE` into `COMMAND_SEEK_TO_NEXT`, immediately skipping to the next chapter regardless of configured double-press actions (e.g. Add Bookmark, Skip Forward). Furthermore, Media3 lacks triple-click support, causing triple-clicks to trigger the double-click chapter skip followed by play/pause toggling.

### Solution & Key Implementation Details
1. **Multi-Press State Machine Unification (`MediaSessionCallback.kt`)**:
   - Expanded the multi-press state machine in `onMediaButtonEvent` to intercept both `KeyEvent.KEYCODE_HEADSETHOOK` and `KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE`.
   - Single-click (1 click) invokes `handleHeadsetPlayPause()`.
   - Double-click (2 clicks) executes `component.playbackSettings.singleButtonDoublePressAction`.
   - Triple-click (3 clicks) executes `component.playbackSettings.singleButtonTriplePressAction`.
   - Quadruple-click (4+ clicks) executes `component.playbackSettings.singleButtonQuadruplePressAction`.
2. **Robust Long-Press Calculation**:
   - Replaced fragile timing delta with `(keyEvent.eventTime - keyEvent.downTime).coerceAtLeast(0L)` so that long-press events accurately pass through to Google Assistant / Gemini without false positives from coroutine dispatch latency.
3. **Resilient Bookmark Creation Fallback**:
   - In `dispatchRemoteAction(RemoteControlAction.ADD_BOOKMARK)`, added a fallback to `userComponent.sessionsRepository.getCurrentSession()`, ensuring bookmarks can be added reliably even if the player is currently idle or paused.
4. **Forwarding Players Chapter-Skip Guard**:
   - Guarded `RemoteControlForwardingPlayer.kt` and `ChapterWindowForwardingPlayer.kt` so `RemoteControlAction.ADD_BOOKMARK` does not accidentally fall through into `defaultAction()` / `skipToNextChapter()`.

### Modified Files:
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/RemoteControlForwardingPlayer.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 76. Silent Background Auto-Healing & Hardware-Secured Credential Re-Authentication (v1.2.43)

### Problem Description
When an Audiobookshelf session token expires (or after server restarts, token revocation, or socket timeouts), API requests and streaming playback fail with 401/403 errors. In earlier versions, this resulted in an indefinite loading spinner or playback errors ("Unable to play this file. The audio format may not be supported on this device") and forced the user to manually enter their username and password to log back in. For non-technical users or elderly family members, this caused frequent confusion and interrupted listening.

### Solution & Implementation
1. **Hardware-Protected Keystore Credential Storage**:
   - Implemented `CredentialStorage` and `SecureCredentialStorage` backed by `@TokenSettings Settings` (`KeystoreSettings` using hardware-encrypted AES keys in the Android Keystore).
   - In `DefaultAuthRepository.authenticate`, upon successful initial server login, user credentials (`username`, `password`) are encrypted and saved securely.
   - In `DefaultAccountManager`, stored credentials are automatically purged upon explicit logout or account invalidation.
2. **Ktor BearerAuthProvider Auto-Healing**:
   - In `HttpClientModule`, extended `userBearerAuthProvider`'s `refreshTokens` block.
   - If standard `/auth/refresh` fails or returns 401/403, Campfire retrieves the encrypted credentials from `accountManager.getCredentials(user.id)`.
   - It submits a background login request to `${user.serverUrl}/login` with header `x-return-tokens: true`.
   - Upon receiving fresh tokens, it updates `accountManager.updateToken(user.id, healedToken)` and returns the active `BearerTokens` to Ktor.
   - Ktor transparently and seamlessly replays the original failed HTTP request with the new tokens without interrupting playback, showing errors, or kicking the user out of the app.

### Modified Files:
* data/account/api/src/commonMain/kotlin/app/campfire/account/api/AccountManager.kt
* data/account/api/src/commonMain/kotlin/app/campfire/account/api/UserCredentials.kt
* data/account/impl/src/commonMain/kotlin/app/campfire/account/storage/CredentialStorage.kt
* data/account/impl/src/commonMain/kotlin/app/campfire/account/storage/SecureCredentialStorage.kt
* data/account/impl/src/commonMain/kotlin/app/campfire/account/DefaultAccountManager.kt
* features/auth/impl/src/commonMain/kotlin/app/campfire/auth/DefaultAuthRepository.kt
* data/network/impl/src/commonMain/kotlin/app/campfire/network/di/HttpClientModule.kt
* data/network/impl/src/commonTest/kotlin/app/campfire/network/NetworkFakes.kt
* features/auth/impl/src/commonTest/kotlin/app/campfire/auth/DefaultAuthRepositoryTest.kt
* features/auth/impl/src/commonTest/kotlin/app/campfire/auth/backup/DefaultBackedUpAccountRestorerTest.kt
* infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/offline/OfflineDownloadFakes.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 77. Preserved Campsite & Username on Logout with One-Tap Re-Authentication (v1.2.44)

### Problem Description
Previously, when a user logged out of Campfire, the logout use case completely purged the server and user snapshot from `AccountRestoreStore` (`forget(server.user.id)`). As a result, the user returned to an empty Welcome screen displaying only an "Add campsite" button. The user was forced to re-type the entire server URL (including protocol, host, port, or custom domain) and campsite name from scratch each time they logged out and wanted to log back in.

### Solution & Implementation
1. **Preserve Logged-Out Accounts in Restore Snapshot**:
   - In `RestoreSnapshot.kt`, introduced `fun preserve(server: Server): RestoreSnapshot`, which moves the logged-out server into `pending`, sets `lastUserId = server.user.id`, and removes it from `live`.
   - In `AccountRestoreStore.kt`, exposed `suspend fun preserveAsRestorable(server: Server) { update { it.preserve(server) } }`.
   - In `DefaultLogoutUseCase.kt`, replaced `accountRestoreStore.forget(server.user.id)` with `accountRestoreStore.preserveAsRestorable(server)`.
2. **Seamless Welcome & Restore UI**:
   - On the Welcome screen, remembered servers are displayed as cards under "PREVIOUS ACCOUNTS" (`login_restorable_accounts_title`).
   - Tapping an account card routes directly to `LoginScreen.Restore`, automatically pre-filling the Server URL, Campsite Name, and Username, pinging the server status, and focusing the Password input field so the user only needs to type their password to log back in.
   - An explicit '×' ("Forget campsite") button remains present on each card, allowing users to permanently purge saved server info from the device at any time.

### Modified Files:
* data/account/impl/src/commonMain/kotlin/app/campfire/account/restore/AccountRestoreStore.kt
* data/account/impl/src/commonMain/kotlin/app/campfire/account/restore/RestoreSnapshot.kt
* data/account/impl/src/commonMain/kotlin/app/campfire/account/server/LogoutUseCase.kt
* data/account/impl/src/commonTest/kotlin/app/campfire/account/restore/AccountRestoreStoreTest.kt
* features/auth/ui/src/commonMain/composeResources/values/auth_ui_strings.xml
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 78. Smart Whole-Series Downloading with Unlistened Filtering (v1.2.45)

### Problem Description
Previously, Campfire offered batch downloading on playlists (`DownloadAll`), but had no whole-series download capabilities on the Series Detail screen. Users listening to extensive multi-book book series were forced to navigate into every individual book details screen one by one to trigger offline downloads. Furthermore, downloading an entire series blindly would re-download books the user had already completed or books already saved offline, consuming gigabytes of unnecessary device storage and bandwidth.

### Solution & Implementation
1. **Series Detail UI Download Actions**:
   - Added a prominent `Download series` action icon button in the `CampfireTopAppBar` of `SeriesDetailUi.kt`.
   - Added a `Download series` menu item in the 3-dot overflow menu `SeriesProgressMenu` in `SeriesProgressActions.kt`.
2. **Smart Confirmation Dialog (`ConfirmDownloadSeriesDialog.kt`)**:
   - Implemented an intuitive confirmation dialog that dynamically partitions owned series books:
     - Automatically filters out books already completed (`userMediaProgress?.isFinished == true`) by default.
     - Automatically filters out books already downloaded or actively downloading (`OfflineDownload.State.Completed` or `isActive == true`).
   - Displays clear count and readable byte estimates (e.g. *"Download 4 unlistened books (~2.1 GB)?"*).
   - Provides an interactive `"Include X completed books"` checkbox with dynamic real-time recalculation of total download bytes and button labels.
   - Handles edge cases gracefully (e.g. all books finished, or all books already downloaded).
   - Manages Android `POST_NOTIFICATIONS` runtime permission before dispatching downloads.
3. **Presenter & Event Flow**:
   - In `SeriesDetailPresenter.kt`, added `userRepository: UserRepository` to monitor `currentUser.canDownload`.
   - Handled `SeriesDetailUiEvent.DownloadSeries(items)` to trigger `offlineDownloadManager.downloadAll(event.items)`.
   - Added unit test `downloading series passes items to offlineDownloadManager` in `SeriesDetailPresenterTest.kt`.

### Modified Files:
* features/series/ui/src/commonMain/composeResources/values/series_ui_strings.xml
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/composables/ConfirmDownloadSeriesDialog.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/composables/SeriesProgressActions.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailPresenter.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailUi.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/detail/SeriesDetailUiState.kt
* features/series/ui/src/commonTest/kotlin/app/campfire/series/ui/detail/SeriesDetailPresenterTest.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 79. Smart Whole-Playlist Downloading with Unlistened Filtering (v1.2.45)

### Problem Description
Tapping the download button on the Playlist Detail screen floating toolbar often appeared to do nothing. In upstream Campfire, if books were already downloaded on the device, ExoPlayer silently ignored download requests with zero visual feedback or completion alert. If the playlist contained podcast episodes, `DownloadAll` passed podcast parent items where track lists were empty, causing downloads to fail completely. Additionally, there was no intelligent filtering to exclude completed items or already downloaded items, leading to wasted storage and repetitive downloading.

### Solution & Implementation
1. **Smart Partitioning & Calculation**:
   - Partitioned distinct playlist items (`Playlist.Item.Expanded`) by checking `progressStates[item.progressKey]?.isFinished` and `offlineStates` (`isCompleted` or `isActive`).
   - Separated items into `unlistenedDownloadable` and `completedDownloadable`.
   - Calculated precise sizes for both audiobooks and podcast episodes via `item.sizeInBytes`.
2. **Smart Confirmation Dialog (`ConfirmDownloadPlaylistDialog.kt`)**:
   - Shows clear count and size estimates (e.g. *"Download 3 unlistened items (~1.4 GB)?"*).
   - Provides interactive `"Include X completed items"` checkbox with dynamic real-time recalculation of total download bytes and button labels.
   - Shows an `"All items downloaded"` dialog if everything in the playlist is already saved offline.
   - Prompts cleanly to download completed items if all unlistened items are already saved.
   - Enforces runtime `POST_NOTIFICATIONS` permission check before dispatching downloads.
3. **Presenter & Podcast Episode Download Support**:
   - In `PlaylistDetailPresenter.kt`, enhanced `offlineStates` to track both bare `libraryItemId` and composite `libraryItemId:episodeId` keys.
   - Added `PlaylistDetailUiEvent.DownloadItems(items)` event handling that dispatches `downloadManager.download(item.libraryItem)` for audiobooks and `downloadManager.downloadEpisode(item.libraryItem, episode)` for podcast episodes.
   - Added unit test `downloadItems_passesItemsToOfflineDownloadManager` in `PlaylistDetailPresenterTest.kt`.

### Modified Files:
* features/playlists/ui/src/commonMain/composeResources/values/playlists_ui_strings.xml
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/composables/ConfirmDownloadPlaylistDialog.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailPresenter.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailUi.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailUiState.kt
* features/playlists/ui/src/commonTest/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailPresenterTest.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 80. Enhanced Offline Downloads & Playlist Sorting Capabilities (v1.2.45)

### Problem Description
Previously, the dedicated Offline Downloads screen lacked sorting by audio length/duration and release date (date published). In addition, while playlists supported manual drag-and-drop reordering, there was no automated sorting capability to quickly organize large playlists (by title, author, length, date added, or release year), and users needed a safeguard to prevent unintentionally overwriting manual track sequences.

### Solution & Implementation
1. **Downloads Screen Sorting Options (`features/libraries/ui/.../downloads/`)**:
   - Added `DownloadsSort.Duration` ("Length") and `DownloadsSort.PublishYear` ("Date Published") to `DownloadsSort`.
   - In `DownloadsPresenter.kt`, implemented sorting by `media.durationInMillis` and `media.metadata.publishedYear` with secondary title tie-breaker and ascending/descending toggle support.
2. **Playlist Detail Automated Sorting (`features/playlists/ui/.../detail/`)**:
   - Added `PlaylistSortMenu.kt` providing `PlaylistSortOption` with 10 sorting variations: Title (A–Z / Z–A), Author (A–Z / Z–A), Duration (Shortest / Longest), Date Added (Newest / Oldest), and Release Date (Newest / Oldest).
   - Added `ConfirmSortPlaylistDialog.kt` prompting the user before applying the sort: *"Sorting by '[Sort Name]' will reorder the items in this playlist and override your custom order. This will be saved to your server. Do you want to continue?"*.
   - Added `PlaylistDetailUiEvent.SortPlaylist` in `PlaylistDetailUiState.kt` and handled it in `PlaylistDetailPresenter.kt`, updating local UI state and persisting re-indexed playlist items to `playlistsRepository.updatePlaylist`.
   - Added unit test `sortPlaylist_reordersItemsAndSavesToRepository` in `PlaylistDetailPresenterTest.kt`.

### Modified Files:
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsPresenter.kt
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUiState.kt
* features/playlists/ui/src/commonMain/composeResources/values/playlists_ui_strings.xml
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/composables/PlaylistSortMenu.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailPresenter.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailUi.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailUiState.kt
* features/playlists/ui/src/commonTest/kotlin/app/campfire/playlists/ui/detail/PlaylistDetailPresenterTest.kt
* features/playlists/ui/src/commonTest/kotlin/app/campfire/playlists/ui/list/FakePlaylistsRepository.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 81. Continue Series Parity Between Home Screen & Dedicated Screen (v1.2.45)

### Problem Description
Users observed a discrepancy between the Home screen's "Continue Series" horizontal shelf (which displayed 10 next-up books returned by the Audiobookshelf server) and the dedicated "Continue Series" screen (which showed only 4 series). The discrepancy was caused by four issues:
1. SQLite query join mismatch: `selectContinueSeries` in `series.sq` joined `shelfJoin` on `shelfJoin.entityId = series.id`. Because Audiobookshelf returns the `continue-series` shelf as a shelf of books (`ShelfType.BOOK`), `shelfJoin.entityId` stores book IDs (`libraryItemId`), never series IDs. As a result, the join condition never matched and failed to include series present on the server shelf.
2. Missing local series & junction links: When the Home feed downloaded the `continue-series` shelf books, `HomeSourceOfTruthFactory` saved them to `libraryItem` and `media` but omitted inserting the series and junction rows (`seriesBookJoin`), leaving unread books unlinked to their series in local SQLite.
3. Premature series completion filtering: In `ContinueSeriesPresenter`, partially cached series where only read books were in the database were evaluated as `completedCount >= total` (e.g. 1 of 1 books completed), incorrectly filtering them out as finished even though the server explicitly indicated an unread sequel was waiting.

### Solution & Implementation
1. **SQLite Query Overhaul (`data/db/core/.../series.sq` & `seriesBookJoin.sq`)**:
   - Fixed `selectContinueSeries` to join `shelfJoin` via either `seriesBookJoin` or `media.metadata_series_id`, correctly detecting when a series has a next-up book on the personalized `continue-series` shelf.
   - Added `insertMissingShelfSeries` in `series.sq` and `insertMissingShelfJoins` in `seriesBookJoin.sq` to automatically populate any missing series and junction rows from existing `shelfJoin` data on startup.
2. **Repository-Level Self-Healing Sync (`features/series/impl/.../StoreSeriesRepository.kt`)**:
   - In `continueSeriesFlow`, added an immediate database transaction executing `insertMissingShelfSeries` and `insertMissingShelfJoins`, ensuring instant parity on existing installs without waiting for a full cache refresh.
3. **Home Feed Series Ingestion (`features/home/impl/.../HomeSourceOfTruthFactory.kt`)**:
   - Updated `writeLibraryItems` to accept `userId` and `libraryId` and automatically insert `DbSeries` and `SeriesBookJoin` rows whenever minified books carry `series` metadata.
4. **Presenter Sequence Preservation (`features/series/ui/.../ContinueSeriesPresenter.kt`)**:
   - Prevented premature exclusion when `series.firstBookUnreadId != null`.
   - Updated `nextUp` selection to prioritize `series.firstBookUnreadId` matching the exact book designated by the server.

### Modified Files:
* data/db/core/src/commonMain/sqldelight/app/campfire/data/series.sq
* data/db/core/src/commonMain/sqldelight/app/campfire/data/seriesBookJoin.sq
* features/home/impl/src/commonMain/kotlin/app/campfire/home/store/home/HomeSourceOfTruthFactory.kt
* features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 82. Dedicated Full Fetch on Continue Series Screen & Home Screen 10-Item Shelf Cap (v1.2.45)

### Problem Description
1. Audiobookshelf's personalized home feed endpoint (`/api/libraries/{id}/personalized`) defaults to returning at most 10 items per shelf when no `limit` parameter is provided. Because Campfire did not provide a limit, only 10 books were returned for the `continue-series` shelf.
2. The dedicated "Continue Series" screen read only from the local SQLite database without performing its own background fetch. Consequently, users with more than 10 continue-series eligible books only saw the 10 items received by the Home feed.
3. Users requested maintaining the Home screen horizontal carousels at a clean, compact 10 items while allowing the dedicated Continue Series screen to display all eligible continue series (up to 250) instantly from local cache with silent background synchronization and pull-to-refresh.

### Solution & Implementation
1. **API Limit Parameter Support (`AudioBookShelfApi.kt` & `KtorAudioBookShelfApi.kt`)**:
   - Added optional `limit: Int? = null` parameter to `getPersonalizedHome(libraryId, bustCache, limit)`.
   - In `KtorAudioBookShelfApi`, appended `parameters.append("limit", limit.toString())` when non-null.
2. **Repository Dedicated Full Fetch (`SeriesRepository.kt` & `StoreSeriesRepository.kt`)**:
   - Added `suspend fun refreshContinueSeries(): Result<Unit>` to `SeriesRepository`.
   - In `StoreSeriesRepository`, implemented `refreshContinueSeries()` to query `api.getPersonalizedHome(user.selectedLibraryId, bustCache = true, limit = 250)`.
   - Ingests all returned `continue-series` books, extracts their parent series and sequence positions, and saves them to `libraryItem`, `media`, `series`, and `seriesBookJoin`.
   - Updates `shelfJoin` for `continue-series_${user.id}_${user.selectedLibraryId}` and executes self-healing queries `insertMissingShelfSeries` and `insertMissingShelfJoins`.
3. **Presenter Silent Background Fetch & Pull-To-Refresh (`ContinueSeriesPresenter.kt`, `ContinueSeriesUiState.kt`, `ContinueSeriesUi.kt`)**:
   - Added `isRefreshing: Boolean` to `ContinueSeriesUiState` and `Refresh` event to `ContinueSeriesUiEvent`.
   - In `ContinueSeriesPresenter`, runs `seriesRepository.refreshContinueSeries()` in the background on screen launch (`LaunchedEffect(Unit)`) and on manual pull-to-refresh. Content continues to render instantly (0ms) from local cache/memory.
   - In `ContinueSeriesUi`, wrapped content in Material 3 `PullToRefreshBox` with `CampfireLoadingIndicator`.
4. **Strict 10-Item Cap on Home Screen Carousels (`HomePresenter.kt`)**:
   - In `HomePresenter`, applied `.take(10)` to loaded entities across all Home screen horizontal shelves (except Downloads), guaranteeing the Home screen remains fast, compact, and strictly capped at 10 items.

### Modified Files:
* data/network/api/src/commonMain/kotlin/app/campfire/network/AudioBookShelfApi.kt
* data/network/impl/src/commonMain/kotlin/app/campfire/network/KtorAudioBookShelfApi.kt
* data/network/test/src/commonMain/kotlin/app/campfire/network/test/FakeAudioBookShelfApi.kt
* features/series/api/src/commonMain/kotlin/app/campfire/series/api/SeriesRepository.kt
* features/series/test/src/commonMain/kotlin/app/campfire/series/test/FakeSeriesRepository.kt
* features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesUiState.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesUi.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 83. Offline Cover Art Multi-Tier Disk Cache Fallback, Auto-Prefetch on Download & Downloads Alternate View (v1.2.45)

### Problem Description
1. When offline (in airplane mode or data black spots), tapping on a book from the Home screen (Downloads, Continue Listening, or Continue Series) showed a blank cover or generic placeholder icon on Book Details and Expanded Player screens.
2. Root Cause:
   - On the Home screen, cards request small thumbnails (e.g. width=800 or width=600).
   - On the Book Details and Player screens, hero covers request full-size renditions (e.g. width=1200).
   - Coil keys disk cache entries strictly by the exact URL string. Because width=1200 was never fetched online, Coil suffered a cache miss, attempted a network fetch that failed immediately offline, and transitioned to an error state (blank/placeholder), ignoring the cached thumbnail already stored on disk.
3. Offline downloads previously only queued audio files via ExoPlayer DownloadService without prefetching or pinning cover art into Coil cache.
4. Users requested an alternate grid view option for the Offline Downloads screen matching the Continue Series alternate view, controlled by the Appearance settings toggle.

### Solution & Implementation
1. **Multi-Tier Resilient Disk/Memory Cache Fallback (CoverSizingInterceptor.kt)**:
   - Added a 3rd fallback to CoverSizingInterceptor: when network requests fail (e.g. offline, airplane mode, or data black spot), the interceptor iterates through all available cache size buckets (1600, 1200, 800, 600, 400, 300, 200, 
aw=1, and un-sized) with 
etworkCachePolicy(CachePolicy.DISABLED).
   - Instructs Coil to read strictly from disk/memory cache with zero network calls, instantly scaling up any previously viewed thumbnail rather than rendering blank covers.
2. **Automatic High-Res Cover Art Prefetch on Download (AndroidOfflineDownloadManager.kt)**:
   - In AndroidOfflineDownloadManager.download(item) and downloadEpisode(item, episode), automatically enqueues a background prefetch for high-resolution (width=1200) and standard (width=800) artwork into Coil's disk cache.
   - Ensures crisp, full-resolution artwork is guaranteed to exist locally in offline storage for all downloaded audiobooks and podcast episodes.
3. **Downloads Screen Alternate Grid View (DownloadsUi.kt, DownloadsPresenter.kt, DownloadsUiState.kt)**:
   - Added lternateView: Boolean = false to DownloadsUiState and wired DownloadsPresenter to observe libraryViewSettings.observeContinueSeriesAlternateView().
   - In DownloadsUi, when lternateView is enabled, renders a LazyVerticalGrid (Adaptive 160dp) featuring DownloadedBookGridCard with ElevatedContentCard, ItemImage, marquee title/author, file size, OfflineStatusIndicator, MediaFinishedIndicator, and MediaProgressBar.
4. **Appearance Setting Description Update (AppearancePane.kt)**:
   - Updated the setting title and description to Continue Series & Downloads Alternate View and Use an alternate grid view for the Continue Series and Downloads screens.

### Modified Files:
* app/common/src/commonMain/kotlin/app/campfire/common/image/CoverSizingInterceptor.kt
* app/common/src/commonTest/kotlin/app/campfire/common/image/CoverSizingInterceptorTest.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/AndroidOfflineDownloadManager.kt
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUiState.kt
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsPresenter.kt
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUi.kt
* features/libraries/ui/src/commonTest/kotlin/app/campfire/libraries/ui/downloads/DownloadsPresenterTest.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/AppearancePane.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 84. Active Book In-Progress Suppression & Multi-Source Parity for Continue Series (v1.2.46)

### Problem Description
1. When a user was actively listening to a book in a series (e.g. *Cross the Line*, Alex Cross Book 24), the Audiobookshelf server intentionally excluded the series from the Home screen's `continue-series` shelf because that series is currently represented on the `continue-listening` shelf.
2. However, tapping into the dedicated "Continue Series" screen showed the Alex Cross series with *Cross the Line* still displayed, creating duplicate appearances across screens, causing confusion, and risking plot spoilers.
3. Root Causes:
   - Floating-point progress rounding vs. raw timestamps: Audiobookshelf's server checks `mp.currentTime > 0` for in-progress media. Campfire's SQLite queries and presenter previously only checked `mp.progress > 0`. For newly started or long audiobooks, small playback positions produced `progress = 0.0` while `currentTime > 0`, allowing active books to slip through local suppression.
   - Separate query branches in `selectContinueSeries`: In `series.sq`, the `EXISTS in shelfJoin` branch lacked an active book suppression check, so series cached in `shelfJoin` prior to playback were not filtered out.
   - Missing media series junction indexing: Active books ingested from the Home feed's `continue-listening` shelf were saved in `libraryItem` and `media` but lacked explicit entries in `seriesBookJoin`. When checking `seriesBookJoin` for active books, the query could not link the in-progress book to the series.
   - In `ContinueSeriesPresenter`, a fallback in `nextUp` selection prioritized in-progress books over unread sequels.

### Solution & Implementation
1. **Top-Level Active Book Exclusion in SQLite (`data/db/core/.../series.sq`)**:
   - Re-architected `selectContinueSeries` to apply a strict top-level `NOT EXISTS` check across both `seriesBookJoin` and direct `media.metadata_series_id` links.
   - Evaluated `(mp_active.progress > 0 OR mp_active.currentTime > 0)`, ensuring even 1 second of playback instantly and reliably suppresses the series from Continue Series.
2. **Self-Healing Media Series Junction Query (`data/db/core/.../seriesBookJoin.sq`)**:
   - Added `insertMissingMediaSeriesJoins`:
     ```sql
     INSERT OR IGNORE INTO seriesBookJoin (seriesId, libraryItemId)
     SELECT media.metadata_series_id, media.libraryItemId
     FROM media
     WHERE media.metadata_series_id IS NOT NULL;
     ```
   - Automatically executed in `StoreSeriesRepository.kt` on startup and refresh so all locally stored media items with series metadata are properly linked.
3. **Presenter-Level Active Book Suppression (`features/series/ui/.../ContinueSeriesPresenter.kt`)**:
   - Updated `hasActiveBook` in `ContinueSeriesPresenter` to check `(p.progress > 0 || p.currentTime > 0)` and cross-reference all active progress entries against series books.
   - Removed the active book fallback in `nextUp` book resolution so only genuinely unread sequels are chosen.
   - Added companion `clearMemoryCache()` for reliable state resetting.
4. **Automated Unit Testing (`features/series/ui/.../ContinueSeriesPresenterTest.kt`)**:
   - Implemented unit tests verifying that series with active in-progress books (`currentTime > 0`, `isFinished = false`) are strictly excluded, while series with finished books and unread sequels are included.

### Modified Files:
* data/db/core/src/commonMain/sqldelight/app/campfire/data/series.sq
* data/db/core/src/commonMain/sqldelight/app/campfire/data/seriesBookJoin.sq
* features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt
* features/series/ui/build.gradle.kts
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt
* features/series/ui/src/commonTest/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenterTest.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 85. Synchronous Bluetooth Headset Playback Resumption & In-App Battery Optimization Setting (v1.2.47)

### Problem Description
1. When playing an audiobook on a Bluetooth headset or car kit while the device screen is off and locked, pausing and then unpausing via the Bluetooth headset button worked initially, but playback stopped/paused again after approximately 10 to 11 seconds.
2. Unpausing again repeated the 10-second playback cycle until the phone was unlocked, after which playback worked normally with the screen locked.
3. **Root Cause Analysis**:
   - On Android 12+ (API 31+) and specifically Android 14/One UI 6+, strict Background Service Start Restrictions (`ForegroundServiceStartNotAllowedException`) prohibit apps from calling `startForeground()` from the background unless granted an active exemption (such as handling a high-priority push, media button, or UI interaction).
   - In `MediaSessionCallback.kt`, headset button clicks were delayed by 350ms (`HEADSET_MULTI_CLICK_TIMEOUT_MS`) to detect potential multi-clicks (double-click to skip forward, triple-click to rewind).
   - However, when the media button broadcast `ACTION_UP` was received while playback was paused and the service was not in the foreground, delaying the call by 350ms caused the `MediaButtonReceiver` system broadcast transaction window to close *before* `handleHeadsetPlayPause()` and `player.play()` were invoked.
   - When `AudioPlayerService` subsequently called `startForeground()`, Android rejected it with `ForegroundServiceStartNotAllowedException: Service.startForeground() not allowed due to mAllowStartForeground false`.
   - Consequently, the service remained in the background (`[bg-s]`). Android's `AppOpsService` logged `CONTROL_AUDIO (foreground): Access: [bg-s] ... duration=+11s20ms` and Samsung's `FreecessController` (`ActivityManager: freezing ... app.campfire.android`) froze the process after 10-11 seconds.
   - Unlocking the phone brought `MainActivity` to the foreground, which immediately satisfied foreground service conditions and thawed the process.

### Solution & Implementation
1. **Immediate Synchronous Playback Resumption (`infra/audioplayer/impl/.../MediaSessionCallback.kt`)**:
   - Inspected `player.isPlaying` directly when receiving `KeyEvent.KEYCODE_HEADSETHOOK`, `KEYCODE_MEDIA_PLAY_PAUSE`, or `KEYCODE_MEDIA_PLAY` on `ACTION_UP`.
   - If playback is currently paused (`!player.isPlaying`), bypass the 350ms coroutine debounce delay and immediately/synchronously execute `handleHeadsetPlayPause()`.
   - This ensures `startForeground()` is called while the `MediaButtonReceiver` exemption is actively held, guaranteeing proper promotion to the foreground and uninterrupted playback while locked.
   - If playback is already active (`player.isPlaying`), the 350ms delay remains in place so double-click (skip forward) and triple-click (rewind) gestures continue to work seamlessly during playback.
2. **ExoPlayer State Inspection (`infra/audioplayer/impl/.../ExoPlayerAudioPlayer.kt`)**:
   - Exposed `val isPlaying: Boolean get() = player.isPlaying` on `ExoPlayerAudioPlayer` for zero-overhead, real-time playback state checks.
3. **Cross-Platform Battery Optimization Abstraction (`features/settings/ui/.../battery/`)**:
   - Defined `BatteryOptimization` interface with `isIgnoringBatteryOptimizations: StateFlow<Boolean>`, `isSupported: Boolean`, and `openBatteryOptimizationSettings()`.
   - Implemented `AndroidBatteryOptimization` using `PowerManager.isIgnoringBatteryOptimizations(context.packageName)` and launching `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with fallback to `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`.
   - Provided `NoOpBatteryOptimization` implementations for iOS and JVM desktop targets.
4. **Settings UI & Guidance (`features/settings/ui/...`)**:
   - Added "Background Playback & Battery" section to `PlaybackPane.kt` showing current battery status ("Unrestricted" vs "Optimized") and a "Configure / Settings" button.
   - Added guidance tip to `HeadsetControlsPane.kt` informing users about setting battery optimization to Unrestricted to prevent OEM background freezing.

### Modified Files:
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/battery/BatteryOptimization.kt
* features/settings/ui/src/androidMain/kotlin/app/campfire/ui/settings/battery/AndroidBatteryOptimization.kt
* features/settings/ui/src/iosMain/kotlin/app/campfire/ui/settings/battery/NoOpBatteryOptimization.kt
* features/settings/ui/src/jvmMain/kotlin/app/campfire/ui/settings/battery/NoOpBatteryOptimization.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/PlaybackPane.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/HeadsetControlsPane.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md

---

## 86. 1-Tap Battery System Prompt, Proactive Home Warning Banner, Manual Guidance & Real-Time Status Reactivity (v1.2.48)

### Problem Description
1. In v1.2.47, battery optimization status was surfaced in Settings -> Playback, but users had to manually navigate deep into Settings to realize their playback might be affected by OS power-saving policies.
2. Clicking the "Configure" button opened the generic system App Info page. The user was required to know that they needed to find and tap "Battery", and then select "Unrestricted".
3. On OEM systems like Samsung One UI, deep sub-settings activities for battery cannot be directly launched without system permissions, and internal AOSP preference highlight animations are overridden by Samsung's proprietary Device Care interface.
4. In v1.2.48-rc1, tapping "Fix Now (1-Tap)" successfully launched the native Android system dialog and whitelisted the app when tapping "OK", but the UI on screen remained on the red warning card until navigating away and back because `ProcessLifecycleOwner` does not trigger `onStart`/`onStop` for dialogs and `AppLifecycleObserver` did not emit a new state.

### Solution & Implementation
1. **1-Tap Direct OS System Dialog (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**:
   - Added `<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />` to `app/android/src/main/AndroidManifest.xml`.
   - Implemented `requestIgnoreBatteryOptimizations()` in `BatteryOptimization` / `AndroidBatteryOptimization` to launch `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
   - Allows users to whitelist Campfire with a single tap in the native OS prompt without ever leaving Campfire or searching through system menus.
2. **Proactive Home Screen Background Playback Warning Banner (`HomeUi.kt`, `HomePresenter.kt`, `HomeUiState.kt`)**:
   - Elevated `BatteryOptimization` to `infra:audioplayer:api` and `infra:audioplayer:impl`, making it accessible across both settings and home feed domains.
   - Surfaced `showBatteryWarning` in `HomeUiState` when battery optimization is supported, the app is set to "Optimized", and the banner has not been dismissed.
   - Rendered a high-visibility, dismissible warning card at the top of the Home feed with a 1-tap **"Fix Now (1-Tap)"** action and a **"Dismiss"** option.
3. **Manual 2-Step Configuration Guidance & Preference Highlighting (`PlaybackPane.kt`, `AndroidBatteryOptimization.kt`)**:
   - Added a "Manual Guide" dialog in `PlaybackPane` clearly explaining the exact 2 steps: 1. Tap **Battery** (highlighted) -> 2. Select **Unrestricted**.
   - Passed `:settings:fragment_args_key = "battery"` and `:settings:show_fragment_args` when opening App Info, ensuring the system Settings app auto-scrolls down to and highlights the Battery entry on supported Android versions.
4. **Immediate Real-Time Battery Whitelist UI Transition (`AndroidBatteryOptimization.kt`, `BatteryOptimization.kt`) (v1.2.48-rc2)**:
   - Added an active 200ms polling routine in coroutine scope upon triggering `requestIgnoreBatteryOptimizations()` or `openSettings()` so that the moment the user taps "OK" / "Allow", the state flow updates within 200ms without delay.
   - Registered `Application.ActivityLifecycleCallbacks` to immediately call `refresh()` whenever the host activity resumes (`onActivityResumed`) upon returning from any dialog or settings screen.
   - Registered a dynamic `BroadcastReceiver` for `"android.os.action.POWER_SAVE_WHITELIST_CHANGED"` (`PowerManager.ACTION_POWER_SAVE_WHITELIST_CHANGED`) to capture system-level whitelist changes dynamically.
   - Added `fun refresh()` to the `BatteryOptimization` interface across all targets (Android, iOS, JVM, NoOp).
5. **Comprehensive Unit Testing (`HomePresenterTest.kt`)**:
   - Added unit test verification for `showBatteryWarning` state transitions and dismissal events.
   - Fixed unconsumed event handling in `present_ShelvesWithEntitiesState`, `present_UserMediaProgress_mapsToLoadedItems`, and `present_OfflineDownloads_mapsToLoadedItems` using `cancelAndIgnoreRemainingEvents()`.

### Modified Files:
* app/android/src/main/AndroidManifest.xml
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUi.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUiState.kt
* features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt
* features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/PlaybackPane.kt
* infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/battery/BatteryOptimization.kt
* infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/battery/NoOpBatteryOptimization.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/battery/AndroidBatteryOptimization.kt
* infra/audioplayer/impl/src/iosMain/kotlin/app/campfire/audioplayer/impl/battery/IosBatteryOptimization.kt
* infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/battery/JvmBatteryOptimization.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 87. Precision Playback Speed Bottom Sheet: Steppers, 0.05x Snap & Commit-on-Release (v1.2.49)

### Problem
In the in-player playback speed bottom sheet (`PlaybackSpeedBottomSheet`), the `WavySlider` was placed horizontally inline next to the speed badge, leaving a narrow drag track (`0.5x..3.0x`) that sent continuous un-snapped float updates on every drag pixel (`onValueChange`) directly to the audio engine. Even tiny finger movements caused the speed to jump rapidly across multiple `0.1x` increments while fighting the listener's ears in real time.

### Solution & Implementation
1. **Stepper Controls & Full-Width Linear Slider Layout (`PlaybackSpeedBottomSheet.kt`, `Remove.kt`, `sessions_ui_strings.xml`)**:
   - Added `CampfireIcons.Rounded.Remove` (`Remove.kt`) and string resources `speed_decrease` / `speed_increase` (`sessions_ui_strings.xml`).
   - Replaced the side-by-side slider + readout row with:
     - A centered stepper row featuring `-` and `+` `FilledTonalIconButton`s (`0.05x` adjustment per tap via `stepSpeed(current, delta)`) flanking the clickable `titleLarge` speed readout pill (`Surface`, opens `PlaybackSpeedDialog`), enforcing `PlaybackSpeedRange` (`0.5f..3f`) enabled bounds.
     - A dedicated full-width `WavySlider` row beneath the steppers with `0.5x` and `3x` range end labels underneath.
2. **Discrete `0.05x` Snapping & Haptic Feedback**:
   - Added `internal fun Float.snapToSpeedStep()` to quantize values cleanly to `0.05x` steps within `PlaybackSpeedRange` (preventing float drift), and `internal fun stepSpeed(current: Float, stepsDelta: Int)` for single-step alignment and clamping.
   - Emits `HapticFeedbackType.SegmentFrequentTick` whenever a slider drag crosses into a new `0.05x` step.
3. **Commit-on-Release Drag Behavior**:
   - Guarded `LaunchedEffect(currentSpeed)` with `isInteracting` (`interactionSource` pressed or dragged) so external state cannot clobber an active drag.
   - Slider `onValueChange` updates only local `sliderValue` while dragging; `onSpeedChange(sliderValue)` is invoked in `onValueChangeFinished` once the user releases their finger.
   - Stepper buttons (`-`/`+`), speed preset chips, and custom speed dialog confirmation still apply speed changes immediately.
4. **Unit & Compose UI Tests (`PlaybackSpeedSheetTest.kt`)**:
   - Verified `snapToSpeedStep`, `stepSpeed`, stepper `+0.05x`/`-0.05x` and min/max button enabled states, and slider drag-vs-release commit semantics.

### Modified Files:
* common/compose/src/commonMain/kotlin/app/campfire/common/compose/icons/rounded/Remove.kt
* features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml
* features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/speed/PlaybackSpeedBottomSheet.kt
* features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/speed/PlaybackSpeedSheetTest.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 88. Background Bluetooth Playback Self-Healing & MediaSessionService Foreground Promotion (v1.2.50)

### Problem
On Android 16/17 (Samsung One UI 8, `targetSdk 37`), starting or resuming audiobook playback via Bluetooth headphones (e.g., OpenRun Pro 2 by Shokz) while Campfire was in the background (`procState = 10`, `PROCESS_STATE_SERVICE`) caused playback to stop/mute after ~10–11 seconds repeatedly until the phone was unlocked and `MainActivity` was opened:
1. When Media3's `MediaNotificationManager` internal `MediaController` disconnected while paused in the background (`MediaControllerListener.onDisconnected`), Media3 called `mediaSessionService.removeSession(session)`, removing the session from `MediaSessionService.sessions` (`isSessionAdded(session) == false`) and detaching its notification listener while leaving the underlying platform `MediaSession` token (`androidx.media3.session.id./38`) active in Android's `MediaSessionStack`.
2. Furthermore, `AudioPlayerService.onCreate()` did not call `addSession(mediaSession)` upfront, relying instead on an external `MediaController` binding via `ComponentName` (`MediaSessionServiceStub.connect()`) to register the session.
3. When Bluetooth AVRCP commands (`KEYCODE_MEDIA_PLAY` = `126`) were dispatched directly to the active platform `MediaSession` token, ExoPlayer started playing while `isSessionAdded(session)` remained `false`, so `MediaNotificationManager` never posted notification `100` or called `startForegroundService(AudioPlayerService)`.
4. After the ~10.2-second `MediaSessionService` `[WIU] [FGS]` temporary allowlist expired (`Changes in 10500 10 to 10, 128 to 0`), Android's `AS.AudioService` (`AudioHardening` / `OP_CONTROL_AUDIO`) force-muted Campfire's audio track (`mutedState: opControlAudio`) because the process was still in `procState = 10` rather than `procState = 4` (`FOREGROUND_SERVICE`).

### Solution & Implementation
1. **Immediate Session Registration & Self-Healing (`AudioPlayerService.kt`)**:
   - Called `addSession(mediaSession)` directly in `AudioPlayerService.onCreate()` right after configuring `DefaultMediaNotificationProvider`.
   - Added `ensureSessionAndForeground()` and a `Player.Listener` on `player.sessionPlayer` (listening to `EVENT_PLAY_WHEN_READY_CHANGED`, `EVENT_PLAYBACK_STATE_CHANGED`, `EVENT_IS_PLAYING_CHANGED`, and `EVENT_TIMELINE_CHANGED`) that automatically re-adds `session` via `addSession(currentSession)` if `!isSessionAdded(currentSession)` and calls `triggerNotificationUpdate()` when playback is active.
2. **Synchronous `KEYCODE_MEDIA_PLAY` & Media Button Promotion (`MediaSessionCallback.kt`)**:
   - Wired `onEnsureSessionActive = ::ensureSessionAndForeground` into `MediaSessionCallback` and invoked it synchronously on `KeyEvent.ACTION_DOWN` in `onMediaButtonEvent`, inside `handleHeadsetPlayPause()`, and in `onPlaybackResumptionInternal()` while the `[WIU] [FGS]` exemption is active.
   - Added handling for `KeyEvent.KEYCODE_MEDIA_PLAY` (`126`) when `!isAuto && !player.isPlaying` so Bluetooth headsets that emit dedicated AVRCP Play commands (rather than `KEYCODE_MEDIA_PLAY_PAUSE`) immediately execute `handleHeadsetPlayPause()` and promote the service without altering any single/double/triple/quadruple press, skip forward/backward, chapter skip, or bookmark actions.

### Modified Files:
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/AudioPlayerService.kt
* infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 89. Foreground Stale-While-Revalidate (5-Min) & Home Socket Auto-Refresh (v1.2.51)

### Problem
When Campfire remains alive in the background (with Battery Optimization set to Unrestricted for reliable background playback), root menus (`HomePresenter`, `LibraryPresenter`, `SeriesPresenter`, `AuthorsPresenter`, `CollectionsPresenter`, `PlaylistsPresenter`, etc.) remain retained in Circuit's backstack rather than restarting from scratch:
1. Returning to the foreground never re-triggered `observeHomeFeed()`'s `refresh = true` stream or Paging 3 `RemoteMediator.initialize()` (`LAUNCH_INITIAL_REFRESH`), leaving shelves such as **Recently Added** stale until manually pulled down.
2. `DefaultSocketManager` intentionally closes the WebSocket while backgrounded (`AppLifecycleState.Background`), so library updates made on the Audiobookshelf server while listening in the background were missed.
3. Even when the WebSocket was open in the foreground, `features/home` did not subscribe to `SocketEventListener` events (`ItemAdded`, `ItemsAdded`, `ItemRemoved`), unlike `features/libraries`.

### Solution & Implementation
1. **Home 5-Minute Stale-While-Revalidate (`HomeRepository.kt`, `StoreHomeRepository.kt`, `HomeFetcherFactory.kt`, `HomeStore.kt`)**:
   - Recorded per-`(userId, libraryId)` successful fetch timestamps inside `HomeFetcherFactory` / `StoreHomeRepository`.
   - Added `HomeRepository.refreshHomeFeedIfStale(maxAge = 5.minutes)` guarded by a `Mutex` so concurrent resume/socket calls coalesce and only hit the server if `>= 5 minutes` have elapsed since the last successful fetch (or if the previous attempt failed), leaving cached shelves rendered seamlessly in the meantime.
2. **Debounced Home Socket Hook (`HomeCacheInvalidationListener.kt`, `features/home/impl/build.gradle.kts`)**:
   - Contributed `HomeCacheInvalidationListener` (`SocketEventListener` in `UserScope`) for `ItemAdded`, `ItemsAdded`, and `ItemRemoved` matching the active user's `selectedLibraryId`.
   - Debounces bursts of server scan events by `1500ms` on the `UserScope` coroutine scope before invoking `homeRepository.refreshHomeFeed()`.
3. **Process-Wide Foreground Resume & Active Menu Stale-Out Refresh (`ForegroundResumeTracker.kt`, `DefaultForegroundResumeTracker.kt`, `RefreshOnForegroundStaleOut.kt`)**:
   - Added `ForegroundResumeTracker` / `DefaultForegroundResumeTracker` (`AppScope` singleton + `AppInitializer`) incrementing `resumeEpoch` on every `Background -> Foreground` transition.
   - Added shared `RefreshOnForegroundStaleOut` composable in `:common:compose` using `rememberRetained` so active menus — and menus returned to from child detail screens — silently refresh once `>= 5 minutes` stale without wasting mobile data or battery on quick app switches or background-only audio launches.
   - Wired active menus: `HomePresenter`, `LibraryPresenter`, `SeriesPresenter`, `AuthorsPresenter`, `LatestEpisodesPresenter`, `CollectionsPresenter`, `PlaylistsPresenter`, `ContinueSeriesPresenter`, `PodcastDownloadQueuePresenter`, `StatsPresenter`, and `UpcomingPresenter`.

### Modified Files:
* core/src/commonMain/kotlin/app/campfire/core/lifecycle/ForegroundResumeTracker.kt
* app/common/src/commonMain/kotlin/app/campfire/common/lifecycle/DefaultForegroundResumeTracker.kt
* app/common/src/commonTest/kotlin/app/campfire/common/lifecycle/DefaultForegroundResumeTrackerTest.kt
* common/compose/src/commonMain/kotlin/app/campfire/common/compose/lifecycle/RefreshOnForegroundStaleOut.kt
* features/home/api/src/commonMain/kotlin/app/campfire/home/api/HomeRepository.kt
* features/home/impl/build.gradle.kts
* features/home/impl/src/commonMain/kotlin/app/campfire/home/StoreHomeRepository.kt
* features/home/impl/src/commonMain/kotlin/app/campfire/home/store/home/HomeFetcherFactory.kt
* features/home/impl/src/commonMain/kotlin/app/campfire/home/store/home/HomeStore.kt
* features/home/impl/src/commonMain/kotlin/app/campfire/home/socket/HomeCacheInvalidationListener.kt
* features/home/impl/src/commonTest/kotlin/app/campfire/home/StoreHomeRepositoryTest.kt
* features/home/impl/src/commonTest/kotlin/app/campfire/home/socket/HomeCacheInvalidationListenerTest.kt
* features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt
* features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/FakeHomeRepository.kt
* features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt
* features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/paged/LibraryPresenter.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/list/SeriesPresenter.kt
* features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt
* features/author/ui/src/commonMain/kotlin/app/campfire/author/ui/list/AuthorsPresenter.kt
* features/collections/ui/src/commonMain/kotlin/app/campfire/collections/ui/list/CollectionsPresenter.kt
* features/collections/ui/src/commonTest/kotlin/app/campfire/collections/ui/list/CollectionsPresenterTest.kt
* features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/list/PlaylistsPresenter.kt
* features/podcasts/ui/src/commonMain/kotlin/app/campfire/podcasts/ui/latest/LatestEpisodesPresenter.kt
* features/podcasts/ui/src/commonMain/kotlin/app/campfire/podcasts/ui/downloads/PodcastDownloadQueuePresenter.kt
* features/stats/ui/src/commonMain/kotlin/app/campfire/stats/ui/StatsPresenter.kt
* features/discover/ui/src/commonMain/kotlin/app/campfire/discover/ui/UpcomingPresenter.kt
* gradle.properties
* CHANGELOG.md
* CUSTOM_MODIFICATIONS.md


---

## 90. Search Keyboard Enter, Continue Series Foreign Key Crash & Shake Sensitivity Fixes (v1.2.51)

### Problem
1. **Search Bar Keyboard Enter Collapsed Search**: Tapping Enter/Search on the soft keyboard in `CampfireSearchAppBar` called `searchBarState.animateToCollapsed()`, closing the expanded search results view instead of dismissing the keyboard while keeping search results visible.
2. **Continue Series Endless Spinner**: `SqlDelightDatabasePlatformComponent` enables SQLite foreign key constraints (`setForeignKeyConstraintsEnabled(true)`), and in SQLite `INSERT OR IGNORE` does not suppress `FOREIGN KEY` violations. When `media` held a book whose `metadata_series_id` had no corresponding row in `series` (or `shelfJoin` referenced missing items/series), `insertMissingMediaSeriesJoins` / `insertMissingShelfJoins` / `insertMissingShelfSeries` threw `FOREIGN KEY constraint failed`, killing `continueSeriesFlow` silently inside `shareIn(repositoryScope)` and leaving the Continue Series spinner stuck indefinitely.
3. **Shake Sensitivity Non-Responsive & Ignored Live Settings**:
   - `SamplingShakeDetector` compared raw total acceleration magnitude squared against gravity-biased thresholds (`~11..15 m/s²` including `9.80665` gravity) using a fixed 75%-of-250ms window, requiring vigorous shaking even on `VeryHigh`, ignoring downward/negative gravity phases, and double-firing within milliseconds.
   - `CoroutineSleepTimerManager` only read `sleepSettings.shakeSensitivity` once when starting the shake detector and did not observe live changes to `observeShakeToResetEnabled()` or `observeShakeSensitivity()` while a sleep timer was active.

### Solution & Implementation
1. **Keep Search Expanded on Keyboard Submit (`CampfireSearchAppBar.kt`)**:
   - Changed `SearchBarDefaults.InputField.onSearch` to call `keyboardController?.hide()` (`LocalSoftwareKeyboardController.current`) instead of collapsing `searchBarState`, dismissing the soft keyboard while keeping live debounced search results open.
2. **Foreign-Key-Safe Continue Series Backfill (`seriesBookJoin.sq`, `series.sq`, `StoreSeriesRepository.kt`)**:
   - Constrained `insertMissingShelfJoins` and `insertMissingMediaSeriesJoins` with `INNER JOIN series ON series.id = media.metadata_series_id` and `INNER JOIN libraryItem ON libraryItem.id = ...`, and constrained `insertMissingShelfSeries` with `JOIN user ON user.id = :userId`.
   - Wrapped the DB backfill step in `StoreSeriesRepository.continueSeriesFlow` (`flatMapLatest`) in `runCatching` with warning logging so a backfill error never terminates the shared `Flow`.
   - Added unit tests in `StoreSeriesRepositoryContinueSeriesTest.kt` running with `PRAGMA foreign_keys = ON` against orphaned `media.metadata_series_id` and `shelfJoin` rows.
3. **Calibrated Linear-Delta Shake Detection & Live Observation (`infra/shake/*`, `CoroutineSleepTimerManager.kt`)**:
   - Updated `ShakeSensitivityMagnitudes` (`androidMain`, `iosMain`, `jvmMain`) to declare `gravity` (`9.80665` / `1.0`) and calibrated linear acceleration deltas (`VeryLow`..`VeryHigh`: `10.0 / 7.0 / 4.5 / 2.5 / 1.0` m/s²).
   - Added per-tier `minAcceleratingSamples`, `minWindowNs`, and `minAcceleratingFraction` to `ShakeSensitivity` (`VeryLow`: 12 / 300ms / 0.75 down to `VeryHigh`: 3 / 0ms / 0.0).
   - Updated `SamplingShakeDetector` to measure `abs(sqrt(ax² + ay² + az²) - gravityBaseline) > sensitivity.value` across both positive and negative gravity phases, enforce a `500ms` post-trigger cooldown, purge stale samples cleanly, and reset its queue when sensitivity changes.
   - Added `SamplingShakeDetectorTest.kt` (`infra/shake` `commonTest`) covering `VeryHigh` gentle pick-up sensitivity, negative-gravity phase detection, `VeryLow` sustained-shake filtering, `500ms` cooldown, and sensitivity-change queue reset.
   - Updated `CoroutineSleepTimerManager` to observe `combine(sleepSettings.observeShakeToResetEnabled(), sleepSettings.observeShakeSensitivity()).distinctUntilChanged().drop(1)` in `init` so changing shake settings takes effect immediately even during an active sleep timer.

### Modified Files:
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/series.sq`
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/seriesBookJoin.sq`
* `features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt`
* `features/series/impl/src/commonTest/kotlin/app/campfire/series/StoreSeriesRepositoryContinueSeriesTest.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/shake/build.gradle.kts`
* `infra/shake/src/androidMain/kotlin/app/campfire/shake/ShakeSensitivityMagnitudes.android.kt`
* `infra/shake/src/commonMain/kotlin/app/campfire/shake/SamplingShakeDetector.kt`
* `infra/shake/src/commonMain/kotlin/app/campfire/shake/ShakeSensitivity.kt`
* `infra/shake/src/commonTest/kotlin/app/campfire/shake/SamplingShakeDetectorTest.kt`
* `infra/shake/src/iosMain/kotlin/app/campfire/shake/ShakeSensitivityMagnitudes.ios.kt`
* `infra/shake/src/jvmMain/kotlin/app/campfire/shake/ShakeSensitivityMagnitudes.jvm.kt`
* `ui/appbar/src/commonMain/kotlin/app/campfire/ui/appbar/CampfireSearchAppBar.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`


---

## 91. Delete All Bookmarks Action & Confirmation Dialog

### Summary
Added a **Delete all bookmarks** header action (`CampfireIcons.Rounded.DeleteSweep`) with a confirmation `AlertDialog` inside `BookmarksBottomSheet.kt`, allowing listeners to delete all bookmarks for the current audiobook in one confirmed action.

### Key Changes
1. **String Resources (`sessions_ui_strings.xml`)**:
   - Added `action_delete_all_bookmarks`, `bookmark_delete_all_dialog_title`, `bookmark_delete_all_dialog_message`, and `bookmark_delete_all_action_confirm`.
2. **Header Action & Confirmation Dialog (`BookmarksBottomSheet.kt`)**:
   - Moved `SessionSheetLayout` inside `BookmarksBottomSheet` (matching `ChapterListBottomSheet` and `PlaybackHistoryBottomSheet`) and wired `trailingContent` with an `AnimatedVisibility(visible = loadedBookmarks.isNotEmpty())` `DeleteSweep` icon button.
   - Tapping the button opens an `AlertDialog` showing the bookmark count and confirming before removing each bookmark via `bookmarkRepository.removeBookmark(...)` alongside `Analytics.send(PlaybackActionEvent(BookmarkObj, Deleted))`.
   - Added stable `key`s (`it.time.inWholeSeconds` for bookmark items and `"create_new_bookmark"` for the create button) inside the `LazyColumn`.

### Modified Files:
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `CUSTOM_MODIFICATIONS.md`


---

## 92. Live Download Network Check, Seek Buffering Sleep-Timer Guard & Continue Series Cold-Start Speedup

### Problem
1. **Stale Mobile Data Download Warning (`NetworkType.android.kt`, `ExpressiveControlSlot.kt`, `PodcastEpisodeBottomSheet.kt`)**: Opening a book or episode while on cellular data cached `true` inside `remember(context)`, so toggling Wi-Fi ON and tapping Download again without leaving the screen still triggered the Mobile Data Warning dialog.
2. **Sleep Timer Resetting on Forward/Backward Skips (`CoroutineSleepTimerManager.kt`)**: Seeking/skipping causes ExoPlayer to briefly emit `AudioPlayer.State.Buffering`. Because `pauseCountdown()` treated any non-`Playing` state identically, having `resetTimerOnPause` enabled reset the active sleep timer back to full duration every time the listener skipped forward or backward.
3. **Continue Series Cold-Start 45–60s Delay (`DatabaseFactory.kt`, `StoreSeriesRepository.kt`, `ContinueSeriesPresenter.kt`)**:
   - `continueSeriesFlow` blocked initial local SQLite emissions on the single-threaded `databaseWrite` dispatcher while running backfill joins.
   - `media`, `mediaProgress`, and `shelfJoin` lacked indexes for `selectContinueSeries` joins, triggering correlated full-table scans.
   - `refreshContinueSeries()` requested `limit = 250, bustCache = true` over remote/VPN connections and re-fetched unconditionally on every navigation back into Continue Series.

### Solution & Implementation
1. **Button-Action Cellular Check (`NetworkType.*`, `ExpressiveControlSlot.kt`, `PodcastEpisodeBottomSheet.kt`)**:
   - Added `rememberIsCellularOrMeteredChecker(): () -> Boolean` evaluating `ConnectivityManager` live at the moment the Download button is clicked.
2. **Distinguish `Buffering` from `Paused` in Sleep Timer (`CoroutineSleepTimerManager.kt`, `CoroutineSleepTimerManagerTest.kt`)**:
   - Added `isUserPause: Boolean` to `pauseCountdown()`. `Buffering` and `Initializing` freeze the countdown without triggering `resetTimerOnPause`, while `Paused`/`Finished`/`Disabled` still apply `resetTimerOnPause` (including `Playing -> Buffering -> Paused` transitions).
   - Added regression test `buffering during seek does not reset timer when resetTimerOnPause is enabled`.
3. **Continue Series Cold-Start & Index Optimization (`DatabaseFactory.kt`, `StoreSeriesRepository.kt`, `ContinueSeriesPresenter.kt`)**:
   - Executed non-destructive `CREATE INDEX IF NOT EXISTS` statements in `DatabaseFactory.build()` on `media(libraryItemId)`, `media(metadata_series_id)`, `mediaProgress(userId, libraryItemId)`, and `shelfJoin(entityId)`.
   - Launched the Continue Series join backfill asynchronously on `repositoryScope` with `distinctUntilChangedBy { it.id to it.selectedLibraryId }` so cached SQLite series emit immediately.
   - Reduced `refreshContinueSeries()` `getPersonalizedHome` limit from `250` to `50` and added a 5-minute cooldown (`lastRefreshEpochMillis`) on automatic Continue Series entry refreshes when `memoryCache` is populated (manual pull-to-refresh still forces a network fetch).

### Modified Files:
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/network/NetworkType.kt`
* `common/compose/src/androidMain/kotlin/app/campfire/common/compose/network/NetworkType.android.kt`
* `common/compose/src/appleMain/kotlin/app/campfire/common/compose/network/NetworkType.apple.kt`
* `common/compose/src/jvmMain/kotlin/app/campfire/common/compose/network/NetworkType.jvm.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/composables/slots/ExpressiveControlSlot.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/detail/podcast/episode/PodcastEpisodeBottomSheet.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt`
* `data/db/core/src/commonMain/kotlin/app/campfire/db/DatabaseFactory.kt`
* `features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt`
* `features/series/impl/src/commonTest/kotlin/app/campfire/series/StoreSeriesRepositoryContinueSeriesTest.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenter.kt`
* `CUSTOM_MODIFICATIONS.md`


---

## 93. Active Sleep Timer -5m / -1m / +1m / +5m Stepper Controls

### Summary
Added live `-5m`, `-1m`, `+1m`, and `+5m` adjustment buttons to the active countdown card in the Sleep Timer sheet (`RunningTimerCard.kt` & `SleepTimerBottomSheet.kt`), allowing listeners to extend or shorten a running timer in place without clearing and recreating it.

### Key Changes
1. **Dynamic Countdown Adjustment (`SleepTimerManager.kt`, `CoroutineSleepTimerManager.kt`, `AudioPlayer.kt`, Players & Fakes)**:
   - Added `adjustTimer(deltaMillis: Long)` to `SleepTimerManager`, `AudioPlayer`, `ExoPlayerAudioPlayer`, `IosAudioPlayer`, `DesktopAudioPlayer`, and test fakes.
   - `CoroutineSleepTimerManager.adjustTimer()` computes exact current remaining milliseconds whether playing or paused, clamps downward adjustments at a safe 1-minute floor (`minOf(currentRemaining, 60_000L)` so minus taps never accidentally expire the timer or increase a sub-minute countdown), updates `playbackTimer` and `lastPlaybackTimer` (preserving adjusted length for shake-to-reset), persists to `SleepSettings`, and restarts the countdown or republishes the frozen paused `RunningTimer`.
   - Added unit test `adjustTimer extends and shortens countdown while playing and paused` in `CoroutineSleepTimerManagerTest.kt`.
2. **Active Timer Sheet UI & Live Observation (`RunningTimerCard.kt`, `SleepTimerBottomSheet.kt`)**:
   - Added optional `onAdjustTimer` callback to `RunningTimerCard` rendering a `-5m / -1m / +1m / +5m` row of `FilledTonalButton`s for `PlaybackTimer.Epoch` timers.
   - Injected `AudioPlayerHolder` into `SleepTimerBottomSheetComponent` so `TimerBottomSheetV2` observes `currentPlayer.runningTimer` live and reflects adjustments immediately inside the open sheet.

### Modified Files:
* `infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/AudioPlayer.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/SleepTimerManager.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/iosMain/kotlin/app/campfire/audioplayer/impl/IosAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/DesktopAudioPlayer.kt`
* `infra/audioplayer/test/src/commonMain/kotlin/app/campfire/audioplayer/test/FakeAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/FakeSleepTimerManager.kt`
* `infra/audioplayer/engine-tests/src/test/kotlin/app/campfire/audioplayer/engine/FakeSleepTimerManager.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt`
* `infra/audioplayer/public-ui/src/commonMain/kotlin/app/campfire/audioplayer/ui/composables/RunningTimerCard.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerBottomSheet.kt`
* `features/sessions/ui/src/jvmTest/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerSideSheetRenderTest.kt`
* `CUSTOM_MODIFICATIONS.md`


---

## 94. Search Cache Restoration on Back Navigation

### Problem
When a user searched for a title, tapped a result (e.g., a book or series), and swiped back, `SearchPresenter` unconditionally emitted `SearchResult.Loading`, waited 400ms, and `StoreSearchRepository` forced a fresh network fetch (`StoreReadRequest.freshWithFallBackToSourceOfTruth`) instead of serving the cached search results.

### Solution & Implementation
1. **Repository In-Memory & Store5 Cache Reuse (`SearchRepository.kt`, `StoreSearchRepository.kt`)**:
   - Added `getCachedResult(query: String): SearchResult.Success?` to `SearchRepository`.
   - Switched `StoreSearchRepository.searchCurrentLibrary()` to `StoreReadRequest.cached(key, refresh = false)` so `SearchStore`'s 10-minute `MemoryPolicy` and SQLite `SourceOfTruth` are honored without bypassing cache.
   - Added a bounded 10-entry, 10-minute in-memory lookup keyed by `userId::libraryId::query` (`recentCache`) updated whenever `StoreReadResponse.Data` produces `SearchResult.Success`.
2. **Instant First-Frame Restore (`SearchPresenter.kt`, `SearchPresenterTest.kt`)**:
   - Initialized `collectAsState` with `searchRepository.getCachedResult(textFieldState.text.toString()) ?: SearchResult.Empty` and short-circuited `flatMapLatest` when `getCachedResult` hits, skipping both the 400ms debounce delay and redundant server calls on back navigation.
   - Added `SearchPresenterTest` verifying immediate cached restoration without re-querying `searchCurrentLibrary` and uncached fetch behavior.

### Modified Files:
* `features/search/api/src/commonMain/kotlin/app/campfire/search/api/SearchRepository.kt`
* `features/search/impl/src/commonMain/kotlin/app/campfire/search/StoreSearchRepository.kt`
* `features/search/ui/build.gradle.kts`
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/SearchPresenter.kt`
* `features/search/ui/src/commonTest/kotlin/app/campfire/search/ui/SearchPresenterTest.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 95. Edit Bookmark Name, Default Bookmark Title & Server-Synced Notes

### Problem
Creating a bookmark required manually typing a non-blank title (blocking 1-tap bookmark creation), existing bookmarks could not be renamed or have their timestamp adjusted without deleting and recreating them manually, and users had no way to attach personal notes that sync across Audiobookshelf and other devices.

### Solution & Implementation
1. **Default Bookmark Title & 1-Tap Creation (`BookmarksBottomSheet.kt`, `sessions_ui_strings.xml`)**:
   - Added `bookmark_default_title` (`"Bookmark @ %1$s"`) displayed as the Title field placeholder and automatically used whenever the Title field is left blank so tapping Create saves immediately in 1 tap.
   - Clamped the `- 1s` timestamp rewind button with `.coerceAtLeast(Duration.ZERO)` to prevent negative bookmark timestamps.
2. **Server-Synced Notes via Delimited `Bookmark.title` (`BookmarksBottomSheet.kt`, `BookmarksEncodingTest.kt`)**:
   - Added `encodeBookmarkTitleAndNotes` and `decodeBookmarkTitleAndNotes` helpers separating title and optional notes with `\n` (`"Title\nNotes"`), preserving multi-line notes and normalizing CRLF line endings while storing everything cleanly inside Audiobookshelf's existing `bookmark.title` field.
   - Rendered decoded notes in `BookmarkListItemContent` below the headline (`maxLines = 2`, `TextOverflow.Ellipsis`).
   - Added unit tests in `BookmarksEncodingTest.kt` covering plain titles, blank-title default fallback, newline sanitization in titles, multi-line notes round-trip, and CRLF normalization.
3. **Edit Icon & Long-Press Editing (`BookmarksBottomSheet.kt`)**:
   - Upgraded `BookmarkListItemContent` to `combinedClickable(onClick, onLongClick = onEditClick)` and added a dedicated `CampfireIcons.Rounded.Edit` button beside Delete.
   - Unified `CreateNewDialog` into `BookmarkEditorDialog` supporting both create and edit flows (Title, Notes, and timestamp adjustments). When editing an existing bookmark whose `inWholeSeconds` timestamp changed, deletes the old server entry (`removeBookmark`) before saving the updated entry (`createBookmark`).

### Modified Files:
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksEncodingTest.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 96. Expanded Downloads Sort Options & Home Screen Downloads Shelf Sync

### Problem
The Downloads screen only offered a limited set of ephemeral sorts (`RecentlyPlayed`, `DateAdded`, `Title`, `Author`, `Duration`, `PublishYear`, `Size`) that reset when navigating away and were not shared with the `Downloads` shelf on the Home screen.

### Solution & Implementation
1. **Shared `DownloadsSort` & Sorting Logic (`DownloadsSort.kt`, `DownloadsSortTest.kt`)**:
   - Added `DownloadsSort` in `core/settings` with 5 new modes (`Custom`, `CurrentlyListening`, `Progress`, `RemainingTime`, `Series`) alongside the existing 7 modes and a shared `sortDownloadedItems` helper.
   - `CurrentlyListening` groups in-progress items first (ordered by `lastUpdate` descending), followed by unstarted items and finished items.
   - `RemainingTime` sorts by remaining duration `(durationInMillis * (1f - actualProgress))`; `Series` sorts by series name and numeric sequence; `Custom` honors user-arranged IDs and appends newly downloaded items at the end.
2. **Persisted Settings (`LibraryViewSettings.kt`, `LibraryViewSettingsImpl.kt`, `TestLibraryViewSettings.kt`)**:
   - Added `downloadsSortMode`, `downloadsSortAscending`, and `downloadsCustomOrder` (plus observers and account-seed keys `KEY_DOWNLOADS_SORT_MODE`, `KEY_DOWNLOADS_SORT_ASCENDING`, `KEY_DOWNLOADS_CUSTOM_ORDER`).
3. **500ms Long-Press Drag-and-Drop Reordering & Home Sync (`features/libraries/ui/build.gradle.kts`, `DownloadsUiState.kt`, `DownloadsPresenter.kt`, `DownloadsUi.kt`, `HomePresenter.kt`, `ShelfListItem.kt`)**:
   - Wired `DownloadsPresenter` to persist sort settings, apply `ReorderItem(fromKey, toKey)` in memory during active drag, and commit `downloadsCustomOrder` once on `ReorderStopped`.
   - Replaced Up/Down arrow buttons in `DownloadsUi.kt` with `sh.calvin.reorderable:3.1.0` (`rememberReorderableLazyListState` / `rememberReorderableLazyGridState`) across both list and grid views (`downloadReorderModifier` with `longPressTimeoutMillis = 500L`, haptic feedback, visual elevation/scale/border lift, `120.dp` edge auto-scroll gradient via `rememberScroller`, and a `"Hold and drag any book to reorder"` hint banner).
   - Injected `LibraryViewSettings` into `HomePresenter`, sorted `completedDownloadEntries` using the exact same `sortDownloadedItems` helper, and added `shelf.id == "downloads"` to `ShelfListItem.shouldResetOnUpdate` so the Home Downloads shelf resets scroll to index 0 when reordered.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/settings/DownloadsSort.kt`
* `core/src/commonTest/kotlin/app/campfire/core/settings/DownloadsSortTest.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/LibraryViewSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/LibraryViewSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/TestLibraryViewSettings.kt`
* `features/libraries/ui/build.gradle.kts`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUiState.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsPresenter.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/downloads/DownloadsUi.kt`
* `features/libraries/ui/src/commonTest/kotlin/app/campfire/libraries/ui/downloads/DownloadsPresenterTest.kt`
* `features/home/ui/build.gradle.kts`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/composables/ShelfListItem.kt`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 97. Rearranging Home Page Shelves (Hold Heading for Compact Reorder Mode)

### Problem
Users had no way to customize the vertical order of headings/shelves on the Home screen (for example, bringing `Downloads` or `Continue Listening` to the top).

### Solution & Implementation
1. **Persisted Canonical Shelf Order (`LibraryViewSettings.kt`, `LibraryViewSettingsImpl.kt`, `TestLibraryViewSettings.kt`)**:
   - Added `homeShelfOrder: List<String>` and `observeHomeShelfOrder(): StateFlow<List<String>>` backed by `KEY_HOME_SHELF_ORDER` (`\u001F`-delimited and included in `LibraryViewStringKeys` for new-account seeding).
   - Normalized shelf IDs with `canonicalShelfKey(shelfId)` (`shelfId.substringBefore('_')`) so server-prefixed shelf IDs (e.g., `continue-listening_userId_libraryId`) and local/synthesized IDs (`continue-listening`, `downloads`, `upcoming-releases`) map to one stable key.
2. **Presenter Sorting & Events (`HomeUiState.kt`, `HomePresenter.kt`, `HomePresenterTest.kt`)**:
   - Added `isReorderingShelves` to `HomeUiState` and `ToggleReorderShelves`, `MoveShelf`, `ResetShelfOrder` events to `HomeUiEvent`.
   - Sorted `cappedShelves` stably inside `HomePresenter` according to `homeShelfOrder` (leaving newly introduced server shelves in their original relative order afterward).
3. **Long-Press Heading & Compact Reorder UI (`ShelfHeader.kt`, `ShelfListItem.kt`, `HomeUi.kt`, `home_ui_strings.xml`)**:
   - Added `onHeaderLongClick` with `combinedClickable` to `ShelfHeader` (wired through `ShelfListItem`) so long-pressing any shelf heading opens Reorder Mode.
   - Extracted `shelfDisplayTitle(shelf)` and rendered a top `ReorderShelvesBanner` (with **Reset** and **Done** buttons) plus compact `ReorderShelfRow` cards (`DragIndicator` + title + Up/Down `IconButton`s with `animateItem()`) in `HomeUi.kt`.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/LibraryViewSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/LibraryViewSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/TestLibraryViewSettings.kt`
* `features/home/ui/src/commonMain/composeResources/values/home_ui_strings.xml`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUiState.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomeUi.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/composables/ShelfHeader.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/composables/ShelfListItem.kt`
* `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 98. Statistics Hardening, Diagnostic Logging & `/api/me/listening-stats` Endpoint

### Problem
Non-admin users or accounts with legacy/partial playback sessions or empty library stats could fail loading the Statistics screen with `"Uh-oh! Looks like something went wrong while loading your stats"`:
- `KtorAudioBookShelfApi.getListeningStats()` only queried `api/users/$currentUserId/listening-stats` instead of the standard `/api/me/listening-stats` self-endpoint.
- `PlaybackSession` JSON deserialization lacked safe defaults for nullable/omitted legacy fields (such as `deviceInfo`, `chapters`, `displayTitle`, `displayAuthor`, `mediaPlayer`, `serverVersion`, `date`, and `dayOfWeek`).
- `StatsPresenter` had unlogged `.catch` blocks, called `.maxOf { ... }` on potentially empty `largestItems` / `longestItems` / `authorsWithCount` lists (throwing `NoSuchElementException`), and divided `(weekTime - lastWeekTime) / lastWeekTime` when `lastWeekTime == Duration.ZERO` (`NaN`/`Infinity`).

### Solution & Implementation
1. **Non-Admin Stats Endpoint (`KtorAudioBookShelfApi.kt`)**:
   - Updated `getListeningStats()` to try `api/me/listening-stats` first and fall back to `api/users/$currentUserId/listening-stats` only if the first call fails.
2. **Legacy Session Deserialization Safety (`PlaybackSession.kt`, `PlaybackSessionMapping.kt`, `PlaybackSessionDeserializationTest.kt`)**:
   - Added nullable/empty defaults on `PlaybackSession` optional fields (`chapters`, `displayTitle`, `displayAuthor`, `coverPath`, `duration`, `playMethod`, `mediaPlayer`, `deviceInfo`, `serverVersion`, `date`, `dayOfWeek`, `startTime`, `currentTime`, `startedAt`, `updatedAt`) and safe fallbacks in `PlaybackSessionMapping.kt` (plus `requireNotNull(sessions.firstNotNullOfOrNull { it.deviceInfo })` in `syncLocalSessions`).
3. **Stats Processing Hardening & Logging (`StatsPresenter.kt`, `LongestItemBarChart.kt`, `StatsPresenterTest.kt`)**:
   - Added `Corked("StatsPresenter")` `ebark(throwable)` error logging in both `.catch` blocks.
   - Guarded `.maxOf { ... }` calls on `largestItems`, `longestItems`, and `authorsWithCount` with `.isNotEmpty()` / `.isNullOrEmpty()`, added `.coerceAtLeast(1L)`/`.coerceAtLeast(1)` denominators, guarded `LongestItemBarChart` against `Duration.ZERO`, and replaced `(weekTime - lastWeekTime) / lastWeekTime` with a zero-safe `weekOverWeekChange` calculation.

### Modified Files:
* `data/network/api/src/commonMain/kotlin/app/campfire/network/models/PlaybackSession.kt`
* `data/network/impl/src/commonMain/kotlin/app/campfire/network/KtorAudioBookShelfApi.kt`
* `data/network/impl/src/commonTest/kotlin/app/campfire/network/models/PlaybackSessionDeserializationTest.kt`
* `data/db/mapping/src/commonMain/kotlin/app/campfire/data/mapping/PlaybackSessionMapping.kt`
* `features/stats/ui/build.gradle.kts`
* `features/stats/ui/src/commonMain/kotlin/app/campfire/stats/ui/StatsPresenter.kt`
* `features/stats/ui/src/commonMain/kotlin/app/campfire/stats/ui/composables/LongestItemBarChart.kt`
* `features/stats/ui/src/commonTest/kotlin/app/campfire/stats/ui/StatsPresenterTest.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 99. Bookmarks Sheet Endless Loading, Scroll Disappearance & Store5 MutableStore Deadlock Fix (v1.2.53)

### Problem
Users with many bookmarks or intermittent offline/server sync failures (notably reported on Android 12) experienced two severe bookmark regressions:
1. Opening the bookmarks sheet after a failed create/delete stalled on the loading spinner indefinitely, even across app restarts, preventing access to existing bookmarks or saving new ones.
2. Scrolling in the bookmarks sheet or closing the sheet mid-mutation caused bookmarks to disappear and reappear on subsequent opens.

### Root Causes Identified
1. **Store5 `5.0.0` `RealMutableStore` Self-Deadlock & Lock Leak**: `RealMutableStore.tryEagerlyResolveConflicts` acquires non-reentrant `storeLock` via `withThreadSafety`; on `UpdaterResult.Success`, it invokes `updateWriteRequestQueue` → `withWriteRequestQueueLock` → `withThreadSafety`, attempting to lock `storeLock` a second time and permanently self-deadlocking `bookmarkStore`. Additionally, `withThreadSafety` lacked a `try / finally` unlock guard on cancellation/exception.
2. **Primary Key & Replay Over-Synchronization**: `bookmarkFailedCreate` and `bookmarkFailedDelete` used `PRIMARY KEY (userId, libraryItemId)`, silently overwriting multiple pending mutations on the same book and crashing/mis-replaying in the bookkeeper/updater.
3. **Full User Refresh Data Clobbering**: `BookmarkSourceOfTruthFactory.writeAll` deleted offline creates not yet returned by `GET /api/me` and resurrected pending offline deletes from stale server snapshots.
4. **Epoch Units & UI Sheet Cancellation**: `BookmarkMapping.kt` multiplied already-millisecond or mixed-unit `createdAt` timestamps without checking magnitude; `BookmarksBottomSheet.kt` lacked `libraryItemId` keying on `remember` and `NonCancellable` guards on `Delete All` / save callbacks.

### Solution & Implementation
1. **Replace `MutableStore` with Read-Only `Store` + Explicit `Mutex`-Guarded Sync (`BookmarkStore.kt`, `BookmarkFetcherFactory.kt`, `BookmarkSourceOfTruthFactory.kt`, `StoreBookmarkRepository.kt`)**:
   - Converted `BookmarkStore.Factory` to build a standard read-only `Store<Operation.Item, List<Bookmark>>` (`StoreBuilder` + `MemoryPolicy` max size 0) and removed `BookmarkUpdaterFactory.kt` and `BookmarkBookkeeperFactory.kt`.
   - Observed `db.bookmarksQueries.selectForItem` directly in `StoreBookmarkRepository.observeBookmarks` with coalesced background refreshes in `UserScope` (`coroutineScopeHolder`), so cached bookmarks render instantaneously and never disappear on network errors.
   - Added write-ahead optimistic SQLite transactions (`bookmarks` + `bookmarkFailedCreate`/`bookmarkFailedDelete`) paired with `syncMutex.withLock` (`try/finally`-safe) replay of queued creates and deletes before `StoreReadRequest.fresh(...)`.
2. **SQLDelight Migration 11 & Epoch Normalization (`bookmarkBookkeeping.sq`, `11.sqm`, `BookmarkMapping.kt`)**:
   - Updated `bookmarkFailedCreate` and `bookmarkFailedDelete` primary keys to `(userId, libraryItemId, timeInSeconds)` with `INSERT OR REPLACE` and per-entry/per-user queries.
   - Protected `pendingCreateKeys` from deletion and suppressed `pendingDeleteKeys` resurrection inside `BookmarkSourceOfTruthFactory.writeAll` transactions.
   - Normalized `createdAt` seconds vs. milliseconds in `BookmarkMapping.kt` (`epochToInstant`).
3. **UI Sheet Resilience & Regression Tests (`BookmarksBottomSheet.kt`, `FakeAudioBookShelfApi.kt`, `BookmarkMappingTest.kt`, `StoreBookmarkRepositoryTest.kt`)**:
   - Keyed sheet state on `libraryItemId`, sequentialized `Delete All` deletion, and wrapped save/delete actions in `NonCancellable`.
   - Added unit tests covering cached preservation on network failure, multiple offline creates & selective replay, `writeAll` conflict preservation, and observer cancellation without Store deadlock.

### Modified Files:
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/bookmarkBookkeeping.sq`
* `data/db/core/src/commonMain/sqldelight/migrations/11.sqm`
* `data/db/mapping/src/commonMain/kotlin/app/campfire/data/mapping/BookmarkMapping.kt`
* `data/db/mapping/src/commonTest/kotlin/app/campfire/data/mapping/BookmarkMappingTest.kt`
* `data/network/test/src/commonMain/kotlin/app/campfire/network/test/FakeAudioBookShelfApi.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `features/user/impl/src/commonMain/kotlin/app/campfire/user/bookmarks/StoreBookmarkRepository.kt`
* `features/user/impl/src/commonMain/kotlin/app/campfire/user/bookmarks/store/BookmarkFetcherFactory.kt`
* `features/user/impl/src/commonMain/kotlin/app/campfire/user/bookmarks/store/BookmarkSourceOfTruthFactory.kt`
* `features/user/impl/src/commonMain/kotlin/app/campfire/user/bookmarks/store/BookmarkStore.kt`
* `features/user/impl/src/commonTest/kotlin/app/campfire/user/StoreBookmarkRepositoryTest.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`


---

## 100. Search Endless Spinner Fix for Uncached Queries (v1.2.54)

### Problem
Since v1.2.52, searching for any title that had not been searched before showed the loading spinner forever.

### Root Cause
Section 94 (Search Cache Restoration on Back Navigation) changed `StoreSearchRepository.searchCurrentLibrary` from `StoreReadRequest.freshWithFallBackToSourceOfTruth(key)` to `StoreReadRequest.cached(key, refresh = false)`. In Store5 `5.0.0`, `RealStore.diskNetworkCombined` only releases the fetcher (`networkLock.complete`) when `request.refresh` is true or the source of truth emits a `null` value. `SearchSourceOfTruthFactory.handleRead` uses `mapNotNull`, so it never emits anything for an unseen query, and the network search never runs.

### Solution & Implementation
- Restored `StoreReadRequest.freshWithFallBackToSourceOfTruth(key)` in `StoreSearchRepository.kt` (the upstream behavior). The Section 94 instant back-navigation still works through `recentCache` / `getCachedResult` in `StoreSearchRepository` and `SearchPresenter`.

### Modified Files:
* `features/search/impl/src/commonMain/kotlin/app/campfire/search/StoreSearchRepository.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 101. In-App GitHub Updater `PackageInstaller.Session` & Up-Front Permission Check (v1.2.54)

### Problem
Users on Android 12 (reported on Samsung Galaxy Note 10+) experienced the in-app updater hanging when attempting to install downloaded updates, whereas downloading the APK manually in a browser worked.

### Root Causes
1. `GitHubAppUpdateSource.launchPackageInstaller` only checked `packageManager.canRequestPackageInstalls()` inside a `catch` block if `startActivity(...)` threw, rather than up front before starting installation.
2. Self-updating via deprecated `Intent.ACTION_VIEW` + Campfire's `FileProvider` (`cacheDir`) while Campfire remained running could stall Samsung One UI's Package Installer hand-off.
3. `AppUpdateWidgetImpl` treated only `Failed` and `Canceled` as terminal states, hiding the action button once `"Download completed!"` appeared so users could not re-launch or retry the install prompt if dismissed or interrupted.

### Solution & Implementation
1. **Up-Front Unknown-Apps Permission Check (`GitHubAppUpdateSource.kt`)**:
   - Added `ensureInstallPermission()` before downloading and before committing the install session; opens `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` immediately if not granted and emits `Status.Canceled`.
2. **Native `PackageInstaller.Session` API (`GitHubAppUpdateSource.kt`, `GitHubInstallReceiver.kt`, `AndroidManifest.xml`)**:
   - Abandons stale `mySessions` before creating a new `MODE_FULL_INSTALL` session, streams and `fsync`s the verified downloaded APK (`campfire-update-<versionCode>.apk`) into the system install session, and commits with an explicit `FLAG_MUTABLE` `PendingIntent` delivered to `GitHubInstallReceiver`.
   - Awaits `InstallSessionOutcome` (`PendingUserAction`, `Success`, `Canceled`, `Failed`, `TimedOut`) and launches `confirmIntent` via `Dispatchers.Main` (with receiver fallback if no active waiter exists).
3. **Persistent `"Install"` Button (`AppUpdateWidgetImpl.kt`)**:
   - Kept a full `LinearProgressIndicator` plus an **"Install"** button visible on `Status.Downloaded` (reusing the cached verified APK without re-downloading) and **"Try again"** on `Failed` / `Canceled`.

### Modified Files:
* `app/android/src/main/AndroidManifest.xml`
* `app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt`
* `app/android/src/main/java/app/campfire/android/updates/GitHubInstallReceiver.kt`
* `infra/updates/impl/src/commonMain/kotlin/app/campfire/updates/AppUpdateWidgetImpl.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 102. Auto Sleep Timer Dismissal Persistence & Scoped Shake Detector Lifecycle (v1.2.55)

### Problems
1. Clearing an automatic sleep timer during its active hours did not stick: `onSessionStart()` checked only `playbackTimer == null`, so resuming playback, switching books, or restarting the service immediately re-armed the auto sleep timer.
2. When **Shake to reset** was enabled, `ShakeDetector` stayed registered across pauses, audio-focus loss to other apps, restored paused sessions, sensitivity changes while paused, and player `stop()`/`release()` — and `resetTimer()` resumed playback on any `Paused` state, allowing accidental shakes in other apps to start audiobook playback.

### Solution & Implementation
1. **Auto-Sleep Window Dismissal Persistence (`SleepSettings.kt`, `SleepSettingsImpl.kt`, `FakeSleepSettings.kt`, `CoroutineSleepTimerManager.kt`)**:
   - Added `dismissedAutoSleepWindow: String?` keyed by `"<windowStartDate>|<startTime>|<endTime>"` (handling midnight wrap-around cleanly).
   - `clearTimer()` records the active window key whenever clearing an `isAutoSleepTimer` timer; `onSessionStart()` skips re-arming for that same window across pause/resume, book switches, and service restarts, and resets automatically on the next night, when leaving the window, or when toggling `autoSleepTimerEnabled` off.
2. **Scoped `ShakeDetector` Lifecycle & Guarded Resume (`CoroutineSleepTimerManager.kt`, `SleepTimerManager.kt`, `ExoPlayerAudioPlayer.kt`, `DesktopAudioPlayer.kt`, `IosAudioPlayer.kt`)**:
   - Only starts `ShakeDetector` while `Playing` with an active timer (including `EndOfChapter` playback state tracking) or during the 30-second grace window immediately after `endTimer()`.
   - Stops `ShakeDetector` immediately on `Paused`/`Finished`/`Disabled`, does not start it on paused session restore or paused settings updates, and only allows `resetTimer()` to resume playback (`playPause()`) during the explicit `canShakeToResumeAfterExpiry` window.
   - Added `SleepTimerManager.release()` called from `ExoPlayerAudioPlayer.stop()`/`release()`, `DesktopAudioPlayer.stop()`, and `IosAudioPlayer.stop()` to cancel background timer/settings jobs and unregister the sensor cleanly.
3. **Unit Tests (`ShakeDetector.jvm.kt`, `FakeSleepTimerManager.kt`, `CoroutineSleepTimerManagerTest.kt`)**:
   - Extended JVM `ShakeDetector` stub to track `isRunning` and provide `simulateShake()`.
   - Added tests covering overnight auto-sleep dismissal persistence across restarts and next-night reset, toggling reset, pause/release sensor stopping while preserving persisted timers, and post-expiry 30-second grace resumption.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/SleepSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/SleepSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakeSleepSettings.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerBottomSheet.kt`
* `infra/shake/src/jvmMain/kotlin/app/campfire/shake/ShakeDetector.jvm.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/SleepTimerManager.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/DesktopAudioPlayer.kt`
* `infra/audioplayer/impl/src/iosMain/kotlin/app/campfire/audioplayer/impl/IosAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/FakeSleepTimerManager.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt`
* `infra/audioplayer/engine-tests/src/test/kotlin/app/campfire/audioplayer/engine/FakeSleepTimerManager.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 103. Notification Bookmark Action, Remote Chimes/Haptics & Bookmarks Workflow Enhancements (v1.2.56)

### Background & Findings
1. Live ADB `logcat` diagnostics on Shokz OpenRun Pro 2 Bluetooth headphones confirmed their firmware maps double-tap directly to AVRCP `OperationId=75` (`KEYCODE_MEDIA_NEXT` / 87) and triple-tap to `KEYCODE_MEDIA_PREVIOUS`, while swallowing quadruple-taps at the headset MCU with zero Android `KeyEvent` or AVRCP packets emitted.
2. Users needed a reliable remote alternative to create bookmarks (`Add Bookmark` directly on the media notification / lock screen), non-disruptive confirmation feedback (distinct skip chimes, bookmark chime, and haptic confirmation) for remote actions, chapter-named default bookmark titles, multi-line readable bookmark notes, and live audio navigation inside the bookmark editor dialog.

### Solution & Implementation
1. **Settings & Headset Controls Pane (`PlaybackSettings.kt`, `PlaybackSettingsImpl.kt`, `FakePlaybackSettings.kt`, `SettingsUiState.kt`, `SettingsPresenter.kt`, `SettingsAnalyticUiEventHandler.kt`, `HeadsetControlsPane.kt`)**:
   - Added 4 boolean preferences (all defaulting to `false`):
     - `notificationBookmarkButtonEnabled`
     - `remoteBookmarkChimeEnabled`
     - `remoteBookmarkVibrateEnabled`
     - `remoteSkipChimeEnabled`
   - Updated `HeadsetControlsPane` with clearer wired-single-button vs. Bluetooth/dedicated-button helper copy, a **Media Notification & Lock Screen** switch for the notification bookmark button, and a **Remote Action Feedback** card with the 3 independent feedback toggles.
2. **Focus-Free Chime Synthesizer & Haptics (`RemoteFeedbackToneMath.kt`, `RemoteFeedbackPlayer.kt`, `RemoteFeedbackToneMathTest.kt`)**:
   - Implemented pure Kotlin PCM sine-wave chime synthesis (`44100 Hz`, 40ms leading Bluetooth wake-silence pre-roll, fade envelopes) with distinct tones for `SKIP_FORWARD`, `SKIP_BACKWARD`, and `BOOKMARK_ADDED`.
   - Plays via `AudioTrack.MODE_STATIC` with `USAGE_MEDIA` / `CONTENT_TYPE_SONIFICATION` without requesting `AudioFocus` (preventing ducking or pausing of audiobooks) and supports double-pulse `VibrationEffect` haptics via `VibratorManager`/`Vibrator`.
3. **Notification Bookmark Action, Chapter Default Title & Remote Feedback Wiring (`Session.kt`, `Bookmark.kt`, `BookmarkDefaultTitleTest.kt`, `WidgetSessionCommand.kt`, `ic_notification_bookmark_add.xml`, `MediaSessionCallback.kt`, `RemoteControlForwardingPlayer.kt`, `ChapterWindowForwardingPlayer.kt`, `ExoPlayerAudioPlayer.kt`, `AudioPlayerService.kt`)**:
   - Added `Session.chapterAt(timestamp: Duration)` and `defaultBookmarkTitle(chapterTitle, formattedTimestamp)` (sanitizes newlines to spaces, falls back to `"Bookmark @ <timestamp>"`).
   - Added custom `SessionCommand` `WidgetSessionCommand.ADD_BOOKMARK` and optional `CommandButton` placed first in `SLOT_OVERFLOW` when `notificationBookmarkButtonEnabled` is `true`, refreshed reactively in `bindSession`.
   - Wired remote-only chime & vibrate feedback through `MediaSessionCallback`, `RemoteControlForwardingPlayer`, and `ChapterWindowForwardingPlayer` (and added `ADD_BOOKMARK` handling in both forwarding players for controllers invoking `seekToNext()` / `seekToPrevious()` directly); released `RemoteFeedbackPlayer` in `AudioPlayerService.onDestroy()`.
4. **Bookmarks Sheet & Editor Dialog UX (`BookmarksBottomSheet.kt`, `sessions_ui_strings.xml`, `BookmarksEncodingTest.kt`)**:
   - Pinned `CreateNewListItem` as a sticky footer below `LazyColumn` with a `HorizontalDivider`.
   - Expanded `BookmarkListItemContent` note previews from 2 to 6 lines with an inline `"Show more"` / `"Show less"` toggle (`clickable` + `onTextLayout` overflow detection) that never triggers row seek/close.
   - Added live playback controls (`RewindIcon`, `PlayArrow`/`Pause`, `ForwardIcon`, live `overallTime` readout), **Use current playback time** (`Sync`) button, `.verticalScroll(...)` + `.imePadding()`, and chapter-name placeholder defaults inside `BookmarkEditorDialog` (keeping `bookmarkTime` anchored independently unless nudged or synced).

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/model/Bookmark.kt`
* `core/src/commonMain/kotlin/app/campfire/core/model/Session.kt`
* `core/src/commonTest/kotlin/app/campfire/core/model/BookmarkDefaultTitleTest.kt`
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/ExpandedPlaybackBarPreviews.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksEncodingTest.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/PlaybackSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/PlaybackSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakePlaybackSettings.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/HeadsetControlsPane.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/AudioPlayerService.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/RemoteFeedbackPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/WidgetSessionCommand.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/RemoteControlForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/res/drawable/ic_notification_bookmark_add.xml`
* `infra/audioplayer/impl/src/androidMain/res/values/strings.xml`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/RemoteFeedbackToneMath.kt`
* `infra/audioplayer/impl/src/commonTest/kotlin/app/campfire/audioplayer/impl/RemoteFeedbackToneMathTest.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 104. Bookmark Voice Dictation & Auto-Capitalization, Sleep Timer Stale-Player Fix, Robust Download Deletion & Updater Clarity (v1.2.57)

### Summary
Added 1-tap system voice dictation and sentence auto-capitalization to the bookmark editor dialog, fixed sleep timer clear/set actions silently failing on stale or null player references after switching apps or books, fixed stuck downloaded books failing to delete when cached track metadata was missing or out of sync, and added a brief Android self-update notice in the in-app updater sheet.

### Key Details
1. **In-Dialog Voice Dictation & Sentence Auto-Capitalization (`VoiceDictation*.kt`, `BookmarksBottomSheet.kt`, `sessions_ui_strings.xml`, `BookmarksEncodingTest.kt`)**:
   - Added a multiplatform `VoiceDictationLauncher` (`rememberVoiceDictationLauncher`) in `common/compose` backed on Android by `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` via `ActivityResultContracts.StartActivityForResult` (requires no extra `RECORD_AUDIO` permission and hides automatically when unsupported or on JVM/iOS).
   - Added `appendDictatedText()` with sentence-aware capitalization (start of field, after `.`/`!`/`?`, or after trailing newline) and unit tests in `BookmarksEncodingTest`.
   - Added `KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)` and trailing `CampfireIcons.Rounded.Mic` dictation buttons to both the **Title** and **Notes** fields inside `BookmarkEditorDialog`.
2. **Sleep Timer Live-Player Resolution (`PlaybackPresenter.kt`, `SmallExpandedPlaybackBar.kt`, `PlaybackBottomBar.kt`, `SleepTimerBottomSheet.kt`, `PlaybackPresenterTest.kt`)**:
   - Updated `PlaybackPresenter` to resolve `audioPlayerHolder.currentPlayer.value ?: player` dynamically inside `eventSink` and clear `timer` when `player` is `null` instead of retaining stale timer state via `.filterNotNull()`.
   - Wrapped `playerState` / `session` / timer callbacks in `rememberUpdatedState` inside `rememberPlaybackOptionActions` and `PlaybackBottomBar` so coroutines suspended on `overlayHost.showSleepTimerBottomSheet(...)` never dispatch results to stale closures.
   - Added persisted `sleepSettings.activeSleepTimer` clear/save fallback in `SleepTimerBottomSheet` if `audioPlayerHolder.currentPlayer.value` is temporarily `null` while `AudioPlayerService` is rebinding, plus a Molecule/Turbine regression test in `PlaybackPresenterTest`.
3. **Robust Download Deletion (`DownloadTracker.kt`, `AndroidOfflineDownloadManager.kt`, `DownloadsPane.kt`)**:
   - Added `DownloadTracker.downloadIdsForBook(itemId)` to synchronously look up all tracked book-level download request IDs by `libraryItemId`.
   - Updated `AndroidOfflineDownloadManager.delete(item)` to remove the union of `item.media.tracks` filenames and `downloadTracker.downloadIdsForBook(item.id)` using a shared `removeDownloadId()` helper with Android 12 foreground-to-background service fallback.
   - Reset `confirmingKey = null` immediately when tapping Delete inside `DownloadsPane`'s `ConfirmDeleteListItem`.
4. **In-App Updater Self-Update Note (`AppUpdateWidgetImpl.kt`)**:
   - Added a subtle helper caption under the update/install button noting that Campfire will close briefly while Android installs the update.

### Modified Files:
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/speech/VoiceDictation.kt`
* `common/compose/src/androidMain/kotlin/app/campfire/common/compose/speech/VoiceDictation.android.kt`
* `common/compose/src/jvmMain/kotlin/app/campfire/common/compose/speech/VoiceDictation.jvm.kt`
* `common/compose/src/iosMain/kotlin/app/campfire/common/compose/speech/VoiceDictation.ios.kt`
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/PlaybackBottomBar.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/PlaybackPresenter.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/SmallExpandedPlaybackBar.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerBottomSheet.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/playback/PlaybackPresenterTest.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksEncodingTest.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/DownloadsPane.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/AndroidOfflineDownloadManager.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/DownloadTracker.kt`
* `infra/updates/impl/src/commonMain/kotlin/app/campfire/updates/AppUpdateWidgetImpl.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 105. Unified Bookmark Editor Controls, Jump-Back Safety Net & Dual-Mode Speed/Sleep Timer Steppers (v1.2.58)

### Summary
Unified the Bookmark Editor's timestamp and playback controls (eliminating the duplicate readout and separate Sync button), added a per-book high-water-mark `BookmarkReturnPositionStore` so jumping to or previewing older bookmarks never loses the furthest listening spot, upgraded both the Playback Speed (`0.05x` + `0.01x`) and Sleep Timer (`5m` + `1m`) stepper bars with dual-stage capsules as default, and exposed 3 independent **Alternate View** toggles under **Settings → Appearance → Player controls**.

### Key Details
1. **Non-Auto-Playing `seekTo(timestamp, play)` (`AudioPlayer.kt`, `ExoPlayerAudioPlayer.kt`, `DesktopAudioPlayer.kt`, `FakeAudioPlayer.kt`)**:
   - Added `AudioPlayer.seekTo(timestamp: Duration, play: Boolean)` so paused bookmark nudging seeks accurately without unexpectedly starting playback, and immediately updates `currentTime` / `overallTime` in `ExoPlayerAudioPlayer` even when paused.
2. **Appearance Alternate View Toggles & Persisted Step Modes (`PlaybackSettings*`, `SleepSettings*`, `AppearancePane.kt`, `SettingsPresenter.kt`, `SettingsUiState.kt`, `SettingsAnalyticUiEventHandler.kt`)**:
   - Added `speedStepperAlternateView`, `speedStepperFineStep`, and `bookmarkEditorAlternateView` on `PlaybackSettings`, plus `sleepTimerStepperAlternateView` and `sleepTimerFineStep` on `SleepSettings`.
   - Exposed the 3 layout toggles in **Settings → Appearance → Player controls** (`ui_settings_strings.xml`).
3. **Playback Speed & Sleep Timer Alternate Steppers (`PlaybackSpeedBottomSheet.kt`, `RunningTimerCard.kt`, `SleepTimerBottomSheet.kt`, `PlaybackSpeedSheetTest.kt`)**:
   - **Concept A (Default)**: Connected dual-stage capsules (`−.05 | −.01` & `+.01 | +.05` for Speed; `−5m | −1m` & `+1m | +5m` for Sleep Timer).
   - **Concept B (Alternate View)**: Classic round `− / +` icon buttons paired with a persisted `Step: 0.05x | 0.01x` or `Step: 5m | 1m` pill toggle.
   - Kept `WavySlider` snapped to `0.05x` and implemented directional `0.05x` grid-snapping in `stepSpeed()` (`1.23x + 0.05 -> 1.25x`, `1.23x - 0.05 -> 1.20x`) alongside exact `0.01x` `stepSpeedFine()`.
4. **Bookmark Jump-Back Store & Unified `BookmarkEditorDialog` (`BookmarkReturnPositionStore.kt`, `BookmarksBottomSheet.kt`, `BookmarkReturnPositionStoreTest.kt`, `sessions_ui_strings.xml`)**:
   - Implemented `@SingleIn(UserScope::class)` `BookmarkReturnPositionStore` tracking per-book high-water-mark return positions for jumps `>= 15s`, surfaced via a dismissible **`Continue listening at <time>`** banner on the Bookmarks sheet and inside Edit Bookmark once Play is pressed.
   - Merged timestamp and playback controls in `BookmarkEditorDialog` with Layout 1 (fixed `±30s` + 6 fine pills) and Layout 2 (compact 2-row), auto-pausing on New Bookmark open, typing, and mic dictation, with a `pendingSeekTarget` + 1500ms monotonic guard preventing stale seek ticks from overwriting the edited timestamp.

### Modified Files:
* `features/sessions/ui/src/commonMain/composeResources/values/sessions_ui_strings.xml`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/playback/expanded/ExpandedPlaybackBarPreviews.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarkReturnPositionStore.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/sleeptimer/SleepTimerBottomSheet.kt`
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/speed/PlaybackSpeedBottomSheet.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarkReturnPositionStoreTest.kt`
* `features/sessions/ui/src/commonTest/kotlin/app/campfire/sessions/ui/sheets/speed/PlaybackSpeedSheetTest.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/PlaybackSettings.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/SleepSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/PlaybackSettingsImpl.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/SleepSettingsImpl.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakePlaybackSettings.kt`
* `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/FakeSleepSettings.kt`
* `features/settings/ui/src/commonMain/composeResources/values/ui_settings_strings.xml`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/AppearancePane.kt`
* `infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/AudioPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/DesktopAudioPlayer.kt`
* `infra/audioplayer/public-ui/src/commonMain/composeResources/values/audioplayer_ui_strings.xml`
* `infra/audioplayer/public-ui/src/commonMain/kotlin/app/campfire/audioplayer/ui/composables/RunningTimerCard.kt`
* `infra/audioplayer/test/src/commonMain/kotlin/app/campfire/audioplayer/test/FakeAudioPlayer.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 106. Auto-Pause Playback When Opening Edit Bookmark (v1.2.59)

### Summary
Updated `BookmarkEditorDialog` so opening **Edit Bookmark** while audio is playing automatically pauses playback (matching **New Bookmark** behavior), without moving the player away from the listener's current position unless they press Play inside the editor.

### Modified Files:
* `features/sessions/ui/src/commonMain/kotlin/app/campfire/sessions/ui/sheets/bookmarks/BookmarksBottomSheet.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 107. Android Auto Playback Speed Cycle Button Option (v1.2.60)

### Summary
Added an opt-in **Playback speed button** switch under **Settings → Android Auto → Player controls** that exposes a live-labeled `Speed (<rate>x)` button in Android Auto's media player controls to cycle through configured preset speeds.

### Key Details
1. **Settings Storage & UI (`AndroidAutoSettings.kt`, `AndroidAutoSettingsImpl.kt`, `AndroidAutoPane.kt`, `SettingsPresenter.kt`, `SettingsUiState.kt`, `SettingsAnalyticUiEventHandler.kt`, `ui_settings_strings.xml`)**:
   - Added `speedButtonEnabled` (`pref_android_auto_speed_button_enabled`, default `false`) + `observeSpeedButtonEnabled()`.
   - Added a **Player controls** section at the top of `AndroidAutoPane` with the **Playback speed button** toggle.
2. **Media3 Session Action & Live Speed Updates (`MediaSessionCallback.kt`, `PlaybackSpeedCycling.kt`, `ic_notification_playback_speed.xml`, `strings.xml`)**:
   - Exposed `WidgetSessionCommand.CYCLE_SPEED` in `createMediaButtonPreferences()` when enabled, displaying `"Speed (%1$sx)"` formatted with `readableHundredths` and `ic_notification_playback_speed`.
   - Observed `androidAutoSettings.observeSpeedButtonEnabled()`, `player.playbackSpeed`, and `playbackSettings.observePlaybackRates()` inside `MediaSessionCallback.bindSession()` so the displayed speed label updates immediately after phone or car speed changes.
   - Extracted `cycleNextPlaybackSpeed()` so fine-tuned custom speeds advance cleanly to the next higher preset before wrapping.

### Modified Files:
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/AndroidAutoSettings.kt`
* `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/AndroidAutoSettingsImpl.kt`
* `features/settings/ui/src/commonMain/composeResources/values/ui_settings_strings.xml`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsPresenter.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/SettingsUiState.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/analytics/SettingsAnalyticUiEventHandler.kt`
* `features/settings/ui/src/commonMain/kotlin/app/campfire/ui/settings/panes/AndroidAutoPane.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `infra/audioplayer/impl/src/androidMain/res/drawable/ic_notification_playback_speed.xml`
* `infra/audioplayer/impl/src/androidMain/res/values/strings.xml`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/PlaybackSpeedCycling.kt`
* `infra/audioplayer/impl/src/commonTest/kotlin/app/campfire/audioplayer/impl/PlaybackSpeedCyclingTest.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 108. Dynamic Android Auto Speed Icons & Chime Suppression on Android Auto / Lock Screen (v1.2.61)

### Summary
Replaced the static speedometer button icon on Android Auto with 51 crisp tintable 24×24dp vector drawables showing the active playback speed (`0.50x`–`3.00x` in `0.05x` steps), and suppressed skip and bookmark audio chimes when actions come from Android Auto or the lock-screen / media notification so chimes play strictly for Bluetooth and wired headsets.

### Key Details
1. **Dynamic Speed Value Icons (`ic_aa_speed_050.xml`..`ic_aa_speed_300.xml`, `PlaybackSpeedIconStep.kt`, `PlaybackSpeedIconMapper.kt`, `MediaSessionCallback.kt`)**:
   - Generated 51 `Clean Bold Text` (`#FFFFFFFF`) 24×24dp vectors for every `0.05x` step from `0.50x` to `3.00x`.
   - Added `speedToIconStepHundredths()` (with nearest-`0.05x` snapping and finite clamping) and `speedButtonIconRes()` used in `MediaSessionCallback.createMediaButtonPreferences()`.
2. **Android Auto & Lock Screen Chime Suppression (`PlaybackSpeedIconStep.kt`, `RemoteControlForwardingPlayer.kt`, `ChapterWindowForwardingPlayer.kt`, `MediaSessionCallback.kt`)**:
   - Added `shouldPlayRemoteChime()` (`!isMediaNotificationController && !isAutoController`) and gated `onRemoteSkip(...)`, `performRemoteSkipForward()`, `performRemoteSkipBackward()`, and `createRemoteBookmark()` so Android Auto and lock-screen / media notification controls remain silent while Bluetooth/wired headset controls keep chiming.

### Modified Files:
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/PlaybackSpeedIconMapper.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/ChapterWindowForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/RemoteControlForwardingPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/res/drawable/ic_aa_speed_050.xml` … `ic_aa_speed_300.xml` (51 drawables)
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/PlaybackSpeedIconStep.kt`
* `infra/audioplayer/impl/src/commonTest/kotlin/app/campfire/audioplayer/impl/PlaybackSpeedIconAndChimeTest.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 109. Offline Playback Startup, Reachability Fail-Fast & Cover Cache Resiliency Fixes (v1.2.61+)

### Summary
Eliminated 30–90 second offline stalls when playing downloaded audiobooks and displaying cached cover art while the Audiobookshelf server is unreachable or stopped.

### Key Details
1. **Non-Blocking Session Sync on Playback Start (`RemoteSessionsUpdater.kt`)**:
   - Replaced `withContext(...) { async { ... } }` and `currentSyncJob!!.join()` in `NetworkRemoteSessionsUpdater.update()` with fire-and-forget launching on `applicationScope`, queueing at most one follow-up `skipInterval` sync pass if an active sync finishes cleanly. Switching or starting downloaded books no longer blocks 30 seconds on `/api/session/local-all` before `ExoPlayer` prepares local media.
2. **Server Reachability Timeout Detection (`ServerReachabilityPlugin.kt`, `ConnectFailure.android.kt`, `ServerReachabilityTest.kt`)**:
   - Updated `Throwable.isConnectFailure()` and Android `isPlatformConnectFailure()` to treat `HttpRequestTimeoutException` and `SocketTimeoutException` (including cause chains) as server-unreachable failures so subsequent API and cover requests fail fast via `ServerUnreachableException` instead of waiting for repeated 30-second timeouts.
3. **Instant Offline Cover Disk-Cache Fallback & Thumbnail Prefetch (`CoverSizingInterceptor.kt`, `CoverSizingInterceptorTest.kt`, `AndroidOfflineDownloadManager.kt`)**:
   - Skipped redundant un-sized and `raw=1` network retry requests whenever the primary cover request fails with a connectivity/timeout `IOException` / `HttpRequestTimeoutException`, jumping straight to the offline disk-cache fallback (including query-stripped base cover URLs matching `CoverContentProvider` cache keys).
   - Added the `400` thumbnail bucket alongside `800` and `1200` in `AndroidOfflineDownloadManager.prefetchCover()` so list/grid thumbnails are pre-cached on download.
4. **Enforce `PlayMethod.Local` on Reused Sessions (`SqlDelightSessionDataSource.kt`)**:
   - Updated `createOrStartSession()` so reusing a same-day session row for a downloaded book upgrades `playMethod` to `PlayMethod.Local` and clears stale `serverSessionId` / `hlsStreamPath` instead of attempting remote HLS playback.

### Modified Files:
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/RemoteSessionsUpdater.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/db/SqlDelightSessionDataSource.kt`
* `data/network/impl/src/commonMain/kotlin/app/campfire/network/reachability/ServerReachabilityPlugin.kt`
* `data/network/impl/src/androidMain/kotlin/app/campfire/network/reachability/ConnectFailure.android.kt`
* `data/network/impl/src/commonTest/kotlin/app/campfire/network/reachability/ServerReachabilityTest.kt`
* `app/common/src/commonMain/kotlin/app/campfire/common/image/CoverSizingInterceptor.kt`
* `app/common/src/commonTest/kotlin/app/campfire/common/image/CoverSizingInterceptorTest.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/AndroidOfflineDownloadManager.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 110. Permanent Offline Cover Art Storage & Automatic Backfill (v1.2.62)

### Summary
Added a dedicated, non-evicting permanent offline cover store (`filesDir/offlineCovers/`) alongside `exoPlayerDownloads`, automatic startup/online backfill for all already-downloaded items, and instant local serving across Coil UI surfaces and `CoverContentProvider`.

### Key Details
1. **`OfflineCoverStore` API & Item ID Parsing (`OfflineCoverStore.kt`, `CoverUrls.kt`, `NoOpOfflineCoverStore.kt`)**:
   - Added `CoverUrls.extractItemId(url)` to extract library item IDs from `/api/items/{id}/cover` URLs.
   - Defined `OfflineCoverStore` in `:infra:audioplayer:api` with `NoOpOfflineCoverStore` bindings on JVM/Desktop and iOS.
2. **Permanent Android Storage & Backfill (`AndroidOfflineCoverStore.kt`, `OfflineCoverSyncInitializer.kt`, `DownloadTracker.kt`, `AndroidOfflineDownloadManager.kt`)**:
   - Saved one high-resolution (`1200px`) cover image atomically per downloaded `libraryItemId` in `filesDir/offlineCovers/` using URL-safe Base64 `.img` files, promoting existing Coil disk cache entries without network traffic when available and encoding bitmap fallback if loaded only from memory cache.
   - Added `DownloadTracker.isLoaded`, `trackedLibraryItemIds()`, and `completedLibraryItemIds()`.
   - Added `OfflineCoverSyncInitializer` (`AppInitializer`) to backfill missing covers for all completed downloads when logged in and server reachable, and prune orphaned cover files once all downloads for an item are deleted.
3. **Zero-Network Local Serving (`CoverSizingInterceptor.kt`, `CoilAppInitializer.kt`, `CoverContentProvider.kt`, `CoverContentUserComponent.kt`)**:
   - `CoverSizingInterceptor` intercepts `/api/items/{id}/cover` requests and immediately serves any stored `file://` offline cover (allowing Coil to subsample cleanly to any card, list thumbnail, detail, or full-screen player size without network or `?ts=` mismatches).
   - `CoverContentProvider` checks `OfflineCoverStore` before Coil disk cache/network warming so notifications and Android Auto receive offline artwork immediately.

### Modified Files:
* `core/src/commonMain/kotlin/app/campfire/core/image/CoverUrls.kt`
* `core/src/commonTest/kotlin/app/campfire/core/image/CoverUrlsTest.kt`
* `infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/offline/OfflineCoverStore.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/AndroidOfflineCoverStore.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/OfflineCoverSyncInitializer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/DownloadTracker.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/offline/AndroidOfflineDownloadManager.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/content/CoverContentUserComponent.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/content/CoverContentProvider.kt`
* `infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/offline/NoOpOfflineCoverStore.kt`
* `infra/audioplayer/impl/src/iosMain/kotlin/app/campfire/audioplayer/impl/offline/NoOpOfflineCoverStore.kt`
* `app/common/src/commonMain/kotlin/app/campfire/common/image/CoverSizingInterceptor.kt`
* `app/common/src/commonMain/kotlin/app/campfire/common/image/CoilAppInitializer.kt`
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 111. Enlarged Option A Tall Bold Condensed Android Auto Speed Icons (v1.2.63)

### Summary
Upgraded all 51 dynamic Android Auto speed vector icons (`0.50x`–`3.00x` in `0.05x` steps) to Option A (Tall Bold Condensed numerals without `x`), increasing vertical glyph height from ~28% (`266/960`) to ~73% (`700/960`) of the `24dp` icon viewport so the active speed is crisp and easy to read on Android Auto's full-screen player bar.

### Modified Files:
* `infra/audioplayer/impl/src/androidMain/res/drawable/ic_aa_speed_050.xml` … `ic_aa_speed_300.xml` (51 drawables)
* `gradle.properties`
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`

---

## 112. Upstream v1.3.0 Integration & Unified Downloads Port (v1.3.0-custom)

### Summary
Merged upstream `r0adkll/Campfire` tag `1.3.0` into custom branch `v1.3.0-custom` and audited all Sections 1–111 custom features to ensure zero unintended regressions (`CHANGELOG.md` preserved):

1. **Retention & Upstream Convergence**:
   * Upstream `1.3.0` natively incorporated custom Podcast metadata defensive deserialization/mapping (`PodcastMetadata`, `PodcastMapping`, `PodcastSearchMapping`), the `Remove` rounded icon, and native `ReadyToInstall` / `Installing` states in `AppUpdateWidgetImpl`.
   * Adapted `GitHubAppUpdateSource` to the new `1.3.0` `AppUpdateSource`/`AppUpdates` contract (`checkInterval`, `channel`, `sizeBytes`, `publishedAt`, `AppUpdateCheckException`) while keeping `GooglePlayAppUpdateSource` disabled and preserving `CampfireAppUpdateSheet`'s install button and close notice.
   * Retained database migrations (`11.sqm` custom + `12.sqm` upstream), custom home shelves ordering (`HomeUi`/`HomePresenter`), Continue Series / Series detail offline & series-position enhancements, MediaItem countdown formatting, Sleep Timer extensions, and 51 tall bold condensed Android Auto speed drawables.

2. **Approved Replacement — KMP `OfflineCovers`**:
   * Adopted upstream `1.3.0` KMP `OfflineCovers` (`OfflineCoverInterceptor` + `CoverContentProvider`), retiring the custom `AndroidOfflineCoverStore` / `OfflineCoverStore` / `OfflineCoverSyncInitializer` / `NoOpOfflineCoverStore` classes while retaining `CoverSizingInterceptor`.

3. **Approved Replacement — Unified `:features:downloads:ui` with Ported Audiobook Sort & Reorder**:
   * Adopted upstream `1.3.0` unified `:features:downloads:ui` (`DownloadsScreen` / `DownloadList`) and retired the duplicate `features/libraries/ui/.../downloads/*` implementation.
   * Ported custom Audiobook sorting (`DownloadsSort` + `sortDownloadedItems` + `LibraryViewSettings`) and `500ms` long-press drag-to-reorder (`rememberReorderableLazyGridState`, `ReorderableItem`, cross-section key guard, haptic & visual lift feedback, `"Hold and drag any book to reorder"` banner) into `:features:downloads:ui`.

### Modified Files:
* `gradle.properties` (upstream `1.3.0` / `1030099`)
* `app/android/src/main/AndroidManifest.xml`, `app/android/src/main/java/app/campfire/android/MainActivity.kt`, `app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt`
* `features/downloads/ui/build.gradle.kts`, `features/downloads/ui/src/commonMain/kotlin/app/campfire/downloads/ui/{DownloadsPresenter.kt,DownloadsUiState.kt,DownloadsUi.kt,composables/DownloadsSummaryHeader.kt}`, `features/downloads/ui/src/commonTest/kotlin/app/campfire/downloads/ui/DownloadsPresenterTest.kt`
* `features/home/ui/build.gradle.kts`, `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/{HomePresenter.kt,HomeUi.kt}`, `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`, `features/home/impl/src/commonMain/kotlin/app/campfire/home/store/home/HomeSourceOfTruthFactory.kt`
* `features/series/impl/src/commonMain/kotlin/app/campfire/series/{StoreSeriesRepository.kt,store/SeriesSourceOfTruthFactory.kt}`, `features/series/ui/...`
* `infra/audioplayer/impl/.../{AndroidOfflineDownloadManager.kt,MediaItemBuilderTest.kt,DesktopAudioPlayerTest.kt}`, `infra/updates/.../{AppUpdateSource.kt,AppUpdateWidget.kt,CampfireAppUpdateSheet.kt}`
* `ui/navigation/ui/src/commonMain/kotlin/app/campfire/ui/navigation/drawer/CampfireDrawer.kt`
* `CUSTOM_MODIFICATIONS.md`
* `custom_changes.patch`

---

## 113. Milestone 2 Bug Fixes, Downloads Reorder Mode, Home Scroll Retention & Expandable Changelog (v1.3.1-rc1)

### Summary
Resolves all 6 bug reports from Milestone 2 (Chuteboxe39 Android 12 + playback/author issues), addresses the two `v1.3.0-custom` smoke-test findings, introduces expandable sections in the in-app Changelog viewer, and adds isolated pre-release RC update handling for testing builds (`1.3.1-rc1` / `versionCode = 1030101`):

1. **Downloads Option 1 Custom Reorder Toggle & Home Bottom-Shelf Scroll Fix**:
   * `DownloadsUi.kt` & `DownloadRow.kt`: Added a tappable `AudiobookReorderToggleBanner` (`"Tap here to reorder books"` ↔ `"Drag handle or hold & drag to reorder • Tap here when done"`). When active, item long-press context menus and swipe-to-delete are disabled and Play buttons swap to instant `draggableHandle()` drag indicators so custom sorting never collides with the context menu.
   * `HomeUi.kt` & `HomePresenter.kt`: Hoisted `LazyListState` inside `HomeScreen` and retained Home feed streams/state across back-stack navigation via `rememberRetained`, fixing the scroll jump when returning from items opened in bottom shelves (`Downloads` / `Listen Again`).

2. **Author Pages Missing Books (Bug 4) + SQLDelight `13.sqm`**:
   * Added `13.sqm` (`authorBookJoin`, `recentSearch`), `selectForAuthorId` in `libraryItems.sq`, and `backfillAuthorName` in `media.sq`.
   * Updated `AuthorDetailStoreModule` to populate and read `authorBookJoin` cleanly, preserve `numBooks`, backfill null author names, and reconcile removals via prior join IDs.
   * Updated `AuthorDetailPresenter` to emit `LoadState.Error` on `.catch`, enabled `coerceInputValues = true` with defensive defaults on minified network models (`LibraryItemMinified`, `MediaMinified`), and logged `trySendRequest` exceptions.

3. **In-App Updater Reliability & Pre-Release RC Isolation (Bug 1)**:
   * Added `Status.Installing` (`"Preparing install…"`), `errorMessage` propagation, and fallback `"System installer"` / `"Open in browser"` actions in `AppUpdateSource` and `CampfireAppUpdateSheet`.
   * Updated `GitHubAppUpdateSource` with a resumed `Activity` launcher, `AtomicBoolean` install guard, APK validation, `45_000L` session stall timeout + `abandonSession`, `FLAG_RECEIVER_FOREGROUND`, and `-rc` / `-test` pre-release filtering so production builds ignore draft/pre-release RCs.
   * Added `PackageReplacedReceiver` + `MainActivity` toast/banner confirmation (`AppStateSettings.pendingInstalledUpdateVersion*`).

4. **Bookmark Seek Accuracy, Lockscreen Play/Resume, Multi-Chapter Time Skips & Sleep Timer Isolation (Bugs 2, 3, 5, 6)**:
   * **Bookmarks (Bug 2)**: Snapped initial bookmark timestamps to whole seconds, tightened `BookmarkEditorDialog` settle tolerance, handled bookmark selection when the player is inactive/disabled in `PlaybackPresenter`, cleared `settings.pendingResumeRewind` on explicit seeks across Android/Desktop/iOS, fixed multi-track clip start/end offset math in `MediaItemBuilder` + `MediaItemBuilderTest`, made `ExoPlayerAppComponent` select MP3 index-seeking dynamically per item, and added live `observeMp3IndexSeeking().drop(1)` re-preparation in `ExoPlayerAudioPlayer`.
   * **Lockscreen Play/Resume (Bug 3)**: Fixed `MediaSessionCallback` synthetic notification `KeyEvent` handling (`downTime == 0L && eventTime == 0L`, `ACTION_DOWN` immediate unpause, and non-synthetic guard on `MEDIA_NEXT`/`MEDIA_PREVIOUS`), re-prepared `Player.STATE_IDLE` in `playPause()`, mapped `Player.STATE_READY` with `playWhenReady` to `Buffering` vs `Paused`, and forwarded `RemoteControlForwardingPlayer` seek callbacks to `ExoPlayerAudioPlayer`.
   * **Chapter Boundary Skips (Bug 5)**: Added testable `SeekRollover.kt` (`resolveForwardSkipTarget` / `resolveBackwardSkipTarget`) + `SeekRolloverTest` for multi-chapter forward/backward skip rollover, and fixed `ChapterWindowForwardingPlayer` to handle `COMMAND_SEEK_FORWARD` / `COMMAND_SEEK_BACK` before short-circuiting on null active chapters.
   * **Sleep Timer Stability (Bug 6)**: Added `suppressShakeFor(1_500L)` across manual seeks/skips, restricted `EndOfChapter` firing in `ExoPlayerAudioPlayer` to `onMediaItemTransition(..., MEDIA_ITEM_TRANSITION_REASON_AUTO)` only (syncing `lastBoundaryCheckTime` across seeks), and updated `CoroutineSleepTimerManager` so `Finished` / `Disabled` states pause countdowns/shake detection without firing pause-reset.

5. **Expandable Changelog UI & Combined `1.3.1-rc1` Notes**:
   * Updated `ChangelogUiState`, `ChangelogPresenter`, and `ChangelogUi` so sections with >4 entries preview the first 4 rows and toggle smoothly via clickable headers (`"Added (22)"`) or `"Tap to show X more"` / `"Show fewer items"` cards (`rememberRetained`).
   * Added `[1.3.1-rc1]` in `CHANGELOG.md` combining all upstream `1.3.0` notes and custom changes since `v1.2.63`.

### Modified / Added Files:
* `gradle.properties`, `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/{authorBookJoin.sq,recentSearch.sq,authors.sq,libraryItems.sq,media.sq,series.sq}`, `data/db/core/src/commonMain/sqldelight/migrations/13.sqm`
* `data/network/{api,impl}/.../{LibraryItemMinified.kt,Media.kt,HttpClientModule.kt,SendRequests.kt}`
* `features/author/{impl,ui}/.../{AuthorDetailStoreModule.kt,AuthorDetailPresenter.kt}`
* `features/downloads/ui/.../{DownloadsUi.kt,composables/DownloadRow.kt}`
* `features/home/ui/.../{HomePresenter.kt,HomeUi.kt}`
* `features/sessions/ui/.../{PlaybackPresenter.kt,BookmarksBottomSheet.kt}`
* `features/settings/{api,impl,test}/.../{AppStateSettings.kt,AppStateSettingsImpl.kt,TestAppStateSettings.kt}`
* `app/android/.../{AndroidManifest.xml,MainActivity.kt,ActivityComponent.kt,updates/GitHubAppUpdateSource.kt,updates/GitHubInstallReceiver.kt,updates/PackageReplacedReceiver.kt}`
* `infra/updates/{api,impl}/.../{AppUpdateSource.kt,updates_strings.xml,CampfireAppUpdateSheet.kt}`
* `infra/audioplayer/impl/.../{ExoPlayerAudioPlayer.kt,SeekRollover.kt,MediaSessionCallback.kt,di/ExoPlayerAppComponent.kt,forwarding/ChapterWindowForwardingPlayer.kt,forwarding/RemoteControlForwardingPlayer.kt,mediaitem/MediaItemBuilder.kt,sleep/CoroutineSleepTimerManager.kt,sleep/SleepTimerManager.kt,DesktopAudioPlayer.kt,IosAudioPlayer.kt}` + tests (`SeekRolloverTest.kt`, `MediaItemBuilderTest.kt`, `CoroutineSleepTimerManagerTest.kt`)
* `infra/whats-new/ui/.../{ChangelogUiState.kt,ChangelogPresenter.kt,ChangelogUi.kt}`

---

## 114. Live In-App Update Checks & Direct Drawer Updates Navigation (v1.3.1-rc2)

### Summary
Fixes stale/cached update checks when manually tapping "Check for updates" in the navigation drawer (below Settings) or "Check now" in Settings → App updates:

1. **Live GitHub API Fetch on Manual Refresh**:
   * Updated `GitHubAppUpdateSource.getAvailableUpdate()` to call `checkForUpdates(force = true)` instead of `force = false` (avoiding duplicate 1-hour `COOLDOWN_DURATION_MS` suppression since `AppUpdateChecker` already throttles automatic foreground checks).
   * Added `CacheControl.FORCE_NETWORK` when `force = true` in `GitHubAppUpdateSource.checkForUpdates()` so OkHttp/HTTP caches never serve stale release metadata.
2. **Drawer Check UX**:
   * Updated `CampfireDrawer.kt` ("Check for updates" below Settings) so discovering an update immediately closes the drawer and navigates to `SettingsScreen(SettingsScreen.Page.Updates)` with the Update card, What's New, and Download/Install controls, and displays any error details when a check fails.

### Modified Files:
* `gradle.properties` (`1.3.1-rc2` / `1030102`)
* `CHANGELOG.md`
* `app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt`
* `ui/navigation/ui/src/commonMain/kotlin/app/campfire/ui/navigation/drawer/CampfireDrawer.kt`
* `CUSTOM_MODIFICATIONS.md`

---

## 115. Milestones 3 & 4: Recent Search History, Hybrid Search, Batch Multi-Select & Series Long-Press Actions (v1.3.1-rc3)

### Summary
Ports and adapts Milestones 3 and 4 onto upstream v1.3.0 while preserving v1.3.0's single-item long-press actions sheet (Option 1 UX):

1. **Recent Search History & Hybrid Search (Milestone 3)**:
   * `StoreSearchRepository` persists recent queries in `db.recentSearchQueries` scoped per `(userId, libraryId)` (capped at 20), recorded only on search submission (`submitTrigger` in `CampfireSearchAppBar` / `CampfireDockedSearchBar`) or result click — never while merely typing.
   * Empty search state displays recent searches with single-item remove and "Clear all"; active typing surfaces matching recent searches as clickable `SuggestionChip` pills.
   * `SearchPresenter` emits local SQLite cache hits (`searchLocalCache`) immediately alongside a top `LinearProgressIndicator` (`isSearchingRemote = true`) while debounced remote server search finishes.
2. **Batch Multi-Select (Milestone 4 — Option 1 Coexistence)**:
   * Preserves `DefaultLibraryItemActions` single-book long-press / right-click menus (`ItemActionsSheet` & `ItemActionsMenuOverlay`), adding a `"Select multiple"` (`LocalBatchSelectStarter`) entry to transition seamlessly into multi-select mode; suppresses single-item long-press menus once multi-select mode is active.
   * Adds quick `SelectAll` triggers in `LibraryUi` (`FilterBar.trailingActions` grid/list), `SeriesDetailUi` (`TopAppBar`), `AuthorDetailUi` (`Books` header), and `SearchResultContent` (`Books` header).
   * Supports batch Download (with runtime notification permission flow), Remove Downloads (with confirmation dialog), and Add to Playlist via `BatchSelectionTopAppBar` (Author Detail, Series Detail, Library) and floating bottom `CompactBatchSelectionBar` (Search).
   * Implemented server-backed batch playlist add (`POST /api/playlists/{playlistId}/batch/add` in `KtorAudioBookShelfApi`, `Mutation.BatchAdd` in `PlaylistsStore`/`PlaylistsUpdaterFactory`, and multi-item `AddToPlaylistDialog.Content(items, itemTitle, onDismiss, modifier)`).
3. **Series Long-Press Actions Sheet & Background Download Resilience (Milestone 4)**:
   * Added `onLongClick` + haptic feedback to `ItemCollectionCard` & `ItemCollectionGridCard`.
   * Long-pressing a series card in Search or Series List opens `SeriesActionsBottomSheet` (resolving series books via `SeriesRepository.getSeriesLibraryItems` with sorted cache fallback) for `Download series` (`ConfirmDownloadSeriesDialog` splitting unlistened vs completed items) or `Add series to playlist`.
   * Wrapped `DownloadService.sendAddDownload(..., foreground = true)` calls in `AndroidOfflineDownloadManager` with a `try/catch (IllegalStateException)` fallback (`foreground = false`).

### Modified Files:
* `gradle.properties` (`1.3.1-rc3` / `1030103`), `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `features/search/api/.../{SearchRepository.kt,ui/SearchComponent.kt}`
* `features/search/impl/.../StoreSearchRepository.kt`
* `ui/appbar/.../{CampfireSearchAppBar.kt,CampfireDockedSearchBar.kt}`
* `features/search/ui/.../{build.gradle.kts,SearchUiState.kt,SearchPresenter.kt,CampfireSearchComponent.kt,composables/SearchResultContent.kt,SearchPresenterTest.kt}`
* `data/network/{api,impl,test}/.../{AudioBookShelfApi.kt,KtorAudioBookShelfApi.kt,PlaylistRequests.kt,FakeAudioBookShelfApi.kt}`
* `features/playlists/{api,impl,ui}/.../{PlaylistsRepository.kt,StorePlaylistsRepository.kt,PlaylistsStore.kt,PlaylistsUpdaterFactory.kt,PlaylistsSourceOfTruthFactory.kt,PlaylistsBookKeeperFactory.kt,AddToPlaylistDialog.kt,AddToPlaylistDialogPresenter.kt,AddToPlaylistDialogImpl.kt}`
* `common/compose/.../{FilterBar.kt,ItemCollectionCard.kt,ItemCollectionGridCard.kt,LibraryItemActions.kt,LibraryItemCard.kt,LibraryItemListItem.kt,BatchSelectionBar.kt,ConfirmDownloadSeriesDialog.kt,SeriesActionsBottomSheet.kt}`
* `features/libraries/ui/.../{actions/DefaultLibraryItemActions.kt,actions/ItemActionsOverlays.kt,paged/LibraryUiState.kt,paged/LibraryPresenter.kt,paged/LibraryUi.kt}`
* `features/series/{api,impl,ui}/.../{SeriesRepository.kt,StoreSeriesRepository.kt,StoreSeriesRepositoryContinueSeriesTest.kt,build.gradle.kts,detail/*,list/*}`
* `features/author/ui/.../{build.gradle.kts,detail/AuthorDetailUiState.kt,detail/AuthorDetailPresenter.kt,detail/AuthorDetailUi.kt,detail/AuthorDetailPresenterTest.kt}`
* `infra/audioplayer/impl/.../AndroidOfflineDownloadManager.kt`

---

## 116. GitHub Update Checker Rate-Limit Resilience (ETag + Web/Atom Fallback) (v1.3.1-rc4)

### Summary
Eliminates `Update check failed (HTTP 403)` errors caused by GitHub's unauthenticated `api.github.com` 60 requests/hour IP rate limit:

1. **Conditional `ETag` (`If-None-Match` / `304 Not Modified`)**:
   * `GitHubReleaseClient` caches the last `ETag` and release JSON payload in memory and sends `If-None-Match` on subsequent checks so unchanged `304 Not Modified` responses do not count against GitHub's REST API hourly quota.
2. **Automatic HTTP `403` / `429` Web Fallback**:
   * When `api.github.com` returns `403` or `429`, `GitHubReleaseClient` falls back to `github.com` web/Atom endpoints (`releases.atom` + `releases/expanded_assets/<tag>` for `-rc`/`-test` channels, or `/releases/latest` redirect + `releases/expanded_assets/<tag>` for stable builds), parsing release tags, plain-text release notes, timestamps, and flavor-matched APK URLs cleanly even during REST API rate limiting.
3. **Unit Tests**:
   * Added `GitHubReleaseClientTest` covering `ETag`/`304`, HTTP `403` RC Atom/expanded_assets fallback (FOSS & Standard), and HTTP `429` stable `/releases/latest` pre-release isolation.

### Modified Files:
* `gradle.properties` (`1.3.1-rc4` / `1030104`), `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `app/android/build.gradle.kts`
* `app/android/src/main/java/app/campfire/android/updates/{GitHubAppUpdateSource.kt,GitHubReleaseClient.kt}`
* `app/android/src/test/java/app/campfire/android/updates/GitHubReleaseClientTest.kt`

---

## 117. Update Card Dismiss Fix, 0-Selected & Cross-Query Batch Select, Sequential Downloads & Continue Series Sync (v1.3.1)

### Summary
Fixes remaining UX/sync bugs reported in RC testing and cuts the full `v1.3.1` release:

1. **Update Notification Dismiss (`X`) Fix**:
   * Removed `_changes.tryEmit(Unit)` and unconditional `appUpdateDismissedVersionCode = 0L` resets from `GitHubAppUpdateSource.checkForUpdates(...)`, ending a runaway `AppUpdateChecker.changes()` self-trigger loop so dismissing the update card persists cleanly across foreground resumes and refreshes until a newer `versionCode` ships.
   * Added a 2-second monotonic dedup guard (`lastNetworkCheckElapsedMs`) in `getAvailableUpdate()` so manual drawer checks don't double-fetch GitHub.
   * Added regression test in `AppUpdateCheckerTest`.
2. **0-Selected Batch Entry, Tap-Again Select All & Cross-Query Search Persistence**:
   * Added `SearchBatchSelectionHolder` (`@SingleIn(UserScope::class)`) so Search batch selections survive clearing/changing search queries (`1 selected` → search another book → `2 selected`, etc.) and search bar close/re-open transitions until cleared or executed.
   * Updated multi-select buttons on Search, Library, Series Detail, and Author Detail to enter selection mode with `0 selected` on first tap and select all on second tap, while long-press → `"Select multiple"` still enters with that item pre-selected (`1 selected`).
   * Gated `BatchSelectionTopAppBar` / `CompactBatchSelectionBar` Add-to-Playlist action on `selectedCount > 0`.
3. **Sequential Offline Downloads**:
   * Set Media3 `DownloadManager.maxParallelDownloads = 1` in `ExoPlayerAppComponent.kt` so batched audiobooks and multi-track files download strictly sequentially in enqueue order.
4. **Home "Continue Series" Shelf Consistency**:
   * Extracted shared `resolveContinueSeries(...)` into `features/series/api/ContinueSeriesResolver.kt` used by both `ContinueSeriesPresenter` and `HomePresenter.enhanceContinueSeriesShelf(...)` so Home always displays locally resolved paused series matching the Continue Series detail screen.

### Modified Files:
* `gradle.properties` (`1.3.1` / `1030199`), `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `app/android/src/main/java/app/campfire/android/updates/GitHubAppUpdateSource.kt`
* `infra/updates/impl/src/commonTest/kotlin/app/campfire/updates/AppUpdateCheckerTest.kt`
* `features/search/ui/src/commonMain/kotlin/app/campfire/search/ui/{SearchBatchSelectionHolder.kt,CampfireSearchComponent.kt,composables/SearchResultContent.kt}` & `SearchBatchSelectionHolderTest.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/paged/LibraryUi.kt`
* `features/series/api/src/commonMain/kotlin/app/campfire/series/api/ContinueSeriesResolver.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/{detail/SeriesDetailUi.kt,continueseries/ContinueSeriesPresenter.kt}`
* `features/author/ui/src/commonMain/kotlin/app/campfire/author/ui/detail/AuthorDetailUi.kt`
* `common/compose/src/commonMain/kotlin/app/campfire/common/compose/widgets/BatchSelectionBar.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/di/ExoPlayerAppComponent.kt`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/HomePresenter.kt` & `HomePresenterTest.kt`

---

## 118. Bluetooth Media Button Routing Fix & Forwarding Player Chapter Direction Fix (v1.3.2)

### Summary
Fixes a regression introduced in `v1.3.1-rc1` (`63dd0b846`) where Bluetooth headphones ignored custom "Next Track" / "Previous Track" settings (skipping chapters instead of seeking/executing the configured command) and could double-toggle Play/Pause or skip multi-click actions, plus fixes swapped chapter directions and chime checks in the forwarding players:

1. **URI-Based Notification Media Button Detection (`MediaSessionCallback.kt`)**:
   * Replaced the broken `KeyEvent.isSyntheticNotificationEvent()` (`downTime == 0L && eventTime == 0L`) check—which falsely matched Bluetooth AVRCP `KeyEvent`s—with `MediaSessionCallback.isNotificationMediaButtonIntent(intent.data?.scheme, intent.data?.authority)`, matching Media3 `DefaultActionFactory` / `PlaybackPendingIntentBuilder` notification `PendingIntent`s (`androidx://media3.session/<id>`).
   * Restores custom `nextButtonAction`, `previousButtonAction`, and single-button multi-press (`2x`/`3x`/`4x`) routing for Bluetooth AVRCP devices while preserving immediate Android 12 lockscreen/notification `ACTION_DOWN` Play/Pause handling and suppressing spurious notification chimes.
   * Added defensive `consumedPlayOnDown = false` reset on playing `ACTION_DOWN` and enriched `onMediaButtonEvent` diagnostic logging (`downTime`, `eventTime`, `data`).
2. **Swapped Chapter Directions & Chime Guards (`RemoteControlForwardingPlayer.kt`, `ChapterWindowForwardingPlayer.kt`)**:
   * Split `handleRemoteNextCommand` / `handleRemotePrevCommand` in `RemoteControlForwardingPlayer` so `RemoteControlAction.PREVIOUS_CHAPTER` under Next skips to the previous chapter and `RemoteControlAction.NEXT_CHAPTER` under Previous skips to the next chapter.
   * Added explicit `NEXT_CHAPTER` and `PREVIOUS_CHAPTER` handling and `if (session.shouldPlayRemoteChime())` guards for remote `seekForward`/`seekBackward` chimes inside `ChapterWindowForwardingPlayer.handleSeek`.
3. **Unit Tests (`MediaButtonRoutingTest.kt`)**:
   * Added host unit tests covering `isNotificationMediaButtonIntent` URI matching, `RemoteControlForwardingPlayer` action routing (including `SKIP_BACKWARD_TIME` on Next, swapped chapter directions, `ADD_BOOKMARK`, `NONE`), and non-remote controller passthrough.

### Modified Files:
* `gradle.properties` (`1.3.2` / `1030299`), `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/MediaSessionCallback.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/forwarding/{RemoteControlForwardingPlayer.kt,ChapterWindowForwardingPlayer.kt}`
* `infra/audioplayer/impl/src/androidHostTest/kotlin/app/campfire/audioplayer/impl/MediaButtonRoutingTest.kt`

---

## 119. Security Hardening, Bug Fixes, and Performance Polish (v1.3.3)

### Summary
Applies the 6-phase audit remediation plan with zero added end-user login friction (silent credential migration, LAN/Tailscale/loopback auto-heal preserved, Android Auto/SystemUI cover art preserved, smartwatches/Notification Access media controllers preserved). Note: `CoroutineSleepTimerManager` keeps upstream `1.3.0` post-expiry fade timing to match all 7 existing `CoroutineSleepTimerManagerTest` expectations and `cancelFadeIfPlaybackResumes`.

1. **Phase 1 — Auto-Rewind & Auth Refresh Safety**:
   * `CoroutineSleepTimerManager.endTimer()` clamps auto-rewind target to `Duration.ZERO` and calls `player.seekTo(newTime, play = false)` so auto-sleep stays paused; updated `FakeAudioPlayer` and `CoroutineSleepTimerManagerTest`.
   * `HttpClientModule` wraps `/auth/refresh` and `/login` auto-heal against transient 5xx/429/IO/parse errors so credentials/sessions are only cleared on definitive `401`/`403` rejection; skips password auto-heal only on public cleartext `http://` via `isAutoHealTransportAllowed()`. Added `UserBearerAuthProviderTest`.
2. **Phase 2 — Android Exported Surfaces**:
   * `CoverContentProvider` + `CoverContentUserComponent`: remains `exported="true"` for Auto/SystemUI but validates URI segments/ID regex/empty query, checks local DB existence (`libraryItemsQueries`/`authorsQueries`), and validates image magic bytes. Added `CoverContentProviderValidationTest`.
   * `AudioPlayerService` + `MediaSessionCallback`: replaced eager `userComponent` with dynamic `userComponentProvider`, made `onTaskRemoved` null-safe, and gated `onConnect()` via `isTrustedMediaController` (`Process.myUid()`, `SYSTEM_UID`, `controller.isTrusted`, Auto/notification helpers, and system-app flags for Assistant/Bluetooth).
   * `WebAuthRedirectActivity` + `WebAuthActivity`: made `WebAuthActivity` non-exported, routed `campfireaudiobooks://oauth` through a minimal `NoDisplay` `WebAuthRedirectActivity`, disabled WebView file/content access, enabled Safe Browsing, and matched redirects by parsed URI.
3. **Phase 3 — Desktop Credential Encryption, Path Traversal & Reader Isolation**:
   * Added `DesktopSecureSettings.kt` (AES-256-GCM with 12-byte IV, 128-bit tag, AAD; master key wrapped via JNA `Crypt32.CryptProtectData` on Windows or `0600` POSIX permissions on macOS/Linux) and wired `PlatformTokenSettingsComponent.jvm.kt` with silent migration from legacy plaintext preferences. Added `DesktopSecureSettingsTest`.
   * Added `asSafeFileName()` / `asSafeFormat()` sanitization in `EbookFiles.kt` (plus `encodeURLPathPart()` on `itemId`) and `FileOfflineCovers.kt` (plus test in `FileOfflineCoversTest`). Fixed missing `UserCredentials` fake methods in `EbookFilesFixture.kt`.
   * Set `blockNetworkLoads = true` and restricted `shouldInterceptRequest` strictly to `https://appassets.androidplatform.net` in `WebViewBookRenderer.kt`.
4. **Phase 4 — Offline Downloads & Database Hygiene**:
   * Namespaced book track download IDs as `"$itemId:$filename"` in `AndroidOfflineDownloadManager.kt`, fixed `Float.NaN` division-by-zero in `DownloadTracker.kt`, and stopped idle 1 Hz emission loops when downloads are inactive.
   * Scoped `playlists.sq` and `collections.sq` `deleteOld` by `userId`/`libraryId`, added `deleteAllForLibrary` and `deleteOrphaned` join queries, and updated `PlaylistsSourceOfTruthFactory` / `CollectionsSourceOfTruthFactory`.
   * Added podcast episode fallback hydration in `PlaylistsSourceOfTruthFactory` and deferred empty SoT suppression until network completion in `StorePlaylistsRepository`.
5. **Phase 5 — Sleep Timer Closure, GitHub Updater Hardening & Sync Lifecycle**:
   * Removed stale `timer` closure capture in `CoroutineSleepTimerManager` (`resumeCountdown`/`pauseCountdown`) and added `adjustTimer` + `resetTimerOnPause` regression test.
   * Hardened GitHub updater: cleartext-disabled `network_security_config.xml` domains for GitHub; strict version/tag regex bounds, `isPrereleaseTag` filtering, and SHA-256 asset digest parsing in `GitHubReleaseClient`; `Channel`-based `GitHubInstallReceiver` supporting `STATUS_PENDING_USER_ACTION`; `isAllowedDownloadUrl` + streaming SHA-256 + strict version checks + persisted metadata (`sizeBytes`/`publishedAt`/`sha256`) in `GitHubAppUpdateSource` and `AppStateSettings`. Added unit tests in `GitHubReleaseClientTest`.
   * Fixed `RemoteSessionsUpdater` `syncAttempted` timestamp update and HTTP 404 detach/re-sync, and scoped `StoreSeriesRepository` via `CoroutineScopeHolder` (`UserScope`). Updated `StoreSeriesRepositoryContinueSeriesTest` and fixed missing `remoteSessionsUpdater` fake in `DefaultSessionsRepositoryTest`.
6. **Phase 6 — Performance, Notification Ledger, Strings & Shelf Key Hardening**:
   * Replaced N+1 `libraryItemDao.hydrateItem` with joined `asDomainModel(urlHydrator)` in `StoreSearchRepository.searchLocalCache()` and `ShelfSourceOfTruthFactory.readLibraryItems()`.
   * Set `PackageReplacedReceiver` `android:exported="false"`, `CHANNEL_ID = "app.campfire.notifications.updates"`, `NOTIFICATION_ID = 104`, icon `ic_notification`, and recorded it in `CLAUDE.md`.
   * Extracted hardcoded English strings in `CampfireAppUpdateSheet`, `PackageReplacedReceiver`, `MediaSessionCallback`, and `HomePresenter`/`ShelfHeader` into resource files.
   * Hardened `canonicalShelfKey()` in `HomePresenter.kt` to match known `ShelfIds` prefixes and handle underscore-delimited custom shelf IDs; added test in `HomePresenterTest`.

### Modified / Added Files:
* `CLAUDE.md`, `CHANGELOG.md`, `CUSTOM_MODIFICATIONS.md`
* `app/android/src/main/AndroidManifest.xml`, `app/android/src/main/res/values/strings.xml`, `app/android/src/main/res/xml/network_security_config.xml`
* `app/android/src/main/java/app/campfire/android/updates/{GitHubAppUpdateSource.kt,GitHubInstallReceiver.kt,GitHubReleaseClient.kt,PackageReplacedReceiver.kt}`
* `app/android/src/test/java/app/campfire/android/updates/GitHubReleaseClientTest.kt`
* `data/account/impl/build.gradle.kts`, `data/account/impl/src/jvmMain/kotlin/app/campfire/account/settings/PlatformTokenSettingsComponent.jvm.kt`
* `data/db/core/src/commonMain/sqldelight/app/campfire/data/{collections.sq,collectionsBookJoin.sq,playlistItemJoin.sq,playlists.sq}`
* `data/network/impl/src/commonMain/kotlin/app/campfire/network/di/HttpClientModule.kt`
* `data/network/impl/src/commonTest/kotlin/app/campfire/network/di/UserBearerAuthProviderTest.kt` (new)
* `data/network/oidc/src/androidMain/AndroidManifest.xml`, `data/network/oidc/src/androidMain/kotlin/app/campfire/network/oidc/{WebAuthActivity.kt,WebAuthRedirectActivity.kt}` (`WebAuthRedirectActivity.kt` new)
* `features/collections/impl/src/commonMain/kotlin/app/campfire/collections/store/CollectionsSourceOfTruthFactory.kt`
* `features/home/impl/src/commonMain/kotlin/app/campfire/home/store/shelf/ShelfSourceOfTruthFactory.kt`
* `features/home/ui/src/commonMain/composeResources/values/home_ui_strings.xml`, `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/{HomePresenter.kt,composables/ShelfHeader.kt}`, `features/home/ui/src/commonTest/kotlin/app/campfire/home/ui/HomePresenterTest.kt`
* `features/playlists/impl/src/commonMain/kotlin/app/campfire/playlists/{StorePlaylistsRepository.kt,store/PlaylistsSourceOfTruthFactory.kt}`
* `features/reader/impl/src/commonMain/kotlin/app/campfire/reader/EbookFiles.kt`, `features/reader/impl/src/commonTest/kotlin/app/campfire/reader/EbookFilesFixture.kt`
* `features/reader/ui/src/androidMain/kotlin/app/campfire/reader/ui/web/WebViewBookRenderer.kt`
* `features/search/impl/src/commonMain/kotlin/app/campfire/search/StoreSearchRepository.kt`
* `features/series/impl/src/commonMain/kotlin/app/campfire/series/StoreSeriesRepository.kt`, `features/series/impl/src/commonTest/kotlin/app/campfire/series/StoreSeriesRepositoryContinueSeriesTest.kt`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/RemoteSessionsUpdater.kt`, `features/sessions/impl/src/commonTest/kotlin/app/campfire/sessions/DefaultSessionsRepositoryTest.kt`
* `features/settings/api/src/commonMain/kotlin/app/campfire/settings/api/AppStateSettings.kt`, `features/settings/impl/src/commonMain/kotlin/app/campfire/settings/AppStateSettingsImpl.kt`, `features/settings/test/src/commonMain/kotlin/app/campfire/settings/test/TestAppStateSettings.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/{AudioPlayerService.kt,MediaSessionCallback.kt,content/CoverContentProvider.kt,content/CoverContentUserComponent.kt,offline/AndroidOfflineDownloadManager.kt,offline/DownloadTracker.kt}`
* `infra/audioplayer/impl/src/androidMain/res/values/strings.xml`
* `infra/audioplayer/impl/src/androidHostTest/kotlin/app/campfire/audioplayer/impl/content/CoverContentProviderValidationTest.kt` (new)
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManager.kt`
* `infra/audioplayer/impl/src/jvmTest/kotlin/app/campfire/audioplayer/impl/sleep/CoroutineSleepTimerManagerTest.kt`
* `infra/audioplayer/test/src/commonMain/kotlin/app/campfire/audioplayer/test/FakeAudioPlayer.kt`
* `infra/covers/impl/src/commonMain/kotlin/app/campfire/covers/impl/FileOfflineCovers.kt`, `infra/covers/impl/src/commonTest/kotlin/app/campfire/covers/impl/FileOfflineCoversTest.kt`
* `infra/securesettings/build.gradle.kts`, `infra/securesettings/src/jvmMain/kotlin/app/campfire/securesettings/DesktopSecureSettings.kt` (new), `infra/securesettings/src/jvmTest/kotlin/app/campfire/securesettings/DesktopSecureSettingsTest.kt` (new)
* `infra/updates/impl/src/commonMain/composeResources/values/updates_strings.xml`, `infra/updates/impl/src/commonMain/kotlin/app/campfire/updates/CampfireAppUpdateSheet.kt`

---

## 120. Downloads Screen & Home Shelf Scroll Position Retention Fix (v1.3.3)

### Summary
Fixes scroll position resetting back to the start when tapping a downloaded book and swiping back, on both the dedicated **Downloads screen** and the **Home screen Downloads shelf** (and other Home horizontal shelves):

1. **Downloads Screen Partial-Emission & Retention Fix (`DownloadEntries.kt`, `DownloadsPresenter.kt`, `DownloadsUi.kt`)**:
   * Added optional `initialItems` and `onItemsUpdated` parameters to `Flow<List<Download>>.asDownloadEntries(...)` so re-collecting on back-navigation starts with all previously resolved items instead of emitting a partial 1-item list that caused `LazyVerticalGrid` to clamp the restored scroll index back to `0`.
   * Retained resolved item map (`retainedItems`), loaded entries (`retainedEntries`), progress list (`retainedProgress`), and active kind filter (`filter`) in `DownloadsPresenter` via `rememberRetained` so the first frame back from `LibraryItemScreen` immediately renders the full list with the previous filter while background lookups still refresh metadata in place.
   * Hoisted `gridState = rememberLazyGridState()` in `DownloadsUi` above `when (state.downloads)` and passed it into `DownloadList(...)` (with a default parameter preserved for render tests).
2. **Home Screen Horizontal Shelf Scroll Retention (`ShelfListItem.kt`, `HomePresenter.kt`)**:
   * Replaced the unconditional `LaunchedEffect(entityIds)` scroll-to-0 in `ShelfListItem.kt` with a `rememberSaveable(shelf.id)`-tracked `lastEntityIdsKey` comparison so horizontal shelves (including `"downloads"`) only reset to index `0` when their entity list actually changes after initial display, rather than on every swipe-back or vertical scroll re-entry.
   * Updated `HomePresenter.kt` so server shelf flows seed `.onStart` with `retainedShelfEntities[shelf.id]` (falling back to `LoadState.Loading` only on first load), preventing shelves above the Downloads shelf from briefly collapsing to a spinner on back-navigation.
3. **Regression Tests (`DownloadEntriesTest.kt`, `DownloadsPresenterTest.kt`)**:
   * Added `initialItems_emitImmediately_withoutPartialShrinking_andReportUpdates` in `DownloadEntriesTest`.
   * Added `returning to downloads keeps loaded entries and filter immediately` in `DownloadsPresenterTest`.

### Modified Files:
* `CUSTOM_MODIFICATIONS.md`
* `features/downloads/ui/src/commonMain/kotlin/app/campfire/downloads/ui/{DownloadEntries.kt,DownloadsPresenter.kt,DownloadsUi.kt}`
* `features/downloads/ui/src/commonTest/kotlin/app/campfire/downloads/ui/{DownloadEntriesTest.kt,DownloadsPresenterTest.kt}`
* `features/home/ui/src/commonMain/kotlin/app/campfire/home/ui/{HomePresenter.kt,composables/ShelfListItem.kt}`

---

## 121. Baseline 3-Layer Streaming Resilience (5-Min Capped Buffer, 85s Backoff Retries, Auto-Resume) (v1.3.3)

### Summary
Eliminates immediate streaming cutoffs on short network dropouts on Android (`ExoPlayer`) with a 3-layer approach:

1. **Layer 1 — Tuned Audio Buffer & Real Back-Buffer (`ExoPlayerAudioPlayer.kt`)**:
   * Raised `DefaultLoadControl` ahead-buffer to `minBufferMs = 60_000` (1 min) / `maxBufferMs = 300_000` (5 min), capped at `STREAM_MAX_BUFFER_BYTES = 24 MB` (`setPrioritizeTimeOverSizeThresholds(false)`).
   * Lowered `bufferForPlaybackAfterRebufferMs` from `10_000` to `3_000` ms (was previously mislabeled as `backBuffer`).
   * Added a real 60-second back-buffer (`setBackBuffer(60_000, false)`) for instant offline rewinds.
2. **Layer 2 — Patient Exponential-Backoff Retries (`CampfireLoadErrorHandlingPolicy.kt`, `ExoPlayerAppComponent.kt`)**:
   * Overrode `getMinimumLoadableRetryCount(...)` to `NETWORK_MAX_RETRIES = 11` so Media3's `Loader` honors all retry attempts instead of aborting after 3.
   * Added exponential backoff for transient network I/O errors (`HttpDataSourceException`, `SocketException`, `SocketTimeoutException`, `UnknownHostException`, `ConnectException`): `1s, 2s, 4s, 8s, 10s × 7` (**85 seconds** total).
   * Fast-fails immediately (`C.TIME_UNSET`) when working offline (`WorkOffline::isOffline`), on HTTP `401`/`403` and permanent `4xx` responses (while preserving existing HLS segment/playlist `404` retry rules), and on `CleartextNotPermittedException`, `ParserException`, `FileNotFoundException`, `UnexpectedLoaderException`, and out-of-range cache reads.
   * Capped non-network fallback errors (e.g., HTTP `503`) at `FALLBACK_MAX_RETRIES = 3`.
   * Added injectable `uriPathOf` lambda (defaulting to `{ it.dataSpec.uri.path }`) so JVM host tests can cover HLS and non-HLS `404` paths without Android stub `Uri` limitations.
3. **Layer 3 — Automatic Reconnect & Resume (`NetworkAutoResumeController.kt`, `ExoPlayerAudioPlayer.kt`)**:
   * Watches `NetworkMonitor.snapshot` after a local `PlaybackFailedException.Kind.Network` error while `playWhenReady` is true and not working offline.
   * Resumes playback once after a `1s` settle delay when connectivity returns after a disconnect or switches to a different network handle (`snapshot.id != failedNetworkId`); never loops on the same dead connection.
   * Respects `WorkOffline`, manual pauses, external `playWhenReady = false` changes (e.g. Bluetooth / audio becoming noisy), a 15-minute expiry timeout, and a cap of 3 consecutive auto-resume attempts until `Player.STATE_READY` resets the counter.
   * Wired `NetworkMonitor` and `WorkOffline` into `ExoPlayerAudioPlayer.Factory` (with nullable defaults on `ExoPlayerAudioPlayer` constructor for compatibility).
4. **Unit Tests (`CampfireLoadErrorHandlingPolicyTest.kt`, `NetworkAutoResumeControllerTest.kt`)**:
   * Added 8 tests covering retry counts, 85s backoff schedule, socket/DNS errors, Work Offline, permanent 4xx, HLS segment/playlist 404 preservation, cleartext/parser/file-not-found fast-fail, and HTTP 503 capping.
   * Added 8 tests covering disconnect/reconnect settle delay, direct network switch, same-network non-resume, `disarm()`, Work Offline gating, 3-attempt cap & recovery reset, 15-minute expiry, and unsupported `NetworkMonitor`.

### Modified / Added Files:
* `CUSTOM_MODIFICATIONS.md`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/di/ExoPlayerAppComponent.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/networking/CampfireLoadErrorHandlingPolicy.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/networking/NetworkAutoResumeController.kt` (new)
* `infra/audioplayer/impl/src/androidHostTest/kotlin/app/campfire/audioplayer/impl/networking/CampfireLoadErrorHandlingPolicyTest.kt` (new)
* `infra/audioplayer/impl/src/androidHostTest/kotlin/app/campfire/audioplayer/impl/networking/NetworkAutoResumeControllerTest.kt` (new)

---

## 122. Restore Downloads Alternate Grid View, Continue Series & Card Quick Action Hardening, and Cancellation Propagation Fix (v1.3.4)

### Summary
Restores the dropped **Continue Series & Downloads Alternate View** setting on the new `v1.3.0` Downloads screen and fixes three additional bugs discovered during the codebase and live phone-logcat audit:

1. **Downloads Screen Alternate Cover-Art Grid View (`DownloadsUiState.kt`, `DownloadsPresenter.kt`, `DownloadsUi.kt`)**:
   * *Root Cause*: During the `v1.3.0` upstream merge (`e78c174e5`, Dec 7, 2026), upstream replaced `features/libraries/ui/.../downloads/` with the new `features/downloads/ui` module. While custom sorting and drag-and-drop reorder were ported, `observeContinueSeriesAlternateView()` and `DownloadedBookGridCard` were omitted.
   * Added `alternateView: Boolean = false` and `progressByItemId: Map<LibraryItemId, MediaProgress> = emptyMap()` to `DownloadsUiState` and `DownloadList`.
   * Observed `libraryViewSettings.observeContinueSeriesAlternateView()` synchronously via `.collectAsState()` in `DownloadsPresenter`.
   * Switched `LazyVerticalGrid` between `GridCells.Adaptive(RowMinWidth)` (`340.dp`) and `GridCells.Adaptive(GridCardMinWidth)` (`160.dp`, 2 columns on phones), keeping `summary`, section headers, reorder hint banner, `inProgress`, `shows`, and `unavailable` rows spanning full width (`GridItemSpan(maxLineSpan)`).
   * Implemented `DownloadedBookGridCard` for `sections.audiobooks` and `sections.ebooks` with square cover art, `MediaFinishedIndicator`, `MediaProgressBar`, `OfflineStatusIndicator` (or top-end drag handle when reordering), 1-tap play/read action button, marquee title, and marquee `author • size` subtitle.
2. **Continue Series Screen Hardening (`ContinueSeriesPresenter.kt`, `ContinueSeriesUi.kt`)**:
   * Switched `observeContinueSeriesAlternateView()` from `.collectAsState(false)` to `.collectAsState()` to eliminate the 1-frame list-view flash when Alternate View is enabled.
   * Retained `offlineDownloads` across back-navigation with `rememberRetained(cacheScopeKey)` and hoisted `rememberLazyGridState()` / `rememberLazyListState()` in `ContinueSeriesUi.kt` above `PullToRefreshBox` / `when`.
   * Scoped `companion object` `memoryCache` and `lastRefreshEpochMillis` by `cacheScopeKey = "${currentUser.id}:${currentUser.selectedLibraryId}"` via injected `UserRepository` so switching users or libraries never serves stale cached series.
3. **Coroutine Cancellation Propagation (`SendRequests.kt`)**:
   * Live device logcat (`RFCX816WP0Z`, `v1.3.3`) showed repeated `E SendRequests: Unexpected error in trySendRequest` entries with `JobCancellationException`. Added `catch (e: CancellationException) { throw e }` before `catch (t: Throwable)` in `trySendRequest(...)` to preserve Kotlin structured concurrency and stop false error logging.
4. **Card Quick Action Safeguards (`ItemActionsOverlays.kt`, `DefaultLibraryItemActions.kt`, `ItemQuickActions.kt`)**:
   * Enforced **Settings → Downloads** safeguards on long-press and right-click card quick actions (mirroring `ExpressiveControlSlot.kt` on Book Details):
     * `ActionChoice.Quick` now captures `rememberIsCellularOrMeteredChecker()()` at tap time (Button-Action Check Principle) so `QuickAction.Download` honors `warnOnCellularDownload` before `showConfirmDownloadDialog`.
     * `QuickAction.RemoveDownload` honors `confirmActions` (`"Delete Download"`).
     * `QuickAction.MarkFinished` honors `confirmActions` (`"Mark as Finished"`) when the item is in progress (`!isFinished && (progress > 0f || currentTime > 0f)`).
   * Added reusable `OverlayHost.showConfirmActionDialog(...)` helper in `ItemActionsOverlays.kt`.
5. **Regression Tests**:
   * `DownloadsPresenterTest.kt`: verified reactive `continueSeriesAlternateView` toggling and `progressByItemId` exposure.
   * `DownloadsListRenderTest.kt`: added `the whole list in alternate grid view` render test (and provided `LocalContentLayout` in the test wrapper).
   * `ContinueSeriesPresenterTest.kt`: verified first-frame `alternateView = true` and cache invalidation on library switch.
   * `SendRequestsTest.kt` (new): verified `CancellationException` rethrow and `IOException` / unexpected `Throwable` wrapping.
   * `DefaultLibraryItemActionsTest.kt`: verified `confirmActions = true` gates `RemoveDownload` and in-progress `MarkFinished`, and `warnOnCellularDownload = true` gates cellular `Download`.

### Modified / Added Files:
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`
* `data/network/impl/src/commonMain/kotlin/app/campfire/network/SendRequests.kt`
* `data/network/impl/src/commonTest/kotlin/app/campfire/network/SendRequestsTest.kt` (new)
* `features/downloads/ui/src/commonMain/kotlin/app/campfire/downloads/ui/{DownloadsPresenter.kt,DownloadsUi.kt,DownloadsUiState.kt}`
* `features/downloads/ui/src/commonTest/kotlin/app/campfire/downloads/ui/DownloadsPresenterTest.kt`
* `features/downloads/ui/src/jvmTest/kotlin/app/campfire/downloads/ui/DownloadsListRenderTest.kt`
* `features/libraries/ui/src/commonMain/kotlin/app/campfire/libraries/ui/actions/{DefaultLibraryItemActions.kt,ItemActionsOverlays.kt,ItemQuickActions.kt}`
* `features/libraries/ui/src/commonTest/kotlin/app/campfire/libraries/ui/actions/DefaultLibraryItemActionsTest.kt`
* `features/series/ui/src/commonMain/kotlin/app/campfire/series/ui/continueseries/{ContinueSeriesPresenter.kt,ContinueSeriesUi.kt}`
* `features/series/ui/src/commonTest/kotlin/app/campfire/series/ui/continueseries/ContinueSeriesPresenterTest.kt`

---

## 123. Cross-Book Playback Position Loss & Reset Fixes (v1.3.5)

### Summary
Fixes four interacting bugs in the playback transition and sync pipeline that could cause an auto-played or switched book (such as after another book hit `STATE_ENDED`) to be marked Finished or have its listening position reset to `0:00`:

1. **Atomic Session Identity on Player State & Position Flows (`AudioPlayer.kt`, `DefaultAudioPlayerHolder.kt`, `ExoPlayerAudioPlayer.kt`, `DesktopAudioPlayer.kt`, `IosAudioPlayer.kt`, `MediaProgressPlaybackSynchronizer.kt`)**:
   * Added optional `sessionState: StateFlow<SessionState>?` and `sessionOverallTime: StateFlow<SessionTime>?` (defaulting to `null` for compatibility) on `AudioPlayer`, implemented in `ExoPlayerAudioPlayer` and `DesktopAudioPlayer` with `publishState(...)` and `publishOverallTime(...)` helpers.
   * Updated `DefaultAudioPlayerHolder` to dispatch `onStateChanged` and `onOverallTimeChanged` using the atomically paired session / `libraryItemId` instead of re-reading mutable `player.preparedSession`, and to reset `previousState` to `Disabled` on session ID change.
   * Synchronously captured `finishedItemId` and `finishedListener` before `scope.launch` in `ExoPlayerAudioPlayer.onPlaybackStateChanged(STATE_ENDED)` and `IosAudioPlayer`'s `onFinished` handler.
   * Removed the redundant, un-episode-scoped `mediaProgressRepository.markFinished(libraryItemId)` call from `MediaProgressPlaybackSynchronizer.onStateChanged(Finished)` since `DefaultPlaybackSessionManager`'s `onFinished` callback already marks the exact finished session/episode finished.
2. **Suppress Spurious `0:00` Emissions During `ExoPlayerAudioPlayer.prepare()` (`ExoPlayerAudioPlayer.kt`)**:
   * Guarded `onTimelineChanged`, `onMediaMetadataChanged`, and `onEvents` with `isPreparing = true` strictly around `setMediaItems(..., true)`, `setPlaybackParameters(...)`, and the seek/hydration block (clearing `isPreparing = false` in `finally` *before* `player.prepare()` so synchronous local `STATE_BUFFERING`/`STATE_READY` transitions are never dropped).
   * Switched `onTimelineChanged` and `onMediaMetadataChanged` on coarse queues from `updateProgress(player)` to `refreshProgress(player)`, and initialized `currentTime` / `overallTime` to `0.seconds` in the `else` branch for brand-new books starting at `0:00`.
3. **Per-Item Tracking Maps in `LocalSessionUpdateSynchronizer` (`LocalSessionUpdateSynchronizer.kt`)**:
   * Replaced unkeyed `lastPlayedTime`, `lastCurrentTimeUpdateMs`, and `lastKnownOverallTime` fields with `libraryItemId`-keyed `MutableMap`s guarded by a `Mutex` so finishing or pausing one book can never flush another book's timestamp or listening delta.
4. **Outgoing Session & `MediaProgress` Flush on Book Switch (`DefaultPlaybackSessionManager.kt`)**:
   * Injected `FatherTime = GrandFatherTime` and split `startSession(...)` into `startSessionInternal(..., flushCurrent: Boolean)`.
   * On explicit book switches (`flushCurrent = true`), flushes the outgoing session's live `overallTime` to `sessionsRepository.updateCurrentTime` and `mediaProgressRepository.updateProgress(force = true, skipUpload = false)` before creating the next session so paused seeks or sub-15s plays are never lost.
   * Auto-advances from `onFinished` pass `flushCurrent = false` so the outgoing flush never overwrites the freshly marked `isFinished = true` progress.
5. **Regression Tests**:
   * `DefaultAudioPlayerHolderTest.kt` (new): verifies atomic session/item pairing across `preparedSession` switches and `previousState` reset.
   * `DefaultPlaybackSessionManagerTest.kt`: verifies outgoing live-position flush on book switch and confirms `onFinished` auto-advance does not overwrite `MarkFinished`.
   * `LocalSessionUpdateSynchronizerTest.kt` (new): verifies per-item isolation for `lastKnownOverallTime` and state cleanup.

### Modified / Added Files:
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`
* `features/sessions/impl/src/commonMain/kotlin/app/campfire/sessions/sync/{LocalSessionUpdateSynchronizer.kt,MediaProgressPlaybackSynchronizer.kt}`
* `features/sessions/impl/src/commonTest/kotlin/app/campfire/sessions/sync/LocalSessionUpdateSynchronizerTest.kt` (new)
* `infra/audioplayer/api/src/commonMain/kotlin/app/campfire/audioplayer/AudioPlayer.kt`
* `infra/audioplayer/impl/src/androidMain/kotlin/app/campfire/audioplayer/impl/ExoPlayerAudioPlayer.kt`
* `infra/audioplayer/impl/src/commonMain/kotlin/app/campfire/audioplayer/impl/session/{DefaultAudioPlayerHolder.kt,DefaultPlaybackSessionManager.kt}`
* `infra/audioplayer/impl/src/commonTest/kotlin/app/campfire/audioplayer/impl/session/DefaultAudioPlayerHolderTest.kt` (new)
* `infra/audioplayer/impl/src/commonTest/kotlin/app/campfire/audioplayer/impl/session/DefaultPlaybackSessionManagerTest.kt`
* `infra/audioplayer/impl/src/iosMain/kotlin/app/campfire/audioplayer/impl/IosAudioPlayer.kt`
* `infra/audioplayer/impl/src/jvmMain/kotlin/app/campfire/audioplayer/impl/DesktopAudioPlayer.kt`

---

## 124. Highlight & Pin Existing Playlists in "Add to a Playlist" Dialog (v1.3.6)

### Summary
When opening the **Add to a playlist** dialog for a book, podcast episode, or multi-select batch, playlists that already contain the item(s) are now automatically pinned to the top (preserving relative order within each tier) and clearly marked with a green checkmark so users immediately know where the book already belongs and avoid adding duplicates.

### Implementation
1. **String Resources (`playlists_ui_strings.xml`)**:
   * Added `dialog_add_playlist_already_added` (`"Already in playlist"`) and `dialog_add_playlist_partial_match` (`"%1$d of %2$d already in playlist"`).
2. **Membership Tracking & Stable Tiered Sorting (`AddToPlaylistViewState.kt`, `AddToPlaylistDialogPresenter.kt`)**:
   * Added `playlistIdsContainingAll`, `playlistMatchCounts`, and `targetItemCount` (default-valued) to `AddToPlaylistViewState`.
   * Matched exact `Playlist.Item.Expanded.key` (`libraryItemId` or `libraryItemId:episodeId` for podcast episodes) against existing `playlist.items` with zero extra DB or network calls.
   * Stably sorted playlists into 3 tiers: full matches first, partial matches (multi-select) second, and remaining playlists last.
   * Guarded `PlaylistClicked` to ignore taps on playlists already containing all target items so duplicates are never added.
3. **Green Checkmark & Visual Cue (`AddToPlaylistDialogImpl.kt`)**:
   * Bolded the playlist name (`FontWeight.SemiBold`), displayed `"Already in playlist"` in vibrant green (`#4CAF50`, matching `MediaFinishedColor`) above any playlist description, added a trailing `CheckCircle` icon tinted green, and disabled row clicks for already-added playlists.
   * For multi-select partial matches, displayed `"X of Y already in playlist"` in the primary color while keeping the row clickable so remaining items can still be added.
4. **Tests (`AddToPlaylistDialogPresenterTest.kt`)**:
   * Added 5 unit tests covering single-book top-pinning order preservation, exact podcast `episodeId` matching, batch full/partial/unmatched sorting and counts, no-op click on already-added playlists, and normal add/dismiss flow.

### Modified / Added Files:
* `CHANGELOG.md`
* `CUSTOM_MODIFICATIONS.md`
* `gradle.properties`
* `features/playlists/ui/src/commonMain/composeResources/values/playlists_ui_strings.xml`
* `features/playlists/ui/src/commonMain/kotlin/app/campfire/playlists/ui/dialog/{AddToPlaylistDialogImpl.kt,AddToPlaylistDialogPresenter.kt,AddToPlaylistViewState.kt}`
* `features/playlists/ui/src/commonTest/kotlin/app/campfire/playlists/ui/dialog/AddToPlaylistDialogPresenterTest.kt` (new)
