# Colour-vision filters (#219)

The app can draw everything through one colour filter, chosen in
**Settings › Accessibility › Colour filter**. The modes are stored in DataStore
(`ColourVisionMode`, `colourTint`, `tintStrength` in `UserPreferences`) and apply
at once, without a restart.

| Mode | What it does | Tuned in |
|---|---|---|
| Off | No filter, no extra layer (zero cost) | – |
| Protanopia (red/green) | Daltonisation: the red/green difference a protanope loses is moved to green and blue | #220 |
| Deuteranopia (green/red) | Same, from the deuteranopia simulation | #221 |
| Tritanopia (blue/yellow) | The blue/yellow difference is moved to red and green | #222 |
| Grayscale | Rec. 709 luminance in every channel, so lightness and contrast are kept | #223 |
| Colour tint | Blend towards a monochrome image in the chosen colour, 0–100 % | #224 |

The filters are a comfort aid, not a medical device or a replacement for Android's
own *Colour correction* (Settings › Accessibility), which filters the whole phone.

## How it works

- `ColourVisionMatrix` (pure Kotlin, unit tested) builds one 4×5 colour matrix per
  mode. The three correction modes start from the Machado et al. (2009) simulation
  matrices at full severity: `M = I + shift · (I − simulation)`.
- `ColourVisionFilter` wraps `HoDoWoApp` in `MainActivity` and draws it through one
  offscreen layer (`saveLayer` with a `ColorMatrix` colour filter). This works the
  same from minSdk 24 to the latest Android; `RenderEffect` (API 31+) is not needed.
- Everything drawn by Compose in the main window is filtered: screens, Coil
  images, guide overlays and the CameraX preview (`PreviewView` in `COMPATIBLE`
  mode is a `TextureView`, so it is drawn through the layer).

## Protanopia (#220)

`PROTANOPIA_CORRECTION` is tuned for the app's palette with
`scripts/colour-vision/tune_protanopia.py` (numpy). It simulates what a protanope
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
`scripts/colour-vision/protanopia_preview.py` renders an Ishihara-style plate and
a real screenshot as a protanope sees them, without and with the filter.

**Limit found on real screens:** in the light theme an error is only a little
more distinct from neutral grey text than without the filter (29 vs 24). Pushing
it further would distort photos. Errors must therefore never rely on colour
alone: text plus an icon (#229).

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
- `ColourVisionFilterTest` (device): every mode is drawn by the GPU as its matrix
  says. Run with `./gradlew connectedDebugAndroidTest`.
