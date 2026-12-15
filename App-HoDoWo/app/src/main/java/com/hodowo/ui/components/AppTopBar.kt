package com.hodowo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hodowo.R
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.theme.Primary
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Single top banner shared by every main section of the app.
 *
 * It always shows the app name and the section name (e.g. "HOME", "AI CHAT").
 * The HoDoWo logo is shown only when the vertical navigation rail is **not**
 * active — in landscape/tablet mode the rail already carries the brand mark,
 * so showing it twice would be redundant and odd-looking.
 *
 * Screens add their own controls through [actions]. When the rail is active,
 * the notification button and profile avatar live at the bottom of the rail
 * instead, so screens should suppress those actions in that mode.
 *
 * The banner handles the status-bar inset itself, so screens must not add
 * `statusBarsPadding()` to the container that holds it.
 */
@Composable
fun AppTopBar(
    subtitle: String,
    modifier: Modifier = Modifier,
    title: String = "Howdowo",
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    // Hide the logo when the navigation rail is visible — it already carries
    // the brand mark in its header, and duplicating it looks cluttered.
    val showLogo = !LocalAppLayout.current.useNavigationRail

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 1.dp
    ) {
        TopBarLayout(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            lead = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (navigationIcon != null) {
                        navigationIcon()
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    if (showLogo) {
                        // Decorative: the app name is written next to it.
                        HoDoWoLogo(size = 38.dp, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    // App and section name: one heading for TalkBack.
                    Column(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = actions
                )
            }
        )
    }
}

/**
 * Title on the left, actions on the right, on one line while the longest word of
 * the title fits next to the actions. With large text or many actions (Market has
 * five) the actions move to a second line, aligned to the end, so the title is
 * never broken inside a word (#217).
 */
@Composable
private fun TopBarLayout(
    lead: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(contents = listOf(lead, actions), modifier = modifier) { measurables, constraints ->
        val (leadMeasurables, actionMeasurables) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val width = constraints.maxWidth
        val actionPlaceables = actionMeasurables.map { it.measure(loose) }
        val actionsWidth = actionPlaceables.maxOfOrNull { it.width } ?: 0
        val actionsHeight = actionPlaceables.maxOfOrNull { it.height } ?: 0
        val room = (width - actionsWidth).coerceAtLeast(0)
        val leadMeasurable = leadMeasurables.firstOrNull()
        val leadMinWidth = leadMeasurable?.minIntrinsicWidth(constraints.maxHeight) ?: 0
        // Stacked when the longest word of the title would not fit beside the actions.
        val stacked = leadMinWidth > room
        val leadPlaceable = leadMeasurable?.measure(loose.copy(maxWidth = if (stacked) width else room))
        val leadHeight = leadPlaceable?.height ?: 0
        val height = (if (stacked) leadHeight + actionsHeight else maxOf(leadHeight, actionsHeight))
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            // placeRelative: in right-to-left the title goes right and the actions left (#238).
            if (stacked) {
                leadPlaceable?.placeRelative(0, 0)
                actionPlaceables.forEach { it.placeRelative(width - it.width, leadHeight) }
            } else {
                leadPlaceable?.placeRelative(0, (height - leadHeight) / 2)
                actionPlaceables.forEach { it.placeRelative(width - it.width, (height - it.height) / 2) }
            }
        }
    }
}

/** The bell of the app: how many new notifications there are and how to open them. */
data class NotificationBell(val badge: Int, val open: () -> Unit)

/** Provided by the root of the app, so every top banner shows the same bell. */
val LocalNotificationBell = compositionLocalOf<NotificationBell?> { null }

/**
 * Notification action shared by the top banners. Without [onClick] it opens the
 * notifications of [LocalNotificationBell] and shows how many are new.
 */
@Composable
fun NotificationIconButton(onClick: (() -> Unit)? = null) {
    val bell = LocalNotificationBell.current
    val badge = bell?.badge ?: 0
    // The badge is outside the button: inside it the round button would cut it off.
    BadgedBox(
        badge = {
            if (badge > 0) {
                Badge(containerColor = Primary) {
                    Text(
                        text = if (badge > MAX_BADGE) "$MAX_BADGE+" else "$badge",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        // The bell's label already says how many are new.
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
            }
        }
    ) {
        IconButton(onClick = onClick ?: bell?.open ?: {}, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = if (badge > 0) {
                    pluralStringResource(R.plurals.topbar_notifications_new, badge, badge)
                } else {
                    stringResource(R.string.topbar_notifications)
                },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private const val MAX_BADGE = 9


/** The gear that opens Settings (#210), next to the notification bell. */
@Composable
fun SettingsIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = stringResource(R.string.settings_open),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
