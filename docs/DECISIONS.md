# Auralis Architecture Decision Log

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## ADR-0001 — Native Android
**Decision:** Kotlin + Jetpack Compose + Material 3.  
**Reason:** The product is a native Android application prioritizing direct hardware audio access, high-performance UI rendering, and low memory overhead.

## ADR-0002 — Media3 for Playback
**Decision:** AndroidX Media3 / ExoPlayer + `MediaSessionService`.  
**Reason:** Leverages Android's standard playback foundation, foreground service lifecycles, and lock-screen/notification transport controls without maintaining a custom audio engine.

## ADR-0003 — MusicSource Abstraction
**Decision:** All local and remote audio providers implement the common `MusicSource` interface managed by `SourceRegistry`.  
**Reason:** Remote provider outages (e.g. YouTube stream changes) must never destabilize or crash local playback.

## ADR-0004 — Room for Persistent Structured Data
**Decision:** Room SQLite database (schema v2, 7 entities/DAOs) for queue, history, favorites, playlists, and download records.  
**Reason:** Structured, relational queries with reactive Kotlin Flow support and clean testability.

## ADR-0005 — Stitch as Visual Source of Truth
**Decision:** Stitch PNG and HTML reference exports in `design/stitch/` serve as visual design truth; they are implemented using native Compose components rather than embedded web views.  
**Reason:** Preserves 60+ FPS native touch responsiveness and Material 3 design ergonomics.

## ADR-0006 — 200 MB Hard Size Ceiling
**Decision:** Enforce a hard 200 MB maximum release artifact size, with a target under 100 MB.  
**Reason:** Strict storage discipline prevents bundling unnecessary native libraries, heavy ML models, or uncompressed media assets.

## ADR-0007 — No Arbitrary Runtime Plugins
**Decision:** Do not support dynamic arbitrary third-party plugin execution. Providers must be compiled source adapters.  
**Reason:** Mitigates security and supply-chain risks for an open-source media player.

## ADR-0008 — LRCLIB as Primary Lyrics Provider
**Decision:** Integrate LRCLIB (`https://lrclib.net`) as the primary synchronized lyrics provider via `LrcLibLyricsProvider`.  
**Reason:** Free, open, community-driven lyrics database supporting millisecond-accurate timestamped `.lrc` lyrics without requiring mandatory API keys.

## ADR-0009 — ResolvingDataSource for Just-in-Time Stream Resolution
**Decision:** Playback queue items store internal URIs (`auralis://<source>/?id=...`), resolved just-in-time via Media3 `ResolvingDataSource` when ExoPlayer prepares the track.  
**Reason:** YouTube audio stream URLs are temporary and expire after a short duration. Storing raw stream URLs in persistent queues leads to playback failures upon queue restoration.

## ADR-0010 — Offline Download Safety Policy
**Decision:** Keep `canDownload = false` on temporary remote streaming sources until a dedicated audio container and cache policy is implemented (AUR-004).  
**Reason:** Persisting raw temporary CDN chunks directly to disk causes broken files and violates download integrity. Transient caching (`CacheDataSource`) is strictly separated from permanent user-owned offline downloads.

## ADR-0011 — Mandatory Approval Gate Protocol
**Decision:** All agent development tasks require explicit, sequential user authorization in the format `AURALIS_APPROVAL: AUR-XXX` before execution begins.  
**Reason:** Prevents speculative, unreviewed changes and enforces rigorous documentation, testing, and user verification between milestones.

---

## Pending Decisions (To Be Resolved in Sprints)
- Final remote audio container and caching policy for offline playback (AUR-004).
- Software DSP equalizer fallback architecture vs disabling EQ on unsupported OEM HALs (AUR-005).
- Dual-player vs custom `AudioProcessor` approach for crossfade (AUR-006).
- Scrobbling authentication and secret key storage (AUR-011).
- Release keystore management and R8 optimization profile (AUR-012).
