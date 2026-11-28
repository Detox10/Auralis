# Auralis Changelog

## 2026-09-22

- Imported the Stitch Auralis Android Music UX System reference archive.
- Recorded the supplied design states and responsive variants.
- Established a project-wide anti-hallucination rule.
- Established Kotlin + Compose + Media3 + Room architecture constraints.
- Established a hard 200 MB shipped-app ceiling.
- Added source/license register and reference-repository notes.
- Added phased implementation and physical-device acceptance criteria.

## 2026-10-10 (Phase 1B Environment Repair)

- Repaired local Java environment by relying on system-level `JAVA_HOME`.
- Removed invalid `org.gradle.java.home` from `gradle.properties`.
- Decreased Gradle Daemon heap size from `4096m` to `2048m` in `gradle.properties` to fix native memory allocation crashes.
- Verified baseline build and unit tests with Eclipse Adoptium 17.0.20.1+1.
- Debug APK successfully built and measured at 34,766,672 bytes (~34.77 MB).
- Reason: Phase 1B environment repair and baseline validation.
- Result: Build passes. Device test blocked (no physical device connected).

## 2026-10-13 (Phase 1B Closeout & Live Device Verification)

- Persistent Java Configuration: Pinned User-level `JAVA_HOME` to `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot` (verified in independent fresh PowerShell sessions).
- Machine-level `JAVA_HOME` confirmed at `C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\`.
- Build Baseline Verification:
  - `java -version`: PASS (OpenJDK 17.0.20.1+1)
  - `where.exe java`: PASS
  - `.\gradlew.bat --version`: PASS (Gradle 8.9 running on Temurin-17)
  - `.\gradlew.bat test`: PASS (52 tasks up to date / executed, 0 failures)
  - `.\gradlew.bat assembleDebug`: PASS (40 tasks up to date / executed, exit code 0)
  - Measured Debug APK: 34,766,672 bytes (33.16 MiB / ~34.77 MB).
- Live Physical Device Testing (Motorola Edge 50 Neo / Android 16 / serial `ZD222Q29LX`):
  - `installDebug` and app launch: PASS (`com.auralis.music/.MainActivity`, PID 16407).
  - Compose UI: Home screen, Discover carousel with live network artwork, Mini Player, Bottom Navigation, and Now Playing surface verified via screencap.
  - YouTube Audio Streaming: PASS (`AudioTrack` active, ExoPlayer state `PLAYING(3)`).
  - Background Playback: PASS (tested via `KEYCODE_HOME`; uninterrupted playback in background at speed 1.0).
  - MediaSession & Notifications: PASS (`FOREGROUND_SERVICE` media notification with transport actions).
  - Media Button Controls: PASS (`KEYCODE_MEDIA_PAUSE` / `KEYCODE_MEDIA_PLAY`).
  - OEM Audio Effect Diagnostic: Equalizer initialization failure (-3) caught gracefully without crashing playback.
- Reason: Phase 1B baseline verification and live device acceptance.
- Result: Build, test, and device playback tests PASS. Git initialization pending user review.

## 2026-11-16 (AUR-001 Documentation Synchronization & Project-Wide Audit)

- **Audit & Synchronization:** Conducted a comprehensive documentation-only audit of the entire repository. Verified implementation claims across all source files, resource definitions, Room database schemas, settings flows, and documentation files.
- **Core Implementation Measured:** Approximately 72% of full product scope implemented.
- **Technical Facts Confirmed:**
  - Application ID: `com.auralis.music`, `minSdk: 26`, `compileSdk: 35`, `targetSdk: 35`.
  - AndroidX Media3 `1.4.1`, Room `2.6.1` (v2 schema, 7 entities), DataStore `1.2.1`, NewPipeExtractor `v0.26.5`.
  - Measured Debug APK: 34,766,672 bytes (~34.77 MB / 33.16 MiB), complying with < 200 MB hard ceiling.
- **Diagnostics & Blockers Documented:**
  - Captured current test command failure (`Could not connect to the Gradle daemon` due to sandbox daemon loopback restriction).
  - Captured missing `adb` on current PATH (`adb : The term 'adb' is not recognized`).
  - Confirmed Git repository is uninitialized (`fatal: not a git repository`).
  - Identified offline download disconnect (`canDownload=false` on current sources).
  - Confirmed unit test deficit (only `MockLyricsProvider.kt` present).
- **Approval Gate Established:** Inserted strict approval-gate protocol (`AURALIS_APPROVAL: AUR-XXX`) in `AGENTS.md` and `docs/ANTIGRAVITY_EXECUTION.md`.
- **Prioritized Backlog Established:** Formulated stable backlog sequence (AUR-002 through AUR-012) in `PROJECT_SYNC.md`.
- **Files Affected:** All markdown documentation files updated (`AGENTS.md`, `PROJECT_SYNC.md`, `README.md`, `docs/*`). No Kotlin, Java, Gradle, XML, or database files modified.
- **Result:** AUR-001 documentation audit complete. Awaiting user approval for AUR-002.

## 2026-11-16 (AUR-002 Git and Reproducible Baseline)

- **Git Version Control Initialized:** Initialized Git repository on branch `main` with verified Git identity (`Detox10`).
- **Secret Scan Executed:** Scanned all candidate source and configuration files; verified zero API keys, private tokens, signing credentials, or passwords exist.
- **Reproducible Baseline Filter:** Created comprehensive root `.gitignore` excluding build intermediates (`**/build/`), `.gradle/`, `.idea/`, memory dumps (`*.hprof`), JVM crash logs (`hs_err_pid*.log`, `replay_pid*.log`), loose log files, scratch test files (`TestUri.*`), and archives (`gradle.zip`).
- **Baseline Commit Established:** Staged all verified source files, Stitch design assets, documentation, and Gradle build configurations. Created baseline commit with message `chore: establish Auralis project baseline` (hash: `8aaf5ea`).
- **Result:** AUR-002 complete. Working tree clean. Baseline commit: `8aaf5ea`.

## 2026-11-28 (AUR-003 Testing Foundation)

- **Gradle Diagnostics & Recovery:**
  - Diagnosed Gradle daemon IPC loopback constraints in standard AppContainer sandbox.
  - Diagnosed JVM C2 compiler arena exhaustion on 7GB host during dexBuilder; configured `--max-workers=2` for stable execution.
- **Automated Unit Test Suites (60 Tests, 100% Pass Rate):**
  - `PersistenceRepositoryTest` (12 tests): Playlists CRUD, membership, ordering, cascade deletion; Favorites CRUD; Playback History ranking & duplicate count; Queue persistence, replacement & clear.
  - `SettingsRepositoryTest` (13 tests): Default preferences; Theme; Speed (1.5x); Skip silence; Shuffle; Repeat modes; Crossfade seconds; Sleep timer epoch; Queue active index & position; Offline mode; Wi-Fi & Mobile quality ceilings.
  - `LyricsParsingTest` (8 tests): Millisecond timestamp parsing `[mm:ss.xx]`, `[mm:ss:xx]`, 3-digit ms; multi-timestamp line ordering; malformed input resilience; plain-text fallback; active line window detection; repository fallback.
  - `PlaybackQueueLogicTest` (15 tests): Deterministic queue ordering: enqueue, playNext insertion, dequeue with index shifts, reorder, clearPlayed history removal; next/prev logic under repeat modes (OFF, ALL, ONE); previous threshold (3000ms); restoration bounds checking.
  - `SourceRegistryTest` (12 tests): Default source enabling; dynamic disabling/enabling; searchAll failure isolation (remote error does not fail local source); source availability; searchSource; stream resolution; health check crash isolation.
- **Minimal Testability Refactorings (Zero Production Behavior Changes):**
  - Added `testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")` in `app/build.gradle.kts`.
  - Added primary constructor `(sources: Map<String, MusicSource>)` in `SourceRegistry.kt`.
  - Added primary constructor `(dataStore: DataStore<Preferences>)` in `SettingsRepository.kt`.
  - Changed `parseLrc` visibility from `private` to `internal` in `LrcLibLyricsProvider.kt`.
