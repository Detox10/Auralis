---
name: Auralis Refined Audio
colors:
  surface: '#121315'
  surface-dim: '#121315'
  surface-bright: '#38393b'
  surface-container-lowest: '#0d0e10'
  surface-container-low: '#1b1c1e'
  surface-container: '#1f2022'
  surface-container-high: '#292a2c'
  surface-container-highest: '#343537'
  on-surface: '#e3e2e5'
  on-surface-variant: '#d7c3af'
  inverse-surface: '#e3e2e5'
  inverse-on-surface: '#303033'
  outline: '#9f8e7b'
  outline-variant: '#524435'
  surface-tint: '#ffb95d'
  primary: '#ffb95d'
  on-primary: '#462a00'
  primary-container: '#e89a24'
  on-primary-container: '#5a3700'
  inverse-primary: '#855400'
  secondary: '#a2c9ff'
  on-secondary: '#00315c'
  secondary-container: '#015699'
  on-secondary-container: '#a8ccff'
  tertiary: '#c5c6cd'
  on-tertiary: '#2e3035'
  tertiary-container: '#a9aab0'
  on-tertiary-container: '#3d3f44'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#ffddb7'
  primary-fixed-dim: '#ffb95d'
  on-primary-fixed: '#2a1700'
  on-primary-fixed-variant: '#653e00'
  secondary-fixed: '#d3e4ff'
  secondary-fixed-dim: '#a2c9ff'
  on-secondary-fixed: '#001c38'
  on-secondary-fixed-variant: '#004881'
  tertiary-fixed: '#e2e2e9'
  tertiary-fixed-dim: '#c5c6cd'
  on-tertiary-fixed: '#191c20'
  on-tertiary-fixed-variant: '#45474c'
  background: '#121315'
  on-background: '#e3e2e5'
  surface-variant: '#343537'
typography:
  display-hero:
    fontFamily: Inter
    fontSize: 34px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-section:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 26px
    letterSpacing: -0.01em
  title-player:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '700'
    lineHeight: 28px
    letterSpacing: -0.015em
  song-title:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '500'
    lineHeight: 20px
    letterSpacing: -0.005em
  artist-subtitle:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
    letterSpacing: 0em
  tabular-metadata:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
    letterSpacing: 0.02em
  body-default:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 22px
    letterSpacing: 0em
  label-navigation:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.02em
  label-badge:
    fontFamily: Inter
    fontSize: 10px
    fontWeight: '700'
    lineHeight: 12px
    letterSpacing: 0.06em
rounded:
  sm: 0.125rem
  DEFAULT: 0.25rem
  md: 0.375rem
  lg: 0.5rem
  xl: 0.75rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 0.75rem
  space-lg: 1rem
  space-xl: 1.5rem
---

## Brand & Style
This design system pairs the structural, content-first restraint of an editorial audio library with the atmospheric depth of tactile hardware interfaces. Rooted in deliberate functional minimalism, it rejects modern trends of decorative over-styling: gratuitous pill badges, high-contrast neon borders, floating translucent containers, and repetitive card stacking are eliminated.

The interface prioritizes ergonomics, high-density scanning, and content legibility. Album art, audio waveforms, and typography are the primary visual materials. Chrome is minimized so music content commands direct attention. The experience is authoritative, precise, and unobtrusive—functioning like a high-end audio deck optimized for thumb-reach ergonomics and rapid tactile feedback.

