# Colour-vision filters (#219)

The app can draw everything through one colour filter, chosen in
**Settings › Accessibility › Colour filter**. The modes are stored in DataStore
(`ColourVisionMode`, `colourTint`, `tintStrength` in `UserPreferences`) and apply
at once, without a restart.

| Mode | What it does | Tuned in |
|---|---|---|
| Off | No filter, no extra layer (zero cost) | – |
| Protanopia (red/green) | Daltonisation: the red/green difference a protanope loses is moved to green and blue | #220 |
| Deuteranopia (green/red) | Tuned matrix: the red/green difference a deuteranope loses is moved into brightness and blue | #221 |
| Tritanopia (blue/yellow) | The blue/yellow difference is moved to red and green | #222 |
| Grayscale | Rec. 709 luminance in every channel, so lightness and contrast are kept | #223 |
| Colour tint | Blend towards a monochrome image in the chosen colour, 0–100 % | #224 |

The filters are a comfort aid, not a medical device or a replacement for Android's
own *Colour correction* (Settings › Accessibility), which filters the whole phone.

## How it works

- `ColourVisionMatrix` (pure Kotlin, unit tested) builds one 4×5 colour matrix per
  mode. Protanopia and deuteranopia use matrices tuned for the app's palette (below);
  tritanopia still uses classic daltonisation from the Machado et al. (2009)
  simulation at full severity: `M = I + shift · (I − simulation)`.
- `ColourVisionFilter` wraps `HoDoWoApp` in `MainActivity` and draws it through one
  offscreen layer (`saveLayer` with a `ColorMatrix` colour filter). This works the
  same from minSdk 24 to the latest Android; `RenderEffect` (API 31+) is not needed.
- Everything drawn by Compose in the main window is filtered: screens, Coil
  images, guide overlays and the CameraX preview (`PreviewView` in `COMPATIBLE`
  mode is a `TextureView`, so it is drawn through the layer).

## Protanopia (#220)

`PROTANOPIA_CORRECTION` is tuned for the app's palette with
`python3 scripts/colour-vision/tune_correction.py protanopia` (numpy). It simulates what a protanope
sees (Machado 2009, linear RGB) through the filter as the GPU applies it, and
searches 3×3 matrices whose rows sum to 1 (white and greys unchanged) under these
limits: WCAG AA kept for error and success text, no app pair harder to tell apart
than without a filter, at most 8 dE2000 mean drift on the 24 ColorChecker colours
(photos stay natural) and on the brand purples, coefficients within ±1.25.

How different the pairs look to a protanope (CIEDE2000; about 2 is just noticeable):

