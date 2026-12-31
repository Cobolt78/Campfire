# Change Log

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

### Changed

### Deprecated

### Removed

### Fixed

## [1.3.6] - 2026-12-31

### Added

- Pinned playlists that already contain the selected book or episode to the top of the "Add to a playlist" dialog with a green checkmark and "Already in playlist" indicator (including partial match counts for multi-select batch adds)

## [1.3.5] - 2026-12-29

### Fixed

- Fixed cross-book playback transition race where finishing one book and auto-advancing to the next queued book could mark the next book finished or reset its listening position to 0:00
- [Android] Suppressed spurious 0:00 timeline/metadata position updates emitted during ExoPlayer `prepare()` before seeking to the book's resume point
- Scoped `LocalSessionUpdateSynchronizer` position and listening-time tracking per library item to prevent cross-book timestamp leakage
- Flushed the outgoing book's live playback position to both the local session and `MediaProgress` before switching to another book

## [1.3.4] - 2026-12-22

### Fixed

- Restored the Continue Series & Downloads Alternate View cover-art grid layout on the Downloads screen (with progress bars, finished badges, 1-tap play/read, and custom drag-and-drop reordering)
- Fixed Continue Series screen 1-frame layout flash when Alternate View is enabled, preserved scroll position and offline indicators on back-navigation, and scoped its in-memory cache by user and library
- Enforced Mobile Data Warning (`warnOnCellularDownload`) and Confirm Destructive Actions (`confirmActions`) on long-press and right-click card quick actions
- Fixed `trySendRequest` swallowing coroutine `CancellationException` into error results and false logcat errors

## [1.3.3] - 2026-12-20

### Added

- [Android] Added 3-layer streaming resilience: 5-minute ahead buffer (capped at 24 MB RAM) with 60s real back-buffer and 3s rebuffer recovery, 85-second exponential-backoff retries for transient network dropouts, and automatic reconnect & resume via NetworkMonitor (respecting Work Offline, manual pauses, Bluetooth disconnects, a 15-minute expiry window, and a 3-attempt cap)

### Changed

- Replaced N+1 `libraryItemDao.hydrateItem` calls with joined `asDomainModel(urlHydrator)` mapping in local search cache and home book shelves
- [Android] Moved `PackageReplacedReceiver` onto the app-wide notification ledger (`CHANNEL_ID = "app.campfire.notifications.updates"`, `NOTIFICATION_ID = 104`), used Campfire's `ic_notification` small icon, and set `android:exported="false"`
- Extracted hardcoded English UI strings for update sheet, update notifications, bookmark toast, and synthesized home shelf titles into resource files

### Fixed

- Fixed scroll position resetting back to the start when tapping a downloaded book and swiping back on both the Downloads screen and Home screen shelves
- Hardened `UserBearerAuthProvider` so transient 5xx/429/network errors during token refresh or auto-heal never wipe stored sessions, and skipped password auto-heal over public cleartext `http://` while keeping `https://`, LAN, VPN/Tailscale, and loopback working
- [Android] Hardened `CoverContentProvider` URI/ID validation, local DB existence checks, and image magic-byte checks while preserving Android Auto & SystemUI artwork access
- [Android] Restricted `MediaSessionCallback.onConnect()` to trusted/system/Auto/notification controllers (preserving smartwatches and Notification Access listeners), switched `AudioPlayerService` to dynamic `userComponentProvider`, and fixed an `onTaskRemoved` NPE
- [Android] Split exported OIDC redirect receiver into `WebAuthRedirectActivity` and hardened `WebAuthActivity` WebView file/content access and redirect URI matching
- [Desktop] Encrypted stored Desktop tokens, credentials, and extra headers using AES-256-GCM with a DPAPI-protected master key on Windows (0600 POSIX permissions on macOS/Linux) and automatic silent migration from legacy plaintext preferences
- Sanitized ebook and offline cover filenames against path traversal and blocked external network loads in `WebViewBookRenderer`
- [Android] Enforced HTTPS and SHA-256 digest verification for GitHub self-updates, tightened release tag/version validation and pre-release filtering, pinned `network_security_config.xml` cleartext-disabled domains for GitHub, and made `GitHubInstallReceiver` handle `STATUS_PENDING_USER_ACTION` cleanly via a channel
- Fixed auto-sleep timer auto-rewind resuming playback instead of staying paused and clamped rewind target at zero
- Fixed stale `timer` closure capture in `CoroutineSleepTimerManager` when adjusting timers with `resetTimerOnPause` enabled (keeping upstream 1.3.0 post-expiry fade timing)
- Namespaced book track offline download IDs, guarded `DownloadTracker` against `Float.NaN`, and stopped idle 1 Hz polling in `AndroidOfflineDownloadManager`
- Scoped playlist/collection `deleteOld` queries by `userId` and `libraryId` with orphaned join cleanup, added podcast episode hydration fallback in playlists, and prevented premature empty SoT emissions before network completion
- Fixed `RemoteSessionsUpdater` timestamp/404 detach handling and scoped `StoreSeriesRepository` coroutines to `UserScope` via `CoroutineScopeHolder`
- Hardened `canonicalShelfKey()` in `HomePresenter` for custom shelf IDs containing underscores

## [1.3.2] - 2026-12-15

### Fixed

- [Android] Bluetooth headphones now honor custom "Next Track" and "Previous Track" commands instead of skipping chapters (fixed `MediaSessionCallback` misclassifying Bluetooth AVRCP zero-timestamp `KeyEvent`s as Android 12 notification intents)
- [Android] Fixed Bluetooth Play/Pause double-toggling and restored Bluetooth single-button multi-press actions while preserving Android 12 lockscreen Play/Pause responsiveness
- [Android] Fixed swapped chapter directions ("Next Track" -> Previous Chapter and "Previous Track" -> Next Chapter) and remote chime guards in `RemoteControlForwardingPlayer` and `ChapterWindowForwardingPlayer`

## [1.3.1] - 2026-12-07

### Added

- Persistent Search batch selection across queries: books marked in Search stay remembered when clearing or changing your search query (`1 selected`, `2 selected`, ...) so you can stage books across multiple searches before downloading or adding to a playlist

### Changed

- Batch multi-select buttons in Search, Library, Series Detail, and Author Detail now start in selection mode with 0 items selected on first tap and select all on a second tap
- [Android] Offline downloads now process sequentially one transfer at a time (`maxParallelDownloads = 1`) in enqueue order

### Fixed

- [Android] Dismissing the update notification card via X now persists cleanly instead of bouncing back (removed an internal change-listener self-trigger loop and automatic dismissal reset in `GitHubAppUpdateSource`)
- Home screen's "Continue Series" shelf now merges locally resolved paused series with the server shelf so Home and the Continue Series screen display the same books

## [1.3.1-rc4] - 2026-12-07

### Fixed

- [Android] Added GitHub ETag (`If-None-Match` / HTTP `304 Not Modified`) caching and automatic fallback to GitHub's `releases.atom` / `/releases/latest` and `expanded_assets` endpoints when `api.github.com` returns HTTP 403 or 429 rate-limit errors

## [1.3.1-rc3] - 2026-12-07

### Added

- Recent Search History (up to 20 per user & library): searches are saved when submitted or when tapping a result, shown on the empty search screen with individual remove and "Clear all" buttons, and surfaced as clickable suggestion chips while typing
- Hybrid Search: instant local cache search results appear immediately while live server search runs in the background with a top linear progress indicator
- Batch Multi-Select across Search, Library (grid & list), Series Detail, and Author Detail: enter selection mode from any book's long-press/right-click menu ("Select multiple") or via the Select All button in headers and filter bars, then batch Download, Remove Downloads (with confirmation), or Add to Playlist (using Audiobookshelf's batch playlist API)
- Series Long-Press Actions sheet in Search and Series List: long-press any series card to open quick actions for Downloading Series items (with unlistened/completed selection) or Adding Series items to a playlist

### Fixed

- [Android] Fallback when Media3 foreground download service cannot be started from background restrictions

## [1.3.1-rc2] - 2026-12-07

### Fixed

- [Android] In-app "Check for updates" button (both in the drawer below Settings and in Settings → App updates) now always bypasses HTTP/API cooldown caches to fetch live releases from GitHub, and finding an update in the drawer opens the Updates screen directly
- Includes all upstream v1.3.0 features, custom v1.2.63 additions, Milestone 2 fixes, Downloads reorder toggle, Home scroll retention, and expandable changelog from v1.3.1-rc1

## [1.3.1-rc1] - 2026-12-07

### Added

- [Android] Custom build based on upstream v1.3.0 with all custom features and Milestone 2 fixes integrated
- [Android] Downloads screen custom reorder mode: tap the "Tap here to reorder books" banner to toggle drag-and-drop sorting with dedicated drag handles and temporarily disable long-press menus and swipe-to-delete while reordering
- Expandable changelog sections: long sections preview the first 4 entries by default and can be expanded or collapsed in-place by tapping the section header or the "Tap to show X more" card
- [Android] In-app updater install preparation progress indicator ("Preparing install…"), Android 12+ post-update confirmation notification & banner, fallback "System installer" and "Open in browser" recovery actions, and isolated RC pre-release update channel (`-rc` / `-test` builds only see pre-release builds)
- [Android, iOS] Read e-books and comics (EPUB, MOBI, AZW3, FB2 and CBZ) in a full-screen reader, or download them to read offline, with your place kept in sync with Audiobookshelf
- E-book details show the format, file size, contents, edition details and the chapter you're on, and audiobooks that come with an e-book show your reading progress alongside your listening progress
- Work offline from the navigation drawer or Connection settings, until you turn it off, for a few hours, until you're back on Wi-Fi, or whenever you're on mobile data. Campfire runs from your downloads and syncs your progress when you're back online
- Downloads has a screen of its own in the navigation, grouping audiobooks, podcasts and e-books with how much space they take up. Swipe a download away to remove it, retry one that failed, or clear finished books or a show's episodes in one go
- Downloaded books and podcasts keep their cover art offline, even after the app's cache is cleared
- Connect to servers protected by Cloudflare Access with a service token
- [Android] Add a Cloudflare Access server from a setup link or by scanning its QR code
- Edit a book's details on your server, or match it against Audible, Google Books and your server's other sources to fill them in and get a new cover, when your account is allowed to. You can also rescan or delete books and podcasts from your server
- Long-press or right-click a book in any list to play or read it, download it, mark it finished, queue it, or add it to a playlist or collection
- Change the dates you started and finished a book by tapping its progress bar
- Swipe a podcast episode right to add it to the queue, or left to delete it from your server, when your account is allowed to
- [Android, Desktop] Download podcast episodes automatically as you play or queue them, and remove them once you've finished listening
- Each podcast's cover in Shows counts the episodes you haven't finished, and Shows and Latest check for new episodes every time you open them
- Download, stop or remove an episode right from Latest
- Podcast libraries have their own sort options, matching the web app, and sort by title by default
- A book's details show its position in each series it belongs to
- The library's list layout shows what you're sorting or filtering by, such as publish year, size or time left
- [Android] App updates have their own page in Settings with what's new, and Campfire checks for updates whenever you come back to it

### Changed

- [Android] Preserved all custom additions from v1.2.63 on top of v1.3.0: speed-adjusted countdown & sleep timer volume fade curves, custom drawer shortcuts (Audiobooks/Downloads/GitHub Updates), Home screen Series & Continue Series shelves, custom-order library & downloads sorting, enlarged bold Android Auto speed icons (`0.50x`–`3.00x`), Android Auto/lockscreen chime suppression, and offline cover sync
- Your playback queue is kept when you close the player or switch accounts, and you can open it from Playlists to reorder or remove what's next, even when nothing is playing
- What you were listening to moves to the top of Up Next when you start something else, instead of disappearing (turn off in Playback settings)
- Finishing a book or episode keeps its playback history and records when you finished it
- [Android] Books play using less battery on phones whose audio hardware can play them directly, at any speed (turn off with Low-power playback in Playback settings)
- [Android] Playback errors say what went wrong, such as a connection, sign-in or missing file problem, with an error code to include in bug reports
- The custom theme builder has been redesigned around a live preview of Campfire's screens. Start from your own books' cover colors, fine-tune any part of the app in light and dark mode, and get a one-tap fix when something becomes hard to read
- The theme picker previews each theme with your own books, and lets you edit, duplicate or delete your themes
- Colors that mean done, synced or connecting now match your theme
- Podcast episodes your server is downloading show as a banner on Shows and Latest, replacing the podcast Queue tab
- Long titles on cards wait until you stop scrolling before they scroll

### Fixed

