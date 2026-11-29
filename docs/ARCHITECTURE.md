# Auralis Architecture

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## High-Level Architecture Flow

```text
Compose UI (Screens & Components)
   │
   ▼
ViewModel / StateFlow (MainViewModel)
   │
   ├──> Repositories (Favorite, History, Playlist, Queue, Settings, Lyrics, Download)
   │       │
   │       ├──> Local Persistence (Room Database v2 / DataStore Preferences)
   │       │
   │       └──> Source Registry (LocalMusicSource / YouTubeMusicSource)
   │
   ▼
PlayerManager (Playback Façade & Controller)
   │
   ▼
MediaSessionService (PlaybackService)
   │
   ├──> Media3 ExoPlayer Engine
   │
   └──> ResolvingDataSource (JIT URI resolution via SourceRegistry)
           │
           └──> CacheDataSource (DownloadCacheManager)
```

---

## Actual Repository Package Structure

```text
com.auralis.music/
├── AuralisApplication.kt         # Application class; DI initialization
├── MainActivity.kt               # Single Activity host for Compose
├── MainViewModel.kt              # Central ViewModel coordinating UI state
├── data/
│   ├── local/
│   │   ├── DownloadCacheManager.kt   # Media3 SimpleCache & DatabaseProvider
│   │   ├── datastore/
│   │   │   └── UserPreferences.kt    # DataStore keys & preferences extension
│   │   └── room/
│   │       ├── AuralisDatabase.kt    # Room database (v2, 7 entities)
│   │       ├── dao/                  # DownloadRecord, Favorite, PlaybackHistory,
│   │       │                         # Playlist, Queue, SourceConfig DAOs
│   │       └── entity/               # Corresponding Room entity definitions
│   ├── model/
│   │   └── Lyrics.kt                 # Lyrics & LyricLine models
│   ├── remote/
│   │   └── LrcLibLyricsProvider.kt   # LRCLIB HTTP API integration
│   └── repository/                   # Download, Favorite, History, Lyrics,
│                                     # Playlist, Queue, Settings Repositories
├── domain/
│   ├── Song.kt                       # Core domain entity
│   └── StreamResult.kt               # Playable stream metadata model
├── player/
│   ├── AutomixAudioProcessor.kt            # Pass-through 100ms RMS & onset beat analyzer
│   ├── AutomixEngine.kt                    # Outro cue detection & beat-aligned fade planner
│   ├── CrossfadeCalculator.kt              # Equal-power fade curve & transition trigger math
│   ├── EqualizerUtil.kt                    # System audio effect inspection & software fallback info
│   ├── PlaybackService.kt                  # MediaSessionService, ExoPlayer & AudioSink DSP host
│   ├── PlayerManager.kt                    # MediaController client & playback façade
│   └── SoftwareEqualizerAudioProcessor.kt  # 5-band biquad peaking EQ software DSP fallback
├── service/
│   └── AuralisDownloadService.kt           # Media3 offline download background service
├── source/
│   ├── AppDownloader.kt                    # NewPipe Downloader HTTP client wrapper
│   ├── AudioQualitySelector.kt             # Network-aware bitrate ceiling stream selector
│   ├── LocalMusicSource.kt                 # MediaStore audio query implementation
│   ├── MusicSource.kt                # Pluggable music source contract
│   ├── SourceRegistry.kt             # Source manager, health checks & routing
│   └── YouTubeMusicSource.kt         # NewPipeExtractor YouTube adapter
├── ui/
│   ├── AuralisApp.kt                 # Scaffold, MiniPlayer & NavHost routing
│   ├── components/                   # BottomBar, MiniPlayer, SongRow, SongCard,
│   │                                 # StateViews, PlaylistComponents, QueueSheet,
│   │                                 # SongContextMenu
│   ├── screens/                      # Home, Search, Library, NowPlaying, Lyrics,
│   │                                 # Downloads, Equalizer, Storage, Diagnostics
│   └── theme/                        # Color tokens, Material 3 Theme, Typography
└── util/
    └── NetworkMonitor.kt             # ConnectivityManager online status Flow
```

