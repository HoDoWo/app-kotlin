# WCAG AA contrast audit (#228)

Every colour pair the screens draw is checked for WCAG 2.1 AA in every appearance mode,
not only in the default light theme.

- **Text**: at least **4.5:1** (1.4.3). Large text is held to 4.5:1 too, so no pair depends on its size.
- **Icons, borders and other parts that identify a control**: at least **3:1** (1.4.11).
- **Modes**: light, dark, high-contrast light and high-contrast dark, each with no filter,
  protanopia, deuteranopia, tritanopia, grayscale and every tint preset at its strongest
  allowed strength. That makes 4 × 8 = 32 combinations per pair.

## How it is checked

- `ui/theme/ContrastPairs.kt` lists the pairs as the user sees them, with transparency already
  composited over the real background. Labels over photos are checked on a white and on a
  black picture. Each screen's own combinations are covered: body and secondary text,
  placeholders and search hints, prices, links, error and success messages, status pills,
  badges, chips, fixed tags, the sponsored strip and promoted ribbon, the sign-in header,
  snackbars and overlays on photos.
- `ContrastAuditTest` checks all of them in all 32 combinations, keeps the table below up to
  date, and writes `scripts/colour-vision/contrast_pairs.json`. It is a JVM unit test, so it
  runs in CI with `testDebugUnitTest` (Sonar workflow).
- The colour tint (`TintSafety`) and the colour-vision filters (`tune_correction.py`) use the
  same pairs, so a tint strength or a filter matrix that breaks one of them is never shipped.

When a screen draws a new combination, add it to `ContrastPairs` and regenerate:

```
cd App-HoDoWo
UPDATE_CONTRAST_AUDIT=1 ./gradlew testDebugUnitTest --tests '*ContrastAuditTest*'
```

## Failures found and fixed

Ratios are for the light theme unless another mode is named.

