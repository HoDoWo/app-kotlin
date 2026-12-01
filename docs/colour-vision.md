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