- Home screen scroll position jumping upward when returning from a book tapped inside the bottom shelves (Downloads or Listen Again)
- Author detail pages missing books compared to the library item count (added SQLDelight `authorBookJoin` mapping, lenient network deserialization with `coerceInputValues`, and proper `AuthorDetailPresenter` error state emission)
- [Android] In-app APK updater failing or stalling silently on Android 12+ (added install-in-progress guard, `PackageInstaller` session timeout/cleanup, explicit foreground receiver flags, human-readable error messages, and direct system installer fallback)
- Bookmark fine-tuning seek offset inaccuracies (whole-second initial timestamp snap, tightened editor settle tolerance, multi-track clip start/end offset calculation, clearing `pendingResumeRewind` on explicit seeks, live MP3 index-seeking toggle reload, and bookmark playback when no player session is active)
- [Android] Lockscreen notification Play/Resume button unresponsive while paused on Android 12+ (added synthetic notification `KeyEvent` handling, `STATE_IDLE` re-prepare on play, and `STATE_READY` `playWhenReady` buffering state handling)
- [Android] Backward and forward time skips stopping at chapter boundaries instead of rolling seamlessly across adjacent chapters (both in-app and via lockscreen/MediaSession)
- Sleep timer unexpectedly resetting during manual time skips (added 1.5s shake suppression on manual seeks/skips, restricted End-of-Chapter detection to automatic transitions only, and ensured `Finished`/`Disabled` player states never trigger pause-reset)
- The app feeling sluggish while a book is playing, and lists stuttering as you scroll
- Being signed out for no reason, most often when reopening the app after a long break
- Campfire staying offline until restarted, or taking up to ten minutes to notice your server was back, after it was briefly unreachable
- Problems when signing out or switching accounts, including a crash when signing out of your only account and requests using the previous account's sign-in
- Reopening the app after your sign-in expired starting over from the welcome screen, and a crash shortly after being asked to sign in again
- Your server sign-in and custom headers being sent to other websites when loading cover art or following a redirect
- [Desktop] Books not playing, and their cover missing from Now Playing, on servers that need custom headers
- [Android] OpenID sign-in failing on servers that need custom headers
- [Android] Books that had been streaming fine failing with "Unable to play this file" until the app's cache was cleared
- [Android] Rewinding or skipping while paused not updating the time left, or being lost if the app closed before you pressed play
- [Android] Playback history missing the play when a book starts, including when moving on to the next in the queue
- Books whose download failed or was stopped playing as though they were downloaded
- Podcast libraries not loading in Home, Shows and Latest when a podcast has a blank or hand-typed release date, as RSS and OPML imports often do
- New podcast episodes no longer showing up once Audiobookshelf rescanned an episode
- Podcast episodes in a playlist failing to play until their podcast's page was opened, being skipped when downloading the playlist, or showing another episode's download status
- Shows saying podcasts have 0 episodes in the list layout, and counting podcasts as books
- Marking a book finished or not finished, or discarding its progress, not updating its library card until the library was reloaded
- A series' missing books disappearing and reappearing while one of its books plays
- A book's chapter list jumping and folding back up when you return to it
- Series numbers like 2026.10.10 being cut short or shown out of order; they now show exactly as entered
- Sorting the library by size not sorting anything
- E-books in lists showing a length of "0s" instead of their file size
- "1 hours ago" and similar wording for a single minute, hour, day, month or year
- Series cards on Home scrolling their titles with Marquee scrolling turned off
- Short titles in the playback bar showing faded edges as if they were about to scroll
- The book you're listening to losing its checkmark, or being counted twice, when selecting books to remove from a collection
- Empty space at the bottom of some screens, such as Add Podcast, while something is playing

## [1.2.63] - 2026-12-05

### Changed
- **Enlarged Android Auto Speed Icons (Option A Tall Bold Condensed)**:
  - Regenerated all 51 Android Auto speed icons (`ic_aa_speed_050.xml` – `ic_aa_speed_300.xml`) without the trailing `x` using tall bold condensed numerals spanning ~73% (`700/960` units) of the `24dp` vector height (~2.6× taller than v1.2.62) for at-a-glance readability on full-screen Android Auto player controls.

## [1.2.62] - 2026-12-03

### Added
- **Permanent Offline Cover Art Storage & Backfill (`AndroidOfflineCoverStore`, `OfflineCoverSyncInitializer`)**:
  - Downloaded audiobooks and podcast episodes now store a dedicated high-resolution (`1200px`) cover image permanently in app files (`filesDir/offlineCovers/`) rather than relying solely on Coil's temporary LRU `cacheDir`, preventing Android or library browsing from evicting downloaded covers and automatically cleaning up covers when downloads are removed.
  - Added `OfflineCoverSyncInitializer` to automatically promote cached covers or download missing high-res covers in the background for all already-downloaded items whenever the Audiobookshelf server is reachable.
  - Updated `CoverSizingInterceptor` and `CoverContentProvider` to serve permanently stored offline covers immediately from local storage across all UI card sizes, Book Details, Full-Screen Player, media notifications, and Android Auto without network calls or `?ts=` mismatches.

### Fixed
- **Offline Playback Startup Stall, Timeout Reachability & Cover Fallback Resiliency**:
  - Made `NetworkRemoteSessionsUpdater.update()` launch non-blockingly on `applicationScope` so switching or starting downloaded books no longer stalls up to 30 seconds waiting on an in-flight `/api/session/local-all` sync timeout before preparing local playback.
  - Updated `ServerReachabilityPlugin` and Android `ConnectFailure` to recognize `HttpRequestTimeoutException` and `SocketTimeoutException` so stopped/offline servers fail fast instead of stalling subsequent API and cover requests.
  - Updated `CoverSizingInterceptor` to skip redundant un-sized and `raw=1` network retries on network I/O or timeout errors and jump directly to cached fallbacks, and updated `SqlDelightSessionDataSource` to upgrade reused same-day sessions to `PlayMethod.Local` when downloaded.

## [1.2.61] - 2026-11-30

### Changed
- **Dynamic Speed Value Icons for Android Auto**:
  - Replaced the static speedometer icon on Android Auto's playback speed button with 51 tintable 24×24dp clean bold text vectors (`0.50x`–`3.00x` in `0.05x` steps), updating immediately on every speed change so listeners can see the active speed (`1.0x`, `1.1x`, `1.25x`, `1.5x`, `2.0x`, etc.) directly on the car player bar.
- **Suppress Skip & Bookmark Chimes on Android Auto and Lock Screen**:
  - Disabled `RemoteFeedbackTone` skip and bookmark audio chimes when triggered from Android Auto or the lock-screen / media notification, while preserving chimes for Bluetooth and wired headset controls.

## [1.2.60] - 2026-11-28

### Added
- **Android Auto Playback Speed Button**:
  - Added an opt-in **Playback speed button** toggle under **Settings → Android Auto → Player controls**.
  - When enabled, exposes a live-labeled **Speed (`<rate>x`)** Media3 `CommandButton` (`WidgetSessionCommand.CYCLE_SPEED`) in Android Auto controls so listeners can cycle through their preset playback speeds directly from the car display (and cleanly step up from fine-tuned custom speeds to the next higher preset).

## [1.2.59] - 2026-11-28

### Changed
- **Auto-Pause on Edit Bookmark**:
  - Opening **Edit Bookmark** while an audiobook or episode is actively playing now automatically pauses playback just like **New Bookmark**, while keeping your current listening position intact unless you choose to preview the bookmark inside the editor.

## [1.2.58] - 2026-11-28

### Added
- **Unified Bookmark Editor Controls & Return-to-Position Safety Net**:
  - Merged the bookmark timestamp and audio playback controls inside `BookmarkEditorDialog` into a single card with two selectable layouts (**Settings → Appearance → Player controls → Bookmark editor alternate view**): 3-row with fixed `±30s` skips (default) or compact 2-row, plus 6 fine nudge pills (`-10s`, `-5s`, `-1s` | `+1s`, `+5s`, `+10s`).
  - Auto-pauses playback on New Bookmark open, and automatically pauses & locks the timestamp when starting to type or tapping microphone dictation.
  - Added per-book high-water-mark `BookmarkReturnPositionStore` and a dismissible `Continue listening at <time>` banner on the Bookmarks sheet (and inside Edit Bookmark after previewing) so jumping to or previewing older bookmarks never loses your furthest listening position.
- **0.01x Speed & Matching Sleep Timer Alternate Steppers**:
  - Added dual-stage capsules (`-.05 | -.01` / `+.01 | +.05` for Playback Speed, `-5m | -1m` / `+1m | +5m` for Sleep Timer) as the default view, plus **Playback speed alternate view** and **Sleep timer alternate view** toggles under **Settings → Appearance → Player controls** offering classic round `− / +` buttons paired with a persisted step toggle pill (`0.05x | 0.01x` and `5m | 1m`).
  - Stepping by `0.05x` directionally snaps off-grid values (e.g., `1.23x` + `0.05` → `1.25x`, `1.23x` − `0.05` → `1.20x`) while the wavy speed slider stays snapped to `0.05x`.

## [1.2.57] - 2026-11-28

### Added
- **In-Dialog Bookmark Voice Dictation**:
  - Added a 1-tap **Microphone** dictation button (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) to both the **Title** and **Notes** fields inside the bookmark Add/Edit dialog (`BookmarkEditorDialog`), automatically merging and sentence-capitalizing spoken text without requiring extra runtime microphone permissions (gracefully hidden on platforms without a speech recognizer).

### Changed
- **In-App Updater Self-Update Guidance**:
  - Added a brief note beneath the update button explaining that Campfire will close briefly while Android installs the update so Android 12+ self-update process restarts don't look like a crash.

### Fixed
- **Sleep Timer Failing to Clear or Activate After Switching Apps / Books**:
  - Updated `PlaybackPresenter`, `SmallExpandedPlaybackBar`, `PlaybackBottomBar`, and `SleepTimerBottomSheet` to always resolve the live `AudioPlayer` from `AudioPlayerHolder` across overlay suspensions instead of calling `clearTimer()`/`setTimer()` on a stale or `null` captured player reference, and added persisted `SleepSettings` fallback when the service is still rebinding.
- **Stuck Downloads Failing to Delete from Settings → Downloads & Book Details**:
  - Updated `DownloadTracker` and `AndroidOfflineDownloadManager.delete()` to remove all tracked book download IDs matching `libraryItemId` (rather than relying solely on `item.media.tracks` filenames, which could be empty on cached items or out of sync), added Android 12 foreground-to-background service fallback for removals, and immediately dismissed the inline confirmation bar in `DownloadsPane` on tap.
- **Bookmark Title & Notes Auto-Capitalization**:
  - Enabled `KeyboardCapitalization.Sentences` on both the bookmark Title and Notes text fields so the first letter automatically capitalizes while typing.

## [1.2.56] - 2026-11-25

### Added
- **Notification & Lock Screen "Add Bookmark" Action**:
  - Added an optional **Add Bookmark button in notification** toggle (default `false`) in **Settings → Headset & Remote Controls** under **Media Notification & Lock Screen**, exposing a visible **Add Bookmark** overflow action button on Android media notifications and lock screen controls via `WidgetSessionCommand.ADD_BOOKMARK`.
- **Remote Action Audio Chimes & Haptic Confirmation**:
  - Added three independent toggles in **Settings → Headset & Remote Controls** under **Remote Action Feedback** (all default `false`): **Audio chime on bookmark added** (distinct rising 2-note chime), **Vibrate on bookmark added** (double-pulse haptic), and **Distinct audio chimes for remote skip +/-** (rising 1-note chirp for forward, falling 1-note chirp for backward).
  - Strictly scoped to remote/headset/Bluetooth/notification/lockscreen triggers without requesting Android audio focus or playing during in-app UI taps.
- **In-Editor Playback Controls, 6-Line Expandable Notes & Chapter Default Names**:
  - Added compact **Rewind / Play-Pause / Forward** buttons, a live playback timestamp readout, and a **Use current playback time** (`Sync`) button directly inside the bookmark Add/Edit dialog (`BookmarkEditorDialog`).
  - Both remote-created bookmarks and manual new-bookmark placeholders now default to the active chapter name (sanitized single-line via `Session.chapterAt(timestamp)` and `defaultBookmarkTitle`, falling back to `Bookmark @ <timestamp>`).
  - Bookmark list rows now display up to 6 lines of notes with an inline **Show more / Show less** toggle, and pinned the **Create new bookmark** action as a sticky footer below the scrollable list.

### Changed
- **Headset & Remote Controls Clarity & Direct Controller Bookmark Support**:
  - Clarified **Wired Headset (Single Button)** vs. **Bluetooth & Dedicated Buttons** descriptions to explain headset button hardware signals vs. single-button multi-tap detection.
  - Wired `RemoteControlAction.ADD_BOOKMARK` inside `RemoteControlForwardingPlayer` and `ChapterWindowForwardingPlayer` so controllers emitting direct `seekToNext()` / `seekToPrevious()` commands also create bookmarks.

## [1.2.55] - 2026-11-25

### Fixed

- **Automatic Sleep Timer Re-Triggering After Manual Clear**:
  - Manually clearing an automatic sleep timer during its scheduled hours now suppresses re-arming for that same sleep window across pause/resume cycles, book switches, and service/app restarts, and automatically resets once leaving the window, entering the next scheduled night, or toggling Auto Sleep off.
