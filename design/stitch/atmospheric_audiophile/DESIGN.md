---
name: Atmospheric Audiophile
colors:
  surface: '#fbf9f6'
  surface-dim: '#dbdad7'
  surface-bright: '#fbf9f6'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f5f3f0'
  surface-container: '#efeeeb'
  surface-container-high: '#eae8e5'
  surface-container-highest: '#e4e2df'
  on-surface: '#1b1c1a'
  on-surface-variant: '#534437'
  inverse-surface: '#30312f'
  inverse-on-surface: '#f2f0ed'
  outline: '#867465'
  outline-variant: '#d9c2b2'
  surface-tint: '#8d4f00'
  primary: '#804700'
  on-primary: '#ffffff'
  primary-container: '#a35c00'
  on-primary-container: '#ffeee2'
  inverse-primary: '#ffb876'
  secondary: '#855400'
  on-secondary: '#ffffff'
  secondary-container: '#ffad38'
  on-secondary-container: '#6d4400'
  tertiary: '#58554f'
  on-tertiary: '#ffffff'
  tertiary-container: '#716d67'
  on-tertiary-container: '#f7f0e8'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffdcc0'
  primary-fixed-dim: '#ffb876'
  on-primary-fixed: '#2d1600'
  on-primary-fixed-variant: '#6b3b00'
  secondary-fixed: '#ffddb7'
  secondary-fixed-dim: '#ffb95d'
  on-secondary-fixed: '#2a1700'
  on-secondary-fixed-variant: '#653e00'
  tertiary-fixed: '#e8e1da'
  tertiary-fixed-dim: '#ccc6be'
  on-tertiary-fixed: '#1e1b17'
  on-tertiary-fixed-variant: '#4a4641'
  background: '#fbf9f6'
  on-background: '#1b1c1a'
  surface-variant: '#e4e2df'
typography:
  headline-xl:
    fontFamily: Epilogue
    fontSize: 40px
    fontWeight: '600'
    lineHeight: 48px
    letterSpacing: -0.02em
  headline-xl-mobile:
    fontFamily: Epilogue
    fontSize: 30px
    fontWeight: '600'
    lineHeight: 38px
    letterSpacing: -0.015em
  headline-lg:
    fontFamily: Epilogue
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Epilogue
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
  title-lg:
    fontFamily: Manrope
    fontSize: 18px
    fontWeight: '700'
    lineHeight: 24px
  title-md:
    fontFamily: Manrope
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
  body-lg:
    fontFamily: Manrope
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Manrope
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-lg:
    fontFamily: Manrope
    fontSize: 13px
    fontWeight: '600'
    lineHeight: 18px
    letterSpacing: 0.01em
  label-technical:
    fontFamily: JetBrains Mono
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.04em
  caption:
    fontFamily: Manrope
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 16px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1rem
  margin-tablet: 1.5rem
  margin-desktop: 2.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
  space-2xl: 3rem
---

## Brand & Style

This design system embodies the warmth, physical tactile precision, and relaxed spatial focus of high-end acoustic hardware. Tailored for dedicated audiophiles on Android, the aesthetic merges the structural rigor of Material 3 ergonomics with the quiet elegance of editorial print and boutique stereo equipment.

The visual style is **Warm Minimalist Tactility with Atmospheric Luminescence**:
- **Tactile & Natural:** Replaces cold, clinical tech grays with unbleached paper tones, soft linens, and terracotta amber hues.
- **Ambient Diffusion:** Artwork does not remain trapped within a square; its sonic presence blooms outward into the canvas as an ultra-diffused, low-opacity (12–18%) pastel radiant aura.
- **Structural Integrity:** Maintains rigorous 48dp minimum interactive touch targets, precise squircle geometry, and fluid bottom-anchored sheets designed for effortless one-handed thumb navigation.

## Colors

The palette is rooted in organic analog pigments, tuned precisely for strict accessibility and sustained daylight listening sessions.

### Functional Roles
- **Base Canvas (`#FAF8F5`):** Warm unbleached off-white base layer. Reduces eye strain compared to pure digital white.
- **Elevated Canvas (`#FFFFFF`):** High-priority cards, floating mini-players, and primary surface elements.
- **Surface Container (`#EFECE6`):** Grounding tier for inset lists, grouped track rows, and scrubber track backgrounds.
- **Surface Container High (`#E7E3DC`):** Distinct contrast tier for secondary actions, chip containers, and inactive controls.
- **Primary Accent (`#A35C00`):** Rich terracotta gold calibrated for WCAG AAA/AA compliance (>4.5:1 against light surfaces) for interactive text, glyphs, and active states.
- **Secondary Accent (`#E89A24`):** Vibrant amber warmth reserved for high-visibility badges, filled interactive pills, and playback scrubbing heads.
- **On-Surface (`#1A1816`):** Deep charcoal-black with warm undertones; ensures ultra-crisp typography (>14:1 contrast).
- **On-Surface Variant (`#65615B`):** Muted slate-umber for metadata, timestamps, codec indicators, and secondary hierarchy (>5:1 contrast).
- **Hairline Dividers (`#E2DDD5` / `rgba(26, 24, 22, 0.07)`):** Structural whisper borders separating dense tracklist hierarchies without visual weight.
- **Atmospheric Bloom (`rgba(..., 0.12 - 0.18)`):** Dynamic pastel ambient wash extracted from active album artwork, projected behind the player interface with a 64px Gaussian diffusion.

## Typography

