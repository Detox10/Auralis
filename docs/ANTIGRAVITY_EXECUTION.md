# Antigravity Execution Protocol

## Approval Gate — Mandatory

Strict task execution and approval protocol:
1. **Stop Condition:** After completing an assigned backlog task, **STOP immediately**.
2. **No Automatic Progression:** Never automatically start the next backlog task.
3. **Explicit Syntax Required:** Execute only the exact task ID explicitly approved in a subsequent user instruction with this exact format:

```text
AURALIS_APPROVAL: AUR-XXX
```

4. **No Assumption:** A report, plan, suggestion, old prompt, or backlog entry is **NOT** approval.
5. **Wait State:** If approval is absent, ambiguous, or lacks the exact syntax, make no application changes and wait.
6. **External Review:** The user submits each completed report and documentation update for external review before issuing the next task approval.

## Status Terminology

Use only these standard status tags across all project documentation:

- **`VERIFIED`** — Backed by a direct successful test execution or physical device test in the recorded environment.
- **`IMPLEMENTED`** — Code exists in the repository, but full runtime behavior or integration has not been verified under current test execution.
- **`PARTIAL`** — Part of the expected functionality exists, but critical capabilities or integrations are missing.
- **`STUB`** — Placeholder UI, static mockup data, or no-op logic without backend connection.
- **`NOT_IMPLEMENTED`** — Feature planned or specified, but no functional code exists.
- **`BLOCKED`** — Work cannot progress due to an identified technical, hardware, or external blocker.
- **`UNKNOWN`** — Insufficient evidence to determine status without testing.

Every `VERIFIED` claim must cite its specific test evidence and execution date. Record historical device results separately from current environment verification.

## First Message / Orientation Checklist

Read in this order:
1. `AGENTS.md`
2. `PROJECT_SYNC.md`
3. `docs/REQUIREMENTS.md`
4. `docs/ARCHITECTURE.md`
5. `docs/UI_SPEC.md`
6. `docs/STORAGE_BUDGET.md`
7. `docs/TEST_PLAN.md`
8. Relevant Stitch files under `design/stitch/`

Do not start by generating or rewriting the entire application at once.

## Task Execution Cycle

For each approved task (`AUR-XXX`):
1. **Inspect:** Examine current code, dependencies, and git state.
2. **Scope:** State exact files to be created or modified.
3. **Implement:** Write the smallest coherent slice fulfilling the acceptance criteria.
4. **Compile & Test:**
   ```powershell
   .\gradlew.bat test
   .\gradlew.bat assembleDebug
   ```
5. **Device Test:** If UI or playback is affected and a device is connected:
   ```powershell
   adb devices
   .\gradlew.bat installDebug
   ```
6. **Verify:** Record captured output or logs.
7. **Document:** Update `PROJECT_SYNC.md`, `docs/CHANGELOG.md`, and affected documentation.
8. **Stop:** Emit the completion statement and wait for explicit approval (`AURALIS_APPROVAL: AUR-YYY`).

## Live Device Loop

```powershell
adb devices
.\gradlew.bat installDebug
adb shell am force-stop com.auralis.music
adb shell monkey -p com.auralis.music 1
adb exec-out screencap -p > build/live-screen.png
adb logcat -d > build/logcat.txt
```

### UI Comparison Prompt
> Compare `build/live-screen.png` to the matching Stitch reference under `design/stitch/`. List only measurable differences in layout, typography, spacing, colors, component states, clipping, and navigation. Fix those differences without changing unrelated behavior.

## Anti-Hallucination Protocol

When an agent lacks information:

```text
UNKNOWN:
[what is unknown]

EVIDENCE NEEDED:
[what specific command, test, or document would resolve it]

SAFE ACTION:
[what can be safely implemented or checked without guessing]
```

Never fabricate an API, dependency version, test result, or hardware state.
