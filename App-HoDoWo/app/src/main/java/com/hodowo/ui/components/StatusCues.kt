package com.hodowo.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Cues that carry a state without colour (#229). With a colour-vision deficiency or in
 * grayscale a tint alone can vanish, so every state also has a shape: a tick on a
 * selected chip, a thicker outline on a selected row, an icon in front of an error, an
 * outlined star for an empty one. The inventory is in docs/colour-only-inventory.md.
 */

/** Outline of a selected row, card, thumbnail or pill (#229). */
internal val SelectedOutlineWidth: Dp = 2.dp

/** Outline of the same item when it is not selected. */
internal val RestingOutlineWidth: Dp = 1.dp

/** The outline width of a selectable item: thicker when it is selected, so it shows without colour. */
internal fun selectionOutlineWidth(selected: Boolean): Dp = if (selected) SelectedOutlineWidth else RestingOutlineWidth

/**
 * Draws an outline round the selected item, on top of its tint; nothing when it is not
 * selected. The tint alone (a pale purple on white) is almost invisible in grayscale.
 */
fun Modifier.selectedOutline(selected: Boolean, color: Color, shape: Shape): Modifier =
    if (selected) border(SelectedOutlineWidth, color, shape) else this

/** The icon in front of a selected chip: a tick, as Material filter chips do. */
internal fun selectedChipIconVector(selected: Boolean): ImageVector? = if (selected) Icons.Filled.Check else null

/** Leading icon of a FilterChip: a tick when it is selected (#229), so the choice is not only a tint. */
fun selectedChipIcon(selected: Boolean): (@Composable () -> Unit)? =
    selectedChipIconVector(selected)?.let { vector ->
        {
            Icon(
                imageVector = vector,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize).testTag(SELECTED_CHIP_ICON_TAG)
            )
        }
    }

/** A star of a rating: filled when it counts, outlined when it does not (not only grey). */
internal fun starIcon(filled: Boolean): ImageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline

/** The icon in front of a form message: an error sign when the field is wrong, none otherwise. */
internal fun fieldMessageIcon(isError: Boolean): ImageVector? = if (isError) Icons.Filled.ErrorOutline else null

/**
 * The message under a form field (supporting text): with an error icon in front of it when
 * the field is in error (#229), so the error is not only the red colour of the field.
 * The icon has no description: the field already tells TalkBack about the error.
 */
@Composable
fun FieldMessage(
    text: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified
) {
    // One node: a live region or an error set by the caller covers the whole message.
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        fieldMessageIcon(isError)?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.takeOrElse { LocalContentColor.current },
                modifier = Modifier.size(16.dp).testTag(FIELD_ERROR_ICON_TAG)
            )
        }
        Text(text = text, style = style, color = color)
    }
}

/** Test tags of the cues, so the tests can find icons that have no description. */
const val FIELD_ERROR_ICON_TAG = "field_error_icon"
const val SELECTED_CHIP_ICON_TAG = "selected_chip_icon"