The typographic hierarchy bridges high-end editorial magazines and specialized hardware displays:
- **Display & Headlines (Epilogue):** A contemporary geometric sans with idiosyncratic, expressive details that grant track titles, album names, and artist pages strong artistic voice.
- **Body & Secondary Titles (Manrope):** Geometric, balanced, and exceptionally readable at small sizes. Used for navigational items, song credits, and liner notes.
- **Technical Readouts (JetBrains Mono):** Monospaced clarity reserved for audio telemetry: sample rates (e.g., `96kHz / 24-bit`), lossless indicators (`FLAC`, `DSD`), playback duration timers, and EQ parameters.

## Layout & Spacing

Layouts follow a fluid 4-column structure on handheld devices, expanding to 8 columns on foldables and tablets, and 12 columns on desktop/landscape displays.

### Touch Ergonomics & Spatial Distribution
- **Strict Touch Floor:** All interactive zones conform to a strict 48x48dp interactive boundary, regardless of visual icon size (e.g., a 20dp shuffle icon sits inside a centered 48dp box).
- **Thumb-Zone Anchor:** Primary playback interaction (Play/Pause, Scrub Bar, Queue Reorder) sits within the lower 40% of the viewport. Secondary actions (Sorting, Search, Settings) remain upper-anchored.
- **Dynamic System Padding:** Bottom sheets and player trays respect Android Navigation Bar insets (`safe-area-inset-bottom` + 16dp).

## Elevation & Depth

Visual depth avoids heavy drop shadows, relying instead on translucent frosted layers and low-luminance ambient occlusion.

- **Level 0 (Base Canvas):** Pure background `#FAF8F5`. Flat, texture-free or ultra-fine paper grain.
- **Level 1 (Sub-Surfaces):** `#EFECE6`, no shadow. Used for track groupings, nested queue rows, and inactive controls.
- **Level 2 (Elevated Panels / Cards):** `#FFFFFF` with a hybrid ambient shadow: `box-shadow: 0 4px 20px -2px rgba(26, 24, 22, 0.05), 0 1px 3px 0 rgba(26, 24, 22, 0.03)`. Finished with a 1px border of `rgba(26, 24, 22, 0.06)`.
- **Level 3 (Atmospheric Glass / Persistent Navigation & Mini-Player):** `rgba(255, 255, 255, 0.78)` overlay with `backdrop-filter: blur(20px) saturate(140%)`. Border: 1px solid `rgba(255, 255, 255, 0.6)` on top edge, `rgba(226, 221, 213, 0.5)` on sides and bottom.
- **Atmospheric Artwork Glow:** Placed dynamically behind the album presentation: a radial bloom using CSS filters (`filter: blur(48px)`) matching dominant album cover pigments at 14% opacity.

## Shapes

The design uses a hierarchy of curvature that scales with surface area:
- **8dp Squircles:** Track thumbnails, album art mini-badges, and compact media previews.
- **12dp – 16dp Rounded Corners:** Album cards, audio device switchers, dialog boxes, and contextual menus.
- **24dp – 28dp Soft Curvature:** Modal bottom sheets, full-bleed Now Playing slide-overs, and expanded volume controls.
- **Pill (Full Curvature):** Filter chips, scrubbing track thumbs, audio tag pills (e.g., `HI-RES LOSSLESS`), and floating play toggles.

## Components

### 1. Buttons & Controls
- **Primary Play/Pause FAB:** 64x64dp pill/circle. Background: `#E89A24`. Icon: `#1A1816`. Subtle warm glow on active press: `box-shadow: 0 4px 16px rgba(232, 154, 36, 0.35)`.
- **Secondary Transport (Skip/Prev):** 48x48dp bounding box. Icon: `#1A1816` (24dp visual). Pressed state: `#EFECE6` circular ripple.
- **Tertiary/Ghost (Shuffle/Repeat):** Inactive state: `#65615B`. Active state: `#A35C00` with a 4dp amber dot indicator underneath.

### 2. Audio Scrubber & Volume Slider
- **Track Rail:** 4dp height, `#E7E3DC` solid base.
- **Active Progress:** 4dp height, `#A35C00` fill.
- **Scrubbing Thumb:** 12dp circle with a 2dp `#FFFFFF` core border. Scales up to 18dp smoothly upon touch down.

### 3. Track List Row
- **Dimensions:** 64dp row height with internal 8dp vertical padding, maintaining 48dp min interactive targets.
- **Thumbnail:** 48x48dp with 8dp squircle corner radius.
- **Typography:** Track Title in `title-md` (`#1A1816`), Artist/Album in `body-md` (`#65615B`).
- **Telemetry Tag:** Right-aligned `label-technical` (`#65615B`) indicating track duration and format chip (e.g., `24/96`).

### 4. Audiophile Audio Spec Badges & Chips
- **Container:** Height 24dp, rounded-full. Background: `#EFECE6`, border 1px `rgba(26, 24, 22, 0.06)`.
- **Text:** `label-technical` (`#A35C00`), uppercase. Example: `FLAC • 192 KHZ / 24-BIT`.

### 5. Persistent Glass Mini-Player
- **Container:** Floating bar pinned 16dp above system navigation bar. Height 64dp.
- **Surface:** `rgba(255, 255, 255, 0.82)`, `backdrop-filter: blur(24px)`.
- **Border:** 1px `rgba(255, 255, 255, 0.8)` top hairline, subtle `rgba(26, 24, 22, 0.08)` outline.
- **Progress:** 2dp accent hairline pinned to the top border edge of the container.

### 6. Cards & Containers
- **Album Grid Tile:** `#FFFFFF` background, 16dp corner radius, 12dp internal padding. Ambient shadow elevation Level 2.
- **Input Fields & Search:** 48dp height, `#EFECE6` fill, no outline until focused. Focused state: 1.5dp `#A35C00` ring with 2px off-axis warm offset.