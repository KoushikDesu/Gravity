# Gravity Design System

Authoritative reference derived from Google Stitch (`gravity_design_system.md`).

## Brand Identity

- **Developer:** King Tech 1120
- **Short Brand Mark:** `KS` (circular/squircle monogram)
- **Product:** Gravity / Gravity Agent
- **Visual Language:** Minimalist industrial — deep blacks, crisp whites, `1px` hairline borders, generous breathing room, and selective electric-blue accents.

## Color Tokens

| Token | Dark Value | Light Value | Usage |
|---|---|---|---|
| `AbsoluteBlack` | `#000000` | `#000000` | Splash screen & Gravity Live Mode |
| `Surface` | `#080808` | `#FAFAFA` | Main screen background |
| `SurfaceElevated` | `#121212` | `#FFFFFF` | Cards, sheets, drawers, composer |
| `SurfaceSecondary` | `#191919` | `#F4F4F5` | Nested pills, code blocks, inputs |
| `Border` | `#292929` | `#E4E4E7` | `1dp` hairline borders |
| `TextPrimary` | `#FFFFFF` | `#080808` | Primary headings & body |
| `TextSecondary` | `#A1A1AA` | `#52525B` | Descriptions & subtitles |
| `TextMuted` | `#71717A` | `#71717A` | Timestamps & metadata |
| `ElectricBlue` | `#3B82F6` | `#3B82F6` | Active states, live orb, progress, focus |
| `SoftBlueGlow` | `#60A5FA` | `#60A5FA` | Subtle highlight & sweep |
| `AccentContainer` | `#002E6A` | `#EDF0FF` | Selected pill / badge container |
| `OnAccentContainer` | `#D8E2FF` | `#002E6A` | Text on accent container |
| `Success` | `#22C55E` | `#22C55E` | Passing tests, allowed, healthy |
| `Warning` | `#F59E0B` | `#F59E0B` | Waiting for approval, cooldown, Turbo |
| `Error` | `#EF4444` | `#EF4444` | Denied, auth error, destructive |

## Typography

- **UI / Headings:** Sans-serif (Inter-aligned scale: `displayLg` 32sp, `headlineLg` 28sp, `headlineMd` 22sp, `headlineSm` 18sp, `bodyLg` 16sp, `bodyMd` 14sp, `bodySm` 12sp, `labelLg` 14sp, `labelMd` 12sp, `labelSm` 12sp).
- **Technical / Code / Metrics:** Monospace (JetBrains Mono-aligned: `monoMd` 13sp, `monoSm` 12sp) with `tabular-nums` for elapsed times, token counts, costs, and versions.

## Spacing & Shapes

- `4dp` base grid: `xs=4dp`, `sm=8dp`, `md=12dp`, `lg=16dp`, `xl=24dp`, `section=32dp`, `pageMargin=16dp`.
- Minimum touch target: `48dp`.
- Shapes: `sm=8dp`, `md=12dp`, `lg=16dp`, `xl=20dp`, `2xl=24dp`, `full=CircleShape`.

## Motion

- State change: `100ms` ease-out
- Surface enter: `240ms` decelerate (`cubic-bezier(0.2, 0, 0, 1)`)
- Surface exit: `160ms` accelerate (`cubic-bezier(0.3, 0, 1, 1)`)
- Orb pulse: `2400ms` ease-in-out
- Always respects Android `ANIMATOR_DURATION_SCALE` / reduced-motion preferences.