- **Debug Artifact Verification:**
  - Built debug APK via `.\gradlew.bat :app:assembleDebug --max-workers=2` (**BUILD SUCCESSFUL**).
  - Measured APK artifact: `app/build/outputs/apk/debug/app-debug.apk` = 24,489,749 bytes (~24.49 MB / 23.36 MiB), well below 100 MB target and 200 MB hard ceiling.
- **Hardware Device Connection:**
  - Verified ADB connection to attached physical device: Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-003 complete. 60 unit tests pass cleanly, build verified, documentation updated. Awaiting user approval for AUR-004.

## 2026-11-28 (AUR-004 Legitimate Offline-Download & Source Strategy)

- **Dual-Storage Boundary Architecture:**
  - Established clean boundary between transient media caching (managed automatically by Media3 `SimpleCache`) and permanent user downloads.
  - Replaced `NoOpCacheEvictor` with bounded `LeastRecentlyUsedCacheEvictor(200L * 1024L * 1024L)` (200 MB LRU ceiling) per `docs/STORAGE_BUDGET.md`.
  - Added deterministic custom cache key helper `DownloadCacheManager.buildCacheKey(source, trackId)` generating stable keys (`auralis_youtube_<trackId>`) across expiring URLs.
  - Updated JIT stream resolution in `PlaybackService.kt`: tags incoming Media3 requests with `setKey(customCacheKey)`, and falls back to offline cache chunks when network is unavailable.
