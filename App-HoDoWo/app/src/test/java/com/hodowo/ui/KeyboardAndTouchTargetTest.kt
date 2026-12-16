package com.hodowo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.hodowo.ui.components.AppNavTab
import com.hodowo.ui.components.BottomNavBar
import com.hodowo.ui.components.MinTouchTarget
import com.hodowo.ui.components.initialFocusWithKeyboard
import com.hodowo.ui.components.sendOnEnter
import com.hodowo.ui.components.tabMovesFocus
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Touch targets, focus order and keyboard navigation (#227): every control in the main
 * flows is at least 48dp, and chat and checkout work from a hardware keyboard.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class KeyboardAndTouchTargetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun assertAtLeastMinTarget(description: String, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp) {
        assertTrue("$description is $width wide", width >= MinTouchTarget - 0.5.dp)
        assertTrue("$description is $height high", height >= MinTouchTarget - 0.5.dp)
    }

    // ---------- touch targets ----------

    @Test
    fun quantityStepperButtonsAreAtLeast48dp() {
        compose.setContent {
            QuantityStepper(quantity = 2, canIncrease = true, onDecrease = {}, onIncrease = {})
        }
        listOf("Decrease quantity", "Increase quantity").forEach { label ->
            val bounds = compose.onNodeWithContentDescription(label, substring = true, ignoreCase = true).getBoundsInRoot()
            assertAtLeastMinTarget(label, bounds.width, bounds.height)
        }
    }

    @Test
    fun bottomNavigationItemsAreAtLeast48dp() {
        compose.setContent {
            BottomNavBar(currentTab = AppNavTab.entries.first(), onTabSelected = {})
        }
        // Each tab is one selectable item (#226).
        val tabs = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).fetchSemanticsNodes()
        assertEquals(AppNavTab.entries.size, tabs.size)
        tabs.forEachIndexed { index, tab ->
            with(compose.density) {
                assertAtLeastMinTarget("Tab $index", tab.boundsInRoot.width.toDp(), tab.boundsInRoot.height.toDp())
            }
        }
    }

    // ---------- keyboard ----------

    @Test
    fun tabLeavesAMultiLineField() {
        compose.setContent {
            Column {
                TextField(value = "", onValueChange = {}, modifier = Modifier.testTag("message").tabMovesFocus())
                Button(onClick = {}, modifier = Modifier.testTag("next")) { Text("Next") }
            }
        }
        compose.onNodeWithTag("message").requestFocus()
        compose.onNodeWithTag("message").performKeyInput { pressKey(Key.Tab) }
        compose.onNodeWithTag("next").assertIsFocused()
        compose.onNodeWithTag("message").assertIsNotFocused()
    }

    @Test
    fun shiftTabGoesBackToThePreviousElement() {
        compose.setContent {
            Column {
                Button(onClick = {}, modifier = Modifier.testTag("previous")) { Text("Previous") }
                TextField(value = "", onValueChange = {}, modifier = Modifier.testTag("message").tabMovesFocus())
            }
        }
        compose.onNodeWithTag("message").requestFocus()
        compose.onNodeWithTag("message").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        compose.onNodeWithTag("previous").assertIsFocused()
    }

    @Test
    fun enterSendsAndShiftEnterDoesNot() {
        var sent by mutableIntStateOf(0)
        compose.setContent {
            var text by remember { mutableStateOf("") }
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.testTag("message").sendOnEnter(canSend = text.isNotBlank(), onSend = { sent++ })
            )
        }
        val field = compose.onNodeWithTag("message")
        field.requestFocus()
        // Nothing typed: Enter does not send an empty message.
        field.performKeyInput { pressKey(Key.Enter) }
        assertEquals(0, sent)

        field.performTextInput("The washer does not drain")
        field.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
        assertEquals(0, sent)
        field.performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, sent)
    }

    @Test
    fun theChatDockSendsWithEnterFromTheKeyboard() {
        var sent by mutableIntStateOf(0)
        compose.setContent {
            var text by remember { mutableStateOf("") }
            PersistentBottomChatDock(
                text = text,
                onTextChange = { text = it },
                onSend = { sent++ },
                onOpenCamera = {},
                onPickGallery = {},
                isSending = false
            )
        }
        val field = compose.onNode(androidx.compose.ui.test.hasSetTextAction())
        field.requestFocus()
        field.performTextInput("Error E21")
        field.performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, sent)
    }

    @Test
    fun aDialogStartsOnItsFirstFieldWithAKeyboard() {
        compose.setContent {
            val inputMode = LocalInputModeManager.current
            inputMode.requestInputMode(InputMode.Keyboard)
            AlertDialog(
                onDismissRequest = {},
                confirmButton = { TextButton(onClick = {}) { Text("OK") } },
                text = { TextField(value = "", onValueChange = {}, modifier = Modifier.initialFocusWithKeyboard().testTag("email")) }
            )
        }
        compose.onNodeWithTag("email").assertIsFocused()
    }

    @Test
    fun aDialogStartsWithNothingFocusedOnATouchScreen() {
        // Robolectric starts in keyboard mode; a phone used by touch is in touch mode.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        compose.setContent {
            AlertDialog(
                onDismissRequest = {},
                confirmButton = { TextButton(onClick = {}) { Text("OK") } },
                text = { TextField(value = "", onValueChange = {}, modifier = Modifier.initialFocusWithKeyboard().testTag("email")) }
            )
        }
        compose.onNodeWithTag("email").assertIsNotFocused()
    }

    @Test
    fun closingADialogGivesTheFocusBackToTheButtonThatOpenedIt() {
        compose.setContent {
            var open by remember { mutableStateOf(false) }
            Column {
                Button(onClick = {}, modifier = Modifier.testTag("before")) { Text("Before") }
                Button(onClick = { open = true }, modifier = Modifier.testTag("opener")) { Text("Delete") }
            }
            if (open) {
                AlertDialog(
                    onDismissRequest = { open = false },
                    confirmButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
                )
            }
        }
        compose.onNodeWithTag("opener").requestFocus()
        compose.onNodeWithTag("opener").performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText("Cancel").performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        compose.onNodeWithTag("opener").assertIsFocused()
    }
}