- **"Shake Awake" Playing Audiobooks While Paused or in Other Apps**:
  - Scoped `ShakeDetector` strictly to active playback (`Playing`) with a timer and the 30-second grace window immediately after natural sleep-timer expiry (`endTimer`).
  - Stops the accelerometer listener immediately whenever playback pauses manually, loses audio focus to another app, stops, or releases (covering both timed and `End of Chapter` timers), and only permits shake-to-resume playback during that explicit post-expiry grace window.

## [1.2.54] - 2026-11-25

### Fixed

- **Search Stuck on Loading Spinner**:
  - Fixed new (never-before-searched) queries spinning forever. The v1.2.52 search back-navigation cache switched the Store request to `cached(refresh = false)`, but the search database reader never emits `null` for unseen queries, so Store5 never started the network request. Restored `freshWithFallBackToSourceOfTruth`; instant back-navigation still comes from the in-memory recent-search cache.
- **In-App GitHub Updater Installation Hangs (Android 12 / PackageInstaller)**:
  - Check `packageManager.canRequestPackageInstalls()` up front before downloading/installing and redirect directly to Settings if `"Install unknown apps"` is not enabled.
  - Switched APK installation from deprecated `Intent.ACTION_VIEW` + `FileProvider` to Android's native `PackageInstaller.Session` API (`GitHubInstallReceiver`), abandoning stale pending sessions first and streaming directly into a system install session.
  - Kept the **"Install"** button visible on `"Download completed!"` in `AppUpdateWidgetImpl` so users can immediately trigger or retry installation using the cached verified APK without re-downloading.

## [1.2.53] - 2026-11-22

### Fixed

- **Bookmarks Disappearing on Scroll, Endless Loading & Store5 Deadlock**:
  - Fixed the bookmark bottom sheet stalling indefinitely on the loading spinner and bookmarks disappearing when scrolling or re-opening after failed/offline bookmark syncs.
  - Replaced Store5's `MutableStore` (`RealMutableStore`) in the bookmark repository with a standard read-only `Store` plus explicit `Mutex`-guarded optimistic local writes and pending-sync replay in `StoreBookmarkRepository`, eliminating `RealMutableStore.tryEagerlyResolveConflicts`'s self-deadlock on its non-reentrant `storeLock` and unsafe cancellation lock leaks.
  - Updated `bookmarkFailedCreate` and `bookmarkFailedDelete` primary keys to `(userId, libraryItemId, timeInSeconds)` (migration `11`) so multiple unsynced bookmarks per book queue reliably, filtered replay strictly to queued unsynced entries, preserved pending offline creates and suppressed pending offline deletes across full user refreshes, normalized bookmark `createdAt` epoch seconds vs. milliseconds, and hardened `BookmarksBottomSheet` against cancellation/key-state loss.

## [1.2.52] - 2026-11-20

### Added

- **Bookmarks: Delete All, Edit, Default Titles & Server-Synced Notes**:
  - Added a header **Delete all bookmarks** action with confirmation dialog (`BookmarksBottomSheet`), an **Edit** button and long-press gesture on every bookmark, automatic `"Bookmark @ <time>"` fallback titles for 1-tap creation, and optional notes encoded cleanly into the synced bookmark title (`Title\nNotes`).
- **Active Sleep Timer Time Adjustments**:
  - Added `-5m`, `-1m`, `+1m`, and `+5m` buttons directly inside the active Sleep Timer sheet card so you can extend or shorten a running timer without cancelling it.
- **Expanded Downloads Sort Modes, Long-Press Drag Reordering & Home Shelf Sync**:
  - Added **Custom Order** (500ms long-press drag-and-drop across both List and Grid views with a `"Hold and drag any book to reorder"` hint banner, lifted card highlight + haptics, and speed-controlled top/bottom edge auto-scrolling), **Currently Listening**, **Progress**, **Time Remaining**, and **Series** sort modes for Downloads, persisted across restarts and mirrored automatically on the Home screen's **Downloads** shelf.
- **Customizable Home Screen Shelf Order**:
  - Long-press any shelf heading on Home to open a compact Reorder Mode (`Reset` / `Done`) to move sections up or down.

### Fixed

- **Mobile Data Download Prompt After Switching to Wi-Fi**:
  - Re-evaluates active network transport and metered capabilities live when tapping Download instead of using a cached state from when the book screen opened.
- **Sleep Timer Reset During Skips**:
  - Ignores transient `Buffering` / `Initializing` transitions during forward/backward skips and seeks so `Reset timer on pause` only triggers on actual pauses.
- **Continue Series Slow Cold Start**:
  - Added non-destructive startup SQLite indexes, stopped blocking the initial local DB emission on background write backfills, and lowered the `getPersonalizedHome` cold-start limit from 250 to 50 with a 5-minute presenter cooldown.
- **Instant Search Back-Navigation**:
  - Restores recent search results immediately from memory cache when navigating back from a search result without re-running the 400ms loading delay or fetching from the network again.
- **Statistics Loading Failures for Non-Admin & Legacy Accounts**:
  - Switched user listening stats to prefer `/api/me/listening-stats` (with fallback), made legacy `PlaybackSession` fields nullable-safe, added empty-list and zero-last-week guards in `StatsPresenter`, and added error logging.

## [1.2.51] - 2026-11-19

### Added

- **Smart Background Refresh & Live Home Feed Updates**:
  - Added 5-minute Stale-While-Revalidate (SWR) background resume refreshing for the Home feed (`Recently Added`, `Continue Listening`, `Continue Series`, etc.) so returning after background audio playback silently catches new server additions without jarring reloads or wasted mobile data on quick app switches.
  - Hooked the Home feed into real-time Audiobookshelf WebSocket events (`ItemAdded`, `ItemsAdded`, `ItemRemoved`) with a 1.5-second debounce so newly scanned books appear automatically while Campfire is open without hammering the server during batch scans.
  - Added process-wide foreground resume tracking across all active menus (`Home`, `Library`, `Series`, `Authors`, `Collections`, `Playlists`, `Latest Episodes`, `Continue Series`, `Podcast Downloads`, `Statistics`, and `Upcoming`) so whichever menu is active automatically refreshes after returning from a 5+ minute background stale-out (including when popping back from a detail screen).

### Fixed

- **Search Keyboard Enter Behavior**:
  - Fixed tapping Enter/Search on the soft keyboard inside the search bar closing the search overlay instead of hiding the keyboard and leaving search results open.
- **Continue Series Screen Endless Loading**:
  - Fixed a SQLite foreign key constraint failure during `Continue Series` join/series backfill queries when orphaned book series metadata existed locally, which silently killed the reactive flow and left the Continue Series spinner spinning indefinitely.
- **Shake-to-Reset Sensitivity & Live Settings**:
  - Re-calibrated Shake-to-Reset using gravity-subtracted linear acceleration deltas across both upward and downward shake phases (`VeryHigh` now responds cleanly to slight movements, while `VeryLow` requires sustained firm shaking), added a 500ms cooldown to prevent double-fires, and observed sleep shake settings live so sensitivity changes apply immediately even while a timer is already running.

## [1.2.50] - 2026-11-16

### Fixed

- **Background Bluetooth Playback Self-Healing & Foreground Service Promotion (`AudioHardening` / `OP_CONTROL_AUDIO` Fix)**:
  - Fixed an issue on Android 16/17 (One UI 8) where starting or resuming playback via Bluetooth headphones while Campfire was in the background (`procState = 10`) caused audio to be muted/stopped after ~10 seconds (`mutedState: opControlAudio`) until the app UI was opened.
  - Registered the `MediaLibrarySession` immediately in `AudioPlayerService.onCreate()` (`addSession`) and added automatic session/foreground self-healing (`ensureSessionAndForeground()`) across player state transitions and media button events so `MediaNotificationManager` always promotes `AudioPlayerService` to an active Foreground Service (`procState = 4`) within the Bluetooth media button allowlist window.
  - Added synchronous handling for dedicated Bluetooth `KEYCODE_MEDIA_PLAY` (`126`) events when paused so headsets that emit separate Play/Pause AVRCP commands (such as Shokz OpenRun Pro 2) resume and promote the service immediately without altering any multi-press, skip, chapter, or bookmark controls.

## [1.2.49] - 2026-11-15

### Changed

- **Redesigned Playback Speed Bottom Sheet for Precision & Comfort**:
  - Replaced the narrow inline slider layout with `-` / `+` fine-adjustment stepper buttons flanking a clickable current speed pill (`0.05x` per tap), positioned above a full-width linear `0.5x–3.0x` slider with `0.5x` and `3x` range labels.
  - Snaps slider movement cleanly to `0.05x` increments with tactile haptic feedback ticks as you scrub across steps.
  - Deferred audio speed commitment while dragging so the player speed only updates when you release your finger (while stepper taps, presets, and custom speed entries still apply immediately).

## [1.2.48] - 2026-11-13

### Added

- **1-Tap System Dialog for Unrestricted Battery (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)**:
  - Added `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` to AndroidManifest.
  - Tapping "Fix Now (1-Tap)" launches the native OS dialog allowing users to whitelist Campfire with a single tap, bypassing manual navigation into system settings.
- **Proactive Home Screen Background Playback Warning Banner**:
  - Displays a high-visibility, dismissible alert card on the Home Screen when Campfire detects battery optimization is currently set to "Optimized".
  - Explains the risk of Samsung / Android freezing playback or cutting off audio after 10 seconds when the screen is locked, providing a one-tap "Fix Now" action and a "Dismiss" option.
- **In-App Manual Configuration Guidance Dialog**:
  - Added a step-by-step visual guidance dialog in Playback Settings clearly explaining the two actions needed in system settings: 1. Tap Battery (highlighted) -> 2. Select Unrestricted.
  - Automatically deep-links to App Info with `:settings:fragment_args_key = "battery"` to scroll to and highlight the Battery preference on supported Android versions.

### Fixed

- **Immediate Real-Time Battery Whitelist UI Transition**:
  - Fixed an issue where granting unrestricted battery usage via the 1-tap system dialog ("Stop optimising battery usage? [Allow]") left the red warning card on screen until navigating away and back.
  - Implemented real-time polling upon dialog launch, `Application.ActivityLifecycleCallbacks` resume hooks, and system whitelist change broadcast listening (`android.os.action.POWER_SAVE_WHITELIST_CHANGED`) so the screen dynamically transitions from the red warning card to the black "Unrestricted" status item the moment "Allow" / "OK" is tapped.

## [1.2.47] - 2026-11-13

### Fixed

- **Immediate Synchronous Bluetooth/Headset Playback Resumption**:
  - Resolved an issue on Android 12+ (API 31+) where unpausing playback via Bluetooth headphones while the phone was locked resulted in playback pausing again after ~10 seconds.
  - Bypassed the 350ms multi-click delay when playback is paused, ensuring `handleHeadsetPlayPause()` and `player.play()` execute immediately and synchronously on `ACTION_UP`.
  - Guarantees `startForeground()` runs inside the active `MediaButtonReceiver` broadcast transaction window, preventing `ForegroundServiceStartNotAllowedException` and protecting background playback from Samsung One UI / Android Freecess suspension and audio cutoff.

### Added

- **Battery Optimization & Background Playback Setting**:
  - Added a dedicated "Battery Optimization" setting in Playback Settings with real-time status detection (`isIgnoringBatteryOptimizations`).
  - Added one-tap "Configure / Settings" button directing users straight to system app details so they can set Campfire's battery usage to "Unrestricted", preventing the OS from sleeping or throttling background network sockets and audio services.
  - Added helpful guidance tip in Headset & Remote Controls settings.

## [1.2.46] - 2026-11-09

### Fixed

- **Active Book In-Progress Suppression & Strict Parity for Continue Series**:
  - Excluded any series containing an active book in progress from the dedicated Continue Series screen and SQLite query (`selectContinueSeries`), perfectly matching Audiobookshelf server behavior.
  - Expanded active book detection in both SQL and Kotlin layers to evaluate both `currentTime > 0` and `progress > 0` (preventing unrounded small playback positions from bypassing suppression).
  - Enforced active book exclusion across both junction links (`seriesBookJoin`) and direct media series metadata (`media.metadata_series_id`), preventing active books arriving from Home feed shelves without full series downloads from slipping through.
  - Added self-healing `insertMissingMediaSeriesJoins` query to automatically index all local media series junctions on startup and refresh.
  - Eliminated fallback in `ContinueSeriesPresenter` that prioritized active in-progress books over unread sequels.

## [1.2.45] - 2026-11-09

### Added

- **Multi-Tier Resilient Disk/Memory Cache Fallback in CoverSizingInterceptor**:
  - When offline, in airplane mode, or in cellular black spots, cover requests that miss high-resolution buckets (such as width=1200 on Book Details or expanded Player) automatically fall back through all local cache size buckets (1600, 1200, 800, 600, 400, 300, 200, raw=1, and un-sized) with networkCachePolicy(CachePolicy.DISABLED).
  - Instantly decodes and scales up any previously cached thumbnail from disk/memory cache instead of throwing an error or displaying a blank cover.
