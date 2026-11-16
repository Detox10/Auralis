---
name: Precision Audio Dark Glass
colors:
  surface: '#15171a'
  surface-dim: '#0c0d0f'
  surface-bright: '#282a2e'
  surface-container-lowest: '#08080a'
  surface-container-low: '#121315'
  surface-container: '#15171a'
  surface-container-high: '#1c1e22'
  surface-container-highest: '#24262b'
  on-surface: '#f5f5f5'
  on-surface-variant: '#a7a9af'
  inverse-surface: '#e2e2e6'
  inverse-on-surface: '#2f3034'
  outline: '#70737a'
  outline-variant: '#282a2e'
  surface-tint: '#ffb95d'
  primary: '#ffb95d'
  on-primary: '#0c0d0f'
  primary-container: '#2a1e0c'
  on-primary-container: '#fbd38d'
  inverse-primary: '#855400'
  secondary: '#ecbf89'
  on-secondary: '#462b02'
  secondary-container: '#624318'
  on-secondary-container: '#ddb17c'
  tertiary: '#82cfff'
  on-tertiary: '#00344b'
  tertiary-container: '#64b3e2'
  on-tertiary-container: '#004460'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#ffddb7'
  primary-fixed-dim: '#ffb95d'
  on-primary-fixed: '#2a1700'
  on-primary-fixed-variant: '#653e00'
  secondary-fixed: '#ffddb7'
  secondary-fixed-dim: '#ecbf89'
  on-secondary-fixed: '#2a1700'
  on-secondary-fixed-variant: '#5f4116'
  tertiary-fixed: '#c6e7ff'
  tertiary-fixed-dim: '#82cfff'
  on-tertiary-fixed: '#001e2d'
  on-tertiary-fixed-variant: '#004c6b'
  background: '#0c0d0f'
  on-background: '#f5f5f5'
  surface-variant: '#333538'
  info: '#38bdf8'
  on-info: '#0c0d0f'
typography:
  display-lg:
    fontFamily: Inter
    fontSize: 34px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
  headline-md-mobile:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 26px
  title-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '500'
    lineHeight: 22px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-md:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 18px
  label-sm:
    fontFamily: Inter
    fontSize: 12px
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
  gutter-mobile: 0.75rem
  gutter-tablet: 1.5rem
  margin: 1rem
  margin-mobile: 1rem
  margin-tablet: 2rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style
This design system defines an authoritative, high-fidelity audio production environment tailored for creators, sound engineers, and active listeners. The aesthetic pairs functional minimalism with tactical glassmorphism—grounded in an ink-depth charcoal foundation punctuated by a warm, radiant amber accent. 

Visual density balances dense information readouts (waveforms, track metrics, audio routing) with spatial clarity. The environment feels intentional, restrained, and utilitarian, evoking the physical presence of modern studio hardware blended with responsive digital precision. Every component guarantees a minimum 48dp physical interaction boundary to ensure reliable tactile operation during fast-paced studio workflows and mobile movement.

## Colors
The default presentation operates in deep OLED dark mode. The dominant ground `#0c0d0f` creates infinite perceived depth while preserving display efficiency. Brand resonance centers on `#e89a24` (Warm Amber), selected specifically for optical visibility without causing visual fatigue under extended working sessions.

### Contrast Verification (WCAG 2.1 AA & AAA)
- **Dark Mode Ratios:**
  - `on-background` (`#f5f5f5`) on `background` (`#0c0d0f`): **18.2:1** (Passes AAA Large & Body)
  - `primary` (`#e89a24`) on `background` (`#0c0d0f`): **8.6:1** (Passes AAA for UI components and headers, AA for text)
  - `on-primary` (`#0c0d0f`) on `primary` (`#e89a24`): **8.6:1** (Passes AAA)
  - `on-surface-variant` (`#a7a9af`) on `surface-container` (`#15171a`): **6.2:1** (Passes AA Body, AAA Large)
  - `tertiary` (`#81cfff`) on `background` (`#0c0d0f`): **10.5:1** (Passes AAA)
  - `error` (`#ffb4ab`) on `surface-container-high` (`#1c1e22`): **8.1:1** (Passes AAA)

- **Light Mode Fallback Context:**
  - Inverse surface shifts to `#e3e2e5` with primary switching to inverse `#855400`, ensuring a minimum 7.1:1 ratio against high-value surfaces.
  - Interactive strokes (`outline`: `#70737a`) maintain a minimum 3:1 graphical boundary contrast against all adjacent containers.

## Typography
Typography is executed entirely in Inter, emphasizing numerical clarity, compact vertical geometry, and consistent visual rhythm across both high-density metadata tables and large editorial display headers.

- **Display & Headline Levels:** Reserved for main view anchors, project titles, and modal headers. Mobile alternatives scale font size down by 4px to 6px to avoid word breaks and awkward line wraps on narrower viewports.
- **Title & Body Levels:** Standardized for audio metadata, mixer parameter labels, and track titles. Line heights are locked to a strict 4px grid multiple.
- **Label Levels:** Emphasize tracking adjustments and medium font weights for quick legibility in high-density timecodes, decibel indicators, and status chips.

## Layout & Spacing
The layout relies on an 8pt architectural grid with 4pt baseline subdivisions. A fluid column structure adapts seamlessly across three target form factors:

