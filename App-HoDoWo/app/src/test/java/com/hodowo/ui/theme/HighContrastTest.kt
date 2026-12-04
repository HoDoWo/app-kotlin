package com.hodowo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * High contrast (#213), light and dark: text 7:1 (WCAG AAA) on the surfaces cards use,
 * at least 4.5:1 on every container; outlines and dividers at least 3:1; selection tints
 * stand out from the surface and keep text readable; the extra tokens (success, ratings,
 * control kinds) follow the same rules. ColorSchemeContrastTest covers the Material roles.
 */
class HighContrastTest {

    private fun contrast(a: Color, b: Color): Float {
        val light = maxOf(a.luminance(), b.luminance())
        val dark = minOf(a.luminance(), b.luminance())
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun schemes() = listOf(false, true).map { dark ->
        Triple(if (dark) "dark" else "light", colorSchemeFor(dark, highContrast = true), extendedPalette(dark, true))
    }

    /** Where text sits in cards and lists. */
    private fun cardSurfaces(s: ColorScheme) = listOf(s.surface, s.surfaceContainerLowest, s.surfaceContainerLow)

    private fun allSurfaces(s: ColorScheme) = cardSurfaces(s) +
        listOf(s.surfaceContainer, s.surfaceContainerHigh, s.surfaceContainerHighest)

    private fun textColours(s: ColorScheme, e: ExtendedPalette) = mapOf(
        "onSurface" to s.onSurface,
        "onSurfaceVariant" to s.onSurfaceVariant,
        "primary" to s.primary,
        "error" to s.error,
        "success" to e.success,
        "rating" to e.rating,
        "controlButton" to e.controlButton,
        "controlDial" to e.controlDial,
        "controlSwitch" to e.controlSwitch,
        "controlDisplay" to e.controlDisplay,
        "controlOther" to e.controlOther
    )

    @Test
    fun textReachesAAAOnCardsAndAAOnEveryContainer() {
        val failing = schemes().flatMap { (name, s, e) ->
            textColours(s, e).flatMap { (token, colour) ->
                cardSurfaces(s).filter { contrast(colour, it) < AAA }.map { "$name $token on card: %.2f".format(contrast(colour, it)) } +
                    allSurfaces(s).filter { contrast(colour, it) < AA }.map { "$name $token: %.2f".format(contrast(colour, it)) }
            }
        }
        assertTrue(failing.joinToString("\n"), failing.isEmpty())
    }

    @Test
    fun outlinesAndDividersAreStrong() {
        schemes().forEach { (name, s, _) ->
            allSurfaces(s).forEach { surface ->
                assertTrue("$name outlineVariant", contrast(s.outlineVariant, surface) >= NON_TEXT)
                assertTrue("$name outline", contrast(s.outline, surface) >= NON_TEXT)
            }
        }
    }

    @Test
    fun selectionTintsStandOutAndKeepTextReadable() {
        schemes().forEach { (name, s, e) ->
            listOf("primaryFixed" to e.primaryFixed, "secondaryFixed" to e.secondaryFixed).forEach { (token, tint) ->
                assertTrue("$name $token vs surface", contrast(tint, s.surface) >= TINT_SEPARATION)
                assertTrue("$name onSurface on $token", contrast(s.onSurface, tint) >= AAA)
                assertTrue("$name primary on $token", contrast(s.primary, tint) >= AAA)
            }
        }
    }

    @Test
    fun theNormalSchemesKeepTheirTokensAndSuccessIsReadable() {
        val light = extendedPalette(dark = false, highContrast = false)
        val lightScheme = colorSchemeFor(dark = false, highContrast = false)
        cardSurfaces(lightScheme).forEach { assertTrue("success AA", contrast(light.success, it) >= AA) }
        // High contrast only changes the tokens when it is on.
        assertTrue(light != extendedPalette(dark = false, highContrast = true))
        assertTrue(extendedPalette(dark = true, highContrast = false).success == extendedPalette(dark = true, highContrast = true).success)
    }

    @Test
    fun pressedAndFocusedStatesAreStrongerThanMaterial() {
        assertTrue(HighContrastStates.pressedAlpha >= 2 * MATERIAL_PRESSED)
        assertTrue(HighContrastStates.focusedAlpha >= 2 * MATERIAL_FOCUSED)
    }

    private companion object {
        const val AA = 4.5f
        const val AAA = 7f
        const val NON_TEXT = 3f
        const val TINT_SEPARATION = 1.5f
        const val MATERIAL_PRESSED = 0.1f
        const val MATERIAL_FOCUSED = 0.1f
    }
}