- **Automatic High-Res Cover Art Prefetch for Offline Downloads**:
  - When downloading audiobooks or podcast episodes via AndroidOfflineDownloadManager, automatically enqueues a background prefetch for high-resolution (width=1200) and standard (width=800) cover art into Coil's disk cache.
  - Ensures full-resolution cover artwork is permanently available offline for all downloaded media.
- **Alternate Grid View for Offline Downloads Screen**:
  - Added alternate grid view layout to DownloadsUi mirroring Continue Series alternate view, powered by ElevatedContentCard, ItemImage, marquee text, file size, OfflineStatusIndicator, MediaFinishedIndicator checkmarks, and MediaProgressBar overlays.
  - Integrated with the existing Appearance setting toggle, updating its label and description to 'Continue Series & Downloads Alternate View'.
- **Dedicated Full Fetch & Pull-To-Refresh on Continue Series Screen**:
  - Added refreshContinueSeries() to SeriesRepository executing a silent background fetch querying Audiobookshelf's personalized endpoint with limit=250.
  - Added Material 3 PullToRefreshBox and CampfireLoadingIndicator to the dedicated Continue Series screen for manual refresh.
  - Automatically indexes all continue series and next-up book junctions into local SQLite off the UI thread without any screen freeze or ANR.
- **Smart Whole-Series Downloading with Unlistened Filtering**:
  - Added a dedicated 'Download series' button and 3-dot overflow menu action on the Series Detail screen.
  - Implemented a smart confirmation dialog that automatically filters out finished books and books already downloaded/active by default, queuing only unlistened books for offline listening.
  - Added an interactive 'Include completed books' toggle in the dialog that dynamically recalculates total download size and item count if re-downloading finished books is desired.
  - Gracefully alerts the user if all books in the series are already downloaded.
- **Smart Whole-Playlist Downloading with Unlistened Filtering**:
  - Overhauled the download button in the floating toolbar on the Playlist Detail screen to use smart unlistened filtering.
  - Automatically detects and filters out items already completed and items already downloaded or actively downloading.
  - Shows a smart confirmation dialog displaying the exact unlistened item count and calculated download size with dynamic recalculation when toggling 'Include completed items'.
  - Full support for downloading both audiobooks and podcast episodes within playlists.
- **Enhanced Sorting on Offline Downloads Screen**:
  - Added 'Length' (Duration) and 'Date Published' (Release Year) sorting options to the dedicated Downloads screen with full ascending/descending toggle support.
- **Automated Playlist Sorting with Custom Order Safety Prompt**:
  - Added a dedicated 'Sort playlist' action menu to the Playlist Detail top bar.
  - Supports sorting playlist items by Title (A–Z / Z–A), Author (A–Z / Z–A), Length (Shortest / Longest), Date Added (Newest / Oldest), and Release Date (Newest / Oldest).
  - Includes a clear confirmation dialog alerting users that automated sorting will reorder the playlist items and update their custom order on the server.

### Changed

- **Strict 10-Item Cap on Home Screen Carousels**:
  - Enforced a strict .take(10) cap across all Home screen horizontal shelf carousels (except Downloads) in HomePresenter, keeping the Home screen lightweight, snappy, and compact while the dedicated Continue Series screen displays all series.
  - Added optional limit: Int? = null parameter to AudioBookShelfApi.getPersonalizedHome allowing targeted client-side limit overrides.

### Fixed

- **Continue Series Parity Between Home Screen and Dedicated Screen**:
  - Fixed a join bug in SQLite selectContinueSeries where shelfJoin.entityId (storing book IDs) was compared against series.id, preventing series on the server's personalized continue-series shelf from being recognized.
  - Linked incoming books from the personalized continue-series shelf to their respective series and junction rows (seriesBookJoin) when saving the home feed in HomeSourceOfTruthFactory.
  - Added self-healing database queries (insertMissingShelfSeries & insertMissingShelfJoins) to guarantee all books on the continue-series shelf are immediately indexed and joined with their series in local SQLite.
  - Resolved premature series exclusion in ContinueSeriesPresenter where partially cached series were incorrectly marked 100% completed (completedCount >= total).

## [1.2.44] - 2026-11-06

### Added

- **Preserved Campsite & Username on Logout with One-Tap Re-Authentication**:
  - Preserves server address (URL), Campsite name, and Username upon manual logout instead of purging them into an empty state.
  - Displays a clean "Previous Accounts" card on the Welcome screen showing the campsite name and server URL.
  - Tapping the previous account card immediately pre-fills the campsite URL and username, automatically verifies server status, and focuses the password field for instant one-tap re-login.
  - Includes a dedicated "Forget campsite" ('×') button on each previous account card to allow users to permanently remove remembered campsites at will.

## [1.2.43] - 2026-11-05

### Added

- **Silent Background Auto-Healing & Transparent Re-Authentication**:
  - Securely stores login credentials using hardware-backed Android Keystore encryption (`@TokenSettings Settings`) upon successful login.
  - Automatically intercepts 401 Unauthorized / 403 Forbidden responses and expired refresh tokens in `HttpClientModule`.
  - Performs seamless re-authentication against `/login` (with `x-return-tokens: true`), updates authentication tokens transparently, and retries the failed request in the background.
  - Keeps sessions alive permanently without requiring manual user re-login or displaying "Unable to play this file" errors caused by expired tokens during streaming playback or WebSocket reconnects.
  - Automatically clears stored credentials when the user explicitly taps "Log out".

## [1.2.42] - 2026-11-04

### Fixed

- **USB-C DAC Dongle & Headset Multi-Press Controls**:
  - Unified `KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE` (emitted by USB-C to 3.5mm DAC dongles and Bluetooth inline buttons) with `KeyEvent.KEYCODE_HEADSETHOOK` inside `MediaSessionCallback.kt`.
  - Double-press, triple-press, and quadruple-press now reliably trigger their configured actions (e.g. Add Bookmark, Skip Forward/Backward) across USB-C DAC dongles instead of being intercepted by Media3's default chapter-skipping logic.
  - Hardened long-press detection against timing mismatches using `(keyEvent.eventTime - keyEvent.downTime)` to pass long presses to Google Assistant / Gemini cleanly.
  - Enhanced `RemoteControlAction.ADD_BOOKMARK` with fallback to `getCurrentSession()`, ensuring bookmarks can be added even while playback is paused or stopping.
  - Guarded forwarding players (`RemoteControlForwardingPlayer` and `ChapterWindowForwardingPlayer`) against accidental chapter-skip fallthrough on `ADD_BOOKMARK`.

## [1.2.41] - 2026-11-03

### Performance

- **Instant Playlist Loading & Network Minification**:
  - Slashed playlist library listing network payload and initial load times by requesting `?minified=1` from Audiobookshelf server, cutting transfer size by over 99.9% (from ~25 MB down to ~25 KB).
- **Eliminated Client-Side N+1 SQLite Query Storm**:
  - Eliminated over 6,000 sequential database queries on initial playlist load by adding lightweight item hydration (`hydrateLightweightById`) in `LibraryItemDao` and `SqlDelightLibraryItemDao`.
  - Capped playlist cover hydration in `PlaylistsSourceOfTruthFactory.readAll` to 8 covers per playlist (sufficient for thumbnail mosaic rendering) while preserving the total count and playlist item ordering.
  - Optimized playlist item hydration in `StorePlaylistsRepository.observePlaylistItems` to bypass unnecessary child audio file, track, and chapter queries.
  - Disabled large-payload string allocations in `PlaylistsStore::observeAllPlaylists` debug logging.

### Added

- **Deserialization Resilience**:
  - Made `LibraryItemExpanded.Book.libraryFiles` default to `emptyList()` for seamless deserialization of both minified and expanded payloads from Audiobookshelf.

## [1.2.40]

### Added

- **Direct In-Drawer Update Card Ownership & Feedback**:
  - The navigation drawer now directly holds and controls the detected `AppUpdate` state, rendering an interactive update card immediately when an update is available.
  - Tapping the update card opens the update details sheet with release notes and the "Update now" button; dismissing the card hides it cleanly with a dismiss ('×') button.
  - Immediate visual confirmation: tapping "Check for updates" displays either the update card, an up-to-date confirmation pill ("Campfire is up to date"), or an error pill, eliminating the bug where the check spun for 0.5s and then vanished into silence.
- **GitHub Pre-Release & Release Candidate (RC) Support**:
  - Changed GitHub Releases API integration to query the releases list, allowing seamless recognition of pre-releases (e.g. `v1.2.40-rc1` through `rc7`).
  - Pre-releases are automatically recognized and version-ordered (`rc1` < `rc2` < final release), enabling testing and verification of new versions without bumping public releases.
- **Persistent Disk Caching for Discovered Updates**:
  - Discovered update metadata (version code, version name, download URL, release notes) is now persisted to disk in `AppStateSettings`, allowing the update card to survive app restarts and background process terminations.

### Fixed

- **Reactive Replay Buffer for Update Notifications**:
  - Upgraded update change notifications to a buffered replay flow (`replay = 1`) so UI screens (including the Home feed) never drop update events when waking from sleep or navigating back to the app.
  - Fixed local composition invalidation in `AppUpdateWidgetImpl` so cached update states immediately render without requiring multiple manual refreshes.

### Changed

- **Decoupled Discover Shelf Refresh from App Updates**:
  - Pull-to-refresh on the Home feed and app resume silently check for app updates subject to a 1-hour background cooldown (`force = false`).
  - Refreshing the Discover shelf focuses purely on generating fresh book discovery recommendations from Audiobookshelf without triggering app update checks.
  - The navigation drawer "Check for updates" button continues to provide an immediate forced update check (`force = true`), bypassing the 1-hour cooldown.

## [1.2.39]

### Changed

- **Full-Width Stacked Layout for Headset & Remote Controls Settings**:
  - Redesigned the action selectors in the "Headset & Remote Controls" settings pane from cramped horizontal rows into clean, full-width vertical blocks with headlines and descriptions placed directly above each selector.
  - Eliminated awkward single-letter word wrapping (such as orphan "s" in "Quadruple-Press") and compressed 3–4 line descriptions into natural 1–2 line paragraphs spanning the full screen width.
  - Added subtle horizontal divider lines between setting blocks to establish clear visual boundaries, ensuring users can instantly tell which description belongs to each button.
  - Expanded selector chips into full-width Material 3 picker fields, giving long action labels (e.g. "Skip to previous chapter") ample room without truncation.

## [1.2.38]

### Changed

- **Restore 1-Hour Cooldown for Home Feed Pull-to-Refresh**:
  - Restored the 1-hour background cooldown throttle (`force = false`) on home feed pull-to-refresh gestures (`HomeUiEvent.Refresh` and `HomeUiEvent.RefreshDiscoveries`), preventing excessive GitHub API requests during frequent library refreshes.
  - The dedicated "Check for updates" navigation drawer button continues to bypass the cooldown (`force = true`), providing immediate on-demand checking whenever desired.

## [1.2.37]

### Added

- **Interactive In-Drawer App Update Card**:
  - Replaced transient, unclickable toast notifications in the navigation drawer with an expandable, interactive update card rendered directly beneath the "Check for updates" button.
  - Tapping the update card immediately opens the release notes bottom sheet with full changelogs and one-tap installation.
  - Added a dismiss ('X') button directly on the card to collapse it when desired.
- **Inline Status Feedback for Update Checks**:
  - Checking for updates now displays a clean, temporary inline status banner directly under the "Check for updates" button ("Campfire is up to date" or network error) that automatically fades away after 4 seconds.
- **Update Badge on Drawer Navigation**:
  - Added an update badge indicator to the "Check for updates" navigation item whenever an update is available.

### Changed

- **Forced Update Checks on User Pull-to-Refresh**:
  - Pulling down to refresh on the Home screen (`HomeUi`) now runs an immediate forced update check against GitHub Releases (`force = true`), bypassing the 1-hour background cooldown throttle.
- **Automatic Un-dismissal on Manual Update Checks**:
  - Manually checking for updates (either by swiping down on Home or tapping "Check for updates" in the drawer) now clears prior update dismissals, ensuring newly available releases are immediately surfaced on both the Home screen and the navigation drawer.

## [1.2.36]

### Added

- **Dedicated "Headset & Remote Controls" Settings Category**:
  - Moved remote button and gesture preferences out of the crowded Playback settings into a dedicated, organized "Headset & Remote Controls" settings pane.
  - Distinct sections for **Wired Headset (Single Button)** and **Bluetooth & Dedicated Buttons** with clear, intuitive guidance.

- **Configurable Multi-Press Actions for Single-Button Wired Headsets**:
  - Added individual action selectors for **Double-Press**, **Triple-Press**, and **Quadruple-Press** of the physical inline play button.
  - Customizable actions include: *Skip forward (time)*, *Skip backward (time)*, *Skip to next chapter*, *Skip to previous chapter*, *Add bookmark*, or *Do nothing*.
  - Instant remote bookmark creation saves a bookmark at the exact playback position with toast feedback without having to take the phone out of your pocket or unlock the screen.