| Pair | No filter | Classic daltonisation (#219) | Tuned |
|---|---|---|---|
| Error / success, light | 20.0 | 29.0 | **41.3** |
| Error / success, dark | 12.2 | 25.8 | **34.3** |
| Panel dial / display, light | 4.3 | 31.8 | **29.0** |
| Panel dial / display, dark | 14.8 | 12.4 | **32.2** |
| Panel button / switch, dark | 10.6 | 6.1 | **20.8** |
| Error / secondary text, dark | 15.0 | – | **30.7** |
| Ishihara-like confusion pairs (median) | 0.0 | 13.7 | **24.0** |
| Error text on white, contrast | 6.46 | **3.97 (fails AA)** | 8.79 |

`ProtanopiaFilterTest` keeps these properties (AA, separation of every pair) so a
later change of the matrix or the palette cannot silently break them.
`python3 scripts/colour-vision/colour_vision_preview.py protanopia OUT_DIR` renders an
Ishihara-style plate and a real screenshot as a protanope sees them, without and
with the filter.

**Limit found on real screens:** in the light theme an error is only a little
more distinct from neutral grey text than without the filter (29 vs 24). Pushing
it further would distort photos. Errors must therefore never rely on colour
alone: text plus an icon (#229).

## Deuteranopia (#221)

`DEUTERANOPIA_CORRECTION` is tuned with
`python3 scripts/colour-vision/tune_correction.py deuteranopia`: same pipeline,
pairs and limits as protanopia, with the deuteranopia simulation, plus the orange
warning (theme `tertiary`: `#825100` light, `#FFB95F` dark) against error and
success, and WCAG AA for warning text. The warning pairs are maximised with the
others, except warning/error in the light theme, which is nearly one colour for
everyone (dE 3.7 for a deuteranope without the filter) and is only kept at
least as distinct as without the filter: maximising it pulled error/success down
from 46 to 20.

How different the pairs look to a deuteranope (CIEDE2000; about 2 is just noticeable):

| Pair | No filter | Classic daltonisation (#219) | Tuned |
|---|---|---|---|
| Error / success, light | 7.5 | 16.1 | **45.9** |
| Error / success, dark | 3.6 | 20.2 | **35.7** |
| Panel dial / display, light | 17.8 | 24.3 | **48.1** |
| Panel dial / display, dark | 16.7 | 11.2 | **30.7** |
| Panel button / switch, dark | 6.5 | 5.7 | **20.8** |
| Error / secondary text, dark | 20.1 | 11.1 | **28.0** |
| Warning / success, light | 9.9 | 1.7 | **39.9** |
| Warning / success, dark | 11.5 | 8.1 | **40.5** |
| Warning / error, light | 3.7 | 16.8 | **10.6** |
| Warning / error, dark | 14.0 | 19.9 | **8.6** |
| Ishihara-like confusion pairs (median) | 0.0 | 9.6 | **25.9** |
| Error text on white, contrast | 6.46 | 5.59 | 4.56 |
| Warning text on light surface, contrast | 6.39 | – | 6.09 |

Photos stay natural: mean ColorChecker drift 7.0 dE2000, brand purples at most 7.9.

`DeuteranopiaFilterTest` keeps these properties: AA for error, success, warning
and brand text, every app pair at least as far apart as without the filter,
warning clearly apart from error and success, and output visibly different from
protanopia and from no filter on the status colours.
`python3 scripts/colour-vision/colour_vision_preview.py deuteranopia OUT_DIR` renders
the Ishihara-style plate: the digit is invisible to a deuteranope without the filter
and readable with it.

**Limits:** warning/error in the dark theme is less distinct than without the
filter (8.6 vs 14.0, still clearly visible); classic daltonisation kept it higher
but made warning and success almost identical in the light theme (1.7). Error text
on white keeps AA with little margin (4.56). As with protanopia, warnings and
errors must not rely on colour alone: text plus an icon (#229).

## Grayscale (#223)

`ColourVisionMode.GRAYSCALE` puts the Rec. 709 luminance in every channel
(`ColourVisionMatrix.grayscale()`, from #219). It needs no tuning: lightness, and
therefore text contrast, is kept, and it stays usable with the dark theme, high
contrast and large text (all independent settings, stored together in DataStore).

Text stays readable; WCAG contrast after the filter:

| Text | Contrast |
|---|---|
| Error on white | 11.0 |
| Success on white | 5.2 |
| Warning on light surface | 7.0 |
| Error / success on dark surface | 10.6 / 10.5 |
| White on brand | 8.5 |

What it breaks is colour as the only cue. These states become (almost) the same
grey (lightness difference ΔL\*; about 2 is just noticeable):

| Pair | ΔL\* in grayscale |
|---|---|
| Error / success, dark | 0.3 |
| Warning / error, dark | 0.7 |
| Warning / success, dark | 0.4 |
| Panel dial / display, light | 1.6 |
| Panel dial / display, dark | 3.5 |

Fixed in #223, where colour was the only difference:

- **Compatibility badge** (product detail, parts catalogue, guide parts): the coloured
  dot is now an icon per state: check (fits), cross (does not fit), question mark
  (unknown), next to the text.
- **Panel overlay boxes**: each control kind has its own outline pattern (button solid,
  dial long dashes, switch short dashes, display dash-dot, other dotted), so the boxes
  stay apart without hue. The selected control's kind is also written below the photo.

Already fine without colour: error and confirmation messages are text; listing
status pills (Active/Sold) are text; the AI feedback pills have a thumb icon and
text; chat links are underlined. The full inventory of colour-coded states across
app, web and guide images is #229.

`GrayscaleFilterTest` keeps these properties: every colour becomes a grey, greys are
unchanged, text stays AA, the pairs above are recorded as collapsing (so a later
palette change that separates them is noticed), and every control kind and
compatibility state has its own pattern or icon.

## Known limitations and fallback

| Not filtered | Why | Fallback |
|---|---|---|
| AR camera feed (SceneView / ARCore) | Drawn on its own `SurfaceView` by Filament, outside the app's layer | The AR guide panel and buttons on top of it are filtered; Settings says that the AR camera view is not filtered. |
| Dialogs, bottom sheets, menus | Each one is a separate window | Every one uses `Modifier.windowColourVisionFilter()` (it reads `LocalColourVisionFilter`). `Dialog` has no modifier, so its content is wrapped in a `Box` with it. New dialogs must do the same. |
| Dropdown menu background | Material 3 applies `modifier` to the menu items, not to its surface | The items are filtered; the neutral menu surface is not (only visible with Colour tint). |
| Status and navigation bars | System UI | They only show system icons. |
| Shared images, screenshots | The filter only changes what is drawn | Intended: photos sent to the AI or the market are never altered. |

Do **not** use `Modifier.windowColourVisionFilter` or `Modifier.colourVisionFilter` inside the main window: that content is
already filtered and would be filtered twice.

## Performance

With **Off** there is no layer. With a filter, each frame draws the app once into
an offscreen buffer and composites it with the matrix on the GPU: one full-screen
texture of extra memory and one extra pass. See the PR for the frame-time
measurement (`adb shell dumpsys gfxinfo com.hodowo`).

## Tests

- `ColourVisionMatrixTest` (JVM): sizes, alpha kept, white/black kept, grayscale
  luminance, red/green separation improved, tint blend and clamping.
- `ProtanopiaFilterTest`, `DeuteranopiaFilterTest` (JVM): the tuned matrices on the
  app's palette (shared colour maths in `ColourScience`).
- `GrayscaleFilterTest` (JVM): grayscale on the app's palette and the non-colour cues
  that replace it (#223).
- `ColourVisionFilterTest` (device): every mode is drawn by the GPU as its matrix
  says. Run with `./gradlew connectedDebugAndroidTest`.
