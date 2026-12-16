package com.hodowo.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.toSize
import androidx.test.core.app.ApplicationProvider
import com.hodowo.R
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.UserPreferences
import com.hodowo.ui.accessibility.ColourVisionFilter
import com.hodowo.ui.accessibility.LocalColourVisionFilter
import com.hodowo.ui.accessibility.PauseColourVisionFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Colour-vision preview and accessibility statement (#225): every filter can be tried
 * before it is applied, side by side or alone, the app-wide filter is paused meanwhile,
 * and both screens read well at 200 % text.
 */
@RunWith(RobolectricTestRunner::class)
// Real text layout (line breaks), so "no text is cut" means something.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// A phone-sized screen, so "side by side" and "one above the other" are both real cases.
@Config(qualifiers = "w411dp-h891dp")
class ColourVisionPreviewTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun text(id: Int, vararg args: Any): String = context.getString(id, *args)
    private fun label(mode: ColourVisionMode) = text(mode.label())
    private fun withSample(mode: ColourVisionMode) =
        hasContentDescription(text(R.string.colour_preview_sample_description, text(R.string.colour_preview_with, label(mode))))
    private val withoutSample by lazy {
        hasContentDescription(text(R.string.colour_preview_sample_description, text(R.string.colour_preview_without)))
    }

    /** Where a node is laid out, also when it is scrolled off screen (not clipped). */
    private fun bounds(matcher: SemanticsMatcher): Rect =
        compose.onNode(matcher).fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }

    private fun showPreview(stored: ColourVisionMode = ColourVisionMode.NONE, fontScale: Float = 1f, onApply: (ColourVisionMode) -> Unit = {}) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                ColourVisionScreen(
                    storedMode = stored,
                    tint = UserPreferences.DEFAULT_TINT,
                    tintStrength = UserPreferences.DEFAULT_TINT_STRENGTH,
                    onApply = onApply,
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun everyFilterCanBePreviewedWithoutApplyingIt() {
        val applied = mutableListOf<ColourVisionMode>()
        showPreview(onApply = { applied += it })
        ColourVisionMode.entries.forEach { mode ->
            compose.onNodeWithText(label(mode)).performScrollTo().performClick()
            compose.onNodeWithText(label(mode)).assertIsSelected()
            compose.onNode(withSample(mode)).assertExists()
        }
        assertTrue("Nothing is stored while trying filters", applied.isEmpty())
    }

    @Test
    fun applyStoresTheFilterBeingTried() {
        var applied: ColourVisionMode? = null
        showPreview(stored = ColourVisionMode.NONE, onApply = { applied = it })
        val inUse = text(R.string.colour_preview_in_use)
        compose.onNodeWithText(inUse).performScrollTo().assertIsNotEnabled()

        compose.onNodeWithText(label(ColourVisionMode.DEUTERANOPIA)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.colour_preview_apply)).performScrollTo().assertIsEnabled().performClick()
        assertEquals(ColourVisionMode.DEUTERANOPIA, applied)
    }

    @Test
    fun choosingOffWhenAFilterIsOnTurnsItOff() {
        var applied: ColourVisionMode? = null
        showPreview(stored = ColourVisionMode.GRAYSCALE, onApply = { applied = it })
        compose.onNodeWithText(label(ColourVisionMode.NONE)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.colour_preview_turn_off)).performScrollTo().performClick()
        assertEquals(ColourVisionMode.NONE, applied)
    }

    @Test
    fun compareShowsBothSamplesSideBySideAndOffShowsOnlyTheFilteredOne() {
        showPreview()
        compose.onNodeWithText(label(ColourVisionMode.PROTANOPIA)).performScrollTo().performClick()
        val without = bounds(withoutSample)
        val with = bounds(withSample(ColourVisionMode.PROTANOPIA))
        assertEquals("Side by side: same row", without.top, with.top)
        assertTrue("Side by side: filtered on the right", with.left >= without.right)

        compose.onNodeWithText(text(R.string.colour_preview_compare)).performScrollTo().performClick()
        compose.onNode(withoutSample).assertDoesNotExist()
        compose.onNode(withSample(ColourVisionMode.PROTANOPIA)).assertExists()
    }

    @Test
    fun at200PercentTextTheSamplesStackAndNoTextIsCut() {
        showPreview(fontScale = 2f)
        compose.onNodeWithText(label(ColourVisionMode.TRITANOPIA)).performScrollTo().performClick()
        val without = bounds(withoutSample)
        val with = bounds(withSample(ColourVisionMode.TRITANOPIA))
        assertTrue("One above the other", with.top >= without.bottom)
        assertNoTextIsCut()
    }

    @Test
    fun theAppWideFilterIsPausedWhileThePreviewIsShown() {
        var showPreview by mutableStateOf(true)
        var seen: ColorFilter? = null
        compose.setContent {
            ColourVisionFilter(UserPreferences(colourVisionMode = ColourVisionMode.GRAYSCALE)) {
                if (showPreview) PauseColourVisionFilter()
                seen = LocalColourVisionFilter.current
            }
        }
        compose.waitForIdle()
        assertNull("Paused: the preview's own samples are the only filtered content", seen)
        showPreview = false
        compose.waitForIdle()
        assertNotNull("Back to the stored filter once the preview is closed", seen)
    }

    // ---------- statement ----------

    @Test
    fun theStatementHasEverySectionAndAWayToReportABarrier() {
        compose.setContent { AccessibilityStatementScreen(onBack = {}) }
        listOf(
            R.string.a11y_statement_status_title,
            R.string.a11y_statement_features_title,
            R.string.a11y_statement_limits_title,
            R.string.a11y_statement_aid_title,
            R.string.a11y_statement_contact_title,
            R.string.a11y_statement_review_title
        ).forEach { heading ->
            compose.onNode(hasText(text(heading)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
        }
        compose.onNodeWithText(ACCESSIBILITY_CONTACT_EMAIL).assertExists()
        compose.onNodeWithText(text(R.string.a11y_statement_contact_button)).performScrollTo().assertIsEnabled()
        assertTrue("The statement is dated", text(R.string.a11y_statement_review_body).contains("2026"))
    }

    @Test
    fun theStatementIsReadableAt200PercentText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                AccessibilityStatementScreen(onBack = {})
            }
        }
        assertNoTextIsCut()
    }

    /**
     * No text is cut off at the bottom or ellipsized: every line it needs fits. (Width is
     * not checked: single-line texts report their natural width there, and wrapping
     * texts never overflow it.)
     */
    private fun assertNoTextIsCut() {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)).fetchSemanticsNodes()
        assertFalse(nodes.isEmpty())
        nodes.forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.forEach { layout ->
                val ellipsized = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
                assertFalse("Text cut: ${layout.layoutInput.text}", layout.didOverflowHeight || ellipsized)
            }
        }
    }
}