- **Configurable "Next Track" & "Previous Track" Command Mapping**:
  - Independent action mapping for incoming **Next Track** and **Previous Track** commands from Bluetooth earbuds, headphones, and car steering wheel controls.
  - Supports all actions (*Skip forward*, *Skip backward*, *Skip next/previous chapter*, *Add bookmark*, *Do nothing*), decoupling Campfire's actions from headphone companion app gesture customizations.

### Fixed

- **Wired Headset Multi-Press Accumulation & Chapter Skip Hijack**:
  - Fixed a race condition in `MediaSessionCallback` where rapid multi-clicks on a single inline headset hook button did not cancel pending click timers on `ACTION_DOWN`, causing double and triple presses to misfire or execute as unwanted chapter skips.
  - Key events for wired single-button multi-presses and Bluetooth next/previous commands are now fully consumed and dispatched directly to the configured action before Media3's internal controller proxy can force chapter skipping.

## [1.2.35]

### Fixed

- **Fix App Crash on Launch from Persisted Sleep Timer (Class Initialization Order)**:
  - Fixed a critical startup crash (`NullPointerException` on `player.state.value` during `AudioPlayerService.onCreate()`) that caused the app to crash repeatedly on open if the user previously had an active sleep timer.
  - Deferred instantiation of `SleepTimerManager` in `ExoPlayerAudioPlayer` until after `state` and all player StateFlows are fully initialized.
  - Added robust exception handling around `restorePersistedTimer()` and `startTimer()` in `CoroutineSleepTimerManager` so any corrupted or unexpected timer state is safely caught and cleared rather than causing a crash loop on app launch.

## [1.2.34]

### Added

- **Multi-Trigger GitHub App Update Checking with 1-Hour Disk Cooldown**:
  - **Pull-to-Refresh Auto-Check**: Pulling down to refresh on the Home screen (or tapping the Discoveries shelf refresh) automatically checks GitHub Releases for new Campfire updates in a parallel, non-blocking background task.
  - **App Foregrounding (`onResume`) Auto-Check**: Resuming or opening Campfire automatically performs a silent background update check without interrupting playback or startup.
  - **Unified 1-Hour Disk Cooldown**: All background checks share an hourly timestamp persisted to disk (`AppStateSettings.lastAppUpdateCheckTimestamp`), preventing repeated GitHub API network queries during frequent shelf refreshes or app switching while surviving app restarts and process kills.
  - **Manual "Check for Updates" Drawer Button**: Added a dedicated action item in the main navigation drawer between "Settings" and "What's New". Tapping it bypasses the 1-hour cooldown to force an immediate GitHub check with an interactive loading spinner, provides immediate Toast feedback ("Campfire is up to date", "Update available: v...", or connection status), resets the cooldown timer, and instantly presents the update banner if a new version is found.

## [1.2.33]

### Fixed

- **Wired Headset Multi-Click & Next/Previous 30-Second Skip Interception**:
  - Fixed an issue where wired 3.5mm headsets, USB-C earphones (e.g. Samsung AKG Type-C on Galaxy Note 10), and external USB-C DAC dongles unexpectedly skipped book chapters instead of jumping forward/backward by 30 seconds.
  - Media3 routes hardware `ACTION_MEDIA_BUTTON` broadcast events from wired headsets through its internal notification controller proxy (`session.isMediaNotificationController() == true`). Removed overly restrictive `!isNotification` checks from `KEYCODE_HEADSETHOOK`, `KEYCODE_MEDIA_NEXT`, and `KEYCODE_MEDIA_PREVIOUS` handlers in `MediaSessionCallback.kt`.
  - Wired headset inline multi-clicks (double click to jump forward, triple click to jump backward) and OEM-synthesized next/previous key events now consistently obey the user's remote skip setting (`remoteNextPrevSkipsChapters`).
- **Sleep Timer Persistence Across Pauses & Background Service Lifecycle**:
  - Fixed an issue where the sleep timer was unexpectedly disabled or disappeared if playback was paused for several minutes before resuming.
  - When playback is paused in deep sleep, Android demotes and terminates idle background media services. In-memory timer countdowns were previously discarded upon service recreation.
  - `CoroutineSleepTimerManager` now persists the active timer type, total duration, and exact frozen remaining countdown to disk (`SleepSettings.activeSleepTimer`) whenever a timer is set, paused, or resumed, and cleanly restores it on service restart.

## [1.2.32]

### Fixed

- **Android Auto Single-File Chaptered Book Title Restoration**:
  - Fixed an issue where single-file audiobooks with embedded chapters (e.g. Audible M4B/MP3s) displayed the author name on Line 2 (e.g. `029 - Dennis E. Taylor`) instead of the book title (`029 - The Singularity Trap`).
  - `ChapterWindowForwardingPlayer` now resolves the true book title and author name directly from the active `Session` and library metadata via the `Host` interface rather than deriving them from platform media item slots.
  - Restored clean domain semantics in `MediaItem.Metadata` across `commonMain` while cleanly handling platform slot mapping in `asPlatformMediaItem` (`androidMain`).
  - Updated `updatePlaylistMetadata()` to retrieve the raw chapter title from `chapterTimeline` so dynamic updates on minute boundaries preserve the chapter and book title.
  - Added defensive deduplication to `formatChapterWithBookTitle()` so chapter titles already containing the book title are never redundantly repeated.

## [1.2.31]

### Added

- **Android Auto & System Notification Dual Progress Layout**:
  - Reorganized Android Auto and system media notification metadata hierarchy:
    - **Line 1 (Headline, Bold)**: Dual listening progress (e.g. 4h 15m played • 3h 45m left, speed-adjusted).
    - **Line 2 (Regular Font)**: Chapter and book title (e.g. Chapter 4 - The Way of Kings).
    - **Line 3 (Full-Screen)**: Author name (e.g. Brandon Sanderson).
  - Guarantees 100% visibility of listening progress and chapter/book context across all Android Auto screen modes (including split-screen Coolwalk navigation alongside Google Maps) and the Android lock screen notification.

## [1.2.30]

### Added

- **Google Assistant & Gemini Hands-Free Voice Controls**:
  - Registered Android App Actions capabilities (`shortcuts.xml`) for `PLAY_MEDIA`, `RESUME_MEDIA`, `PAUSE_MEDIA`, and `STOP_MEDIA`.
  - Added intent-filter for `android.media.action.MEDIA_PLAY_FROM_SEARCH` across `MainActivity` and `AudioPlayerService`.
  - Enables hands-free voice commands via *"Hey Google"* or long-pressing the power button to launch Gemini (e.g. *"Play Campfire"*, *"Pause"*, *"Next chapter"*, *"Rewind 30 seconds"*, *"Resume my audiobook"*).
  - Enhanced `MediaSessionCallback` to resolve voice search queries against the media tree and seamlessly resume active playback sessions.

### Changed

- **Enlarged Whole-Book Elapsed & Remaining Readouts (`BookTimeProgressIndicator.kt`)**:
  - Increased font size by 20% from 11sp (`labelSmall`) to 13.2sp (and 14sp when speed-accelerated) with 18sp line height for enhanced readability without disturbing the expanded player layout.

## [1.2.29]

### Added

- **Player Book Time Dual Readout (`BookTimeProgressIndicator.kt`)**:
  - Shows elapsed listening time on the far left (e.g., `1h 45m`) and remaining duration on the far right (e.g., `7h 3m 58s left`) across the full width of the whole-book progress indicator.
  - Automatically accounts for speed-adjusted countdown when playback speed is accelerated.

### Fixed

- **Action Row Button Alignment & Sizing (`PlaybackSpeedAction.kt`, `RunningTimerAction.kt`)**:
  - Replaced fixed-width box constraints with standard `IconButton` integration to guarantee uniform vertical alignment and centering across all player tools.
  - Formatted playback speed indicator (`1.25x`) and End-of-Chapter countdown to bold `16.sp` on a single line, eliminating text wrapping, container clipping, and vertical displacement.

## [1.2.28]

### Added

- **Wired Headset & Earbud Multi-Click Controls (`MediaSessionCallback.kt`)**:
  - Implemented a dedicated multi-tap detector for `KEYCODE_HEADSETHOOK` on 3.5mm wired headsets and USB-C audio adapters.
  - Full single, double, and triple-click recognition:
    - **Single Click**: Toggles Play/Pause (with cold-start session resumption support).
    - **Double Click**: Skips forward (time-seek or chapter skip depending on user settings).
    - **Triple Click**: Skips backward (time-seek or chapter skip depending on user settings).
  - Eliminates the AndroidX Media3 bug where triple-click was prematurely dispatched as a double-click forward skip.
  - Automatically preserves long-press gestures for Google Assistant.

### Fixed

- **Navigation Drawer "What's New" Typo (`ui_drawer_strings.xml`, `audioplayer_ui_strings.xml`)**:
  - Removed unnecessary backslash escape sequences in Compose Multiplatform string resources that caused the menu item to literally render as `"What\'s New"`.

## [1.2.27]

### Added

- **Granular Skip Forward & Backward Duration Sliders (`PlaybackPane.kt`)**:
  - Replaced the rigid 3-value tap-to-cycle skip settings (`5s / 10s / 30s`) in Playback Settings with interactive `DurationSliderSetting` sliders for both Forward and Backward skip times.
  - Granular 5-second steps spanning from 5s to 60s (`5s, 10s, 15s, 20s, 25s, 30s, 35s, 40s, 45s, 50s, 55s, 60s`) with real-time exact second readouts.
  - Seamlessly integrates with existing playback engines, notification shade, and Android Auto.
- **Dedicated 15s Skip Badges (`Forward15.kt`, `Replay15.kt`, `TimeSkipIcons.kt`)**:
  - Added dedicated `Forward15` and `Replay15` vector ImageVectors so the popular 15-second skip duration renders with clear "15" digit badges matching 5s, 10s, and 30s.

### Fixed

- **Consistent Circular Skip Arrow Icons (`Forward.kt`, `TimeSkipIcons.kt`)**:
  - Replaced the mismatched double-chevron fast-forward arrow in `Forward.kt` with a true clockwise circular arrow loop that identically mirrors `Replay.kt`.
  - All non-badged duration selections now render consistent, matching circular loop arrow icons for both rewind and forward buttons across the entire app.

## [1.2.26]

### Added

- **Voice Pitch Adjustment (`Equalizer.kt`, `ExoPlayerAudioPlayer.kt`, `EqualizerBottomSheet.kt`)**:
  - Added a dedicated "Voice Pitch" slider to the Equalizer bottom sheet with 9 discrete semitone stops (-4 to +4 semitones with "Normal" at 0).
  - Uses equal-temperament frequency calculation ($2.0^{\frac{\text{semitones}}{12.0}}$) coupled to Media3 ExoPlayer's native Sonic AudioProcessor, shifting narrator voice pitch higher or deeper in real time without altering playback speed or tempo.
  - Linked to the Equalizer master switch and preserved across speed adjustments, session starts, and per-book overrides.
  - Full backward-compatible persistence for both legacy 5-field profiles and new 6-field profiles in `EqualizerSettingsImpl.kt`.
- **Uniform Segmented Scope Selector (Global vs. This Book) (`EqualizerBottomSheet.kt`, `PlaybackSpeedBottomSheet.kt`)**:
  - Replaced the ambiguous, unlabeled trailing switch in both the Equalizer and Playback Speed bottom sheets with a prominent Material 3 `SingleChoiceSegmentedButtonRow`: `[ 🌐 All Books (Global) | 📖 This Book Only ]`.
  - Clearly distinguishes between app-wide global default settings and book-specific overrides.
  - In Equalizer, leaves only one single toggle switch on the screen: "Enable equalizer" (the master DSP power switch).

## [1.2.25]

### Added

- **Listen Again: Sort by Last Listened (`ContentSortMode.kt`, `HomePresenter.kt`, `SortModeBottomSheet.kt`, `LibraryPresenter.kt`)**:
  - Added "Last Listened" sort mode, mapping natively to Audiobookshelf's backend `progress` sort key (`mediaProgresses.updatedAt DESC`).
  - Tapping the "Listen Again" shelf header on the home screen now opens the completed books list sorted from last listened to oldest listened to, matching the exact order on the home screen shelf.
  - Keyed `rememberRetainedSaveable(screen)` in `LibraryPresenter.kt` to guarantee screen-specified sort modes and filters are adopted upon navigation.

### Fixed

- **Paging Stabilization & Card Reshuffle Removal (`LibraryUi.kt`)**:
  - Removed `Modifier.animateItem()` from library grid cards and list rows to prevent card sliding animations and micro-stutter during scrolling.
- **Non-Destructive Background Refresh (`LibraryItemRemoteMediator.kt`)**:
  - Check if Page 0 is unchanged on background refresh to avoid clearing SQLite cache and prevent invalidation churn.
  - If Page 0 changed while scrolled down, update only Page 0 instead of wiping subsequent pages from under the user, preventing sudden upward screen snaps.
