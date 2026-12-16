package com.hodowo.ui.accessibility

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.hodowo.ui.theme.ContrastKind
import com.hodowo.ui.theme.ContrastPairs
import com.hodowo.ui.theme.DarkColors
import com.hodowo.ui.theme.DarkHighContrastColors
import com.hodowo.ui.theme.LightColors
import com.hodowo.ui.theme.LightHighContrastColors
import com.hodowo.ui.theme.OnTertiaryFixed
import com.hodowo.ui.theme.TertiaryFixed
import com.hodowo.ui.theme.extendedPalette
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Keeps the colour tint (#224) readable: the presets, the custom tint for a hue, and
 * the strongest strength at which every text colour of the app stays WCAG AA (4.5:1)
 * on its background in the light, dark and both high-contrast themes. A pair that is
 * already below AA without a tint may not get any worse.
 *
 * The tint keeps each colour's luminance (see [ColourVisionMatrix.tint]), so contrast
 * only drops where a channel clips at 1: light tints allow most of the range, deep
 * ones (red, magenta, violet) much less. Pure Kotlin, so it is unit tested on the JVM.
 */
object TintSafety {

    enum class Preset(val argb: Int) {
        AMBER(0xFFFFCC80.toInt()),
        BLUE(0xFF90CAF9.toInt()),
        ROSE(0xFFF8BBD0.toInt())
    }

    /** Saturation of a custom tint: pale enough that every hue allows a useful range. */
    const val CUSTOM_SATURATION = 0.3f

    private const val WCAG_AA = 4.5f
    private const val STEPS = 100

    /** The tint for a [hue] in degrees (0..360) at [CUSTOM_SATURATION] and full brightness. */
    fun customTint(hue: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f / 60f
        val sector = floor(h).toInt()
        val f = h - sector
        val s = CUSTOM_SATURATION
        val p = 1f - s
        val q = 1f - s * f
        val t = 1f - s * (1f - f)
        val (r, g, b) = when (sector) {
            0 -> Triple(1f, t, p)
            1 -> Triple(q, 1f, p)
            2 -> Triple(p, 1f, t)
            3 -> Triple(p, q, 1f)
            4 -> Triple(t, p, 1f)
            else -> Triple(1f, p, q)
        }
        return Color(r, g, b).toArgb()
    }

    /** The hue (0..360) of [argb], for the custom tint slider. */
    fun hueOf(argb: Int): Float {
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxChannel = max(r, max(g, b))
        val delta = maxChannel - min(r, min(g, b))
        if (delta == 0f) return 0f
        val hue = when (maxChannel) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        return (hue + 360f) % 360f
    }

    /** The preset [argb] is, or null for a custom tint. */
    fun presetOf(argb: Int): Preset? = Preset.entries.firstOrNull { it.argb == argb }

    private val cache = HashMap<Int, Float>()

    /**
     * The strongest strength (0..1, in whole percent) for [tintArgb] at which no text
     * pair falls below AA (or below its value without a tint, if that is lower).
     */
    fun maxStrength(tintArgb: Int): Float = synchronized(cache) {
        cache.getOrPut(tintArgb or OPAQUE) { computeMaxStrength(tintArgb) }
    }

    /** [strength] limited to the safe range for [tintArgb]. */
    fun safeStrength(tintArgb: Int, strength: Float): Float =
        if (strength.isFinite()) strength.coerceIn(0f, maxStrength(tintArgb)) else 0f

    /** Whether every text pair keeps AA (or its untinted contrast) at [strength]. */
    fun isReadable(tintArgb: Int, strength: Float): Boolean {
        val matrix = ColourVisionMatrix.tint(tintArgb, strength) ?: return true
        return TEXT_PAIRS.all { (foreground, background) ->
            val before = contrast(foreground, background)
            val after = contrast(apply(matrix, foreground), apply(matrix, background))
            after >= min(WCAG_AA, before) - TOLERANCE
        }
    }

    private fun computeMaxStrength(tintArgb: Int): Float {
        // Contrast falls as the strength grows (more clipping), so the first step
        // that fails ends the safe range.
        var safe = 0
        for (step in 1..STEPS) {
            if (!isReadable(tintArgb, step / STEPS.toFloat())) break
            safe = step
        }
        return safe / STEPS.toFloat()
    }

    /**
     * Text (foreground, background) of every scheme, as sRGB channels 0..1: the Material
     * roles below plus every text pair of the contrast audit (#228, [ContrastPairs]).
     */
    internal val TEXT_PAIRS: List<Pair<FloatArray, FloatArray>> by lazy {
        val schemes = listOf(
            Triple(LightColors, false, false),
            Triple(DarkColors, true, false),
            Triple(LightHighContrastColors, false, true),
            Triple(DarkHighContrastColors, true, true)
        )
        schemes.flatMap { (scheme, dark, highContrast) ->
            schemePairs(scheme) + listOf(extendedPalette(dark, highContrast).success to scheme.surface) +
                ContrastPairs.forScheme(dark, highContrast)
                    .filter { it.kind == ContrastKind.TEXT }
                    .map { it.foreground to it.background }
        }.distinct().plus(
            listOf(
                // The sponsored strip (light) and the discount badge.
                TertiaryFixed to LightColors.primary,
                OnTertiaryFixed to TertiaryFixed
            )
        ).map { (foreground, background) -> foreground.channels() to background.channels() }
    }

    private fun schemePairs(scheme: ColorScheme): List<Pair<Color, Color>> = with(scheme) {
        listOf(
            onSurface to surface,
            onSurfaceVariant to surface,
            onSurfaceVariant to surfaceContainerHighest,
            primary to surface,
            onPrimary to primary,
            onPrimaryContainer to primaryContainer,
            onSecondaryContainer to secondaryContainer,
            onTertiaryContainer to tertiaryContainer,
            tertiary to surface,
            error to surface,
            onError to error,
            onErrorContainer to errorContainer,
            inverseOnSurface to inverseSurface
        )
    }

    private const val OPAQUE = 0xFF shl 24
    private const val TOLERANCE = 1e-4f

    private fun Color.channels() = floatArrayOf(red, green, blue)

    private fun apply(matrix: FloatArray, colour: FloatArray): FloatArray = FloatArray(3) { row ->
        (matrix[row * 3] * colour[0] + matrix[row * 3 + 1] * colour[1] + matrix[row * 3 + 2] * colour[2])
            .coerceIn(0f, 1f)
    }

    private fun contrast(a: FloatArray, b: FloatArray): Float {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private fun luminance(srgb: FloatArray): Float =
        0.2126f * toLinear(srgb[0]) + 0.7152f * toLinear(srgb[1]) + 0.0722f * toLinear(srgb[2])

    private fun toLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
}
