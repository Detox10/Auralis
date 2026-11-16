# Auralis Storage and App-Size Budget

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## Hard Rule & Measured Fact

- **Hard Engineering Constraint:** The shipped application distribution artifact must remain **strictly below 200 MB**.
- **Measured Debug APK Size:** **34,766,672 bytes (~34.77 MB / 33.16 MiB)** (Verified 2026-10-13 / 2026-11-16 audit).
- **Compliance Status:** The current build uses approximately **17.4%** of the allowable 200 MB ceiling and is well below the **100 MB preferred target**.

---

## Size Allocation & Budget Breakdown

| Subsystem / Area | Planning Budget | Current Measured / Estimated Impact | Status |
|---|---:|---:|:---:|
| Kotlin / Compose / Material 3 / AndroidX | <= 35 MB | ~16 MB | `VERIFIED` |
| Media3 / ExoPlayer Dependencies | <= 15 MB | ~8 MB | `VERIFIED` |
| Extractor Dependencies (NewPipeExtractor) | <= 25 MB | ~5 MB | `VERIFIED` |
| App Assets / Fonts / Vector Icons | <= 10 MB | ~2 MB | `VERIFIED` |
| Overhead / DEX Resources | <= 15 MB | ~3.8 MB | `VERIFIED` |
| Safety Margin | >= 20 MB | > 65 MB remaining | `PASS` |
| **Total Measured Debug APK** | — | **34.77 MB** | `PASS` |
| **Hard Maximum Shipped Ceiling** | **< 200 MB** | — | `PASS` |

---

## Storage Discipline Rules

1. **Prohibited Bundling:**
   - Never embed audio tracks, sample MP3s, or commercial music.
   - Never bundle large machine learning models (ONNX, TFLite).
   - Never package test datasets, development screenshots, or build artifacts in production assets.
   - Never embed unnecessary native `.so` libraries without explicit architectural justification.
2. **Media Cache vs Offline Storage Discipline:**
   - **Stream Cache (Transient):** Managed by Media3 `SimpleCache` in `DownloadCacheManager.kt`. Capped at a bounded eviction size (default: 200 MB) with LRU eviction.
   - **Image Cache (Transient):** Managed by Coil. Evictable memory and disk cache bounded to 50 MB.
   - **User Offline Media:** Legitimate offline tracks must reside in an explicit app directory and require user storage management controls.
   - **No Silent Cache Explosion:** Temporary streams must never be stored unbounded.

---

## Mandatory Release Verification Check (AUR-012)
After `assembleRelease` is executed in sprint AUR-012, the CI/build step must record the exact byte count of the release APK/AAB. If the artifact exceeds 200 MB, the release is failed immediately.