- **Home Shelf Auto-Scroll on Update (`ShelfListItem.kt`)**:
  - Automatically resets horizontal scroll position to index 0 when new items arrive on "Recently Added", "Recent Series", "Continue Listening", and "Listen Again", so new books appear immediately at the start instead of being hidden off-screen to the left.
- **Multi-Device Sync False-Positive Suppression & 20s Tolerance Threshold (`PlaybackPresenter.kt`)**:
  - Implemented a 20-second significance threshold for server playback synchronization prompts (`delta.absoluteValue >= 20.seconds`), eliminating the 2–4 second flashing "Sync available" popups caused by minor timestamp rounding and network latency.
  - Added active playback echo suppression: when the player is actively playing, server progress updates lagging behind local playback (`delta < 0`) are recognized as server echoes of our own periodic syncs and suppressed. Genuine multi-device progress differences (20+ seconds ahead or behind while paused) continue to prompt as expected.
- **Blank Thumbnail Cover Art Multi-Tier Fallback (`CoverSizingInterceptor.kt`, `CoverUrls.kt`)**:
  - Added a resilient multi-tier fallback pipeline for book and podcast cover thumbnails. If the Audiobookshelf server's sized image rendering (`_200.webp` or `_400.webp`) fails with an HTTP error or zero bytes, the Coil interceptor automatically falls back to the un-sized original image URL, and if that also fails, falls back to the raw uncompressed cover endpoint (`raw=1`). Prevents books with corrupted server-side thumbnail caches from appearing blank in search, library lists, and the mini-player.
- **Live Server Sorting Preservation**:
  - Maintained live, immediate background refresh on screen entry without artificial delay windows, guaranteeing live server date-added sorting remains 100% accurate.

## [1.2.23]

### Added

- **Fast-Forward Button on Collapsed Mini-Player**:
  - Added a dedicated fast-forward button directly to the right of the rewind button on the collapsed playback bar (`[Rewind] [Fast Forward] [Play/Pause]`), using the user-configured forward skip duration.

### Changed

- **Docked Mini-Player & Floating Gap Elimination**:
  - Normalized scroll collapse fractions in `CampfireNavigationBarState` so the collapsed playback bar smoothly glides all the way down to the bottom of the screen with zero gap when the navigation bar hides.
- **Uniform Scroll-to-Hide Navigation Across All Menus**:
  - Switched "Continue Series" and "Downloads" to `adaptiveEnterAlwaysScrollBehavior` and attached them to `LocalNavigationBarState`, making the bottom navigation bar hide on scroll down and reappear on scroll up uniformly across all menus.
- **Instant Background Library Refresh & Up-to-Date Item Counts**:
  - Replaced stale 24-hour cache locks with immediate background refresh in `LibraryItemRemoteMediator`, `SeriesRemoteMediator`, `AuthorsRemoteMediatorFactory`, and `RecentEpisodesRemoteMediator`. Opening "Recently Added", "Recent Series", "Newest Authors", or the Library now displays cached items instantly (0ms) while asynchronously fetching fresh data from Audiobookshelf, updating the item count and displaying newly added books immediately.

### Fixed

- **Cut-Off Cards at List and Grid Bottoms**:
  - Added `CampfireNavigationBarWindowInsets` to `contentWindowInsets` on `ContinueSeriesUi`, `DownloadsUi`, and `SeriesUi`, ensuring the final card in the list or grid is 100% visible and not obstructed behind the bottom navigation or playback bar.
- **Blank Book Cover Art & Click-to-Retry**:
  - Fixed an unconstrained `minWidth` measurement collapse in `CoverImageSlot` that could zero out book cover dimensions, sizing with `maxWidth` clamped to `CoverImageSize`. Added error logging and click-to-retry (`painter.restart()`) on placeholder covers.

## [1.2.22]

### Added

- **Audiobookshelf Real-Time Open Listening Sessions**:
  - Downloaded books played locally on the device now attach a Direct Play server session when online, displaying real-time listening activity under "Open Listening Sessions" on the Audiobookshelf server dashboard.
- **Continue Series Downloaded Indicator**:
  - Added the offline downloaded icon to books in both list and grid cards within the "Continue Series" view, matching the home screen card indicator.

### Changed

- **Eliminated Book Details Back-Navigation Lag**:
  - Removed heavy shared-element bounds transitions on book cover and title when navigating back from Book Details to the Home screen, providing instant, hitch-free navigation.
- **Cellular Download Safeguard Fix**:
  - Reverted cellular download checks to evaluate the active default network, eliminating false-positive "Mobile Data Warning" popups when connected to home Wi-Fi.

### Fixed

- **Audiobookshelf Playback Progress & Session Close Lifecycle**:
  - Restored real-time progress and listening time reporting to the Audiobookshelf server every 15 seconds.
  - Fixed an unhandled HTTP 404 crash during database session hydration on purged/removed server items that previously aborted remote session synchronization.
  - Closed active server sessions immediately on pause, stop, book switch, and completion to prevent lingering zombie sessions on the dashboard.
- **Tolerant Chapter Metadata Validation**:
  - Added container tolerance (+2s start, +5s end) to chapter validation, eliminating false-positive "misaligned chapter metadata" warning banners on standard audiobooks with minor container padding differences.

## [1.2.21]

### Added

- **Server-Synced Audible Series Tracking & Completion Filters**:
  - Seamlessly integrates with Audiobookshelf server Audible series provider endpoints (`/api/libraries/:id/upcoming-releases`, `/api/libraries/:id/missing-books`, `/api/series/:id/provider-entries`).
  - Added Series **Completion** filters (`Has Missing Books`, `Complete`, `Has Upcoming Releases`) and sort options (`Missing Books Count`, `Upcoming Release Date`).
  - Upcoming releases screen syncs directly from Audiobookshelf server with 100% backwards compatibility and instant fallback to local 28-day scanning when connected to vanilla upstream servers.
  - Added top bar status subtitle indicator showing "Synced from server" or "Scanned on device".
- **Upcoming Releases Optimizations**:
  - Implemented 28-day freshness window and delta series scanning to reduce Audible query overhead and save battery.
- **Core Stability & Restored Features**:
  - Restored destructive action confirmations (delete downloaded episode, mark completed).
  - Restored headset and remote media button controls (single click play/pause, double click skip next, triple click skip previous).
  - Restored cellular download warnings and data safeguard dialogs.
  - Restored "What's New" entry in navigation drawer.
  - Fixed account re-authentication and session restore fallback.

## [1.2.20]

### Added

- **Ported Custom Enhancements to Upstream 1.2.1 Base**:
  - Re-architected custom extensions to native Metro DI (`dev.zacsweers.metro`) across all feature modules.
  - Dedicated **Continue Series** and **Offline Downloads** screens with full sorting and filtering.
  - Interactive shelf headings (`›`) on Home feed with fast routing to full screens.
  - In-app **GitHub Updates** (`Cobolt78/Campfire`) with live download progress in drawer and direct APK installation handoff.
  - Dynamic **Speed-Adjusted Book Countdown** on Android Auto (`MediaItemBuilder` & `ChapterWindowForwardingPlayer`).
  - Audiobookshelf-style **Bottom Progress Bars** (6dp, green/orange) across Library, Search, Author, Collection, and Series views.
  - Series book number badges (`#N`) rendered in the top-left corner before the finished checkmark (`[#1] [✓]`).
  - Modernized offline indicator to an industry-standard download tray arrow (`CampfireIcons.Rounded.Download`) tinted green (`#4CAF50`).
  - Media file size in MB displayed on Book & Podcast detail screens.
  - App version displayed on bottom row of navigation drawer.
  - Configurable action confirmations and warn-on-cellular downloads safeguards.
  - Reset sleep timer on pause setting and shake-to-reset haptic confirmation.

### Changed

- **UI & Badge Harmonization**:
  - Refined `#N` series badge to a compact rounded pill tag (`RoundedCornerShape(4.dp)`) with tight padding and snug `5.dp` corner offset to prevent obscuring book cover art.
  - Calibrated badge typography to **11sp bold** on standard cards and **10sp bold** on compact grids and list rows.
  - Arranged `#N` series badge and finished checkmark in TopStart with `#N` positioned before the checkmark (`[#1] [✓]`).
  - Book Detail series section positioned above Community Ratings & Reviews for faster navigation.
  - Adopted upstream 1.2.1 native decibel volume fading (`VolumeFadeController`).
  - Home feed Discoveries refresh bypasses server cache with millisecond timestamp parameters.

### Fixed

- **Stability & Performance**:
  - Fixed podcast libraries failing to load in Home, Shows, and Latest tabs when a podcast contains a blank or non-ISO release date (e.g. from RSS feed or OPML import).
  - Handled missing `google-services.json` gracefully on custom release builds to eliminate startup initialization crashes.
  - Throttled SQLite progress writes during active playback (15s progress, 5s session time) to eliminate background coroutine CPU pinning and battery drain.
  - Replaced N+1 series queries with batch query `selectForMultipleSeries` offloaded to `databaseRead` dispatcher, preventing UI freezes and ANRs.
  - Fixed Android Auto next/previous track controls to always skip chapters while preserving dedicated 30s jump buttons.
  - Calibrated shake-to-reset thresholds and sensor delay.
  - Widened equalizer bottom sheet label column to 90.dp to prevent word wrapping.

## [1.3.0]

### Added

- [Android, iOS] Read e-books and comics (EPUB, MOBI, AZW3, FB2 and CBZ) in a full-screen reader, or download them to read offline, with your place kept in sync with Audiobookshelf
- E-book details show the format, file size, contents, edition details and the chapter you're on, and audiobooks that come with an e-book show your reading progress alongside your listening progress
- Work offline from the navigation drawer or Connection settings, until you turn it off, for a few hours, until you're back on Wi-Fi, or whenever you're on mobile data. Campfire runs from your downloads and syncs your progress when you're back online
- Downloads has a screen of its own in the navigation, grouping audiobooks, podcasts and e-books with how much space they take up. Swipe a download away to remove it, retry one that failed, or clear finished books or a show's episodes in one go
- Downloaded books and podcasts keep their cover art offline, even after the app's cache is cleared
- Connect to servers protected by Cloudflare Access with a service token
- [Android] Add a Cloudflare Access server from a setup link or by scanning its QR code
- Edit a book's details on your server, or match it against Audible, Google Books and your server's other sources to fill them in and get a new cover, when your account is allowed to. You can also rescan or delete books and podcasts from your server
- Long-press or right-click a book in any list to play or read it, download it, mark it finished, queue it, or add it to a playlist or collection
- Change the dates you started and finished a book by tapping its progress bar
- Swipe a podcast episode right to add it to the queue, or left to delete it from your server, when your account is allowed to
- [Android, Desktop] Download podcast episodes automatically as you play or queue them, and remove them once you've finished listening
- Each podcast's cover in Shows counts the episodes you haven't finished, and Shows and Latest check for new episodes every time you open them
- Download, stop or remove an episode right from Latest
- Podcast libraries have their own sort options, matching the web app, and sort by title by default
- A book's details show its position in each series it belongs to
- The library's list layout shows what you're sorting or filtering by, such as publish year, size or time left
- [Android] App updates have their own page in Settings with what's new, and Campfire checks for updates whenever you come back to it

### Changed

- Your playback queue is kept when you close the player or switch accounts, and you can open it from Playlists to reorder or remove what's next, even when nothing is playing
- What you were listening to moves to the top of Up Next when you start something else, instead of disappearing (turn off in Playback settings)
- Finishing a book or episode keeps its playback history and records when you finished it
- [Android] Books play using less battery on phones whose audio hardware can play them directly, at any speed (turn off with Low-power playback in Playback settings)
- [Android] Playback errors say what went wrong, such as a connection, sign-in or missing file problem, with an error code to include in bug reports
- The custom theme builder has been redesigned around a live preview of Campfire's screens. Start from your own books' cover colors, fine-tune any part of the app in light and dark mode, and get a one-tap fix when something becomes hard to read
- The theme picker previews each theme with your own books, and lets you edit, duplicate or delete your themes
- Colors that mean done, synced or connecting now match your theme
- Podcast episodes your server is downloading show as a banner on Shows and Latest, replacing the podcast Queue tab
- Long titles on cards wait until you stop scrolling before they scroll

### Fixed