---

## Subsystem Details

### 1. Source Abstraction & Isolation
All audio providers implement the `MusicSource` interface:

```kotlin
interface MusicSource {
    val id: String
    val displayName: String
    val canSearch: Boolean
    val canStream: Boolean
    val canDownload: Boolean
    val hasMetadata: Boolean
    val hasLyrics: Boolean
    val supportsQualitySelection: Boolean
    val requiresAuthentication: Boolean

    suspend fun search(query: String): List<Song>
    suspend fun getStream(song: Song): StreamResult?
    fun isAvailable(): Boolean
    suspend fun healthCheck(): Boolean
}
```

- **Local Source:** Queries Android `MediaStore.Audio.Media` using `ContentResolver`. Plays via direct `content://` URIs.
- **YouTube Source:** Uses `NewPipeExtractor:v0.26.5` behind `YouTubeMusicSource`. Zero extractor-specific classes or models leak into UI or database entities.
- **Error Boundary:** Remote extractor failures throw caught exceptions mapped to user-facing error messages in `MainViewModel`. Local music playback is completely isolated from remote outages.

### 2. Just-in-Time Stream Resolution
To avoid caching short-lived YouTube CDN URLs in the persistent queue, tracks in the queue use an internal URI scheme:
```text
auralis://<source>/?id=<encoded_track_id>
```
ExoPlayer uses a `ResolvingDataSource.Factory` in `PlaybackService.kt`. When playback of an item begins, the data source intercepts the `auralis://` URI and resolves it dynamically via `SourceRegistry.getStream()`.

### 3. Persistence Layer
- **Room Database (`AuralisDatabase` v4, 10 entities):**
  - Manages `QueueItem`, `PlaybackHistory`, `Favorite`, `Playlist`, `PlaylistSong`, `DownloadRecord`, `SourceConfig`, `SyncedYouTubePlaylistEntity`, `SyncedYouTubeTrackEntity`, and `SearchHistoryEntity`.
  - Uses explicit schema migrations (`MIGRATION_2_3`, `MIGRATION_3_4`) rather than destructive migration.
- **Preferences DataStore:**
  - Persists non-relational settings: active theme, playback speed, skip silence, source toggles, offline mode, equalizer bands, shuffle/repeat modes, queue active index and seek position, and sleep timer epoch.

### 4. Playback Façade (`PlayerManager`)
UI layers do not touch `MediaSession` or `ExoPlayer` directly. `PlayerManager` wraps `MediaController`, providing:
- Kotlin StateFlows for `isPlaying`, `currentPosition`, `currentSong`, and `audioStats`.
- Methods for queue manipulation (`enqueue`, `dequeue`, `reorder`, `playNext`, `clearPlayedItems`).
- Automated persistence of queue changes and position restoration to Room/DataStore.

### 5. Dual-Storage Offline Strategy (AUR-004 Resolved)
- **Dual-Storage Boundary:**
  - **Transient Stream Cache:** Media3 `SimpleCache` in `DownloadCacheManager.kt` bounded by `LeastRecentlyUsedCacheEvictor(200L * 1024L * 1024L)` (200 MB maximum size). Streamed audio is automatically cached using deterministic cache keys (`auralis_${source}_${cleanTrackId}`). When offline or during poor connectivity, `PlaybackService` resolves directly to cached media chunks without network requests.
  - **Permanent User Downloads:** Managed by `DownloadRepository` and `AuralisDownloadService` for compliant sources where `canDownload = true` (e.g. user-imported audio via SAF).
  - **Policy Enforcement:** `YouTubeMusicSource.canDownload = false` prevents saving raw expiring CDN URLs directly to permanent disk, protecting platform compliance and preventing broken expired files. `DownloadRepository.startDownload` rejects non-downloadable sources with clear user-facing messages.
