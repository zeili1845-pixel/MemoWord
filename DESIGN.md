# MomeWord Design System — v1.0.0（暮光词境 × Paper & Chrome）

> Fuses **Dusk Horizon (暮光词境)** atmospheric twilight skies with the two-tier **Paper & Chrome** editorial interface system (`init-animation_001.html` & `momeword-ui_002.html`), paired with a **Warm Sunlit Yellow-Light Gradient** bottom navigation dock for visual contrast and zero-recomposition GPU predictive-back motion.

## 1. Visual World & Polarity Architecture

MomeWord ships **two first-class, independently calibrated twilight schemes** following Android system polarity by default (`ThemePreference.SYSTEM`), with instant manual override in Settings:

| Role | Dawn Mist Twilight (`LightMomePalette`) | Midnight Nebula Twilight (`DarkMomePalette`) | Purpose |
| :--- | :--- | :--- | :--- |
| Sky Canvas | `#E5ECF8 → #F2EBF4 → #F9EFE7 → #FAF7F3` + Sunset Peach / Periwinkle glows | `#0B1020 → #141830 → #1D1829 → #10121C` + Horizon Amber / Nebula glows | GPU-cached (`drawWithCache`) full-bleed atmospheric twilight canvas |
| Tier 1: Paper Card | `93% #FFFEFA` (`1dp` crisp hairline rim) | `88% #161B2E` (`1dp` 13% frost rim) | Opaque matte reading panels for crisp long-session legibility |
| Tier 2: Chrome Bar | `90% #FFFDF6` + warm sunlit golden rim | `88% #151828` + candlelight golden rim | Translucent floating navigation capsule, tablet rail, and study dock |
| `inkPrimary` | `#171C2E` (Deep Midnight Indigo) | `#F3F3F8` (Frost Moonlight Ivory) | High-legibility primary typography |
| `inkSecondary` | `#565D75` (Dusk Slate) | `#A4ABCA` (Starlight Silver) | Supporting meanings & descriptions |
| `accent` | `#D96443` (Sunset Coral) | `#F2B668` (Warm Horizon Gold) | Primary focal accent & study progress |
| `accentWarm` | `#D1861E` (Warm Sunlit Amber) | `#F5C96B` (Luminous Sunlit Gold) | Streaks, retention warnings, free schedules |
| `accentPlum` | `#5E68C4` (Nebula Periwinkle) | `#9EA8FF` (Stardust Lavender) | AI Tutor & association signature |
| Bottom 4 Nav Buttons | Sunlit Lemon-Gold → Sunbeam → Honey → Burnished Amber (`#FFF6C8 → #F3B445`) | Pale Warm Yellow → Sunbeam → Candlelight → Lantern Gold (`#FFF09E → #FFBF4D`) | Warm yellowish-light contrast gradient against cool twilight sky to prevent visual fatigue |

## 2. Self-Hosted Variable Typography (`res/font/`)

- **Display, Headwords & Hero Telemetry — `Source Serif 4`** (`source_serif_regular.ttf`)
- **UI Structure & Body — `Manrope`** (`manrope_regular.ttf`) + system CJK fallback
- **Tabular Measurements — `JetBrains Mono`** (`jetbrains_mono_regular.ttf`, `fontFeatureSettings = "tnum"`)

## 3. Adaptive App Icons & Opening / Motion System

- **Bespoke Default Icon (`暮金深渊`)**: Midnight-twilight obsidian backdrop with radial warm amber-gold horizon glow, sculptural champagne-gold editorial serif **M** with an open-book V-fold highlight, pale sunlit-yellow 4-point star spark, and golden horizon hairline; plus 5 sculpted serif adaptive icon presets (`液态冰晶`, `赤金典藏`, `极光棱镜`, `素笺纸墨`, `晨雾青瓷`) in a 3×2 grid alongside gallery custom icon import.
- **Ink-on-Paper Opening & Unified Page-Turn Onboarding**: Radial ink-gold bloom behind letter-by-letter staggered Source Serif `"MomeWord"` wordmark, 4 animated horizontal step pill bars, a single consistent directional 3D Page-Turn step transition, and dark ink exit ceremony veil.
- **Zero-Recomposition GPU Predictive Back (`PredictiveBackOverlay.kt`)**: All drag, enter, and exit progress values are read exclusively inside `graphicsLayer` and `drawWithContent` lambdas with cached `RoundedCornerShape(28.dp)` clipping—zero recompositions, zero layout passes, zero pop-out or flash when returning to the live underlying screen, and smooth animated exit on both edge gestures and top-bar back buttons.
