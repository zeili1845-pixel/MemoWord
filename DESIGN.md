# MomeWord Design System

> Grounded in the `impeccable` Android design standard, synthesizing editorial graphic-design discipline and mask-driven transition choreography (studied from the user-supplied Arknights graphic-design reference) with Apple-grade whitespace, calm hierarchy, and zero-overshoot spring precision.

## 1. Visual World & Polarity Architecture

MomeWord ships **two first-class, independently calibrated tonal schemes** following Android system polarity by default (`ThemePreference.SYSTEM`), with instant manual override in Settings:

| Role | Editorial Light Alabaster (`LightMomePalette`) | Abyssal Ink-Teal Dark (`DarkMomePalette`) | Purpose |
| :--- | :--- | :--- | :--- |
| `background` | `#F4F5F7` | `#0A1116` | Open gallery canvas without muddy mid-grey |
| `surface` | `#FFFFFF` | `#101A21` | Primary panels, study strips, bottom bar / rail |
| `surfaceElevated` | `#FAFBFD` | `#16242E` | Active wordbook emphasis, elevated controls |
| `surfaceSubtle` | `#ECEFF4` | `#132029` | Quiet metadata containers & expanded example trays |
| `hairline` | `#DCE2EA` | `#1E303C` | `0.5dp–0.75dp` architectural dividers replacing heavy shadows |
| `inkPrimary` | `#10161D` | `#EDF3F8` | Primary typography (≥ 12:1 contrast) |
| `inkSecondary` | `#4B5768` | `#95A8B8` | Supporting meanings & descriptions (≥ 5.2:1 contrast) |
| `accent` | `#0A66C2` | `#38BDF8` | Precision focus, retention curve stroke, active state |
| `ctaFill` / `ctaInk` | `#10161D` / `#F6F8FA` | `#F3E9D7` / `#10161D` | High-contrast focal CTA (warm parchment cream on dark) |
| `archivalGround` / `archivalGold` | `#0C141A` / `#E6C88B` | `#070D11` / `#EBD099` | Polarity-inverted archival sheet for Idiom 「问起源」 |
| Semantic States | `#0B805A` / `#B46909` / `#C8283E` | `#34D399` / `#FBBF24` / `#FB7185` | Safe retention / threshold warning / lapse |

## 2. Self-Hosted Variable Typography (`res/font/`)

All three typography voices are bundled directly in `app/src/main/res/font/` as variable TTFs and scaled strictly in `sp`:

- **Display & English Headwords — `Source Serif 4`** (`source_serif_regular.ttf`): Editorial literary authority for English words, phrases, idioms, and giant `5%`-opacity background initial-letter watermarks.
- **UI Structure & Body — `Manrope`** (`manrope_regular.ttf`) + system CJK fallback: Clean geometric legibility across headings, definitions, and controls.
- **Tabular Measurements — `JetBrains Mono`** (`jetbrains_mono_regular.ttf`, `fontFeatureSettings = "tnum"`): Reserved strictly for live numeric telemetry (`78%`, `08 / 20`, `14D`, retention curve axes, scheduled timestamps)—never decorative.

## 3. Craft Floor Discipline

- **Zero eyebrows/kickers** above headings; every heading carries its own hierarchy.
- **Zero Unicode/emoji icon substitutes**; all icons come from Material Icons Outlined and custom-drawn vector `Canvas` geometry (`GeometricDiamond`, `FourPointStarVector`).
- **Zero nested card clutter or gradient text**; structure relies on negative space, `0.5dp–0.75dp` hairlines, and crisp `6dp–8dp` container radii.
- **Native Android 9–17 compliance**: `48dp+` interactive touch targets, full edge-to-edge `WindowInsets`, Predictive Back support (`enableOnBackInvokedCallback`), compact bottom navigation bar (`< 600dp`) automatically switching to a `NavigationRail` on tablets/foldables (`>= 600dp`).

## 4. Apple Liquid Glass, Custom Icons & Authored Motion Choreography (`LiquidGlass.kt`, `MotionSystem.kt`, `PredictiveBackOverlay.kt`)

- **Liquid Glass Surfaces**: Layered translucent panels (`20dp–28dp` continuous corners) over a calm `LiquidGlassAmbientBackdrop`, combining diagonal top-left specular sheen, directional refractive rim borders, and a floating `28dp` Liquid Glass bottom navigation capsule.
- **Customizable Launcher Icons**: Six native Android adaptive `<activity-alias>` icons (`Abyssal`, `Liquid Frost`, `Archival Gold`, `Prism Aurora`, `Editorial Paper`, `Celadon Mist`) switchable live from Settings.
- **Interactive Full-Screen Predictive Back (`InteractivePredictiveBackOverlay`)**: Live underlying screen stays mounted and scales `0.94f -> 1.0f` while un-dimming in real time as the foreground screen tracks finger drag (`PredictiveBackHandler` on API 34+, left-edge drag on API 28–33), rounding into a `30dp` floating glass card that springs cleanly back to `0f` if the user cancels.

All motion adheres to **Zero-Overshoot Expo-Out deceleration** (`CubicBezierEasing(0.16f, 1f, 0.3f, 1f)`) and critically damped springs (`DampingRatioNoBouncy`, `stiffness = 460f`), with full degradation when Android system `Remove animations` (`ANIMATOR_DURATION_SCALE == 0`) is enabled:

1. **Entering Study Cabin — 38° Diagonal Edge Mask Wipe (`DiagonalWipeContainer`)**: Crisp `clipPath` diagonal sweep (`360ms`) with a subtle `2.2px` leading luminous edge.
2. **Definition Reveal & Daily Summary — Symmetrical Bilateral Hairline (`BilateralHairlineRule`)**: Center-outward `1dp` horizontal rule capped with geometric diamond markers (`360ms`).
3. **Bottom 「联想」 Thinking Focal Moment (`IridescentAssociationButton`)**: Smooth dual-layer reciprocating prismatic aurora wave (`RepeatMode.Reverse`, `1550ms` FastOutSlowIn) sweeping cyan → periwinkle → orchid → pearl-gold across both the illuminated rim and inner glass core, followed by a radial `IrisBloomPulse` upon completion.
4. **Idiom 「问起源」 Archival Shift (`SymmetricalCurtainReveal`)**: Center-outward vertical curtain parting (`380ms`) into the polarity-inverted dark ink & warm-gold archival manuscript dialog.
