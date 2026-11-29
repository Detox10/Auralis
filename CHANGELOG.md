# Changelog

All notable changes to **Auralis** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-11-30

### Added
- **Audio Engine & Playback:** AndroidX Media3 `1.4.1` `MediaSessionService`, just-in-time `ResolvingDataSource` stream resolution, 200 MB LRU `SimpleCache` offline stream cache, persistent queue restoration, playback speed (`0.5x–2.0x`), skip silence, sleep timer, and Stats for Nerds.
- **DSP & Transitions:** 5-band biquad `SoftwareEqualizerAudioProcessor` (`PCM_16BIT` and `PCM_FLOAT` with hardware HAL fallback), dual-ExoPlayer equal-power Crossfade (`0–12s`) with incoming `STATE_READY` readiness-hold, and RMS/beat-aligned Automix.
- **Music Sources:** Local `MediaStore` indexing, YouTube streaming via `NewPipeExtractor v0.26.5` with Wi-Fi / Mobile bitrate ceilings, and read-only SMB2/3 LAN shares via `SMBJ 0.13.0` (`SmbMusicSource` + `SmbDataSource`).
- **Google OAuth 2.0 & YouTube Sync:** PKCE authentication (`AppAuth 0.11.1`) syncing YouTube Liked Videos & Playlists into Room (`MIGRATION_2_3`) with one-tap local playlist import.
- **Discovery, Lyrics & Library:** Synced LRC lyrics via LRCLIB with bilingual translation (`MyMemory` / optional `LibreTranslate`), Search Query History (Room `MIGRATION_3_4`), Smart Playlists (Most Played, Heavy Rotation, Recently Played, Offline Ready), and Listening Statistics (`7 Days`, `30 Days`, `All Time`).
- **UI & Adaptive Layouts:** Material 3 Dark & Light themes with AndroidX `Palette` artwork gradients, Compact/Medium phone layouts, and Expanded `840dp+` tablet 2-pane master-detail `LibraryScreen`, split `SearchScreen`, and 3-pane `NowPlayingScreen`.
- **Integrations, Backup & Updates:** Encrypted scrobbling (ListenBrainz, Last.fm, Discord webhook), SAF JSON Backup/Restore, and GitHub Releases SemVer update checker.
- **Automated Verification:** 118 JVM unit tests across 17 suites, 7 on-device `androidTest` instrumentation tests, R8 minified signed release APK (~6.48 MB), and GitHub Actions CI/Release workflows.
