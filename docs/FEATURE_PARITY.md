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
| Queue persistence & restoration | `IMPLEMENTED` | Room `QueueDao` + `PlayerManager.restoreQueueFromRoom()` |
| Queue editing (reorder, swipe-delete, clear played) | `IMPLEMENTED` | `QueueSheet.kt` with SwipeToDismissBox |
| Save queue as playlist | `IMPLEMENTED` | Dialog in `QueueSheet.kt` wired to `PlaylistRepository` |
| Repeat modes (Off, All, One) | `IMPLEMENTED` | Player repeat mode synced to DataStore |
| Shuffle mode | `IMPLEMENTED` | Player shuffle mode synced to DataStore |
| Playback speed (0.5x – 2.0x) | `IMPLEMENTED` | ExoPlayer speed control |
| Skip silence | `IMPLEMENTED` | ExoPlayer `skipSilenceEnabled` wired to DataStore |
| Stats for Nerds (Bitrate, sample rate, codec) | `IMPLEMENTED` | Real-time audio format extraction from selected tracks |
| Sleep timer | `IMPLEMENTED` | Coroutine timer in `PlaybackService.kt` cancelling playback |
| Hardware Equalizer | `PARTIAL` | `EqualizerUtil.kt`; handles OEM HAL error `-3` gracefully |
| Software Equalizer Fallback | `NOT_IMPLEMENTED` | No software DSP fallback if HAL fails |
| Crossfade between tracks | `BLOCKED` | Log placeholder; requires custom `AudioProcessor` (AUR-006) |
| Gapless playback verification | `UNKNOWN` | Requires dedicated transition testing |
| Automix / Beat matching | `NOT_IMPLEMENTED` | Planned for P2 (AUR-007) |

---

### 2. Audio Sources

| Feature | Status | Implementation Details |
|---|:---:|---|
| MusicSource abstraction | `IMPLEMENTED` | `MusicSource.kt` interface isolating sources |
| SourceRegistry multi-source management | `IMPLEMENTED` | Source routing, enable/disable toggling, health checks |
| YouTube streaming & search | `VERIFIED` | `YouTubeMusicSource.kt` using NewPipeExtractor v0.26.5 |
| YouTube discovery content | `VERIFIED` | "Discover on YouTube" carousel on Home screen |
| Local MediaStore audio playback | `VERIFIED` | `LocalMusicSource.kt` reading device audio |
| Remote failure isolation | `VERIFIED` | YouTube errors caught without crashing local playback |
| Source health diagnostics | `IMPLEMENTED` | `DiagnosticsScreen.kt` queries `healthCheck()` |
| Additional sources (JioSaavn, SMB) | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings |

---

### 3. Lyrics

| Feature | Status | Implementation Details |
|---|:---:|---|
| LRCLIB provider integration | `IMPLEMENTED` | `LrcLibLyricsProvider.kt` fetching from `lrclib.net` |
| Synchronized lyrics rendering | `IMPLEMENTED` | `LyricsScreen.kt` auto-scrolling with current position |
| Plain text lyrics fallback | `IMPLEMENTED` | Fallback display when unsynced |
| Lyrics translation | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings |

---

### 4. Library & Persistence

| Feature | Status | Implementation Details |
|---|:---:|---|
| Favorites CRUD & Play All | `IMPLEMENTED` | `FavoriteDao`, `FavoriteRepository`, `LibraryScreen.kt` |
| Playlists CRUD & Song ordering | `IMPLEMENTED` | `PlaylistDao`, `PlaylistRepository`, `PlaylistComponents.kt` |
| Listening history with play count sorting | `IMPLEMENTED` | `PlaybackHistoryDao` with "Most Played" tab |
| Local audio browser (Songs, Albums, Artists) | `IMPLEMENTED` | 7-tab layout in `LibraryScreen.kt` |
| Cache management (size & clear) | `IMPLEMENTED` | `StorageScreen.kt` computing disk cache |
| Database backup & restore | `NOT_IMPLEMENTED` | Placeholder in settings (AUR-010) |

---

### 5. Downloads & Offline

| Feature | Status | Implementation Details |
|---|:---:|---|
| Media3 DownloadManager integration | `IMPLEMENTED` | `AuralisDownloadService.kt` and `DownloadCacheManager.kt` |
| Downloads manager UI | `IMPLEMENTED` | `DownloadsScreen.kt` with progress bars, retry, and delete |
| Source download enablement | `BLOCKED` | Both sources report `canDownload=false` (AUR-004) |
| Offline mode switch & network auto-detect | `IMPLEMENTED` | `NetworkMonitor.kt` triggers local-only mode |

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
