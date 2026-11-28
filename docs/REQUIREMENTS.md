# Auralis Functional Requirements

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for current implementation metrics, backlog tasks, and verification logs.

## Priority Definitions

- **P0:** Essential core experience required for daily playback stability.
- **P1:** High-value product capabilities following core stabilization.
- **P2:** Advanced audio algorithms and third-party ecosystem integrations.

---

## P0 Core Experience

| Feature Area | Requirement | Current Status | Notes & Evidence |
|---|---|---|---|
| **Navigation** | Home, Search, Library, Settings, Now Playing | `VERIFIED` | Compose Navigation with persistent mini-player; device verified |
| | Persistent mini-player when playback active | `VERIFIED` | `AuralisMiniPlayer.kt` rendered across primary tabs |
| | System back navigation & backstack handling | `VERIFIED` | Handled by Compose NavHost |
| **Local Music** | Android audio permission (`READ_MEDIA_AUDIO`) | `VERIFIED` | Declared in `AndroidManifest.xml` |
| | Scan `MediaStore` audio collection | `VERIFIED` | `LocalMusicSource.kt` queries title, artist, album, duration |
| | Local track playback & background audio | `VERIFIED` | Historical Motorola device playback PASS |
| **Search** | Search input field & instant query execution | `VERIFIED` | `SearchScreen.kt` |
| | Search history | `PARTIAL` | Playback history exists; dedicated query search history unbuilt |
| | Source filter chips (YouTube vs Local) | `IMPLEMENTED` | `SearchScreen.kt` toggles source targets |
| | Loading skeleton, empty state, honest error state | `VERIFIED` | Visual state components in `AuralisStateViews.kt` |
| **Playback** | Play, pause, seek, next, previous | `VERIFIED` | `PlayerManager.kt` & `NowPlayingScreen.kt` |
| | Queue management (add, remove, clear, reorder) | `IMPLEMENTED` | `QueueSheet.kt` with swipe-to-dismiss & reordering |
| | Shuffle mode & Repeat modes (Off, All, One) | `IMPLEMENTED` | ExoPlayer controls synced to DataStore |
| | Playback speed control (0.5x – 2.0x) | `IMPLEMENTED` | ExoPlayer speed modifier |
| | Foreground MediaSession & lock-screen controls | `VERIFIED` | Foreground notification transport actions verified |
| **Library** | Favorites tracking & "Play All" | `IMPLEMENTED` | `FavoriteDao` + `LibraryScreen.kt` Favorites tab |
| | Playlist creation, song management & deletion | `IMPLEMENTED` | `PlaylistDao` + `PlaylistComponents.kt` |
| | Listening history & "Most Played" ranking | `IMPLEMENTED` | `PlaybackHistoryDao` with play count sorting |
| | Local music library browser (Songs/Albums/Artists) | `IMPLEMENTED` | `LibraryScreen.kt` grouped views with Play All & Shuffle |
| **Now Playing** | Artwork display with fallback | `VERIFIED` | AsyncImage with vector fallback |
| | Track title, artist, album/source metadata | `VERIFIED` | Rendered on Now Playing surface |
| | Interactive seek bar with current/duration times | `VERIFIED` | Slider in `NowPlayingScreen.kt` |
| | Direct queue access & lyrics access | `VERIFIED` | Modal sheets and navigation routes |
| | Technical audio stats (*Stats for Nerds*) | `IMPLEMENTED` | Real-time codec, bitrate, sample rate, channels |
| **UX States** | Loading, loaded, empty, error, offline states | `VERIFIED` | Tested across Home, Search, and Library |

---

## P1 Follow-up Functionality

