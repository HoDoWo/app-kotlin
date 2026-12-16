package com.hodowo.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.launch

/**
 * Hardware keyboard in multi-line text fields (#227). A multi-line field would type a tab
 * character and keep the focus forever: here Tab goes to the next element and Shift+Tab
 * to the previous one, as in single-line fields.
 */
fun Modifier.tabMovesFocus(): Modifier = this then TabMovesFocusElement

private data object TabMovesFocusElement : ModifierNodeElement<TabMovesFocusNode>() {
    override fun create() = TabMovesFocusNode()
    override fun update(node: TabMovesFocusNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "tabMovesFocus"
    }
}

private class TabMovesFocusNode : Modifier.Node(), KeyInputModifierNode, CompositionLocalConsumerModifierNode {
    override fun onPreKeyEvent(event: KeyEvent): Boolean {
        if (event.key != Key.Tab || event.type != KeyEventType.KeyDown) return false
        currentValueOf(LocalFocusManager).moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
        return true
    }

    override fun onKeyEvent(event: KeyEvent): Boolean = false
}

/**
 * Enter sends the message of a chat field from a hardware keyboard (#227); Shift+Enter
 * still starts a new line. [canSend] says whether there is something to send.
 */
fun Modifier.sendOnEnter(canSend: Boolean, onSend: () -> Unit): Modifier = this then SendOnEnterElement(canSend, onSend)

private data class SendOnEnterElement(val canSend: Boolean, val onSend: () -> Unit) : ModifierNodeElement<SendOnEnterNode>() {
    override fun create() = SendOnEnterNode(canSend, onSend)
    override fun update(node: SendOnEnterNode) {
        node.canSend = canSend
        node.onSend = onSend
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "sendOnEnter"
        properties["canSend"] = canSend
    }
}

private class SendOnEnterNode(var canSend: Boolean, var onSend: () -> Unit) : Modifier.Node(), KeyInputModifierNode {
    override fun onPreKeyEvent(event: KeyEvent): Boolean {
        // Only a hardware keyboard: Enter on the screen keyboard still starts a new line.
        if (!event.isEnter() || event.isShiftPressed || event.fromSoftKeyboard()) return false
        // Both halves of the key press are taken, so the field never types the new line.
        if (event.type == KeyEventType.KeyDown && canSend) onSend()
        return true
    }

    override fun onKeyEvent(event: KeyEvent): Boolean = false
}

/** Enter, the numeric keypad's Enter, Space and the D-pad centre: the keys that press a button. */
internal fun KeyEvent.isActivationKey(): Boolean =
    isEnter() || key == Key.Spacebar || key == Key.DirectionCenter

private fun KeyEvent.fromSoftKeyboard(): Boolean =
    (nativeKeyEvent.flags and android.view.KeyEvent.FLAG_SOFT_KEYBOARD) != 0

private fun KeyEvent.isEnter(): Boolean = key == Key.Enter || key == Key.NumPadEnter

/**
 * The first field of a dialog or sheet (#227): with a hardware keyboard or switch access
 * the focus starts there; on a touch screen nothing is focused, so the screen keyboard
 * does not pop up by itself. Put it before the field's other modifiers.
 */
fun Modifier.initialFocusWithKeyboard(): Modifier = this then InitialFocusElement

private data object InitialFocusElement : ModifierNodeElement<InitialFocusNode>() {
    override fun create() = InitialFocusNode()
    override fun update(node: InitialFocusNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "initialFocusWithKeyboard"
    }
}

private class InitialFocusNode : Modifier.Node(), FocusRequesterModifierNode, CompositionLocalConsumerModifierNode {
    override fun onAttach() {
        // Once, after the field is in the focus tree: later changes of input mode must not
        // move the focus.
        coroutineScope.launch {
            if (currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard) requestFocus()
        }
    }
}
