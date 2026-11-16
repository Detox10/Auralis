# Auralis

Auralis is a native Android music application developed in Kotlin, featuring Jetpack Compose, Material 3, AndroidX Media3 (ExoPlayer), Room persistence, and pluggable music sources.

Inspired by the visual density and music-first ergonomics of modern music players, Auralis is an original application built from the ground up to operate under a strict **200 MB maximum release artifact constraint** (currently measured at ~34.77 MB debug APK).

---

## Technical Stack

- **Platform:** Native Android (`minSdk: 26`, `compileSdk: 35`, `targetSdk: 35`)
- **Language:** Kotlin `1.9.24` / Java 17
- **UI Framework:** Jetpack Compose with Material 3 (BOM `2024.06.00`)
- **Audio Engine:** AndroidX Media3 `1.4.1` (ExoPlayer + MediaSessionService)
- **Persistence:** Room `2.6.1` (7 DAOs/Entities, schema v2)
- **Preferences:** Jetpack DataStore Preferences `1.2.1`
- **Network / Remote Extraction:** NewPipeExtractor `v0.26.5` (isolated behind `MusicSource`)
- **Image Loading:** Coil `2.6.0`

---

## Architectural Principles

1. **Kotlin & Compose First:** Native implementation with zero web/hybrid frameworks.
2. **Layered Decoupling:**
   ```text
   Compose UI  ──>  MainViewModel  ──>  Repositories  ──>  SourceRegistry / Room
                                                                  │
                                                          PlayerManager
                                                                  │
                                                         Media3 PlaybackService
   ```
3. **Remote Isolation:** Failures in external sources (e.g. YouTube) never affect local playback.
4. **Storage Discipline:** Strict release package budget (< 200 MB hard ceiling, < 100 MB preferred target).
5. **No Hallucination Policy:** All platform features, API behaviors, and metrics must be verified through recorded tests.

---

## Project Documentation Map

| Document | Purpose |
|---|---|
| [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) | **Master Source of Truth:** Current status, verified metrics, and backlog |
| [AGENTS.md](file:///c:/Projects/Auralis/AGENTS.md) | Engineering constraints, approval gate, and development rules |
| [docs/ANTIGRAVITY_EXECUTION.md](file:///c:/Projects/Auralis/docs/ANTIGRAVITY_EXECUTION.md) | Agent execution protocol and live device test loops |
| [docs/REQUIREMENTS.md](file:///c:/Projects/Auralis/docs/REQUIREMENTS.md) | Prioritized requirements (P0 / P1 / P2) with current status tags |
| [docs/ARCHITECTURE.md](file:///c:/Projects/Auralis/docs/ARCHITECTURE.md) | Detailed subsystem architecture and data flows |
| [docs/UI_SPEC.md](file:///c:/Projects/Auralis/docs/UI_SPEC.md) | Design tokens, typography, and component specifications |
| [docs/TEST_PLAN.md](file:///c:/Projects/Auralis/docs/TEST_PLAN.md) | Test suites, acceptance criteria, and device verification records |
| [docs/DECISIONS.md](file:///c:/Projects/Auralis/docs/DECISIONS.md) | Architecture Decision Records (ADRs) |
| [docs/STORAGE_BUDGET.md](file:///c:/Projects/Auralis/docs/STORAGE_BUDGET.md) | Artifact size budget and storage policies |
| [docs/SOURCE_AND_LICENSES.md](file:///c:/Projects/Auralis/docs/SOURCE_AND_LICENSES.md) | Third-party dependency register and license compliance |
| [docs/REFERENCE_REPO.md](file:///c:/Projects/Auralis/docs/REFERENCE_REPO.md) | High-level notes on reference repositories |
| [docs/CHANGELOG.md](file:///c:/Projects/Auralis/docs/CHANGELOG.md) | Chronological development and audit history |
| [docs/FEATURE_PARITY.md](file:///c:/Projects/Auralis/docs/FEATURE_PARITY.md) | Feature parity and implementation checklist |

---

## Development & Execution Rules

### Approval Gate Protocol
Engineering changes follow a strict sequential backlog. Autonomous progression between backlog tasks is prohibited. A task may only begin when explicitly approved in the following format:
```text
AURALIS_APPROVAL: AUR-XXX
```

### Build & Verification Commands
```powershell
# Run unit tests
.\gradlew.bat test

# Build debug APK
.\gradlew.bat assembleDebug

# Install on physical device via ADB
.\gradlew.bat installDebug
```