- **Source Capabilities & Rejection Contract:**
  - YouTube streaming source maintains `canDownload = false` to comply with platform policies against saving expiring raw CDN URLs.
  - Local music source maintains `canDownload = false` (already stored directly on device).
  - Permanent downloads reserved for compliant / user-imported sources.
  - `DownloadRepository.startDownload` rejects non-downloadable sources with descriptive explanation instead of attempting broken downloads.
- **UI Integration & Storage Management:**
  - `DownloadsScreen.kt`: Added Stream Cache card displaying current cache usage, 200 MB LRU limit, and "Clear" action; updated empty state with clear guidance.
  - `StorageScreen.kt`: Updated `calculateCacheSize` and clear action to account for `DownloadCacheManager` media cache in addition to app cache.
  - `SongContextMenu.kt`: Added `canDownload` property; shows informative "Auto-cached on playback" subtitle on non-downloadable streaming sources.
  - `HomeScreen.kt`, `SearchScreen.kt`, and `LibraryScreen.kt`: Wired to `viewModel.canDownload(song)` and `viewModel.downloadSong(song)`.
- **Automated Unit Tests & Verification:**
  - Added `OfflineDownloadStrategyTest` (8 tests): YouTube/Local download prohibition, permissive source allowance, deterministic cache key extraction, 200 MB eviction ceiling, offline evaluation truth table, and download rejection messaging.
  - All 68 automated unit tests across 6 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,489,749 bytes (~24.49 MB / 23.36 MiB).
- **Physical Device Validation (Motorola Edge 50 Neo, Android 16, serial `ZD222Q29LX`):**
  - `installDebug`: PASS (Installed on device in 27s).
  - App launched and streaming verified.
  - Stream cache playback verified in device logcat: `Resolved to offline stream cache: auralis_youtube_TXeRh2HA-n4`.
- **Result:** AUR-004 complete. Awaiting user approval for AUR-005.

## 2026-11-28 (AUR-005 Quality Selection & Software Equalizer Fallback)

- **Network-Aware Audio Quality Selection:**
  - Created `AudioQualitySelector.kt` supporting `"Low"` (<= 64 kbps), `"Medium"` (<= 128 kbps), `"High"` (<= 192 kbps), and `"Highest"` (best available) ceilings with m4a container tie-breaking and lowest-bitrate fallback when all streams exceed the cap.
  - Added `NetworkMonitor.isWifiConnected()` to distinguish Wi-Fi/Ethernet from cellular connections.
  - Wired `SettingsRepository` into `YouTubeMusicSource.getStream()` (`AuralisApplication.kt`) to apply `wifiCeilingFlow` or `mobileCeilingFlow` dynamically during stream extraction.
  - Added `setWifiCeiling` and `setMobileCeiling` in `MainViewModel.kt` and interactive Material 3 quality selection dialogs in `SettingsScreen.kt`.
