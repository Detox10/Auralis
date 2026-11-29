# Contributing to Auralis

Thank you for your interest in contributing to **Auralis**!

## Prerequisites

- **JDK:** Java 17 (`Temurin-17` recommended, verified with `17.0.20.1`)
- **Android SDK:** Compile SDK `36`, Target SDK `36`, Min SDK `26` (Android 8.0+)
- **Android Studio / Gradle:** Gradle `8.9` (via `./gradlew`), AGP `8.5.2`, Kotlin `1.9.24`

## Local Build & Test Tips

On machines with limited RAM (e.g., 7–8 GB), run Gradle with `--max-workers=2` and in-process Kotlin compilation to avoid daemon/C2 memory pressure:

```powershell
# Run JVM unit tests (118 tests across 17 suites)
.\gradlew.bat :app:testDebugUnitTest "-Pkotlin.compiler.execution.strategy=in-process" --no-daemon --max-workers=2

# Run on-device instrumentation tests (requires connected ADB device)
.\gradlew.bat :app:connectedDebugAndroidTest "-Pkotlin.compiler.execution.strategy=in-process" --no-daemon --max-workers=2

# Build debug APK
.\gradlew.bat :app:assembleDebug "-Pkotlin.compiler.execution.strategy=in-process" --no-daemon --max-workers=2
```

On Linux/macOS, use `./gradlew` instead of `.\gradlew.bat`.

## Zero-Secrets Policy

- **Never** commit `*.jks`, `*.keystore`, `*.p12`, `local.properties`, OAuth client IDs, API keys, or personal filesystem paths.
- Pass signing credentials and optional `AURALIS_GOOGLE_CLIENT_ID` / `AURALIS_GITHUB_REPO` via environment variables or untracked `local.properties`.

## Pull Request Guidelines

1. Keep changes focused and modular; follow the existing layered architecture (`UI -> ViewModel -> Repository -> MusicSource -> PlayerManager -> Media3`).
2. Add or update unit tests (`app/src/test`) or instrumentation tests (`app/src/androidTest`) for behavioral changes.
3. Verify `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleRelease` pass cleanly before opening a PR.
4. Ensure all new third-party dependencies are compatible with **GNU GPLv3** and documented in `NOTICE`, `docs/SOURCE_AND_LICENSES.md`, and `LicensesScreen.kt`.