- The app feeling sluggish while a book is playing, and lists stuttering as you scroll
- Being signed out for no reason, most often when reopening the app after a long break
- Campfire staying offline until restarted, or taking up to ten minutes to notice your server was back, after it was briefly unreachable
- Problems when signing out or switching accounts, including a crash when signing out of your only account and requests using the previous account's sign-in
- Reopening the app after your sign-in expired starting over from the welcome screen, and a crash shortly after being asked to sign in again
- Your server sign-in and custom headers being sent to other websites when loading cover art or following a redirect
- [Desktop] Books not playing, and their cover missing from Now Playing, on servers that need custom headers
- [Android] OpenID sign-in failing on servers that need custom headers
- [Android] Books that had been streaming fine failing with "Unable to play this file" until the app's cache was cleared
- [Android] Rewinding or skipping while paused not updating the time left, or being lost if the app closed before you pressed play
- [Android] Playback history missing the play when a book starts, including when moving on to the next in the queue
- Books whose download failed or was stopped playing as though they were downloaded
- Podcast libraries not loading in Home, Shows and Latest when a podcast has a blank or hand-typed release date, as RSS and OPML imports often do
- New podcast episodes no longer showing up once Audiobookshelf rescanned an episode
- Podcast episodes in a playlist failing to play until their podcast's page was opened, being skipped when downloading the playlist, or showing another episode's download status
- Shows saying podcasts have 0 episodes in the list layout, and counting podcasts as books
- Marking a book finished or not finished, or discarding its progress, not updating its library card until the library was reloaded
- A series' missing books disappearing and reappearing while one of its books plays
- A book's chapter list jumping and folding back up when you return to it
- Series numbers like 2026.10.10 being cut short or shown out of order; they now show exactly as entered
- Sorting the library by size not sorting anything
- E-books in lists showing a length of "0s" instead of their file size
- "1 hours ago" and similar wording for a single minute, hour, day, month or year
- Series cards on Home scrolling their titles with Marquee scrolling turned off
- Short titles in the playback bar showing faded edges as if they were about to scroll
- The book you're listening to losing its checkmark, or being counted twice, when selecting books to remove from a collection
- Empty space at the bottom of some screens, such as Add Podcast, while something is playing

## [1.2.1]

### Added

- [Desktop] Install and update on macOS with Homebrew: `brew install r0adkll/tap/campfire`
- Campfire doesn't try to reach a server on your home network over mobile data, and retries less and less often while your server can't be reached (Settings → Connection)
- [Android] Download on Wi-Fi only: downloads wait for Wi-Fi and pause on mobile data (Settings → Downloads)
- Edit the custom headers sent to your server, such as a reverse-proxy or access-gateway token, in Settings → Connection without signing out; live updates now send them too
- [Android] Settings → Connection shows when Android's local network permission is blocking your home server, with a shortcut to allow it
- [Android] Your settings, custom themes and campsites come back when you reinstall or move to a new phone; pick a campsite on the login screen to sign back in
- [Android] Save your password to your password manager when you sign in, and sign back in with one tap when it's needed again (Android 14 and later)
- [Android] Stay signed in when you reinstall Campfire or move to a new phone (Google Play version; turn off in Settings → Account)
- Mark a whole series as finished, or as not finished to start it over, from the menu on the series screen
- Mark a whole playlist as finished or not finished from its ⋮ menu, and see each book's series and number in the playlist

### Changed

- Listening progress recorded while your server was unreachable uploads as soon as it can be reached again, instead of waiting for your next play or pause
- Reworked the full-screen player layout so the cover art stays as large as the screen allows, with more compact transport controls on shorter screens
- Chapters, bookmarks, speed and the other player controls now open in a panel beside the player when your phone is sideways or your foldable is half-open, instead of a bottom sheet with room for barely two rows
- Chapter and book titles too long to fit in the player now scroll, fading out at the edges, instead of being cut off (turn off with Scroll long titles in Settings → Playback)
- [Android] Sign-ins and Hardcover tokens are now encrypted with a key kept in your device's keystore, replacing the deprecated encrypted storage; you stay signed in through the update
- Each account keeps its own library sorting and layout
- [Android] Slightly faster startup when signed in
- Books on the series screen show their number in the series and release year, matching the books missing from your library

### Fixed

- [Android] Skipping back being recorded in playback history with the skip-forward amount
- [Desktop] Campfire no longer contacts Google, GitHub, or Bing to check whether you're online
- Battery drain and slow screens while your server is unreachable, such as when you're away from your home network
- The player squashing into the left of the screen when a phone is turned sideways, instead of laying out with the cover beside the controls
- Books that belong to more than one series being ordered by their number in a different series
- Marking a book you've started listening to as finished not showing it as finished until Campfire restarts
- [Android] The screen shifting up and leaving a band of empty space above the keyboard when typing with a phone turned sideways
- [Android] New skip forward and back times only taking effect after restarting the app
- Adding an account for a server you're already signed in to replacing the existing account; Campfire now asks you to sign out of it first

## [1.2.0]

### Added

- [Desktop] Now Playing on macOS shows the current chapter and cover art, and media keys, AirPods taps, and Control Center controls work
- [Desktop] Plays through a built-in audio engine, so VLC no longer needs to be installed
- [Desktop] Ton of Desktop centered UI improvements
- [Desktop] Send playback to a specific audio output device instead of always following the system default (macOS and Windows)
- [Desktop] Resizable and compact mini-player that stays always on-top
- [Android] Foldable phones opened halfway on a table split the screen while something is playing: the app above the hinge, the full player below it
- Pull down on the Home, Playlists and Collections screens to refresh them

### Changed

- [Desktop] Window can no longer be resized below a phone-sized layout
- [Desktop] Playback bar is shorter and shows progress through the whole book, with chapter and bookmark markers you can hover and click
- [Desktop] Playback bar docks along the bottom of any tablet-width or wider window instead of only ultra-wide ones
- [Android, Desktop] Search results on tablet and desktop layouts close once you pick one
- [Desktop] Built-in themes render on neutral cool-grey surfaces with a bolder version of the theme's colour as the accent, instead of tinting every surface
- Download options now respect server-side permission for the user
- Improved Pull-to-refresh indicator and animation

### Fixed

- Titles removed from the server lingering in the app, including their downloads, or showing up twice after being re-added
- [Desktop] App freezing while opening a chapter, bookmark, or track, and while starting playback
- Expanded search results on wide layouts spilling past the search bar's edge instead of lining up under it
- Navigation drawer always highlighting Home instead of the section being viewed
- Item detail showing a stray download button while the item is playing or already downloading, and a mismatched play button shape while a download is in progress
- Cover art on the playing screen flickering and reloading while dragging the player up or down
- Book covers flashing a loading spinner when opening an item from home, a library, or a series
- [Android] Cast device picker opening away from button in foldable/tablet layouts
- [Android] App crashing when a Cast device appears on the network
- App crashing when a request finishes after logging out or while signing in
- [Android] Briefly going silent between chapters of single-file audiobooks encoded with xHE-AAC
- Sleep timer's Time and End of Chapter buttons having mismatched sizes when a label wraps onto two lines

### Other Notes & Contributions

- [Android] Beta builds are published to Firebase App Distribution again with every release, reaching testers without waiting on Google Play review

## [1.1.0]

### Added

- Playback settings for how often listening progress syncs to the server, with separate intervals for Wi-Fi and mobile data
- HLS streaming on Android, with a Streaming method setting (Auto, Direct play, or Prefer HLS) for smoother seeking in large single-file audiobooks
- Playback speed improvements: a per-book speed that doesn't change the global speed, and customizable quick speed options (0.5x to 3x) in Settings → Playback
- Sound equalizer on the playing screen (Android and desktop) with presets, 10-band adjustment, loudness and bass boost, and per-book profiles
- Ratings & Reviews on the book detail page from Audible and Open Library, or from a linked Hardcover account, with a source switcher per book and a Book Info page in Settings to manage sources
- Upcoming page and home shelf with a release timeline of announced books from your series, and series pages now show released books missing from your library, both checked against Audible
- Statistics page: a daily listening heatmap for the past year, plus an Activity section with listening streaks, finished counts, and daily averages
- Sleep timer fade-out duration can be set in Settings → Sleep (off to one minute), and the fade now follows a smoother logarithmic curve

### Changed

- Automatic rewind can now be set anywhere from 0s to 2m, and the ignore-pauses window now goes up to 30s
- Refreshed icons throughout the app with the updated Material Symbols style
- Statistics load instantly from a short-lived cache, with a refresh button in the top bar for the latest numbers

### Fixed

- Chromecast: audiobooks now play, devices appear reliably (including after rotating the screen), the end-of-chapter sleep timer stops at chapter boundaries, and playback no longer stops after about an hour on Audiobookshelf 2.22.0 or newer
- Listening progress and finished indicators missing from book cards on series, author, collection, and search screens
- Android Auto and the media notification now show the book title with the chapter instead of only the chapter and author
- Recent listening bar chart on the Statistics page scaling against all-time highs instead of the days shown
- Playback timing and progress showing blank after reopening the app until playback started
- App widgets breaking due to large image size
- Sleep timer countdown scrim not covering the whole cover art on the playing screen

### Other Notes & Contributions

- The cast device list offers to request local network access on Android 17+ when it may be needed to find devices

## [1.0.5]

### Other Notes & Contributions

- FOSS (F-Droid) builds are now byte-for-byte reproducible

## [1.0.4]

### Fixed

- What's New screen could occasionally ship without its changelog content

### Other Notes & Contributions

- Made the FOSS (F-Droid) build reproducible while keeping the baseline profile for startup performance

## [1.0.3]

### Fixed

- Mini player cover art no longer stays blank while a book is playing

### Other Notes & Contributions

- Releases now publish to Google Play automatically: release candidates to open testing, final versions as a staged production rollout

- `scripts/release` is now a guided interactive flow that keeps Gradle output in a log file and helps resolve blockers such as an over-limit store changelog

## [1.0.2]

### Added

- Tap the speed value in the playback speed sheet to type an exact playback speed

### Changed

- Cover art is now requested at the size it is displayed, so full-screen player and detail artwork is sharp instead of upscaled

### Fixed

- App freezing on the search empty state when system animations are disabled (e.g. the "Remove animations" accessibility setting)
- Series with decimal sequence numbers (1.1, 1.2, …) now sort in the correct order instead of jumping to the end
- Covers updated on the server now refresh in the app instead of showing the old image until the cache expires
- Download and file sizes showing two decimal places (e.g. 1.00 MB) instead of one

### Other Notes & Contributions

- Added `scripts/release` to cut releases in one step; the Release workflow now bumps `campfire.version` automatically after a release
- Alpha build release notes now describe the PR that produced the build instead of the cumulative Unreleased changelog
- Baseline profiles are generated once per release (on emulator.wtf in CI, or locally via `scripts/release`) instead of once per flavor on a hosted-runner emulator

## [1.0.1]

### Fixed

- Crash when the server is unreachable or an item was deleted while opening Settings or resuming playback
- Crash when resuming downloads on app launch on some Android 12+ devices
- Crash when opening Android Auto settings on devices without Android Auto installed
- Playback resumption from Bluetooth / media buttons killing the app when the server is offline
- Playback speeds between x.01 and x.09 displaying incorrectly (e.g. 1.03x showing as 1.3x)

### Other Notes & Contributions

- Fixed the Google Play release bundle build failing on a lint check

## [1.0.0]

### Added

- Google Play builds can now update the app in-place when a new version is available on the Play Store

### Changed

- The bluetooth next/previous settings default is now to fast-forward / rewind

### Fixed

- Books belonging to multiple series now show all of their series on the book detail screen
- App freezing completely when connecting to Android Auto
- Logging in with an account that has no library access now explains the problem instead of incorrectly reporting bad credentials

### Other Notes & Contributions

- The on-device AI theme builder is now an optional component, laying the groundwork for fully FOSS builds for F-Droid
- Added a new FOSS build variant with no Google or analytics components, in preparation for F-Droid and IzzyOnDroid distribution
- Google Cast support is now an optional component excluded from the FOSS build variant
- Release version numbers are now derived from the release tag so builds are reproducible
- Refreshed the in-app open source license list, which now accurately reflects each build variant's dependencies

## [1.0.0-rc3]

### Fixed

- Crash when the server sends large or malformed realtime sync updates, such as progress updates for accounts with a long listening history

## [1.0.0-rc2]

### Fixed

- Crash on app launch when opening the app while logged out or when your account needs to be re-authenticated

## [1.0.0-rc1]

### Added

- List/grid display toggle for the Series, Collections, and Playlists screens
- Optional overall book progress indicator with time remaining in the player, toggleable in Playback settings
- Setting to disable the wavy playback seek bar animation
- Quick-insert bar above the keyboard when typing the server address at login, with one-tap snippets for https://, http://, local network prefixes, and the default Audiobookshelf port
- Server addresses no longer require typing http(s):// — the login screen detects the right scheme automatically and fills it in
- eBook-only library items now show a format badge on their covers and their play, download, and queue actions are disabled since reading eBooks isn't supported yet
- Android Auto tabs now adapt to the active library: podcast libraries get a Shows tab for browsing every podcast and its episodes, hide the book-only Series, Authors, and Collections tabs, and the tab list refreshes live when switching libraries or changing Android Auto settings

### Changed

- Collection, series, and playlist cards now show an item-count badge in the corner of the cover
- Server addresses are now redacted from diagnostic logs and crash reports to better protect your privacy
- The tent picker on the login screen now offers the app's default themes, previews your choice live, and applies it as your app theme after signing in

### Deprecated

### Removed

- The per-server tent color: the tent picker in Account settings is gone and campsite icons now share one look — theming is handled entirely by the theme picker

### Fixed

