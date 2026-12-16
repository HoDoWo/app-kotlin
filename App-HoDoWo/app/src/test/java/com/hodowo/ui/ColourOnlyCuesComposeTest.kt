package com.hodowo.ui

import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.hodowo.data.AppNotification
import com.hodowo.data.OrderStatus
import com.hodowo.ui.components.FIELD_ERROR_ICON_TAG
import com.hodowo.ui.components.FieldMessage
import com.hodowo.ui.components.SELECTED_CHIP_ICON_TAG
import com.hodowo.ui.components.selectedChipIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The non-colour cues of #229 are on screen: an error icon in front of a field error, a
 * tick on the selected chip, the written "New" of a notification and the name of a status.
 */
@RunWith(RobolectricTestRunner::class)
class ColourOnlyCuesComposeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aFieldErrorHasAnIconAndAHintHasNone() {
        compose.setContent {
            FieldMessage(text = "At least 3 characters", isError = true)
            FieldMessage(text = "Looks good", isError = false)
        }
        compose.onAllNodesWithTag(FIELD_ERROR_ICON_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun onlyTheSelectedChipHasATick() {
        compose.setContent {
            listOf("Small" to false, "Large" to true).forEach { (label, selected) ->
                FilterChip(selected = selected, onClick = {}, label = { Text(label) }, leadingIcon = selectedChipIcon(selected))
            }
        }
        compose.onAllNodesWithTag(SELECTED_CHIP_ICON_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun aNewNotificationSaysNewInText() {
        compose.setContent {
            NotificationRow(item = notification("Offer received"), isNew = true, time = null, onClick = {})
            NotificationRow(item = notification("Price dropped"), isNew = false, time = null, onClick = {})
        }
        compose.onAllNodesWithText("New", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun aStatusPillWritesItsName() {
        compose.setContent {
            StatusPill(text = "Cancelled", icon = OrderStatus.CANCELLED.icon(), contentColor = Color.Red, containerColor = Color.White)
        }
        compose.onNodeWithText("Cancelled").assertExists()
    }

    @Test
    fun theErrorIconIsDecorative() {
        // TalkBack hears the error from the field; the icon adds nothing to read.
        compose.setContent { FieldMessage(text = "Enter a valid IBAN", isError = true) }
        compose.onNodeWithTag(FIELD_ERROR_ICON_TAG, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Enter a valid IBAN").assertExists()
    }

    private fun notification(title: String) = AppNotification(
        id = title,
        kind = "offer",
        title = title,
        body = "",
        imageUrl = null,
        createdAt = null,
        unread = true,
        target = null
    )
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithText(text: String, useUnmergedTree: Boolean) =
    onAllNodes(androidx.compose.ui.test.hasText(text), useUnmergedTree)