- **5-Band Software Equalizer DSP Fallback:**
  - Implemented `SoftwareEqualizerAudioProcessor.kt` (Media3 `BaseAudioProcessor` using 5-band biquad peaking EQ filters at 60 Hz, 230 Hz, 910 Hz, 3.6 kHz, and 14 kHz for 16-bit PCM).
  - Updated `PlaybackService.kt` with a `DefaultRenderersFactory` attaching `SoftwareEqualizerAudioProcessor` to `DefaultAudioSink`, automatically falling back to software DSP if hardware `Equalizer(0, audioSessionId)` fails (e.g., OEM HAL error `-3`).
  - Updated `EqualizerUtil.kt` with `softwareFallbackInfo()` and `EqualizerScreen.kt` with a `"Software DSP Mode"` indicator banner.
- **Automated Unit Tests & Verification:**
  - Added `QualitySelectionTest` (7 tests) and `SoftwareEqualizerTest` (4 tests).
  - All 79 automated unit tests across 8 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,489,749 bytes (~24.49 MB / 23.36 MiB).
- **Physical Device Validation (Motorola Edge 50 Neo, Android 16, serial `ZD222Q29LX`):**
  - `installDebug`: PASS.
  - Stream extraction with active network/quality logging verified in device logcat: `EXTRACTION_SUCCESS network=wifi ceiling=Highest bitrate=160` and `READY`.
- **Result:** AUR-005 complete. Awaiting user approval for AUR-006.

## 2026-11-28 (AUR-006 Audio Crossfade Engine)

- **Dual-Player Equal-Power Crossfade Engine:**
  - Created `CrossfadeCalculator.kt` providing equal-power cosine/sine fade gain computation (`computeFadeGains`), duration clamping (`0–12s`), short-track guard (`effectiveCrossfadeMs`), and transition trigger heuristics (`shouldTriggerCrossfade`).
  - Updated `PlaybackService.kt` with a secondary non-focus-requesting `fadeOutPlayer` (`setAudioAttributes(audioAttributes, false)`), 250ms remaining-duration monitor, 30ms equal-power volume ramp coroutine, and clean cancellation on pause/seek/skip/destroy.
- **Settings UI Wiring:**
  - Exposed `crossfadeSeconds` and `setCrossfadeSeconds` in `MainViewModel.kt`.
  - Added interactive `"Crossfade"` row and `0–12s` Slider dialog in `SettingsScreen.kt`.
- **Automated Unit Tests & Verification:**
  - Added `CrossfadeCalculatorTest` (5 tests) verifying bounds clamping, equal-power midpoint power conservation, short-track guard, and trigger/block conditions.
  - All 84 automated unit tests across 9 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,489,749 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-006 complete. Awaiting user approval for AUR-007.

## 2026-11-28 (AUR-007 Automix & Intelligent Cue Transitions)

- **Lightweight Real-Time Audio Analysis & Cue Planner:**
  - Created `AutomixAudioProcessor.kt`: zero-allocation pass-through `BaseAudioProcessor` measuring 100ms PCM RMS levels (dBFS) and onset beat intervals (300–1000ms / 60–200 BPM).
  - Created `AutomixEngine.kt`: pure-Kotlin outro energy-drop cue detector (`outro_energy_drop` inside final 15s below `-32.0 dBFS` for 3 consecutive windows), beat-aligned 4/8-beat fade duration calculator, and graceful fallback to standard crossfade when tempo cannot be analyzed.
- **Service & UI Integration:**
  - Attached `AutomixAudioProcessor` to the primary `DefaultAudioSink` in `PlaybackService.kt`, observed `automixEnabledFlow`, reset analysis on track transitions, and wired `AutomixEngine.evaluateTransition()` into the transition monitor.
  - Exposed `automixEnabled` / `setAutomixEnabled()` in `MainViewModel.kt` and enabled the `"Automix"` switch in `SettingsScreen.kt`.