## Colors
The palette is calibrated specifically for OLED displays and low-light listening environments. Rather than harsh absolute blacks (#000000), the base canvas uses a deep charcoal `#0C0D0F` that preserves battery efficiency while avoiding visual smearing during scrolling.

- **Canvas & Surfaces:**
  - Background (Canvas): `#0C0D0F` (Base dark charcoal)
  - Surface 1 (Cards, sheets, active panels): `#141518`
  - Surface 2 (Input fields, pressed states, sub-layers): `#1A1C21`
  - Surface 3 (Floating shells, dialogs): `#20232A`

- **Dividers & Structural Borders:**
  - Hairline Borders/Dividers: `#23252A` (1px non-distracting visual boundaries)
  - Structural Focus Borders: `#3B3E47`

- **Accent & Interaction:**
  - Primary Accent: `#E89A24` (Warm amber gold, strictly tested to meet WCAG AA 4.5:1 contrast against `#0C0D0F` and `#141518`)
  - Accent Subtle (Tinted fills): `rgba(232, 154, 36, 0.12)`
  - Secondary Accent: `#2B6CB0` (Calm slate blue for discrete status cues and secondary tags)

- **Typography & Icons:**
  - Text Primary: `#F3F4F6` (High contrast, crisp legibility)
  - Text Secondary: `#9CA3AF` (Artist names, metadata, non-active controls)
  - Text Tertiary / Tabular Numbers: `#6B7280` (Durations, track index numbers, timestamps)

## Typography
Typographic hierarchy is strict, dense, and system-native. Inter is deployed across all roles to ensure geometric balance, high vertical x-height clarity, and comprehensive OpenType tabular figure support.

- **OpenType Feature Requirements:** Enable `tnum` (Tabular Numbers) and `cv05` globally for track listings, timers, durations, bitrates, and track indices. This maintains absolute vertical alignment across track rows.
- **Micro-Hierarchy:** 
  - Track titles are set at `15px` (`500` weight) to balance density with comfortable touch targets.
  - Sub-labels and metadata drop to `13px` with subdued opacity (`#9CA3AF`).
  - Technical specs (Lossless, 24-bit/96kHz, Hi-Res) utilize uppercase `10px` (`700` weight) tracking with explicit `0.06em` letter spacing for fast identification without clutter.
- **Ellipsis Rules:** Song titles never break onto multiple lines in standard lists; truncate with an ellipsis (`…`) at the container limit. Secondary lines display "Artist • Album" or "Artist" alone.

## Layout & Spacing
The layout adheres strictly to an 8pt baseline rhythm (with a 4pt sub-grid for tight micro-alignments such as badge padding and track numbers).

- **Screen Margins:** Horizontal margins are locked to `16px` (`margin`) across phone form factors.
- **Grid Layouts:**
  - **Album / Artist Grids:** 2-column layout on standard phones with a fixed `16px` gutter. Grid cells feature square artwork aspect ratios (`1:1`) with zero nested card borders; titles and artist names sit directly on canvas below the image.
  - **Editorial Hero Spotlights:** Single-column edge-to-edge or `16px` padded full-width modules reserved exclusively for featured drops.
- **Vertical Spacing & Content Heights:**
  - Song List Row Height: Fixed `56px` minimum to preserve Android accessibility guidelines while avoiding empty visual sprawl.
  - Floating Bottom Shell clearance: All scrollable containers append an explicit bottom inset of `112px` (`64px` navigation bar + `48px` mini-player + `safe-area-inset-bottom`) to prevent content obstruction.
- **Adaptive Breakpoints:**
  - Phone (`< 600dp`): Single column track lists, 2-column album grids, persistent bottom mini-player.
  - Foldable / Tablet (`≥ 600dp`): 3 to 4-column album grids; 2-pane master-detail view where playlist tracks remain anchored alongside dynamic artwork.

## Elevation & Depth
Elevation in this system is communicated through deliberate surface luminance and structural dividers rather than drop shadows or heavy blur layering.

- **Solid Layering Hierarchy:**
  - Level 0 (Canvas): `#0C0D0F`
  - Level 1 (Static grouped containers, list headers, settings cards): `#141518`
  - Level 2 (Bottom sheets, modals, contextual popups): `#20232A`
- **Subtle 1px Borders:**
  - Shadows are disabled for list items, buttons, and content tiles.
  - Instead, surfaces are articulated with crisp, 1px solid borders using `#23252A` (`tertiary_color_hex`).
- **Restrained Glassmorphism:**
  - Backdrop blur is strictly limited to persistent application chrome: the floating Mini-Player and the Bottom Navigation Bar.
  - Glass parameters: `backdrop-filter: blur(24px)`, surface color `rgba(20, 21, 24, 0.82)`, accented by a single top border of `1px solid rgba(255, 255, 255, 0.08)`. Content scrolling beneath is subtly diffused without degrading interface performance or text clarity.
  - Standard cards, albums, tracks, and nested controls never use blur or translucent backgrounds.

## Shapes
Shapes emphasize functional restraint. High-radii circular pills and rounded bubble cards are eliminated in favor of subtle, modern corners that maintain crisp rectangular alignments.

- **Corner Radii Tokens:**
  - **Base Elements (Artwork thumbnails, buttons, inputs):** `4px` (`roundedness: 1`, `0.25rem`).
  - **Cards & Grouped Inset Panels:** `8px` (`0.5rem`).
  - **Modal Sheets & Persistent Chrome (Mini-Player):** `12px` (`0.75rem`).
  - **Circular Exceptions:** Circular styling is permitted only for playback controls (e.g., primary Play/Pause trigger), round scrubber knobs, and artist profile portraits.
- **Consistency Rules:**
  - Artwork corners strictly mirror the component's outer radius to create unified geometric lines.
  - Track rows maintain square zero-radius bounds, edge-to-edge or inset by screen margins.

## Components

### 1. Song List Rows (The Core Primitive)
- **Geometry:** Height of `56px`, horizontal padding of `16px`, full width.
- **Layout:**
  - Leading: Fixed-width tabular index (`24px`, right-aligned, `#6B7280`) or `40x40px` album artwork thumbnail (`4px` radius).
  - Center: Column containing song title (`15px`, `500`, `#F3F4F6`) and subtitle (`13px`, `400`, `#9CA3AF`).
  - Trailing: Format badge (`Lossless`), tabular duration (`13px`, `#6B7280`), and an overflow icon button (`24x24px`, `#9CA3AF`).
- **Dividers:** Optional `1px` baseline divider (`#23252A`) inset from the left edge by the text baseline (`72px`).
- **Active / Playing State:** Track title shifts to `#E89A24`; track index is replaced by an animated 3-bar equalizer glyph (`16x16px`, `#E89A24`).

### 2. Mini-Player (Persistent Shell)
- **Positioning:** Floating `8px` above the bottom navigation bar, inset `8px` from horizontal screen edges.
- **Surface:** `rgba(20, 21, 24, 0.88)` with `blur(20px)` and a `1px` border (`#23252A`).
- **Internal Elements:**
  - Artwork: `40x40px`, `4px` radius.
  - Track text: Single line title and artist name.
  - Controls: Play/Pause toggle (`32x32px` touch target) and Next track icon.
  - Progress: Integrated `2px` micro-progress track anchored directly to the bottom border of the mini-player component (`#E89A24` active, `rgba(255,255,255,0.1)` track).

### 3. Buttons & Action Bars
- **Primary Buttons:** Solid `#E89A24` background, `#0C0D0F` text (ultra-bold `14px`), `6px` radius, zero drop shadow. Used sparingly for primary operations like "Play" or "Shuffle".
- **Secondary Buttons:** Background `#1A1C21`, text `#F3F4F6`, border `1px solid #23252A`, `6px` radius.
- **Icon Actions:** Naked `44x44px` touch surfaces with centered `20px` or `24px` vector icons in `#F3F4F6` (active) or `#9CA3AF` (inactive).

### 4. Chips & Filters
- **Form:** Low-profile rectangular chips (`32px` height), `4px` radius.
- **Default State:** Background `#141518`, border `1px solid #23252A`, text `13px` `#9CA3AF`.
- **Selected State:** Background `#23252A`, border `1px solid #E89A24`, text `13px` `#F3F4F6`. High-contrast badges use `#E89A24` foreground sparingly.

### 5. Native Grouped Settings & Lists
- **Structure:** Standard Android inset-grouped list cards with Surface 1 (`#141518`) background and `8px` radius.
- **List Items:** `48px` minimum height, separated by full-bleed or inset `1px` lines (`#23252A`).
- **Form Controls:** Checkboxes and switches use `#E89A24` in active states. Switches use a clean track-and-thumb geometry without heavy skeuomorphic shading.

### 6. Full Screen Player
- **Background:** Dynamic blurred canvas sampled from the current cover artwork, darkened by an 80% black scrim to preserve contrast.
- **Artwork:** Large centered `1:1` square, soft `8px` radius, subtle 1px border overlay (`rgba(255,255,255,0.06)`).
- **Scrubber / Waveform:** Slim `4px` horizontal bar (`#E89A24` progress fill, `#23252A` rail) with a discrete `12px` circular thumb indicator appearing on touch.