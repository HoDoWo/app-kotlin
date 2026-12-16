package com.hodowo.ui.components

import com.hodowo.ui.theme.OnPrimary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SecondaryContainer
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.focus.focusProperties

/** Sections shown in the bottom navigation bar. */
enum class AppNavTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, Icons.Default.Home),
    AI_CHAT(R.string.nav_ai_chat, Icons.Default.Forum),
    MARKET(R.string.nav_market, Icons.Default.Storefront),
    AR_CORE(R.string.nav_ar_core, Icons.Default.ViewInAr),
    PROFILE(R.string.nav_profile, Icons.Default.Person)
}

/**
 * Bottom navigation bar matching the HTML mock: rounded active pill, icon above
 * the label. The whole cell is clickable, including the icon.
 */
@Composable
fun BottomNavBar(
    currentTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, SurfaceContainerHigh.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 68.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppNavTab.values().forEach { tab ->
                val isSelected = currentTab == tab

                // One tab for TalkBack: its name and whether it is the selected one.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected = isSelected, role = Role.Tab) { onTabSelected(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                color = if (isSelected) SecondaryContainer else Color.Transparent
                            )
                            // Same action as the whole cell, whose label says the name; not a
                            // second Tab stop for the keyboard either (#227).
                            .focusProperties { canFocus = false }
                            .clickable { onTabSelected(tab) }
                            .semantics { hideFromAccessibility() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (isSelected) Primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Five labels share one row: they grow with the text only up to a point.
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall.cappedTo(MAX_NAV_LABEL_SCALE),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Vertical navigation rail used in landscape and on tablets, where the bottom
 * bar would waste the little vertical space the display has.
 *
 * It has a fixed width of 80.dp to stay pinned to the left edge of the screen,
 * leaving the rest of the display for the main screen content.
 *
 * In landscape mode the top bar no longer shows the brand logo or the
 * notification / profile actions — those would be redundant and visually
 * cluttered next to the rail. Instead this rail renders [bottomActions] below a
 * thin divider at the foot of the column, so the user still has quick access to
 * notifications and their profile photo.
 */
@Composable
fun AppNavigationRail(
    currentTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit,
    modifier: Modifier = Modifier,
    /** Composable slot rendered at the very bottom of the rail (e.g. notification icon, avatar). */
    bottomActions: @Composable () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, SurfaceContainerHigh.copy(alpha = 0.6f))
    ) {
        NavigationRail(
            modifier = Modifier
                .width(80.dp)
                .fillMaxHeight(),
            containerColor = Color.Transparent,
            header = {
                // Brand logo at the top — replaces the one that was in AppTopBar
                Box(
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HoDoWoLogo(size = 32.dp)
                }
            }
        ) {
            Spacer(modifier = Modifier.weight(1f))

            AppNavTab.values().forEach { tab ->
                val isSelected = currentTab == tab

                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.focusRing(RoundedCornerShape(16.dp)),
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = stringResource(tab.labelRes),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.cappedTo(MAX_NAV_LABEL_SCALE),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    alwaysShowLabel = false,
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = Primary,
                        selectedTextColor = Primary,
                        indicatorColor = SecondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom action strip: notification icon + profile avatar, separated
            // from the nav items by a subtle divider.
            HorizontalDivider(
                modifier = Modifier
                    .width(48.dp)
                    .padding(vertical = 4.dp),
                color = SurfaceContainerHigh.copy(alpha = 0.8f)
            )
            Column(
                modifier = Modifier
                    .width(80.dp)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                bottomActions()
            }
        }
    }
}

/**
 * "New chat" button shown on every section except the chat itself. In landscape or with
 * very large text it shrinks to the "+" only, so it does not cover buttons and text (#218).
 */
@Composable
fun NewChatButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val configuration = LocalConfiguration.current
    val compact = configuration.screenHeightDp < COMPACT_HEIGHT_DP || isLargeFontScale(LocalDensity.current.fontScale)
    val label = stringResource(R.string.nav_new_chat)
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = !compact,
        containerColor = Primary,
        contentColor = OnPrimary,
        shape = RoundedCornerShape(16.dp),
        icon = { Icon(Icons.Default.Add, contentDescription = if (compact) label else null) },
        text = { Text(label, fontWeight = FontWeight.SemiBold) },
        modifier = modifier
    )
}

/** Below this height (landscape phones) the "New chat" button shows only its icon. */
private const val COMPACT_HEIGHT_DP = 480
