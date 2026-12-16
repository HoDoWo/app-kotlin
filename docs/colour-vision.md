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
| Tritanopia (blue/yellow) | Tuned matrix: the blue/yellow difference a tritanope loses is moved into red and green | #222 |
| Grayscale | Rec. 709 luminance in every channel, so lightness and contrast are kept | #223 |
| Colour tint | Every colour takes the tint's hue at its own luminance; presets or a custom hue, intensity capped so text stays AA | #224 |

The filters are a comfort aid, not a medical device or a replacement for Android's
own *Colour correction* (Settings › Accessibility), which filters the whole phone.
The preview screen says so and links to both (#225).

## Preview before applying (#225)

**Colour filter** opens `ColourVisionScreen`, not a dialog: the list of modes with their
summaries, and a sample of the app (`ColourSampleCard`: the brand, error, confirmation and
rating colours, a photo-like gradient, text, a link, an error, a confirmation and a button).

- Choosing a mode only previews it; **Apply this filter** stores it (Colour tint then opens
  the tint screen, as before).
- **Compare side by side** (on by default) shows the sample *Without filter* and *With: …*.
  They sit side by side when both fit at the current text size and stack otherwise (large
  text, narrow phones). Off shows only the filtered sample, full width.
- The app-wide filter is **paused** on this screen (`PauseColourVisionFilter()`), so
  "Without filter" is really unfiltered and the filtered sample applies only the mode being
  tried (`Modifier.colourVisionFilter`). It comes back when the screen closes.
- For TalkBack each sample is one item ("Sample of the app. With: Grayscale"); its colours
  cannot be read out and its button does nothing.
- **Open Android colour correction** tries `android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS`
  (not public API) and falls back to the Accessibility settings.

The accessibility statement ([accessibility-statement.md](accessibility-statement.md)) is
reached from the same Settings section.

## How it works

- `ColourVisionMatrix` (pure Kotlin, unit tested) builds one 4×5 colour matrix per
  mode. Protanopia, deuteranopia and tritanopia use matrices tuned for the app's
  palette (below), judged through the Machado et al. (2009) simulation at full
  severity. They replace #219's classic daltonisation, `M = I + shift · (I − simulation)`.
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
| Error / success, light | 20.0 | 29.0 | **39.1** |
| Error / success, dark | 12.2 | 25.8 | **33.1** |
| Panel dial / display, light | 4.3 | 31.8 | **30.7** |
| Panel dial / display, dark | 14.8 | 12.4 | **31.9** |
| Panel button / switch, dark | 10.6 | 6.1 | **20.1** |
| Error / secondary text, dark | 15.0 | – | **29.1** |
| Ishihara-like confusion pairs (median) | 0.0 | 13.7 | **22.6** |
| Error text on white, contrast | 6.46 | **3.97 (fails AA)** | 8.63 |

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
| Error / success, light | 7.5 | 16.1 | **43.3** |
| Error / success, dark | 3.6 | 20.2 | **34.0** |
| Panel dial / display, light | 17.8 | 24.3 | **46.4** |
| Panel dial / display, dark | 16.7 | 11.2 | **29.9** |
| Panel button / switch, dark | 6.5 | 5.7 | **19.4** |
| Error / secondary text, dark | 20.1 | 11.1 | **29.4** |
| Warning / success, light | 9.9 | 1.7 | **38.2** |
| Warning / success, dark | 11.5 | 8.1 | **39.5** |
| Warning / error, light | 3.7 | 16.8 | **9.0** |
| Warning / error, dark | 14.0 | 19.9 | **8.7** |
| Ishihara-like confusion pairs (median) | 0.0 | 9.6 | **24.6** |
| Error text on white, contrast | 6.46 | 5.59 | 4.50 |
| Warning text on light surface, contrast | 6.39 | – | 5.54 |

Photos stay natural: mean ColorChecker drift 6.5 dE2000, brand purples at most 5.4.

`DeuteranopiaFilterTest` keeps these properties: AA for error, success, warning
and brand text, every app pair at least as far apart as without the filter,
warning clearly apart from error and success, and output visibly different from
protanopia and from no filter on the status colours.
`python3 scripts/colour-vision/colour_vision_preview.py deuteranopia OUT_DIR` renders
the Ishihara-style plate: the digit is invisible to a deuteranope without the filter
and readable with it.

**Limits:** warning/error in the dark theme is less distinct than without the
filter (8.7 vs 14.0, still clearly visible); classic daltonisation kept it higher
but made warning and success almost identical in the light theme (1.7). Error text
on white keeps AA with no margin (4.50). As with protanopia, warnings and
errors must not rely on colour alone: text plus an icon (#229).

## Tritanopia (#222)

`TRITANOPIA_CORRECTION` is tuned with
`python3 scripts/colour-vision/tune_correction.py tritanopia`: same pipeline and
limits as the red/green filters, with the tritanopia simulation and its own pairs,
because a tritanope confuses blue with green and violet with grey, not red with
green. What matters here is the brand violet (`primary`): links, the verified
partner name and the sponsored strip; the amber highlights (discount badge, rating
star, warning); and the panel's blue, green, orange and purple.

How different the pairs look to a tritanope (CIEDE2000; about 2 is just noticeable):

| Pair | No filter | Classic daltonisation (#219) | Tuned |
|---|---|---|---|
| Link / body text, light | 25.8 | 48.1 | **26.2** |
| Link / secondary text, light | 17.2 | 36.2 | **17.2** |
| Link / error, dark | 28.4 | 13.9 | **41.5** |
| Panel button / display, dark | 9.1 | 9.4 | **12.5** |
| Panel dial / switch, dark | 12.5 | 16.7 | **16.0** |
| Rating star / secondary text, light | 36.3 | 14.3 | **43.5** |
| Discount badge / surface | 18.0 | 12.5 | **22.9** |
| Sponsored label / violet strip, light | 53.6 | 22.2 | **53.5** |
| Warning / success, light | 46.8 | 31.8 | **59.5** |
| Link / body text, dark | 8.1 | 12.1 | **9.8** |
| Link / secondary text, dark | 5.5 | 14.1 | **5.6** |
| Warning / error, dark | 3.7 | 12.0 | **4.2** |
| Confusion pairs (median) | 7.4 | 16.0 | **8.8** |
| Violet link text on light surface, contrast | 6.41 | 2.95 ✗ | 6.88 |
| Sponsored label on violet strip, contrast | 5.22 | 2.04 ✗ | 5.18 |
| White on brand, contrast | 6.73 | 3.04 ✗ | 7.23 |
| Success text on white, contrast | 6.34 | 9.04 | 4.79 |

Photos stay natural: mean ColorChecker drift 5.4 dE2000, brand purples at most 2.8
(classic daltonisation: 10.2 and 45.0).

The classic filter separated more pairs on paper, but it made violet text, the
sponsored label and white-on-brand buttons fail WCAG AA and turned the brand violet
into another colour. That is what the app shipped with since #219.

**Limits:** no 3×3 matrix pulls the dark theme's lavender links (`#C8BFFF`) far from
its grey text while keeping the rest. Lavender against secondary text reaches ~12
only if the light panel's blue button and purple switch drop from 52 to 24. Those
pairs are only kept no worse (link/secondary text 5.5 → 5.6), and the
tuning keeps them out of the maximised set because they held the search at the
identity. Links in chat are underlined and the verified partner name has a ✓ icon,
so they do not rely on colour. Warning against error in the dark theme
(orange `#FFB95F` against salmon `#FFB4AB`) is nearly one colour for a tritanope
with or without the filter (3.7 → 4.2), and warning/error in the light theme
stays where it was (14.3). Statuses must carry text and an icon (#229).

`TritanopiaFilterTest` keeps these properties: AA for link, sponsored, brand and
status text, the pairs above apart and never harder to tell apart than without the
filter, and output visibly different from protanopia, deuteranopia and no filter on
links and highlights. `python3 scripts/colour-vision/colour_vision_preview.py
tritanopia OUT_DIR` renders a plate in lavender and sage, the two ends of the
tritan confusion axis: the digit is barely visible to a tritanope without the
filter and readable with it.

## Retuned for the contrast audit (#228)

The three matrices above were tuned again for #228. The search now also keeps every
colour pair of the contrast audit at its WCAG minimum (4.5:1 text, 3:1 icons and
borders, 170 pairs over the four schemes): `scripts/colour-vision/contrast_pairs.json`,
written by `ContrastAuditTest` from `ContrastPairs`. The #220–#222 matrices took several of
those pairs below AA (brand purple on its tints, the sign-in header, status pills).
The separations above stay within a few dE of the #220–#222 results. Deuteranopia
also keeps warning/error dark at least at its #221 value and stays visibly different
from protanopia. See `docs/contrast-audit.md`.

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

## Colour tint (#224)

Settings › Accessibility › Colour filter › Colour tint opens the tint screen
(`ColourTintScreen`), and while the tint is on, *Tint colour and intensity* opens
it again. It offers three presets, **warm amber** `#FFCC80` (the default, at 30 %),
**cool blue** `#90CAF9` and **rose** `#F8BBD0`, plus a **custom** hue slider
(0–360°, at 30 % saturation and full brightness), an **intensity** slider, a sample
card and **Turn off tint**, which goes back to no filter and the default tint.

**Contrast-preserving blend.** `ColourVisionMatrix.tint` computes
`(1 − s) · colour + s · luminance · tint / luminance(tint)`. Every colour moves
towards the tint's hue but keeps its luminance, and WCAG contrast depends only
on luminance. The #219 blend went towards `luminance · tint`, which darkened
every light background: with `#FFC107` at its 30 % default, the light theme's
container text (4.54–4.57 without a tint) fell below AA, and only 13 % was safe.

**The cap.** Contrast still drops where a channel clips at 1, on near-white
backgrounds with deep tints. `TintSafety.maxStrength(tint)` is the strongest
whole percent at which all 58 text pairs of the app stay AA (or, if a pair is
already below AA, get no worse). The pairs cover every `on…`/background role of the
light, dark and both high-contrast schemes, success text, the sponsored strip and
the discount badge. The slider stops there, a note says why ("Limited to 83 % with
this colour…"), and at the limit it says that this is the strongest readable tint.
`colourVisionColorFilter` applies the same cap, so a stored value from before,
or one left over after switching to a deeper colour, can never be drawn above it.

| Tint | Limit |
|---|---|
| Warm amber `#FFCC80` | 83 % |
| Cool blue `#90CAF9` | 79 % |
| Rose `#F8BBD0` | 77 % |
| Custom: orange, yellow, green, cyan, sky (30°–210°) | 96–100 % |
| Custom: red, magenta, pink (0°, 300°, 330°) | 50–58 % |
| Custom: blue, violet (240°, 270°) | 39–56 % |
| #219 default `#FFC107` (old blend) | 13 % |

What sets every limit is the light theme's container text: `onPrimaryContainer`,
`onTertiaryContainer` and `onSecondaryContainer` on their containers are only
4.54–4.57:1 without any tint. Raising them (#228) would widen every range.

**Live preview.** The whole app is the preview. While a slider is dragged,
`AppPreferencesViewModel.previewColourTint` lays the tint over the stored
preferences without writing them. When the finger lifts (or a preset is
chosen), `setColourTint` stores it and ends the preview, so the app never
flashes back. The colour and the intensity are kept in DataStore like the other
modes and survive a restart.

**Limits:** a tint replaces hue with its own. Near the top of the range, error,
success and links take on the tint's hue and are told apart by brightness, their
icons and the link underline, not by colour (#229). The tint is a comfort aid and
does not replace a colour-vision filter. As with the other modes, the AR camera
feed is not tinted.

`TintSafetyTest` checks that every preset and every custom hue (every 30°), at its
limit, keeps all 58 pairs AA, that 2 % more breaks at least one, that the presets
allow at least 70 % and every hue at least 30 %, and that the default is inside its
limit. `ColourVisionMatrixTest` checks that the blend keeps luminance, and
`ColourVisionFilterTest` (device) checks that a tint above the limit is drawn at it.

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
  luminance, red/green separation improved, tint blend (luminance kept) and clamping.
- `ProtanopiaFilterTest`, `DeuteranopiaFilterTest`, `TritanopiaFilterTest` (JVM): the tuned matrices on the
  app's palette (shared colour maths in `ColourScience`).
- `GrayscaleFilterTest` (JVM): grayscale on the app's palette and the non-colour cues
  that replace it (#223).
- `ColourVisionPreviewTest` (JVM, Robolectric): every mode can be previewed without being
  stored, Apply and Turn off, side by side vs stacked at 200 % text, the app-wide filter
  paused while the preview is open, and the statement's sections and text at 200 % (#225).
- `TintSafetyTest` (JVM): every tint at its limit keeps all text AA, the limit is
  tight, and presets and custom hues leave a useful range (#224).
- `ColourVisionFilterTest` (device): every mode is drawn by the GPU as its matrix
  says, and a tint above its limit is drawn at the limit. `ColourTintScreenTest`
  (device): the tint screen's slider, limit note, presets and Turn off tint. Run
  with `./gradlew connectedDebugAndroidTest`.