- Offline playback of downloaded audiobooks failing when the server is unreachable
- Crash when the server sends a real-time library update containing unusual line-break characters (seen with some podcast descriptions)
- Crash on launch when more than one account on the device had listening progress for the same book
- Server addresses that resolve to a local IP through custom DNS being rejected on Android 16+ (the local network permission is now requested for them)
- Campfire logo flame flickering during the Welcome to Login screen transition
- Real-time sync socket not connecting after logging in until the app was restarted
- Podcasts in Android Auto can now be browsed into their episode list, and episode entries show the episode's title, artwork, and duration and play the correct episode instead of failing to start
- Android Auto category tabs hanging indefinitely instead of showing an empty list when the library has no playlists, series, authors, or downloads
- Android Auto browse and search lists now respect the head unit's requested page size instead of returning every item at once, fixing truncated lists in large libraries

### Other Notes & Contributions

## [0.13.1-beta]

### Added

- Auto-rewind configurable durations after paused

### Fixed

- Missing runtime permission on Android 17 when connecting to local network addresses

## [0.13.0-beta]

### Added

- **Podcasts**
  - Add new podcasts
  - Find and add new episodes
  - Server download queue
  - Latest episodes screen
- **Socket Connection**
  - Now supports the socket.io connection to the server
  - Near-immediate syncing of item, series, playlists, collection, author changes from the server or other devices
  - Improved progress syncing
  - Live podcast episode download queue / notifications
- New AI theme generator using local-only Gemini Nano via Halogen

### Changed

- Change the theme mode or open the theme picker directly from the Drawer

### Fixed

- Phone Landscape now has a friendlier UI/UX

## [0.12.0-beta]

### Added

- Playback History
- Multi-device progress synchronization
- Setting to disable marquee scrolling on library item cards
- Android Auto settings pane: toggle, reorder, and choose list/grid layout per top-level category
- 37 new theme icons (camping/nature/travel) selectable when building a custom theme

### Changed

- Already listened to chapters on items in-progress are collapsed by default
- Overhauled playback homescreen widget UI
- Theme color extraction from cover art now waits for a brief impression before dispatching, avoiding wasted work when scrolling past items
- Time remaining on collapsed bar + item detail now reflect the current playback speed of a session
- Improved home feed scrolling with mixed scrolling orientations

### Fixed

- Cast / Output device list not always showing available / current device(s)
- Fixed media progress not syncing during playback
- Fixed playback sessions dying due to token expiration
- Device information reported as 'Unknown' for sessions on the server
- Cover art not always rendering in Android Auto

### Other Notes & Contributions

## [0.11.0-beta]

### Added

- What's New / Changelog screen and widget
- Playback Queue
- Playlists
- Setting to switch next/prev actions from remotes (i.e. Bluetooth) to fast forward / rewind
- Support the [playback resumption][media3-playback-resumption] API

### Changed

- Revamped the sleep timer bottom sheet UI in the player view
- Warnings when an item has misaligned chapter information that needs to be corrected on the server
- Rewind action will jump to previous chapter with the rewind duration from the end instead of just to the start of the item
- Default playback speed options changed to 1x, 1.1x, 1.25x, 1.5x, 2x. Slider range remains 0.5x to 2x.

### Fixed

- Bottom navigation bar now transitions smoothly between shared screen transitions
- Series on the item detail page not appearing until loading them in the series screen
- App crashing on system reboot due to offline download resumption
- Mark Finished / Discard Progress would pause playback of current item
- Playback issues when chapter information is mis-aligned with the audio tracks
- Bluetooth metadata not showing the title of the book

## [0.10.0-beta] - 2026-02-01

### Added

- Paging Support! Library items, series, and authors are all now paginated for large library support
- Item progress now displays in contexts other than the Home feed

### Changed

- "Play/Continue listening" button on item details is now disabled if it is the current play session

### Fixed

- Crash when opening series detail page
- Death loop when using multiple accounts and all refresh tokens expire
- Collection book ordering not being consistent with web/server
- Fast Forward / Rewind not working on Android Auto
- Collections not being editable if you were a "root" user
- Playback view now maintains expansion state on configuration changes

## [0.9.0-beta] - 2026-01-19

### Added

- OIDC Authentication
- Offline downloads accessible from side drawer
- Denser grid option for the Library screen

### Changed

- Switched underlying authentication to use bearer auth for improved security.
- Streaming / Image requests now use HTTP headers for authorization.
- Moved palette picker on item detail from cover image to top bar
- Improved navigation shared element animations

### Fixed

- Analytics consent screen no longer re-appears after accepting it
- Predictive back navigation causing screens to infinitely load
- Analytics consent screen re-appearing after accepting it
- Search overlay popping up when adding bookmarks
- Bug where home feed would be empty when using multiple accounts/libraries
- Library filter(s) now persist between screens and configuration changes

## [0.8.0-beta] - 2025-12-16

### Added

- New dynamic content theming based on an item's thumbnail.
- Ability to change the seed color for per-item theming
- Settings to enable/disable dynamic content based theming

### Changed

- Material 3 Expressive UI overhaul
- Rewrote item detail screen for performance
- Item detail screen UI polishing.
- Moved 'tent' choice/theming to 'Appearance' settings tab
- Moved 'Collections' to the left-drawer from bottom nav bar
- Editing collections now only shows for server admins

### Removed

- Top bar library switcher. This is now located only in the left-hand drawer.

### Fixed

- Incorrect stat % trend rendering when negative from the previous week
- Series not always appearing on item details.
- Inconsistent series book ordering
- Series disk cache getting deleted when leaving series screen
- Crash due to null 'duration' value in MediaProgress
- Crash due to float 'time' in Bookmark responses
- Crash due to missing or misaligned chapters during playback / ui
- Crash due to no user stat information
- Home feed not syncing / displaying correctly

## [0.7.2-beta] - 2025-11-06

### Fixed

- Fixed metadata parsing bug causing some items and collections to not load in the UI

## [0.7.1-beta] - 2025-11-06

### Fixed

- Gracefully handle Cast/PlayService integrations on devices that don't have Google/Play Services

## [0.7.0-beta] - 2025-11-06

### Added

- Support for Google Cast
- Manage offline downloads in settings screen

### Changed

- Refactored how the Home screen observes its data
- Release notes display in in-app update card
- In-app update now shows progress
- "Mark as (Not) Finished" is always visible

### Fixed

- Opening/Closing foldables no properly manages detail screens.
- Screen jank when app widget is present and playing a book
- How the homescreen loads its data leading to blank / flickering items

## [0.6.2-beta] - 2025-10-31

### Fixed

- Fixed model parsing in Home feed and collection views
- Fixed crashing when pressing system back button

## [0.6.1-beta] - 2025-10-30

### Fixed

- Fixed issue with how data was being parsed on the home feed

## [0.6.0-beta] - 2025-10-30

### Added

- Usage analytics via MixPanel (Android Only)
- Reporting consent screen to opt-out of developer and usage reporting
- More debugging to help diagnose infinite loading screens

### Changed

- Disabled Firebase in debug builds
- Capitalize "Chapter" in all "End of Chapter" text

### Fixed

- Improved UI performance during playback
- Playback speed now displays down to the hundredth place
- Improved sleep timer display of long chapters
- Chapter time in the playback UI scales with playback speed
- Series books are now more consistently sorted in the correct order
- Issue where Play/Pause would become disabled when session is loaded
- In-app updating via Firebase App Distribution for beta and alpha builds

### Other Notes & Contributions

- Reached database stability. From this release onwards re-installs won't be required.

## [0.5.0-alpha] - 2025-10-12

### Added

- Library item filtering
- Save playback speed across listening sessions
- Toggle between time in book and chapter length in Now Playing chapter list
- Item detail author/narrator now clickable
- Shared animation transitions throughout entire app
- Current library picker added to drawer screen

### Changed

- Item Detail UI Adjusted to be more streamlined for downloads
- Improved empty and default states in Author UI
- Author placeholder image is now gender neutral

### Fixed

- Navigating from search for Narrators, Genres, and Tags now works
- Logging out & Changing accounts
- Status bar now respects app theme

## [0.4.0-alpha] - 2025-07-07

### Added

- Android Auto Support
- Toggle on item detail to switch between time in book, and chapter length

### Changed

- When playback speed is not 1x, display the actual speed in the actions bar
- Dynamic timer icon when timer is enabled in playback UI
- Time remaining in the playback UI now adjusts based on playback speed
- Improved the homescreen widget appearance and actions
- Widget can now expand vertically showing the list of chapters for the current item.

### Fixed

- HTML is now rendered properly on the item detail page description
- Fixed sleep timer fading-to-pause when set as "End of Chapter"
- Fixed how PlayMethod not reporting offline play correctly

## [0.3.0-alpha] - 2025-07-02

### Added

- Library switcher UI for changing your selected library.
- Offline status indicators on all surfaces that show library items.
- Android home screen widget to control playback

### Fixed

- Fix issue with non-ssl traffic for self-hosted servers not behind https

## [0.2.1-alpha] - 2025-06-22

### Added

- Download confirmation dialog
- Download settings panel
- Android permissions check for download notification
-
### Fixed

- Fixed [#237](https://github.com/r0adkll/Campfire/issues/237) whens syncing media progress after login

## [0.2.0-alpha] - 2025-06-21

### Added

- Ability to add books to collections, or create new collections
- Ability to remove books from collections, and delete collections
- Offline download support for Android

### Fixed

- Loading indicators not showing on series/collections screens for initial load
- Crash on the 'Statistics' page when previous week didn't have any data

## [0.1.0-alpha] - 2025-06-15

### Added

- Initial Alpha Release.

[1.3.0]: https://github.com/r0adkll/Campfire/compare/1.2.1...1.3.0
[1.2.1]: https://github.com/r0adkll/Campfire/compare/1.2.0...1.2.1
[1.2.0]: https://github.com/r0adkll/Campfire/compare/1.1.0...1.2.0
[1.1.0]: https://github.com/r0adkll/Campfire/compare/1.0.5...1.1.0
[1.0.5]: https://github.com/r0adkll/Campfire/compare/1.0.4...1.0.5
[1.0.4]: https://github.com/r0adkll/Campfire/compare/1.0.3...1.0.4
[1.0.3]: https://github.com/r0adkll/Campfire/compare/1.0.2...1.0.3
[1.0.2]: https://github.com/r0adkll/Campfire/compare/1.0.1...1.0.2
[1.0.1]: https://github.com/r0adkll/Campfire/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/r0adkll/Campfire/compare/v1.0.0-rc3...v1.0.0
[1.0.0-rc3]: https://github.com/r0adkll/Campfire/compare/v1.0.0-rc2...v1.0.0-rc3
[1.0.0-rc2]: https://github.com/r0adkll/Campfire/compare/v1.0.0-rc1...v1.0.0-rc2
[1.0.0-rc1]: https://github.com/r0adkll/Campfire/compare/v0.13.1-beta...v1.0.0-rc1
[0.13.1-beta]: https://github.com/r0adkll/Campfire/compare/v0.12.0-beta...v0.13.1-beta
[0.13.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.12.0-beta...v0.13.0-beta
[0.12.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.11.0-beta...v0.12.0-beta
[0.11.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.10.0-beta...v0.11.0-beta
[0.10.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.9.0-beta...v0.10.0-beta
[0.9.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.8.0-beta...v0.9.0-beta
[0.8.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.7.2-beta...v0.8.0-beta
[0.7.2-beta]: https://github.com/r0adkll/Campfire/compare/v0.7.1-beta...v0.7.2-beta
[0.7.1-beta]: https://github.com/r0adkll/Campfire/compare/v0.7.0-beta...v0.7.1-beta
[0.7.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.6.2-beta...v0.7.0-beta
[0.6.2-beta]: https://github.com/r0adkll/Campfire/compare/v0.6.1-beta...v0.6.2-beta
[0.6.1-beta]: https://github.com/r0adkll/Campfire/compare/v0.6.0-alpha...v0.6.1-beta
[0.6.0-beta]: https://github.com/r0adkll/Campfire/compare/v0.5.0-alpha...v0.6.0-beta
[0.5.0-alpha]: https://github.com/r0adkll/Campfire/compare/v0.4.0-alpha...v0.5.0-alpha
[0.4.0-alpha]: https://github.com/r0adkll/Campfire/compare/v0.3.0-alpha...v0.4.0-alpha
[0.3.0-alpha]: https://github.com/r0adkll/Campfire/compare/v0.2.1-alpha...v0.3.0-alpha
[0.2.1-alpha]: https://github.com/r0adkll/Campfire/compare/v0.1.0-alpha...v0.2.1-alpha
[0.2.0-alpha]: https://github.com/r0adkll/Campfire/compare/v0.1.0-alpha...v0.2.0-alpha
[0.1.0-alpha]: https://github.com/r0adkll/Campfire/releases/tag/v0.1.0

[media3-playback-resumption]: https://developer.android.com/media/media3/session/background-playback?utm_source=android-studio-app&utm_medium=app#resumption
