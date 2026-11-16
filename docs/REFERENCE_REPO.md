# BitChord Reference Notes & Parity Mapping

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## Purpose of Reference
The BitChord repository (`https://github.com/kushagrasinghx/BitChord`) serves as a high-level product benchmark for modern music player feature expectations. It is **not** a source code clone. Auralis uses an original Kotlin architecture, independent package namespaces (`com.auralis.music`), original Stitch UI designs, and native Compose layouts.

---

## Feature Category Parity Mapping

| BitChord Feature Category | Auralis Status | Current Implementation in Auralis | Backlog Task |
|---|---|---|---|
| YouTube Music stream & browse | `VERIFIED` | `YouTubeMusicSource.kt` (NewPipeExtractor v0.26.5) | — |
| Local music playback | `VERIFIED` | `LocalMusicSource.kt` (`MediaStore.Audio.Media`) | — |
| Background playback & notification | `VERIFIED` | `PlaybackService.kt` (MediaSessionService) | — |
| Word-synced lyrics | `IMPLEMENTED` | `LrcLibLyricsProvider.kt` & `LyricsScreen.kt` | — |
| Sleep timer | `IMPLEMENTED` | `PlaybackService.kt` + `NowPlayingScreen.kt` dialog | — |
| Hardware Equalizer integration | `PARTIAL` | `EqualizerUtil.kt` (OEM HAL -3 fallback verified) | AUR-005 |
| Stats for Nerds (Audio metrics) | `IMPLEMENTED` | `PlayerManager.kt` real-time track format stats | — |
| Skip silence | `IMPLEMENTED` | ExoPlayer `skipSilenceEnabled` wired to DataStore | — |
| Playback speed | `IMPLEMENTED` | ExoPlayer speed modifier (0.5x – 2.0x) | — |
| Offline downloads | `BLOCKED` | `DownloadsScreen.kt` exists; sources report `canDownload=false` | AUR-004 |
| Adjustable crossfade | `BLOCKED` | Log placeholder in `PlaybackService.kt` | AUR-006 |
| Beat-aware automix | `NOT_IMPLEMENTED` | Planned for P2 | AUR-007 |
| Dynamic artwork theming | `NOT_IMPLEMENTED` | Hardcoded gradient; Palette extraction unbuilt | AUR-008 |
| Light mode | `NOT_IMPLEMENTED` | Forced dark theme; Stitch light mode unbuilt | AUR-008 |
| Tablet two-pane / three-pane UI | `NOT_IMPLEMENTED` | Stitch tablet specifications unbuilt | AUR-009 |
| Account sign-in | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings | AUR-010 |
| Scrobbling (Last.fm, ListenBrainz) | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings | AUR-011 |
| Discord Rich Presence | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings | AUR-011 |
| Listen Together | `STUB` | Labeled `CONFIGURATION_REQUIRED` in settings | AUR-011 |
| Animated album canvas | `NOT_IMPLEMENTED` | Labeled `NOT_IMPLEMENTED` in settings | — |
