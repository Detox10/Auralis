---
name: Auralis Commercial Production System
colors:
  primary: '#e89a24'
  primary-container: '#2a1e0c'
  on-primary: '#0c0d0f'
  on-primary-container: '#fbd38d'
  background: '#0c0d0f'
  on-background: '#f5f5f5'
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
  outline: '#70737a'
  outline-variant: '#282a2e'
  info: '#38bdf8'
  on-info: '#0c0d0f'
  inverse-surface: '#e3e2e5'
  inverse-on-surface: '#303033'
  surface-tint: '#ffb95d'
  inverse-primary: '#855400'
  secondary: '#ecbf89'
  on-secondary: '#462b02'
  secondary-container: '#624318'
  on-secondary-container: '#ddb17c'
  tertiary: '#81cfff'
  on-tertiary: '#00344b'
  tertiary-container: '#36b5f2'
  on-tertiary-container: '#00445f'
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
  on-secondary-fixed-variant: '#5f4016'
  tertiary-fixed: '#c6e7ff'
  tertiary-fixed-dim: '#81cfff'
  on-tertiary-fixed: '#001e2d'
  on-tertiary-fixed-variant: '#004c6b'
  surface-variant: '#343537'
typography:
  font-family: Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif
  display-large:
    font-size: 34px
    line-height: 40px
    font-weight: 700
    letter-spacing: -0.5px
  headline-medium:
    font-size: 22px
    line-height: 28px
    font-weight: 600
  title-medium:
    font-size: 16px
    line-height: 22px
    font-weight: 500
  body-medium:
    font-size: 14px
    line-height: 20px
    font-weight: 400
  label-small:
    font-size: 12px
    line-height: 16px
    font-weight: 500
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
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
elevation:
  none: 0
  glass: backdrop-blur(24px) bg-[#15171a]/72 border-t border-white/8
roundness:
  none: 0px
  xs: 4px
  sm: 6px
  md: 8px
  lg: 12px
  xl: 14px
  2xl: 20px
  3xl: 28px
  full: 9999px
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
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

# Auralis Commercial Production System Specification

## Foundations
- **Base Surface**: `#0C0D0F` (True OLED charcoal)
- **Single Brand Color**: `#E89A24` (Warm Amber, 4.5:1+ contrast on dark charcoal)
- **Neutral Source Tagging**: "Playing from online source" (Strictly no third-party branding)
- **Glass Surfaces**: Restricted exclusively to bottom bar, floating mini-player, top sticky bars, and modal sheets.
- **Touch Target Standard**: 48dp minimum hit area for all interactive controls.
- **Rhythm**: Rows for songs and settings; cards only for editorial/featured moments.