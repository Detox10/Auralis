# Auralis

[![Android CI](https://github.com/Detox10/Auralis/actions/workflows/ci.yml/badge.svg)](https://github.com/Detox10/Auralis/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--36)-3DDC84.svg)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](build.gradle.kts)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](app/build.gradle.kts)

**Repository:** [https://github.com/Detox10/Auralis](https://github.com/Detox10/Auralis) • **Releases:** [Latest Release](https://github.com/Detox10/Auralis/releases) • **Issues:** [Report a Bug](https://github.com/Detox10/Auralis/issues)

**Auralis** is a native Android music player built from the ground up in **Kotlin**, **Jetpack Compose (Material 3)**, and **AndroidX Media3 (ExoPlayer)**, engineered for responsive playback, clean modular architecture, and a strict **< 200 MB** release artifact budget (~6.48 MB signed R8 release APK).

---

## Verified Features (`v1.0.0`)

- **Multi-Source Playback:**
  - **YouTube Streaming:** Search, discovery, and audio streaming via `NewPipeExtractor v0.26.5` isolated behind `MusicSource` with Wi-Fi / Mobile bitrate ceilings (`AudioQualitySelector`).
  - **Local Library:** Fast `MediaStore` indexing and playback that remains fully functional offline.
  - **SMB2/3 LAN Shares:** Read-only network share indexing and streaming via `SMBJ 0.13.0` (`SmbMusicSource` + `SmbDataSource`).
- **Audio Engine & DSP:**
  - **Media3 Foreground Service:** `MediaSessionService`, just-in-time `ResolvingDataSource`, persistent queue restoration, playback speed (`0.5x–2.0x`), skip silence, sleep timer, and Stats for Nerds.
  - **200 MB LRU Stream Cache:** Transient `SimpleCache` offline stream caching with storage management.
  - **5-Band Equalizer:** Hardware `Equalizer` with automatic fallback to 5-band biquad `SoftwareEqualizerAudioProcessor` (`PCM_16BIT` & `PCM_FLOAT`).
  - **Crossfade & Automix:** Dual-ExoPlayer equal-power crossfade (`0–12s`) with incoming `STATE_READY` readiness-hold, plus RMS/beat-aligned Automix.
- **Discovery, Lyrics & Personalization:**
  - **Synced Lyrics & Translation:** LRCLIB synced LRC lyrics with timestamp-preserving bilingual translation (`MyMemory` / optional `LibreTranslate`).
  - **Google OAuth 2.0 (PKCE) Sync:** Optional YouTube Liked Videos & Playlists sync (`AppAuth 0.11.1` + YouTube Data API v3) with one-tap local playlist import.
  - **Smart Playlists & Listening Stats:** Most Played, Heavy Rotation, Recently Played, and Offline Ready playlists; Listening Statistics (`7 Days`, `30 Days`, `All Time`); Search Query History.
- **Adaptive Material 3 UI:**
  - Dark & Light themes with AndroidX `Palette` dynamic artwork gradients.
  - Compact/Medium phone layouts and **840dp+ Tablet** `NavigationRail`, 2-pane master-detail `LibraryScreen`, split `SearchScreen`, and 3-pane `NowPlayingScreen`.
- **Privacy, Integrations & Updates:**
  - Encrypted scrobbling (ListenBrainz, Last.fm, Discord webhook) via **Android Keystore AES-256-GCM**.
  - Portable SAF JSON Backup/Restore (strictly excluding all credentials/secrets).
  - HTTPS GitHub Releases SemVer update checker.

---

## Architecture

```text
Compose UI (Material 3)
   │
   ▼
MainViewModel
   │
   ├──> Repositories (Room v4, DataStore, SecureCredentialStore)
   ├──> SourceRegistry ──> MusicSource (Local / YouTube / SMB)
   └──> PlayerManager ───> Media3 PlaybackService (ExoPlayer + Software EQ + Crossfade)
```

---

## Build from Source

### Prerequisites
- **JDK 17** (Temurin 17 recommended)
- **Android SDK** (`compileSdk 36`, `minSdk 26`)

### Debug Build & Tests
```bash
# Run JVM unit tests (118 tests)
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2

# Run on-device instrumentation tests (requires connected ADB device)
./gradlew :app:connectedDebugAndroidTest --no-daemon --max-workers=2

# Build debug APK
./gradlew :app:assembleDebug --no-daemon --max-workers=2
```

### Signed Release Build (R8 Minified)
Supply signing credentials via environment variables (never commit keystores or secrets):

```bash
export AURALIS_KEYSTORE_PATH="/path/to/auralis-release.jks"
export AURALIS_KEYSTORE_PASSWORD="<store_password>"
export AURALIS_KEY_ALIAS="<key_alias>"
export AURALIS_KEY_PASSWORD="<key_password>"
# Optional:
export AURALIS_GITHUB_REPO="owner/Auralis"
export AURALIS_GOOGLE_CLIENT_ID="<oauth_client_id>"

./gradlew :app:assembleRelease --no-daemon --max-workers=2
```

---

## Documentation

- [Google OAuth 2.0 Setup](docs/GOOGLE_OAUTH_SETUP.md)
- [System Architecture](docs/ARCHITECTURE.md)
- [Third-Party Sources & Licenses](docs/SOURCE_AND_LICENSES.md)
- [Security Policy](SECURITY.md)
- [Changelog](CHANGELOG.md)
- [Contributing Guide](CONTRIBUTING.md)

---

## License & Disclaimer

Auralis is licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

- **No Google Play Distribution:** Auralis is distributed exclusively as open-source software and GitHub Releases builds.
- **Third-Party Services:** YouTube streaming, LRCLIB lyrics, scrobblers, and optional Google OAuth sync rely on third-party APIs governed by their respective terms of service. Auralis does not bundle or redistribute copyrighted media files.