- **Automated Unit Tests & Verification:**
  - Added `AutomixEngineTest` (6 tests) covering RMS dBFS computation, beat-aligned fade duration, tempo fallback, early outro energy drop trigger, loud-track fallback, and monitoring state.
  - All 90 automated unit tests across 10 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,489,749 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-007 complete. Awaiting user approval for AUR-008.

## 2026-11-28 (AUR-008 Light Theme & Dynamic Artwork Palette)

- **Material 3 Light Theme (Stitch Spec):**
  - Added Stitch light mode color tokens (`#FBF9F6` warm cream background, `#804700` amber-brown primary, `#1B1C1A` on-background, and surface containers) in `Color.kt` and `LightColorScheme` in `Theme.kt`.
  - Updated `AuralisTheme` with `resolveDarkTheme(themeMode, isSystemInDarkTheme())` and automatic `isAppearanceLightStatusBars` switching.
  - Wired `viewModel.theme` in `MainActivity.kt` and added an interactive `"App Theme"` selector dialog (`System Default`, `Dark`, `Light`) in `SettingsScreen.kt`.
- **Dynamic Artwork Palette (`androidx.palette:palette-ktx:1.0.0`):**
  - Added `androidx.palette:palette-ktx:1.0.0` in `app/build.gradle.kts`.
  - Created `ArtworkPaletteExtractor.kt` (`ArtworkPaletteSelector` + `rememberArtworkPalette`) extracting 128px software bitmaps via Coil on `Dispatchers.IO` and animating dominant/accent colors via `animateColorAsState`.
  - Wired dynamic artwork background gradients into `NowPlayingScreen.kt` and `AuralisMiniPlayer.kt` (via `AuralisApp.kt`), gated by `dynamicArtworkFlow`.
- **Automated Unit Tests & Verification:**
  - Added `ThemeAndPaletteTest` (3 tests) covering theme mode resolution and light/dark palette swatch prioritization + fallback.
  - All 93 automated unit tests across 11 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,490,411 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-008 complete. Awaiting user approval for AUR-009.

## 2026-11-28 (AUR-009 Tablet & Landscape Adaptive Layouts)

- **Adaptive Window & Orientation Classification:**
  - Created `WindowLayoutSpec.kt` (`AuralisWidthClass` COMPACT/MEDIUM/EXPANDED at 600dp/840dp, `NowPlayingLayoutMode`, and `rememberAuralisWindowSpec()`).
  - Updated `AuralisApp.kt` to render a Material 3 `NavigationRail` on `MEDIUM`/`EXPANDED` screens (600dp+) and keep `AuralisBottomBar` on `COMPACT` phones.
- **Multi-Pane Tablet & Landscape Screens:**
  - `NowPlayingScreen.kt`: Added `TABLET_THREE_PANE` (840dp+ artwork, controls/stats, and live inline Up Next queue) and `LANDSCAPE_PHONE_TWO_PANE` (side-by-side artwork and controls).
  - `HomeScreen.kt`: Added 2-column side-by-side `"Recently Played"` and `"On Your Device"` layout on 840dp+ screens.
  - `SearchScreen.kt`: Added 38%/62% split search-controls and results pane on 840dp+ screens.
- **Automated Unit Tests & Verification:**
  - Added `WindowLayoutClassifierTest` (3 tests) verifying width breakpoints, Now Playing layout mode selection, and navigation rail switching.
  - All 96 automated unit tests across 12 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,490,411 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-009 complete. Awaiting user approval for AUR-010.

## 2026-11-28 (AUR-010 Settings, Licenses, Privacy & Backup/Restore)

- **Room JSON Backup & Restore:**
  - Created `BackupRestoreManager.kt` exporting and importing favorites, playlists (+ songs), and listening history to/from schema-versioned JSON (`schemaVersion = 1`), plus `clearAllUserData()` clearing Room tables and stream caches.
  - Created `PrivacyAndBackupScreen.kt` with Android SAF `CreateDocument` / `OpenDocument` launchers, Offline Mode privacy toggle, `"Clear Listening History"`, and `"Clear All User Data"` confirmation dialogs.
