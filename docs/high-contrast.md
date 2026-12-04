# High contrast (#213)

Settings → Accessibility → **High contrast**. It works in light and dark, and can be combined
with the colour-vision filters (`docs/colour-vision.md`) and any text size. It also wins over
"Dynamic colour", because wallpaper colours give no contrast guarantee. The brand purple stays:
there is no second palette, the same colours are only pushed further apart.

## What changes

The schemes are in `ui/theme/Palette.kt` (`LightHighContrastColors`, `DarkHighContrastColors`).
The tokens Material has no role for are in `ui/theme/ExtendedColors.kt` (`extendedPalette`).

| Token | Light → light high contrast | Dark → dark high contrast |
|---|---|---|
| surface / background | `#F8F9FF` → `#FFFFFF` | `#0E141B` → `#000000` |
| onSurface | `#0B1C30` → `#000000` | `#DDE3EE` → `#FFFFFF` |
| onSurfaceVariant (secondary text) | `#3F4850` → `#1B232B` | `#BFC7D2` → `#F0F4FA` |
| primary | `#583AE2` → `#2E0F9E` | `#C8BFFF` → `#F2EEFF` |
| outline | `#707881` → `#242C35` | `#89929C` → `#E9EEF5` |
| outlineVariant (dividers, card borders) | `#BFC7D2` → `#3A434D` | `#3F4850` → `#BCC4CF` |
| error | `#BA1A1A` → `#600004` | `#FFB4AB` → `#FFECE9` |
| PrimaryFixed (selected rows, chips) | `#E5DEFF` → `#C8BFFF` | `#33296E` → `#4126C9` |
| SecondaryFixed | `#DAE2FD` → `#B9C3E6` | `#2E3549` → `#3E465C` |
| Success ("it fits") | `#146E35` → `#0B5A23` | `#7DDC93` (same) |
| Rating (stars) | `#B86E00` → `#7A4500` | `#FFC14D` (same) |
| Control kinds (panel legend) | Material 700 → 900 tones | same |
| Pressed / focused state layer | 10% → 24% | 10% → 24% |

Colours over photos and the camera (`Overlay*`, `OnOverlay`, `OverlayScrim`) do not change:
the picture is their background.

## Targets and checks

- Text: **7:1** (WCAG AAA) on the surfaces cards use, at least **4.5:1** on every container.
- Outlines, dividers and focus: at least **3:1**.
- Selection tints: at least 1.5:1 from the surface, with text on them still at 7:1.
- Pressed and focused elements get a state layer about 2.4 times stronger than Material's
  (`HighContrastStates`), so the element being pressed or focused is clearly visible.
- Disabled controls keep Material's 38% opacity. WCAG exempts inactive components; they stay
  visibly greyed out, not hidden.

Tests: `ColorSchemeContrastTest` (Material roles) and `HighContrastTest` (cards, containers,
outlines, tints, extra tokens, state layers).

## Screenshots for the pull request

Turn on High contrast and take one screenshot per main screen in light and in dark:

- Home and chat;
- Market and a product;
- cart;
- sell form;
- My sales;
- Profile and Settings.

Take one more with Settings → Text size at 200%.