| Feature Area | Requirement | Current Status | Notes & Evidence |
|---|---|---|---|
| **Sources** | YouTube streaming adapter | `VERIFIED` | `YouTubeMusicSource.kt` (NewPipeExtractor v0.26.5) |
| | Remote source health status & diagnostics | `IMPLEMENTED` | `DiagnosticsScreen.kt` (`SourceRegistry.healthCheck()`) |
| | Additional sources (JioSaavn, SMB / Network) | `STUB` | Settings toggles labeled `CONFIGURATION_REQUIRED` |
| **Lyrics** | Synchronized lyrics provider | `IMPLEMENTED` | `LrcLibLyricsProvider.kt` with live timestamp sync |
| | Lyrics translation | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings |
| **Playback & Audio** | Sleep timer | `IMPLEMENTED` | Dialog in `NowPlayingScreen.kt` wired to `PlaybackService.kt` |
| | System / Hardware Equalizer | `VERIFIED` | `EqualizerUtil.kt` + `SoftwareEqualizerAudioProcessor.kt`; 5-band biquad DSP fallback when OEM HAL fails |
| | Skip silence | `IMPLEMENTED` | ExoPlayer skip silence enabled |
| | Audio quality ceilings (Wi-Fi vs Mobile) | `VERIFIED` | `AudioQualitySelector.kt` + `YouTubeMusicSource.kt` + `SettingsScreen.kt` dialogs |
| **Downloads / Offline** | Offline media manager UI | `IMPLEMENTED` | `DownloadsScreen.kt` with progress indicators |
| | Offline media download execution | `BLOCKED` | Both sources report `canDownload=false` (AUR-004 backlog) |
| | Forced offline mode & network auto-detection | `IMPLEMENTED` | `NetworkMonitor.kt` switches app to local mode |
| **Theme & Form Factor** | Dark Theme tokens | `VERIFIED` | Charcoal `#0C0D0F` + Warm Amber `#E89A24` |
| | Light Theme | `VERIFIED` | `LightColorScheme` in `Theme.kt` / `Color.kt` + Theme selector dialog in `SettingsScreen.kt` |
| | Dynamic artwork-driven atmosphere | `VERIFIED` | `ArtworkPaletteExtractor.kt` (`palette-ktx`) tinting `NowPlayingScreen.kt` and `AuralisMiniPlayer.kt` |
| | Tablet layouts (840dp+ 2-pane & 3-pane) | `VERIFIED` | `WindowLayoutSpec.kt` + `NavigationRail` + expanded Home, split Search, 3-pane NowPlaying |
| | Landscape phone player layout | `VERIFIED` | 2-pane landscape `NowPlayingScreen.kt` (`LANDSCAPE_PHONE_TWO_PANE`) |
| **Integrations** | Scrobbling (Last.fm, ListenBrainz) | `VERIFIED` | `ScrobblePolicy.kt` + `ScrobblerManager.kt` + `SecureCredentialStore.kt` + `IntegrationsScreen.kt` |
| | Discord Rich Presence | `IMPLEMENTED` | HTTPS webhook bridge in `IntegrationsScreen.kt` & `ScrobblerManager.kt` |
| | Storage management (cache clearing) | `IMPLEMENTED` | `StorageScreen.kt` |

---

## P2 Advanced Capabilities

| Feature | Requirement | Current Status | Notes |
|---|---|---|---|
| **Crossfade** | Gapless audio crossfade between tracks | `VERIFIED` | Dual-ExoPlayer equal-power fade (1–12s) in `PlaybackService.kt` + `CrossfadeCalculator.kt` |
| **Automix** | Beat-matched intelligent song transitions | `VERIFIED` | `AutomixAudioProcessor.kt` + `AutomixEngine.kt` (outro energy cue & beat-aligned crossfade) |
| **Listen Together** | Synchronized multi-user listening | `STUB` | Settings toggle labeled `CONFIGURATION_REQUIRED` |
| **Smart Playlists** | Dynamic rule-based playlist generation | `NOT_IMPLEMENTED` | Labeled `NOT_IMPLEMENTED` in settings |
| **Cloud Backup** | Backup and restore of user playlists/favorites | `VERIFIED` | `BackupRestoreManager.kt` + `PrivacyAndBackupScreen.kt` (SAF JSON export/import) |

---

## Non-Functional Requirements

- **Kotlin-First:** 100% Kotlin application code (`AGENTS.md`). Native C/C++ prohibited unless proven necessary.
- **Compose UI:** Declarative Material 3 UI throughout all views.
- **Thread Safety:** Zero database or network operations on Android main thread (`Dispatchers.IO` used).
- **Isolation:** Remote source extraction failure must never crash local playback.
- **Storage Constraint:** Shipped release package must remain strictly **below 200 MB** (currently measured at ~34.77 MB debug APK).
- **Security & Privacy:** No credentials or user tokens logged. Network traffic restricted to HTTPS.
