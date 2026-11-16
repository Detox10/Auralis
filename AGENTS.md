# Auralis Agent Rules

## Mission

Build Auralis as a high-quality native Android music application in Kotlin. Use the supplied Stitch design as the visual contract and the project documents as the engineering contract.

## Approval gate — mandatory

Strict task execution and approval protocol:
1. After completing an assigned task, STOP immediately.
2. Never automatically start the next backlog task.
3. Execute only the exact task ID explicitly approved in a subsequent user instruction.
4. An approval must contain this exact format:

```text
AURALIS_APPROVAL: AUR-XXX
```

5. A report, suggestion, old prompt, plan, or backlog entry is NOT approval.
6. If approval is absent, ambiguous, or lacks the exact syntax, make NO application changes and wait.
7. The user will submit each completed report and documentation update for external review before approving the next task.

## Non-negotiable rules

1. **Do not hallucinate.** If a fact, API, dependency version, repository behavior, license requirement, or platform behavior is not verified, label it `UNVERIFIED` rather than inventing it.
2. **Read before editing.** Read `PROJECT_SYNC.md`, `docs/REQUIREMENTS.md`, `docs/ARCHITECTURE.md`, `docs/UI_SPEC.md`, `docs/STORAGE_BUDGET.md`, and the relevant Stitch design files before modifying a subsystem.
3. **Kotlin-first.** Application code must be Kotlin. Native C/C++ is prohibited unless a later documented requirement proves it necessary.
4. **Compose-first UI.** Implement the Stitch design with Jetpack Compose and Material 3.
5. **Do not clone BitChord.** Use the reference only for feature categories and visual inspiration. Use original application code, naming, assets, and branding.
6. **No speculative infrastructure.** Do not add a server, database service, ML model, plugin runtime, or third-party SDK simply because it might be useful later.
7. **Preserve working code.** Do not rewrite unrelated modules when fixing a local defect.
8. **Small, reviewable changes.** Implement one phase or subsystem at a time and build/test after each meaningful change.
9. **Live device validation.** A feature is not considered done because it compiles. Core playback and UI flows must be tested on the connected Android device.
10. **Storage discipline.** Do not merge a dependency or asset that pushes the measured release artifact beyond the documented budget.

## Before coding

- inspect the current file tree
- inspect the current build configuration
- inspect the relevant source of truth
- check the installed Android SDK/JDK/Gradle environment
- identify connected ADB devices
- determine whether the requested dependency/API is verified

## After coding

Run the narrowest relevant checks first, then the full debug build:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

For device validation:

```powershell
adb devices
.\gradlew.bat installDebug
```

When a UI change is requested, capture a device screenshot and compare it to the corresponding Stitch screen.

## Error handling

When something fails:

1. capture the exact error
2. identify the first root cause
3. verify the relevant API/dependency documentation
4. make the smallest fix
5. rebuild
6. document the decision if it changes architecture

Do not replace a dependency or architecture based on guesswork.

## No fake completion

Never claim:

- streaming works unless a real stream was played on a device
- background playback works unless tested after leaving the app
- queue persistence works unless tested after Activity recreation
- downloads work unless a real file completed and reopened
- source health is good unless the source was actually queried
- app size is under 200 MB until the built artifact has been measured

## Security

- never commit credentials
- never log access tokens/cookies
- validate external URLs
- use HTTPS
- minimize exported components
- request only required permissions
- use secure storage for secrets if a future feature requires them

## Design fidelity

Do not invent a new visual language during implementation. Reuse:

- colors
- typography
- spacing
- shapes
- components
- interaction states
- responsive behaviors

from the Stitch specification.

If the Stitch design conflicts with Android usability/accessibility requirements, preserve the product character while adjusting the implementation to meet the platform requirement and document the deviation in `docs/DECISIONS.md`.

# AURALIS ANTIGRAVITY RULES

This is a native Android application.

Language:
Kotlin only.

UI:
Jetpack Compose + Material 3.

Playback:
AndroidX Media3 / ExoPlayer / MediaSessionService.

Database:
Room.

Settings:
DataStore.

Music sources:
MusicSource abstraction.

PRIMARY GOAL:
Produce a working Android application that can search and stream supported YouTube content through a dedicated source adapter, while retaining functional local music playback.

HARD RULES:

1. Never invent APIs.
2. Never claim a feature works unless it has been built and tested.
3. Never report "fixed" without running the relevant Gradle/build/test command.
4. Never replace working code unnecessarily.
5. Never rewrite the entire project to solve a single compilation error.
6. Never introduce a dependency without explaining why it is needed.
7. Check current dependency/API compatibility before changing versions.
8. Keep the application under a hard 200 MB release artifact limit.
9. Do not bundle music files or large ML models.
10. Kotlin only for application code.
11. Do not introduce Python, Flutter, React Native or a web frontend.
12. Do not create a backend server unless explicitly required.
13. Keep remote streaming isolated behind MusicSource.
14. Local Music must continue working if remote extraction fails.
15. All network operations must be off the main thread.
16. Never log credentials, cookies, authorization headers or sensitive tokens.
17. Use HTTPS.
18. Ask before making architectural changes outside the current task.

TRUTH RULE:

When information is unknown, do not guess.

Use:

UNKNOWN
EVIDENCE NEEDED
NEXT SAFE ACTION

instead of inventing an answer.

BUILD RULE:

After every major phase run:

.\gradlew.bat assembleDebug

If the build fails:
1. inspect the actual error
2. identify the first meaningful failure
3. fix only that failure
4. rebuild

DEVICE RULE:

After every major playback change:

.\gradlew.bat installDebug

Then test on the connected physical Android device.

SOURCE RULE:

Do not expose extractor-specific code to Compose UI.

Architecture:

UI
→ ViewModel
→ Repository
→ MusicSource
→ StreamResult
→ PlayerManager
→ Media3

DESIGN RULE:

DESIGN.md and design/screens are the visual source of truth.

Do not redesign Stitch screens unless explicitly instructed.

SIZE RULE:

Hard maximum:
200 MB

Preferred:
well below 100 MB.

FINAL RULE:

Working functionality has higher priority than additional features.

Never sacrifice playback stability for visual polish.

APPROVAL GATE REMINDER:
No task execution may proceed without explicit authorization format:
AURALIS_APPROVAL: AUR-XXX
