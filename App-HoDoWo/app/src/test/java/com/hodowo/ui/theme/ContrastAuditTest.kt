package com.hodowo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.hodowo.data.ColourVisionMode
import com.hodowo.ui.accessibility.ColourVisionMatrix
import com.hodowo.ui.accessibility.TintSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG AA contrast audit (#228): every colour pair the screens draw ([ContrastPairs]) in
 * light, dark and both high-contrast schemes, also seen through every colour filter
 * (protanopia, deuteranopia, tritanopia, grayscale and each tint preset at its strongest
 * allowed strength). Text needs 4.5:1, icons and control borders 3:1.
 *
 * It also keeps the audit table in docs/contrast-audit.md up to date. After changing a
 * colour or a pair, regenerate it with
 * `UPDATE_CONTRAST_AUDIT=1 ./gradlew testDebugUnitTest --tests '*ContrastAuditTest*'`.
 */
class ContrastAuditTest {

    private data class Scheme(val label: String, val dark: Boolean, val highContrast: Boolean)

    private data class Filter(val label: String, val matrix: FloatArray?)

    private val schemes = listOf(
        Scheme("Light", dark = false, highContrast = false),
        Scheme("Dark", dark = true, highContrast = false),
        Scheme("HC light", dark = false, highContrast = true),
        Scheme("HC dark", dark = true, highContrast = true)
    )

    private val filters: List<Filter> = listOf(
        Filter("no filter", null),
        Filter("protanopia", ColourVisionMatrix.forMode(ColourVisionMode.PROTANOPIA)),
        Filter("deuteranopia", ColourVisionMatrix.forMode(ColourVisionMode.DEUTERANOPIA)),
        Filter("tritanopia", ColourVisionMatrix.forMode(ColourVisionMode.TRITANOPIA)),
        Filter("grayscale", ColourVisionMatrix.forMode(ColourVisionMode.GRAYSCALE))
    ) + TintSafety.Preset.entries.map { preset ->
        val strength = TintSafety.maxStrength(preset.argb)
        Filter(
            "${preset.name.lowercase(Locale.ROOT)} tint at ${Math.round(strength * PERCENT)}%",
            ColourVisionMatrix.forMode(ColourVisionMode.TINT, preset.argb, strength)
        )
    }

    private fun ratio(pair: ContrastPair, filter: Filter): Float {
        val fg = channels(pair.foreground.red, pair.foreground.green, pair.foreground.blue, filter.matrix)
        val bg = channels(pair.background.red, pair.background.green, pair.background.blue, filter.matrix)
        val a = luminance(fg)
        val b = luminance(bg)
        return (max(a, b) + FLARE) / (min(a, b) + FLARE)
    }

    private fun channels(r: Float, g: Float, b: Float, matrix: FloatArray?) =
        matrix?.let { ColourVisionMatrix.apply(it, r, g, b) } ?: floatArrayOf(r, g, b)

    private fun luminance(c: FloatArray) =
        LUMA_R * linear(c[0]) + LUMA_G * linear(c[1]) + LUMA_B * linear(c[2])

    private fun linear(c: Float) =
        if (c <= SRGB_KNEE) c / SRGB_SLOPE else ((c + SRGB_OFFSET) / (1 + SRGB_OFFSET)).toDouble().pow(SRGB_GAMMA).toFloat()

    @Test
    fun everyPairPassesAaInEverySchemeAndFilter() {
        val failing = schemes.flatMap { scheme ->
            ContrastPairs.forScheme(scheme.dark, scheme.highContrast).flatMap { pair ->
                filters.mapNotNull { filter ->
                    val r = ratio(pair, filter)
                    if (r < pair.kind.minimum) {
                        "${scheme.label}, ${filter.label}: ${pair.name} = ${format(r)} (needs ${pair.kind.minimum})"
                    } else {
                        null
                    }
                }
            }
        }
        assertTrue("AA failures:\n" + failing.joinToString("\n"), failing.isEmpty())
    }

    @Test
    fun everySchemeAuditsTheSamePairs() {
        val names = schemes.map { s -> ContrastPairs.forScheme(s.dark, s.highContrast).map { it.name } }
        names.forEach { assertEquals(names.first(), it) }
        assertEquals("pair names are unique", names.first().size, names.first().toSet().size)
    }

    @Test
    fun theAuditTableInTheDocsIsUpToDate() {
        val doc = File(DOC_PATH)
        val table = auditTable()
        val current = doc.readText()
        val start = current.indexOf(START)
        val end = current.indexOf(END)
        assertTrue("$DOC_PATH needs the $START and $END markers", start >= 0 && end > start)
        val updated = current.substring(0, start + START.length) + "\n" + table + current.substring(end)
        if (System.getenv("UPDATE_CONTRAST_AUDIT") != null) doc.writeText(updated)
        assertEquals(
            "docs/contrast-audit.md is out of date: run UPDATE_CONTRAST_AUDIT=1 ./gradlew testDebugUnitTest --tests '*ContrastAuditTest*'",
            updated,
            current
        )
    }

    /**
     * The same pairs for scripts/colour-vision/tune_correction.py, which keeps them AA when it
     * tunes the colour-vision filters: one line per distinct pair, sRGB hex after compositing.
     */
    @Test
    fun thePairsForTheFilterTuningScriptAreUpToDate() {
        val file = File(PAIRS_PATH)
        val lines = schemes.flatMap { scheme ->
            ContrastPairs.forScheme(scheme.dark, scheme.highContrast).map { pair ->
                "  {\"scheme\": \"${scheme.label}\", \"name\": \"${pair.name}\", " +
                    "\"fg\": \"${hex(pair.foreground)}\", \"bg\": \"${hex(pair.background)}\", " +
                    "\"min\": ${pair.kind.minimum}}"
            }
        }
        val json = "[\n" + lines.joinToString(",\n") + "\n]\n"
        if (System.getenv("UPDATE_CONTRAST_AUDIT") != null) file.writeText(json)
        assertEquals(
            "$PAIRS_PATH is out of date: run UPDATE_CONTRAST_AUDIT=1 ./gradlew testDebugUnitTest --tests '*ContrastAuditTest*'",
            json,
            if (file.exists()) file.readText() else ""
        )
    }

    private fun hex(colour: Color) =
        String.format(Locale.ROOT, "#%06X", colour.toArgb() and RGB_MASK)

    /** One row per pair: its ratio in each scheme without a filter, then the lowest through any filter. */
    private fun auditTable(): String {
        val perScheme = schemes.map { ContrastPairs.forScheme(it.dark, it.highContrast) }
        val header = "| Pair | Kind | Min | " + schemes.joinToString(" | ") { it.label } + " | Lowest with a filter |\n" +
            "|---|---|---|" + schemes.joinToString("") { "---|" } + "---|\n"
        val rows = perScheme.first().indices.joinToString("\n") { index ->
            val pair = perScheme.first()[index]
            val plain = perScheme.map { format(ratio(it[index], filters.first())) }
            val worst = schemes.indices.flatMap { s ->
                filters.drop(1).map { f -> Triple(ratio(perScheme[s][index], f), schemes[s].label, f.label) }
            }.minBy { it.first }
            "| ${pair.name} | ${pair.kind.label} | ${format(pair.kind.minimum)} | " + plain.joinToString(" | ") +
                " | ${format(worst.first)} (${worst.second}, ${worst.third}) |"
        }
        return header + rows + "\n"
    }

    private fun format(value: Float) = String.format(Locale.ROOT, "%.2f", value)

    private companion object {
        /** Unit tests run in the app module, so the docs are two levels up. */
        const val DOC_PATH = "../../docs/contrast-audit.md"
        const val PAIRS_PATH = "../../scripts/colour-vision/contrast_pairs.json"
        const val RGB_MASK = 0xFFFFFF
        const val START = "<!-- contrast-audit:start -->"
        const val END = "<!-- contrast-audit:end -->"
        const val PERCENT = 100
        const val FLARE = 0.05f
        const val LUMA_R = 0.2126f
        const val LUMA_G = 0.7152f
        const val LUMA_B = 0.0722f
        const val SRGB_KNEE = 0.04045f
        const val SRGB_SLOPE = 12.92f
        const val SRGB_OFFSET = 0.055f
        const val SRGB_GAMMA = 2.4
    }
}
