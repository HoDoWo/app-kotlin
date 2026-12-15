package com.hodowo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hodowo.R
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.UserPreferences
import com.hodowo.ui.accessibility.ColourVisionFilter
import com.hodowo.ui.accessibility.TintSafety
import com.hodowo.ui.theme.HoDoWoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.roundToInt

/**
 * The colour tint screen (#224) inside the real filter and theme, as in the app:
 * the intensity slider ends at the readable limit and says so, a preset keeps the
 * strength inside its own limit, and Turn off tint is offered.
 */
@RunWith(AndroidJUnit4::class)
class ColourTintScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var preferences by mutableStateOf(UserPreferences(colourVisionMode = ColourVisionMode.TINT))
    private val chosen = mutableListOf<Pair<Int, Float>>()
    private var turnedOff = false

    private fun show(tint: Int, strength: Float) {
        preferences = preferences.copy(colourTint = tint, tintStrength = strength)
        rule.setContent {
            HoDoWoTheme(preferences) {
                ColourVisionFilter(preferences) {
                    ColourTintScreen(
                        storedTint = preferences.colourTint,
                        storedStrength = preferences.tintStrength,
                        onPreview = { t, s -> preferences = preferences.copy(colourTint = t, tintStrength = s) },
                        onChosen = { t, s ->
                            chosen += t to s
                            preferences = preferences.copy(colourTint = t, tintStrength = s)
                        },
                        onTurnOff = { turnedOff = true },
                        onBack = {}
                    )
                }
            }
        }
    }

    @Test
    fun theIntensitySliderEndsAtTheReadableLimitAndSaysWhy() {
        val violet = TintSafety.customTint(240f)
        val limit = TintSafety.maxStrength(violet)
        show(violet, 0.2f)

        val intensity = rule.onNode(hasContentDescription(context.getString(R.string.settings_tint_intensity)))
        val range = intensity.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(limit, range.range.endInclusive, 0.001f)
        rule.onNodeWithText(context.getString(R.string.settings_tint_capped, (limit * 100).roundToInt()))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun aPresetKeepsTheStrengthInsideItsOwnLimit() {
        show(TintSafety.Preset.AMBER.argb, TintSafety.maxStrength(TintSafety.Preset.AMBER.argb))

        rule.onNodeWithText(context.getString(R.string.settings_tint_rose)).performClick()
        rule.waitForIdle()

        val (tint, strength) = chosen.last()
        assertEquals(TintSafety.Preset.ROSE.argb, tint)
        assertTrue("$strength within the rose limit", strength <= TintSafety.maxStrength(tint))
    }

    @Test
    fun theStoredStrengthIsShownCappedWhenItIsAboveTheLimit() {
        val rose = TintSafety.Preset.ROSE.argb
        show(rose, 1f)
        val intensity = rule.onNode(
            hasContentDescription(context.getString(R.string.settings_tint_intensity)) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        )
        val current = intensity.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertEquals(TintSafety.maxStrength(rose), current, 0.001f)
        rule.onNodeWithText(context.getString(R.string.settings_tint_at_cap)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun turnOffTintIsOffered() {
        show(TintSafety.Preset.BLUE.argb, 0.3f)
        rule.onNodeWithText(context.getString(R.string.settings_tint_turn_off)).performScrollTo().performClick()
        assertTrue(turnedOff)
    }
}