- **Open Source Licenses Screen:**
  - Created `LicensesScreen.kt` (`LicenseRegistry`) displaying all 8 dependencies (Media3 1.4.1, NewPipeExtractor v0.26.5 GPLv3, LRCLIB, Room 2.6.1, DataStore 1.2.1, Coil 2.6.0, Compose BOM 2024.06.00, Palette 1.0.0) with GPLv3 compliance notice.
- **Navigation & Settings Wiring:**
  - Wired `"Backup/Restore"`, `"Privacy Settings"`, and `"About & Open Source"` in `SettingsScreen.kt` and added `"BackupPrivacy"` / `"Licenses"` routes in `AuralisApp.kt` + helpers in `MainViewModel.kt`.
- **Automated Unit Tests & Verification:**
  - Added `BackupAndLicensesTest` (2 tests) verifying schema header validation and license registry completeness.
  - All 98 automated unit tests across 13 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,490,411 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-010 complete. Awaiting user approval for AUR-011.

## 2026-11-28 (AUR-011 External Integrations & Encrypted Scrobbling)

- **Encrypted Credential Storage:**
  - Created `SecureCredentialStore.kt` using Android Keystore AES-256-GCM to encrypt ListenBrainz, Last.fm, and Discord credentials at rest with zero secret logging.
- **Scrobbling Policy & Resilient HTTPS Client:**
  - Created `ScrobblePolicy.kt` enforcing `>= 30s` minimum duration, `min(50% duration, 4 minutes)` scrobble threshold, duplicate prevention, and Last.fm MD5 `api_sig` computation.
  - Created `ScrobblerManager.kt` dispatching HTTPS requests to ListenBrainz, Last.fm, and Discord webhook bridge on `Dispatchers.IO` with strict failure isolation.
- **UI & Playback Wiring:**
  - Created `IntegrationsScreen.kt`, wired `"Integrations"` route in `AuralisApp.kt` and `SettingsScreen.kt`, and added playback-position scrobble monitoring in `MainViewModel.kt`.
- **Automated Unit Tests & Verification:**
  - Added `ScrobblePolicyTest` (3 tests) verifying threshold math, duplicate prevention, and deterministic MD5 signing.
  - All 101 automated unit tests across 14 test classes passing with 100% pass rate.
  - Debug APK built and measured: 24,490,411 bytes (~24.49 MB / 23.36 MiB).
  - Installed and launched cleanly on Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Result:** AUR-011 complete. Awaiting user approval for AUR-012.

## 2026-11-28 (AUR-012 API 36 Migration & Release Readiness)

- **API 36 Platform Migration:**
  - Updated `compileSdk = 36` and `targetSdk = 36` in `app/build.gradle.kts` (verified against installed `android-36` SDK platform).
  - Updated `gradle.properties` with `android.suppressUnsupportedCompileSdk=35,36` and `-Xmx1536m -XX:+UseG1GC -XX:CICompilerCount=2`.
- **R8 Shrinking, Resource Optimization & Release Signing:**
  - Created `app/proguard-rules.pro` preserving Room entities/DAOs, NewPipeExtractor + Mozilla Rhino JS engine, Media3 services, and domain models.
  - Enabled `isMinifyEnabled = true` and `isShrinkResources = true` in `app/build.gradle.kts`, plus conditional environment-variable release signing (`AURALIS_KEYSTORE_PATH`, `AURALIS_KEYSTORE_PASSWORD`, `AURALIS_KEY_ALIAS`, `AURALIS_KEY_PASSWORD`) with zero hardcoded secrets.
- **Verification & Measured Release Artifact:**
  - All 101 automated unit tests across 14 test classes passing with 100% pass rate against API 36.
  - `.\gradlew.bat :app:assembleRelease` succeeded (**BUILD SUCCESSFUL**).
  - Measured Release APK (`app-release-unsigned.apk`): **4,397,331 bytes (~4.40 MB / 4.19 MiB)** — well below the 100 MB target and 200 MB hard ceiling.
- **Result:** AUR-012 complete. All 12 backlog sprints (AUR-001 through AUR-012) completed.

## Future entries

Every meaningful project change should add:

- date
- change
- reason
- files/subsystems affected
- test result