- **Mobile Portrait (< 600px):** 4 fluid columns, `margin-mobile` (1rem / 16px), `gutter-mobile` (0.75rem / 12px). Full-width linear row stacks for audio tracks and setting items. Floating mini-player snaps to the safe bottom inset.
- **Landscape Phone (600px - 839px):** 8 fluid columns, `margin` (1rem / 16px), `gutter` (1rem / 16px). Left/right dual-pane split: transport controls and waveforms on the left 5 columns, queue and channel metadata on the right 3 columns.
- **Tablet Expanded (>= 840px):** 12 fluid columns, `margin-tablet` (2rem / 32px), `gutter-tablet` (1.5rem / 24px). Multi-column dashboard with persistent vertical navigation rail (width: 72px or 240px expanded), central multi-track canvas, and docked right-hand inspector.

### 48dp Interactive Touch Target Standard
All interactive elements—including toggles, solo/mute buttons, transport triggers, and dropdown hit-boxes—must adhere to a strict minimum physical bounding box of 48x48dp (or 48px). If an icon or chip has an intrinsic visual height smaller than 48px (e.g., a 24px icon or a 32px chip), transparent padding or pseudo-elements (`::after`) must expand the hit area to 48px in all directions.

## Elevation & Depth
Depth is constructed through structured surface layering and deliberate, targeted glassmorphic treatment rather than heavy directional drop shadows.

- **Tonal Layering Hierarchy:**
  - Base canvas: `surface-container-lowest` (`#08080a`)
  - Primary working planes (rows, grids): `surface` (`#15171a`)
  - Raised cards & grouped modules: `surface-container-high` (`#1c1e22`)
  - Modals & dialog bodies: `surface-container-highest` (`#24262b`)
- **Restricted Glassmorphism:**
  Backdrop blur (`backdrop-blur(24px)`) paired with `rgba(21, 23, 26, 0.72)` background fill and a top structural stroke (`rgba(255, 255, 255, 0.08)`) is strictly restricted to:
  1. Sticky navigation headers
  2. Persistent bottom transport bars
  3. Floating mini-player modules
  4. Bottom modal sheets
- **Edge Definition:** Crisp, low-contrast ghost outlines (`outline-variant`: `#282a2e`) establish component separations without visual clutter.

## Shapes
A balanced roundedness tier (`roundedness: 2`) establishes tactile softness while preserving a clean, technical silhouette:
- **Base Components:** Inputs, track rows, and standard buttons utilize `0.5rem` (8px).
- **Surface Panels & Cards:** Larger containers use `rounded-lg` (1rem / 16px).
- **Floating Glass Shelves & Sheets:** Prominent interactive anchors use `rounded-xl` (1.5rem / 24px).
- **Tags, Pills & Status Dots:** Micro-badges, scrubber heads, and streaming indicators utilize fully rounded pill profiles (`9999px`).

## Components

### Component State Matrices

#### 1. Buttons
- **Primary (Filled Amber):**
  - *Default:* Background `primary` (`#e89a24`), text `on-primary` (`#0c0d0f`), font `label-md` weight 600, radius `0.5rem`, min-height 48px.
  - *Hover:* Background `#d48817`.
  - *Active/Pressed:* Background `#bd760f`, scale 0.98.
  - *Focus-Visible:* Outline 2px solid `primary`, offset 2px.
  - *Disabled:* Background `surface-container-high` (`#1c1e22`), text `on-surface-variant` (`#70737a`) with 40% opacity, cursor not-allowed.
- **Secondary / Ghost:**
  - *Default:* Transparent fill, stroke 1px `outline-variant` (`#282a2e`), text `on-surface` (`#f5f5f5`), min-height 48px.
  - *Hover:* Background `surface-bright` (`#282a2e`), stroke `outline` (`#70737a`).
  - *Active:* Background `surface-container-highest` (`#24262b`).
  - *Disabled:* Stroke `#1c1e22`, text `#70737a` (38% opacity).

#### 2. Input Fields
- Container: Background `surface-container-low` (`#121315`), stroke 1px `outline-variant` (`#282a2e`), height 48px, text `on-surface` (`#f5f5f5`), typography `body-md`.
- *Hover:* Border color `outline` (`#70737a`).
- *Focus:* Border color `primary` (`#e89a24`), inner shadow 0 0 0 1px `primary`.
- *Error:* Border color `error` (`#ffb4ab`), validation text `error` in `label-sm`.

#### 3. Selection Controls (Checkboxes & Radios)
- Visual size 20x20px housed inside a strict 48x48dp interactive bounding frame.
- *Unchecked:* Border 1.5px `outline` (`#70737a`), background transparent.
- *Checked:* Background `primary` (`#e89a24`), glyph/dot `on-primary` (`#0c0d0f`).
- *Hover:* Background tint `rgba(232, 154, 36, 0.12)`.

#### 4. Rows (Track List & Settings)
- Default structure: Linear rows spanning the full column width. Height 56px or 64px (exceeding the 48dp minimum).
- *Default:* Background transparent, separated by 1px bottom divider `surface-container-high` (`#1c1e22`).
- *Hover:* Background `surface-container` (`#15171a`).
- *Active/Playing:* Background `primary-container` (`#2a1e0c`), title highlighted in `primary` (`#e89a24`), with a 3px vertical accent bar pinned to the left edge.

#### 5. Editorial Cards
- Reserved exclusively for curated collections, featured sessions, or hardware status summaries. Never used for standard track listings.
- Background `surface-container` (`#15171a`), border 1px `outline-variant` (`#282a2e`), corner radius `rounded-lg` (16px), inner padding `space-md` (16px).

#### 6. Chips & Badges
- Non-interactive status badges: Height 24px, pill-radius (`9999px`), background `surface-container-high` (`#1c1e22`), text `on-surface-variant` (`#a7a9af`), font `label-sm`.
- Interactive filter chips: Visual height 32px positioned centered within a 48px hit area.