# Auralis UI Implementation Specification

> **Master Status Reference:** See [PROJECT_SYNC.md](file:///c:/Projects/Auralis/PROJECT_SYNC.md) for master implementation status and backlog.

## Primary Visual Source
Visual truth is defined by the Stitch export archive located in `design/stitch/` (33 screen states with PNG references and accompanying HTML layout structures).

---

## Canonical Design Tokens

The following design tokens are canonized in code (`app/src/main/java/com/auralis/music/ui/theme/Color.kt`):

```kotlin
val Primary = Color(0xFFE89A24)              // Warm Amber Accent
val PrimaryContainer = Color(0xFF2A1E0C)
val OnPrimary = Color(0xFF0C0D0F)             // Dark Charcoal Contrast
val OnPrimaryContainer = Color(0xFFFBD38D)

val Background = Color(0xFF0C0D0F)            // Deep Obsidian / Dark Canvas
val OnBackground = Color(0xFFF5F5F5)

val Surface = Color(0xFF15171A)               // Raised Surface
val OnSurface = Color(0xFFF5F5F5)
val SurfaceVariant = Color(0xFF343537)
val OnSurfaceVariant = Color(0xFFA7A9AF)

val Outline = Color(0xFF70737A)
val OutlineVariant = Color(0xFF282A2E)
```

### Typography Hierarchy
- Headings / Display: 24–32sp, bold / semi-bold.
- Song Titles: 15–16sp, medium.
- Metadata / Subtitles: 13–14sp, normal.
- Navigation Labels: 11–12sp, medium.

---

## Screen Implementation Inventory

| Stitch Screen State | Code Implementation | Status | Notes |
|---|---|---|---|
| `auralis_home_refined` / `listen_now` | `HomeScreen.kt` | `VERIFIED` | Discover carousel, recent history, device preview |
| `auralis_now_playing_refined` / `signature` | `NowPlayingScreen.kt` | `VERIFIED` | Fullscreen immersive player, seek slider, controls |
| `auralis_search_experience` / `suggestions` | `SearchScreen.kt` | `VERIFIED` | Search bar, source filter chips, loading skeleton |
| `auralis_queue_editing` | `QueueSheet.kt` | `IMPLEMENTED` | Modal bottom sheet with swipe-to-dismiss & reordering |
| `auralis_lyrics_loading` / `translated` | `LyricsScreen.kt` | `IMPLEMENTED` | Real-time timestamp synced lyrics from LRCLIB |
| `auralis_downloads_manager` / `production` | `DownloadsScreen.kt` | `IMPLEMENTED` | Download progress list; source downloading blocked (AUR-004) |
| `auralis_music_sources_settings` / `audio` | `SettingsScreen.kt` | `IMPLEMENTED` | Preferences wired to DataStore; some rows stubbed |
| `auralis_playlist_edit_mode` | `PlaylistComponents.kt` | `IMPLEMENTED` | Create dialog and playlist detail sheet |
| `auralis_sleep_timer_active` | `NowPlayingScreen.kt` | `IMPLEMENTED` | Sleep timer dialog with active icon state |
| `auralis_offline_mode_home` / `offline_search` | `HomeScreen.kt` / `SearchScreen.kt` | `IMPLEMENTED` | Offline banner & search restriction |
| `auralis_now_playing_light_mode` | `Theme.kt` / `Color.kt` | `VERIFIED` | LightColorScheme + dynamic artwork palette (AUR-008) |
| `auralis_queue_light_mode` | `Theme.kt` / `QueueSheet.kt` | `VERIFIED` | LightColorScheme tokens applied to Material 3 sheets (AUR-008) |
| `auralis_tablet_home_expanded_840dp` | `HomeScreen.kt` / `AuralisApp.kt` | `VERIFIED` | `NavigationRail` + 2-column expanded Home (AUR-009) |
| `auralis_tablet_library_two_pane_840dp` | `AuralisApp.kt` | `IMPLEMENTED` | Adaptive `NavigationRail` + scrollable tabs (AUR-009) |
| `auralis_tablet_search_split_840dp` | `SearchScreen.kt` | `VERIFIED` | 38%/62% split controls & results pane on 840dp+ (AUR-009) |
| `auralis_tablet_now_playing_three_pane` | `NowPlayingScreen.kt` | `VERIFIED` | 3-pane artwork + controls + inline queue on 840dp+ (AUR-009) |
| `auralis_landscape_phone_now_playing` | `NowPlayingScreen.kt` | `VERIFIED` | 2-pane landscape phone layout (AUR-009) |

---

## Component Inventory

- `AuralisBottomBar`: Verified. Fixed navigation bar with route indicators.
- `AuralisMiniPlayer`: Verified. Persistent bar above bottom navigation showing title, artist, play/pause toggle.
- `AuralisSongRow`: Verified. Standardized 56dp track row with thumbnail, title, artist, and context menu.
- `AuralisSongCard`: Verified. Horizontal carousel card for YouTube Discover and Recently Played items.
- `SongContextMenu`: Implemented. Dropdown menu with: Play Next, Add to Queue, Add to Playlist, Create Playlist, Toggle Favorite, Download Song.
- `QueueSheet`: Implemented. Bottom sheet with swipe-to-dismiss items, Clear All, Clear Played, and Save Queue as Playlist.
- `AddToPlaylistSheet`: Implemented. Bottom sheet listing user playlists with new playlist shortcut.
- `CreatePlaylistDialog`: Implemented. Modal input dialog for new playlists.
- `AuralisSkeleton`: Implemented. Shimmering placeholder box during search/discovery loading.
- `AuralisEmptyState`: Implemented. Centered message text for empty lists.
- `AuralisErrorState`: Implemented. Centered message text with honest error reporting.
