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

## Current Test Inventory & Diagnostics (2026-11-16)

### Existing Test Files
- `app/src/test/java/com/auralis/music/data/repository/MockLyricsProvider.kt` (Only test file present in repository).
- No unit tests exist for `QueueRepository`, `SettingsRepository`, `PlaylistRepository`, `HistoryRepository`, `PlayerManager`, or `YouTubeMusicSource`.
- `app/src/androidTest/` directory does not exist.

### Latest Execution Status
- `.\gradlew.bat test`: Exited with code 1 (`Could not connect to the Gradle daemon`). Root cause: Daemon IPC loopback TCP socket blocked in sandbox environment. This indicates the test execution is `BLOCKED` in this specific sandbox environment; it does not indicate that application tests or code are failing.
- `adb devices`: Exited with code 1 (`adb : The term 'adb' is not recognized`). Root cause: Android SDK `platform-tools` path not configured on standard system PATH. This means current device verification is unavailable in this environment, not that the installed application is broken.
- **Verification Rule:** Code inspection alone supports `IMPLEMENTED`, not `VERIFIED`. Only direct successful test runs or physical device logs qualify as `VERIFIED`.

---

## Historical Physical Device Acceptance (Motorola Edge 50 Neo, 2026-10-13)

*Hardware: Motorola Edge 50 Neo, Android 16, Serial `ZD222Q29LX`*

| Test Case | Execution Result | Evidence |
|---|---|---|
| App Installation & Launch | PASS | `installDebug` exit code 0; PID 16407 launched |
| YouTube Audio Streaming | PASS | `AudioTrack` active, ExoPlayer state `PLAYING(3)` |
| Local Music Search & Playback | PASS | MediaStore query populated song rows; playback active |
| Background Playback | PASS | Playback continued uninterrupted when pressing Home key |
| MediaSession Notification | PASS | Foreground media notification active with transport controls |
| Media Button Key Events | PASS | `KEYCODE_MEDIA_PAUSE` and `KEYCODE_MEDIA_PLAY` responsive |
| Equalizer OEM Error Handling | PASS | Hardware HAL status `-3` caught gracefully without crashing player |

---

## AUR-003 Unit Test Implementation Plan

As part of backlog task **AUR-003**, the following unit test suites must be implemented under `app/src/test/java/com/auralis/music/`:

1. **QueueRepositoryTest:**
   - Test queue insertion, item deletion, reordering, and clearing.
   - Verify active index and position persistence.
2. **PlaylistRepositoryTest:**
   - Test playlist creation, adding songs, removing songs, and deleting playlists.
   - Test duplicate item prevention.
3. **HistoryRepositoryTest:**
   - Test playback history insertion, recent ordering, and `mostPlayed` query.
4. **FavoriteRepositoryTest:**
   - Test toggling favorite status and query stream.
5. **SettingsRepositoryTest:**
   - Test DataStore preferences flow emission on updates (theme, speed, skip silence).
6. **LrcLibLyricsProviderTest:**
   - Test `.lrc` timestamp parsing with standard timestamps `[mm:ss.xx]`, offset parsing, and plain text fallbacks.
7. **PlayerManagerTest (Robolectric / Fake Player):**
   - Test queue mapping from domain `Song` to Media3 `MediaItem`.
   - Test shuffle and repeat mode dispatching.
