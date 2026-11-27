# Auralis Feature Parity Report

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.  
> **Audit Date:** 2026-11-16 (AUR-001)

## Feature Parity Matrix

Status Definitions:
- `VERIFIED`: Tested on physical device or via automated test.
- `IMPLEMENTED`: Code exists in repository; awaiting current verification.
- `PARTIAL`: Incomplete implementation.
- `STUB`: Static UI or placeholder.
- `NOT_IMPLEMENTED`: No implementation present.
- `BLOCKED`: Blocked by external/architectural limitation.
- `UNKNOWN`: Unverified.

---

### 1. Playback & Core Media Engine

| Feature | Status | Implementation Details |
|---|:---:|---|
| Foreground MediaSessionService | `VERIFIED` | `PlaybackService.kt` running with `mediaPlayback` type |
| Background audio playback | `VERIFIED` | Verified on Motorola Edge 50 Neo (2026-10-13) |
| Transport actions (Play, Pause, Seek, Next, Prev) | `VERIFIED` | `PlayerManager.kt` & `NowPlayingScreen.kt` |
| Queue persistence & restoration | `VERIFIED` | Verified in `PersistenceRepositoryTest` & `PlaybackQueueLogicTest` |
| Queue editing (reorder, swipe-delete, clear played) | `VERIFIED` | Verified in `PlaybackQueueLogicTest` |
| Save queue as playlist | `VERIFIED` | Verified in `PersistenceRepositoryTest` |
| Repeat modes (Off, All, One) | `VERIFIED` | Verified in `SettingsRepositoryTest` & `PlaybackQueueLogicTest` |
| Shuffle mode | `VERIFIED` | Verified in `SettingsRepositoryTest` |
| Playback speed (0.5x – 2.0x) | `VERIFIED` | Verified in `SettingsRepositoryTest` |
| Skip silence | `VERIFIED` | Verified in `SettingsRepositoryTest` |
| Stats for Nerds (Bitrate, sample rate, codec) | `IMPLEMENTED` | Real-time audio format extraction from selected tracks |
| Sleep timer | `VERIFIED` | Verified in `SettingsRepositoryTest` |
| Hardware Equalizer | `PARTIAL` | `EqualizerUtil.kt`; handles OEM HAL error `-3` gracefully |
| Software Equalizer Fallback | `NOT_IMPLEMENTED` | No software DSP fallback if HAL fails |
| Crossfade between tracks | `BLOCKED` | Log placeholder; requires custom `AudioProcessor` (AUR-006) |
| Gapless playback verification | `UNKNOWN` | Requires dedicated transition testing |
| Automix / Beat matching | `NOT_IMPLEMENTED` | Planned for P2 (AUR-007) |

---

### 2. Audio Sources

| Feature | Status | Implementation Details |
|---|:---:|---|
| MusicSource abstraction | `VERIFIED` | `MusicSource.kt` interface; verified in `SourceRegistryTest` |
| SourceRegistry multi-source management | `VERIFIED` | Source routing, enable/disable toggling, health checks |
| YouTube streaming & search | `VERIFIED` | `YouTubeMusicSource.kt` using NewPipeExtractor v0.26.5 |
| YouTube discovery content | `VERIFIED` | "Discover on YouTube" carousel on Home screen |
| Local MediaStore audio playback | `VERIFIED` | `LocalMusicSource.kt` reading device audio |
| Remote failure isolation | `VERIFIED` | YouTube errors caught; verified in `SourceRegistryTest` & device |
| Source health diagnostics | `VERIFIED` | Verified in `SourceRegistryTest` with crash isolation |
| Additional sources (JioSaavn, SMB) | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings |

---

### 3. Lyrics

| Feature | Status | Implementation Details |
|---|:---:|---|
| LRCLIB provider integration | `IMPLEMENTED` | `LrcLibLyricsProvider.kt` fetching from `lrclib.net` |
| Synchronized lyrics rendering | `VERIFIED` | Regex millisecond parser & active window verified in `LyricsParsingTest` |
| Plain text lyrics fallback | `VERIFIED` | Fallback display verified in `LyricsParsingTest` |
| Lyrics translation | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings |

---

### 4. Library & Persistence

| Feature | Status | Implementation Details |
|---|:---:|---|
| Favorites CRUD & Play All | `VERIFIED` | Verified in `PersistenceRepositoryTest` |
| Playlists CRUD & Song ordering | `VERIFIED` | Verified in `PersistenceRepositoryTest` (cascade & order) |
| Listening history with play count sorting | `VERIFIED` | Verified in `PersistenceRepositoryTest` (duplicate counting) |
| Local audio browser (Songs, Albums, Artists) | `IMPLEMENTED` | 7-tab layout in `LibraryScreen.kt` |
| Cache management (size & clear) | `IMPLEMENTED` | `StorageScreen.kt` computing disk cache |
| Database backup & restore | `NOT_IMPLEMENTED` | Placeholder in settings (AUR-010) |

---

### 5. Downloads & Offline

| Feature | Status | Implementation Details |
|---|:---:|---|
| Media3 DownloadManager integration | `VERIFIED` | `AuralisDownloadService.kt` and `DownloadCacheManager.kt` |
| Downloads & Stream Cache UI | `VERIFIED` | `DownloadsScreen.kt` with cache card, active downloads, and clear controls |
| Dual-Storage Offline Strategy | `VERIFIED` | Transient 200 MB LRU stream cache with deterministic cache keys (`auralis_youtube_<id>`); permanent downloads for compliant sources (`canDownload`); verified in `OfflineDownloadStrategyTest` and device playback |
| Offline mode switch & network auto-detect | `VERIFIED` | `NetworkMonitor.kt` switches app to offline cache fallback; tested in `OfflineDownloadStrategyTest` |

---

### 6. Design System & Form Factors

| Feature | Status | Implementation Details |
|---|:---:|---|
| Dark Charcoal + Warm Amber theme | `VERIFIED` | `Color.kt` and `Theme.kt` applied |
| Bottom navigation & mini-player | `VERIFIED` | Scaffold with persistent mini-player |
| Light mode | `NOT_IMPLEMENTED` | Theme forced dark; Stitch light mode unbuilt (AUR-008) |
| Dynamic artwork palette extraction | `NOT_IMPLEMENTED` | Hardcoded gradient; Palette unbuilt (AUR-008) |
| Tablet two-pane and three-pane layouts | `NOT_IMPLEMENTED` | Stitch tablet specifications unbuilt (AUR-009) |
| Phone landscape layout | `NOT_IMPLEMENTED` | Stitch landscape specifications unbuilt (AUR-009) |

---

### 7. Integrations & Settings

| Feature | Status | Implementation Details |
|---|:---:|---|
| Audio quality ceilings (Wi-Fi/Mobile) | `PARTIAL` | Saved in DataStore, unhooked in stream selector (AUR-005) |
| Scrobbling (Last.fm, ListenBrainz) | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings (AUR-011) |
| Discord Rich Presence | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings (AUR-011) |
| Listen Together | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings (AUR-011) |
| About & Open Source Licenses screen | `STUB` | No-op action in settings (AUR-010) |
