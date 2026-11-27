# Auralis Test Plan

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## Testing Protocol & Rules

1. **No Fake Completion:** A feature is not verified simply because code compiles. Core flows must be validated by automated unit tests or live physical device testing.
2. **Regression Testing:** After any bug fix or code modification, re-run unit tests and rebuild debug APK:
   ```powershell
   .\gradlew.bat test
   .\gradlew.bat assembleDebug
   ```
3. **Evidence Distinction:** Distinguish historical test runs from current environment execution results.

---

## Current Test Inventory & Verification Status (2026-11-28 / AUR-003)

### Automated Test Inventory (60 Tests, 100% Pass Rate)

| Test Class | Domain | Test Count | Status | Description |
|---|---|:---:|:---:|---|
| `PersistenceRepositoryTest` | Persistence | 12 | `VERIFIED` | Playlists CRUD, membership, ordering, cascade deletion; Favorites CRUD; Playback History ranking & duplicate count; Queue persistence, replacement & clear. |
| `SettingsRepositoryTest` | User Settings | 13 | `VERIFIED` | Default preferences; Theme; Speed (1.5x); Skip silence; Shuffle; Repeat modes; Crossfade seconds; Sleep timer epoch; Queue active index & position; Offline mode; Wi-Fi & Mobile quality ceilings. |
| `LyricsParsingTest` | Lyrics | 8 | `VERIFIED` | Millisecond timestamp parsing `[mm:ss.xx]`, `[mm:ss:xx]`, 3-digit ms; multi-timestamp line ordering; malformed input resilience; plain-text fallback; active line window detection; repository fallback. |
| `PlaybackQueueLogicTest` | Media Playback | 15 | `VERIFIED` | Deterministic queue ordering: enqueue, playNext insertion, dequeue with index shifts, reorder, clearPlayed history removal; next/prev logic under repeat modes (OFF, ALL, ONE); previous threshold (3000ms); restoration bounds checking. |
| `SourceRegistryTest` | Music Sources | 12 | `VERIFIED` | Default source enabling; dynamic disabling/enabling; searchAll failure isolation (remote error does not fail local source); source availability; searchSource; stream resolution; health check crash isolation. |

### Latest Execution Status
- `.\gradlew.bat :app:testDebugUnitTest`: **BUILD SUCCESSFUL**. 60 unit tests executed, 0 failed, 0 errors.
- `.\gradlew.bat :app:assembleDebug --max-workers=2`: **BUILD SUCCESSFUL**. Measured artifact: 24,489,749 bytes (~24.49 MB / 23.36 MiB).
- `adb devices`: Attached physical device detected: Motorola Edge 50 Neo (`ZD222Q29LX`, Android 16).
- **Verification Rule:** Code inspection alone supports `IMPLEMENTED`, not `VERIFIED`. Only direct successful test runs or physical device logs qualify as `VERIFIED`.

---

## Live Physical Device Acceptance (Motorola Edge 50 Neo, Serial `ZD222Q29LX`)

| Test Case | Execution Result | Evidence |
|---|---|---|
| App Installation & Launch | PASS | `installDebug` exit code 0; PID 16407 launched |
| YouTube Audio Streaming | PASS | `AudioTrack` active, ExoPlayer state `PLAYING(3)` |
| Local Music Search & Playback | PASS | MediaStore query populated song rows; playback active |
| Background Playback | PASS | Playback continued uninterrupted when pressing Home key |
| MediaSession Notification | PASS | Foreground media notification active with transport controls |
| Media Button Key Events | PASS | `KEYCODE_MEDIA_PAUSE` and `KEYCODE_MEDIA_PLAY` responsive |
| Equalizer OEM Error Handling | PASS | Hardware HAL status `-3` caught gracefully without crashing player |