| Where | Problem | Before | Fix | After |
|---|---|---|---|---|
| Search hints, old (struck-through) prices, section headers | `outline` used as text | 4.06 | `outline` light `#707881` → `#5E666F` | 4.99 |
| Chat timestamps (AI, user) | `onSurfaceVariant` at 70 % | 3.96 | full `onSurfaceVariant` | 8.87 |
| Chat input hint | `onSurfaceVariant` at 60 % | 3.11 (HC light 4.27) | full `onSurfaceVariant` | 8.87 |
| Message bubble time, own messages | `onPrimary` at 70 % | 4.11 | full `onPrimary` | 6.73 |
| Part fit "unknown" pill | `outlineVariant` text and icon | 1.61 | `onSurface` text, `onSurfaceVariant` icon | 14.12 / 7.66 |
| Off-peak "normal" pill | amber `rating` as text | 3.33 | `onSurface` text; amber `tertiary` for the bolt and bars | 13.72 |
| Part fit and off-peak pills | green/red text on its own wash | 5.0 → 3.8 through deuteranopia/tritanopia | `onSurface` text; the icon and wash keep the colour (#229) | 13.30+ (icons 3.86+) |
| Promoted partner ribbon | peach and lavender text on `primary` / `primaryContainer` | 3.61; dark 1.32; HC dark 1.13 | fixed deep brand gradient (`BrandDeep`) in every theme, new `OnBrandDeep` | 8.07 / 8.03 |
| Sign-in header tagline | white at 88 % on the brand gradient | 3.98 | full white, `OverlayBrandLight` `#7258FC` → `#684CF2` | 5.38 |
| Tonal buttons, AI avatar (`primaryContainer`) | below AA through protanopia/deuteranopia | 4.54 → 3.50 | `primaryContainer` light → `#684CF2` + retuned filters | 4.60+ |
| Tertiary container | below AA through deuteranopia/tritanopia | 4.56 → 3.97 | `tertiaryContainer` light `#A36700` → `#966000` | 4.52+ |
| Rating bar | 2.85 through tritanopia | 3.25 | `rating` light `#B86E00` → `#A86300` | 3.10+ |
| Home search field border | `outlineVariant` at 50 % | 1.23 | `outline` | 5.54 |
| Empty rating stars | `outlineVariant` | 1.71 | `outline` | 5.82 |
| Unselected answer chips in chat | `surfaceContainerHigh` border | 1.17 | `outline` | 5.54 |
| Brand purple on its tints, links on raised containers, sponsored strip | below AA through protanopia/deuteranopia (down to 4.11) | – | protanopia, deuteranopia and tritanopia matrices retuned with every pair here as a constraint (see `docs/colour-vision.md`) | 4.5+ |

## Not checked, by design

- **Disabled controls** keep Material's 38 % opacity: WCAG exempts inactive components, and
  they stay visibly greyed out.
- **Decorative card borders and dividers** (`outlineVariant` at 20–60 %) only group content; the
  cards are not controls and their text carries no meaning in the border. WCAG 1.4.11 does
  not apply.
- **Photos, product images and the AR camera feed**: the picture is the background. Labels on
  them sit on a scrim and are checked against white and black pictures.
- **Brand logos and the colour swatches** in the colour tint screen.

## Screenshots for the pull request

Take each in light, dark and high contrast:

- Product search: search hint, struck-through price and promoted ribbon;
- product detail: compatibility pill (fits, does not fit, unknown) and rating stars;
- chat: timestamps, input hint and answer chips;
- off-peak card (cheap, normal, expensive);
- sign-in screen.

Take two more with Settings → Colour filter → Deuteranopia and → Tritanopia.

## Audit table

The ratio of every pair in each scheme without a filter, then the lowest ratio through any
filter, with the scheme and filter where it happens. Generated by `ContrastAuditTest`: do not
edit by hand.

<!-- contrast-audit:start -->
| Pair | Kind | Min | Light | Dark | HC light | HC dark | Lowest with a filter |
|---|---|---|---|---|---|---|---|
| Body text on the screen (onSurface / surface) | Text | 4.50 | 16.34 | 14.36 | 21.00 | 21.00 | 14.19 (Dark, rose tint at 77%) |
| Body text on a card (onSurface / surfaceContainerLowest) | Text | 4.50 | 17.17 | 14.94 | 21.00 | 21.00 | 14.76 (Dark, rose tint at 77%) |
| Secondary text, timestamps (onSurfaceVariant / surface) | Text | 4.50 | 8.87 | 10.85 | 15.89 | 19.03 | 8.24 (Light, rose tint at 77%) |
| Secondary text on a card (onSurfaceVariant / surfaceContainerLowest) | Text | 4.50 | 9.32 | 11.29 | 15.89 | 19.03 | 8.50 (Light, blue tint at 79%) |
| Secondary text on the darkest container (onSurfaceVariant / surfaceContainerHighest) | Text | 4.50 | 7.23 | 7.16 | 12.21 | 13.12 | 7.13 (Light, blue tint at 79%) |
| Search hint, old price, section header (outline / surfaceContainer) | Text | 4.50 | 4.99 | 5.20 | 12.37 | 15.45 | 4.77 (Light, amber tint at 83%) |
| Search hint on the search field (outline / surfaceContainerLow) | Text | 4.50 | 5.28 | 5.44 | 13.06 | 16.60 | 4.97 (Light, rose tint at 77%) |
| Price and links (primary / surfaceContainerLowest) | Text | 4.50 | 6.73 | 11.32 | 12.51 | 18.45 | 5.88 (Light, deuteranopia) |
| Links on a raised container (primary / surfaceContainerHigh) | Text | 4.50 | 5.50 | 8.40 | 10.18 | 14.25 | 4.67 (Light, deuteranopia) |
| Order details (secondary / surfaceContainerLowest) | Text | 4.50 | 6.46 | 11.32 | 13.91 | 18.66 | 5.89 (Light, blue tint at 79%) |
| Warning text (tertiary / surfaceContainerLowest) | Text | 4.50 | 6.72 | 11.33 | 14.48 | 18.40 | 5.82 (Light, deuteranopia) |
| Error message (error / surfaceContainerLowest) | Text | 4.50 | 6.46 | 11.34 | 14.01 | 18.43 | 4.50 (Light, deuteranopia) |
| Success message (success / surfaceContainerLowest) | Text | 4.50 | 6.34 | 11.49 | 8.40 | 12.53 | 4.79 (Light, tritanopia) |
| Their message bubble (onSurface / surfaceContainerLow) | Text | 4.50 | 15.58 | 13.31 | 19.41 | 19.35 | 13.14 (Dark, rose tint at 77%) |
| My message bubble (onPrimary / primary) | Text | 4.50 | 6.73 | 7.91 | 12.51 | 18.45 | 5.88 (Light, deuteranopia) |
| Filled button (onPrimary / primary) | Text | 4.50 | 6.73 | 7.91 | 12.51 | 18.45 | 5.88 (Light, deuteranopia) |
| AI avatar, tonal button (onPrimaryContainer / primaryContainer) | Text | 4.50 | 5.25 | 6.92 | 8.95 | 12.35 | 4.60 (Light, deuteranopia) |
| Chip (onSecondaryContainer / secondaryContainer) | Text | 4.50 | 4.57 | 7.28 | 9.39 | 12.34 | 4.50 (Light, blue tint at 79%) |
| Tertiary container (onTertiaryContainer / tertiaryContainer) | Text | 4.50 | 5.16 | 7.26 | 9.37 | 12.36 | 4.52 (Light, deuteranopia) |
| Error banner (onErrorContainer / errorContainer) | Text | 4.50 | 7.24 | 7.24 | 8.98 | 11.08 | 5.52 (Light, tritanopia) |
| Error button (onError / error) | Text | 4.50 | 6.46 | 7.72 | 14.01 | 18.43 | 4.50 (Light, deuteranopia) |
| Snackbar (inverseOnSurface / inverseSurface) | Text | 4.50 | 11.65 | 10.19 | 21.00 | 21.00 | 10.04 (Dark, rose tint at 77%) |
| Recommended badge, selected row (primary / primaryFixed) | Text | 4.50 | 5.20 | 7.34 | 7.36 | 7.87 | 4.68 (Light, protanopia) |
| Selected row text (onSurface / primaryFixed) | Text | 4.50 | 13.27 | 9.68 | 12.35 | 8.95 | 8.01 (HC dark, protanopia) |
| Factory-box badge, published button (secondary / secondaryFixed) | Text | 4.50 | 5.01 | 7.17 | 7.96 | 8.35 | 4.93 (Light, blue tint at 79%) |
| Listing status pill, active (primary on 12% primary) | Text | 4.50 | 5.57 | 9.10 | 9.85 | 14.79 | 4.95 (Light, deuteranopia) |
| Listing status pill, sold (secondary on 12% secondary) | Text | 4.50 | 5.42 | 9.06 | 11.05 | 14.96 | 5.21 (Light, rose tint at 77%) |
| Manuals badge, own appliance (primary on 10% primary) | Text | 4.50 | 5.75 | 9.47 | 10.28 | 15.54 | 5.10 (Light, deuteranopia) |
| Manuals badge, other appliance (secondary on 10% secondary) | Text | 4.50 | 5.62 | 9.43 | 11.48 | 15.65 | 5.35 (Light, rose tint at 77%) |
| Part fits pill text (onSurface on 12% success) | Text | 4.50 | 14.30 | 11.94 | 17.21 | 17.71 | 11.50 (Dark, tritanopia) |
| Part does not fit pill text (onSurface on 12% error) | Text | 4.50 | 13.94 | 12.02 | 16.31 | 16.79 | 11.68 (Dark, deuteranopia) |
| Part fit unknown pill text (onSurface on 12% onSurfaceVariant) | Text | 4.50 | 14.12 | 11.99 | 16.49 | 16.71 | 11.83 (Dark, rose tint at 77%) |
| Part fits icon (success on 12% success) | UI | 3.00 | 5.28 | 9.18 | 6.88 | 10.57 | 4.06 (Light, tritanopia) |
| Part does not fit icon (error on 12% error) | UI | 3.00 | 5.25 | 9.12 | 10.88 | 14.73 | 3.86 (Light, deuteranopia) |
| Part fit unknown icon (onSurfaceVariant on 12% onSurfaceVariant) | UI | 3.00 | 7.66 | 9.06 | 12.48 | 15.14 | 7.41 (Light, rose tint at 77%) |
| Off-peak pill, cheap (onSurface on 15% success) | Text | 4.50 | 13.73 | 11.12 | 16.39 | 16.71 | 10.59 (Dark, tritanopia) |
| Off-peak pill, normal (onSurface on 15% tertiary) | Text | 4.50 | 13.72 | 11.31 | 15.68 | 15.62 | 10.98 (Dark, deuteranopia) |
| Off-peak pill, expensive (onSurface on 15% error) | Text | 4.50 | 13.30 | 11.20 | 15.34 | 15.59 | 10.80 (Dark, deuteranopia) |
| Second-hand and pending tags (onTertiaryFixed / tertiaryFixed) | Text | 4.50 | 13.34 | 13.34 | 13.34 | 13.34 | 12.22 (Light, tritanopia) |
| Sponsored strip label (light: tertiaryFixed / primary; dark: onPrimaryContainer / primaryContainer) | Text | 4.50 | 5.22 | 6.92 | 9.70 | 12.35 | 4.51 (Light, protanopia) |
| Promoted ribbon label (tertiaryFixed / brandDeepContainer) | Text | 4.50 | 8.07 | 8.07 | 8.07 | 8.07 | 7.60 (Light, protanopia) |
| Promoted ribbon guarantee (onBrandDeep / brandDeepContainer) | Text | 4.50 | 8.03 | 8.03 | 8.03 | 8.03 | 7.87 (Light, protanopia) |
| Promoted ribbon centre (tertiaryFixed / brandDeep) | Text | 4.50 | 11.15 | 11.15 | 11.15 | 11.15 | 10.55 (Light, protanopia) |
| Sign-in header text (onOverlay / overlayBrandLight) | Text | 4.50 | 5.38 | 5.38 | 5.38 | 5.38 | 4.66 (Light, deuteranopia) |
| Sign-in header text (onOverlay / overlayBrand) | Text | 4.50 | 6.73 | 6.73 | 6.73 | 6.73 | 5.88 (Light, deuteranopia) |
| Label on the scrim, white photo (onOverlay / overlayScrim) | Text | 4.50 | 5.74 | 5.74 | 5.74 | 5.74 | 5.21 (Light, blue tint at 79%) |
| OEM tag, white photo (inverseOnSurface / 85% inverseSurface) | Text | 4.50 | 7.26 | 10.59 | 15.13 | 21.00 | 6.93 (Light, rose tint at 77%) |
| Label on the scrim, black photo (onOverlay / overlayScrim) | Text | 4.50 | 21.00 | 21.00 | 21.00 | 21.00 | 19.26 (Light, rose tint at 77%) |
| OEM tag, black photo (inverseOnSurface / 85% inverseSurface) | Text | 4.50 | 12.83 | 7.27 | 21.00 | 14.88 | 7.22 (Dark, tritanopia) |
| Text field and chip border (outline / surface) | UI | 3.00 | 5.54 | 5.87 | 14.13 | 18.01 | 5.14 (Light, rose tint at 77%) |
| Text field border on a card (outline / surfaceContainerLowest) | UI | 3.00 | 5.82 | 6.10 | 14.13 | 18.01 | 5.29 (Light, blue tint at 79%) |
| Focused field, selected chip (primary / surface) | UI | 3.00 | 6.41 | 10.89 | 12.51 | 18.45 | 5.60 (Light, deuteranopia) |
| Empty rating star (outline / surfaceContainerLowest) | UI | 3.00 | 5.82 | 6.10 | 14.13 | 18.01 | 5.29 (Light, blue tint at 79%) |
| Filled rating star (rating / surfaceContainerLowest) | UI | 3.00 | 4.72 | 11.91 | 7.84 | 12.99 | 3.90 (Light, deuteranopia) |
| Rating bar (rating / surfaceContainerHigh) | UI | 3.00 | 3.85 | 8.83 | 6.38 | 10.03 | 3.10 (Light, deuteranopia) |
| Status icons (success / surfaceContainerLowest) | UI | 3.00 | 6.34 | 11.49 | 8.40 | 12.53 | 4.79 (Light, tritanopia) |
| Status icons (error / surfaceContainerLowest) | UI | 3.00 | 6.46 | 11.34 | 14.01 | 18.43 | 4.50 (Light, deuteranopia) |
<!-- contrast-audit:end -->
