package com.hodowo.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.hodowo.ui.components.AppNavTab
import com.hodowo.ui.components.BottomNavBar
import com.hodowo.viewmodel.ManualGuide
import com.hodowo.viewmodel.ManualStep
import com.hodowo.viewmodel.Message
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * What TalkBack gets in the critical flows (#226): chat, guide steps, checkout and the
 * bottom navigation. Runs on the JVM with Robolectric, so it runs in CI.
 */
@RunWith(RobolectricTestRunner::class)
class TalkBackSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    // ---------- chat ----------

    @Test
    fun aUserMessageIsReadAsOneItemThatSaysWhoWroteIt() {
        compose.setContent {
            UserMessageItem(message = Message(id = 1, text = "The washer does not drain", isUser = true, timestamp = 0))
        }
        compose.onNode(hasContentDescription("You said: The washer does not drain", substring = true)).assertExists()
        // The text is not a second focus stop.
        compose.onAllNodesWithText("The washer does not drain").assertCountEquals(0)
    }

    @Test
    fun feedbackPillsSayWhatTheyRateAndWhetherTheyAreChosen() {
        compose.setContent {
            FeedbackPill(
                text = "Yes",
                icon = Icons.Default.ThumbUp,
                isSelected = true,
                selectedColor = Color.Blue,
                onClick = {},
                accessibilityLabel = "Helpful answer"
            )
        }
        compose.onNode(hasContentDescription("Helpful answer") or hasText("Helpful answer"), useUnmergedTree = false)
            .assertIsSelected()
    }

    @Test
    fun theMicCanBeUsedWithoutPressAndHold() {
        var pressed = 0
        compose.setContent {
            PersistentBottomChatDock(
                text = "",
                onTextChange = {},
                onSend = {},
                onOpenCamera = {},
                onPickGallery = {},
                isSending = false,
                isListening = false,
                onMicPress = { pressed++ }
            )
        }
        val mic = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not listening"))
        mic.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        mic.assert(
            SemanticsMatcher("click is labelled start dictation") {
                SemanticsActions.OnClick in it.config && it.config[SemanticsActions.OnClick].label == "start dictation"
            }
        )
        mic.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, pressed)
    }

    // ---------- guide ----------

    @Test
    fun guideStepsAreHeadingsThatCanBeSelected() {
        val guide = ManualGuide(
            applianceName = "Washer",
            issueTitle = "Does not drain",
            overview = "Clean the filter.",
            steps = listOf(
                ManualStep(number = 1, title = "Unplug the washer", description = "Safety first."),
                ManualStep(number = 2, title = "Open the filter cover", description = "Bottom right.")
            )
        )
        // The steps list of the guide viewer (the whole dialog also checks ARCore, which
        // needs a device).
        compose.setContent {
            var selected by remember { mutableStateOf<Int?>(null) }
            StepsPane(guide = guide, selected = selected, onSelect = { selected = it })
        }

        val firstStep = compose.onNode(isHeading() and hasText("Unplug the washer", substring = true))
        firstStep.assertIsNotSelected()
        firstStep.performClick()
        compose.onNode(isHeading() and hasText("Unplug the washer", substring = true) and isSelectedMatcher())
            .assertExists()
    }

    // ---------- checkout ----------

    @Test
    fun theQuantityStepperIsLabelledAndAnnouncesChanges() {
        var increased = false
        compose.setContent {
            QuantityStepper(quantity = 2, canIncrease = true, onDecrease = {}, onIncrease = { increased = true })
        }
        compose.onNodeWithContentDescription("Quantity: 2")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        compose.onNodeWithContentDescription(stringOf(com.hodowo.R.string.cart_increase)).performClick()
        assertTrue(increased)
    }

    // ---------- navigation ----------

    @Test
    fun bottomTabsAreSelectableTabsFocusedOnce() {
        var chosen: AppNavTab? = null
        compose.setContent { BottomNavBar(currentTab = AppNavTab.HOME, onTabSelected = { chosen = it }) }

        val home = stringOf(AppNavTab.HOME.labelRes)
        val market = stringOf(AppNavTab.MARKET.labelRes)
        compose.onNodeWithText(home).assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        compose.onNodeWithText(market).assertIsNotSelected().performClick()
        assertEquals(AppNavTab.MARKET, chosen)
        // Each tab is one focus stop: its label is not repeated by a second node.
        compose.onAllNodesWithText(home).assertCountEquals(1)
    }

    private fun isSelectedMatcher() = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    private fun stringOf(id: Int): String =
        androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)
}
