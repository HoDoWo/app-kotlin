package com.hodowo.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import com.hodowo.ui.theme.isDarkScheme
import com.hodowo.ui.theme.PrimaryContainer
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.data.MarketplaceProduct
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.hodowo.ui.components.AppModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hodowo.data.AppNotification
import com.hodowo.data.NoSponsoredEventRecorder
import com.hodowo.data.NotificationTarget
import com.hodowo.data.SponsoredEvent
import com.hodowo.data.SponsoredEventRecorder
import com.hodowo.data.recordClick
import com.hodowo.ui.components.SponsoredImpression
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.viewmodel.NotificationsUiState
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The list behind the bell: new messages, offers to answer (also on the
 * products the user sells), answers to the user's offers, price changes in the
 * cart and a sponsored product. Tapping one opens what it is about.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    state: NotificationsUiState,
    onOpen: (AppNotification) -> Unit,
    onDismiss: () -> Unit,
    tracker: SponsoredEventRecorder = NoSponsoredEventRecorder
) {
    AppModalBottomSheet(onDismissRequest = onDismiss, modifier = Modifier.windowColourVisionFilter()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.notifications_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .semantics { heading() }
            )
            when {
                state.items.isEmpty() && state.isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = Primary) }
                state.items.isEmpty() -> EmptyNotifications(state.error)
                else -> {
                    val now = System.currentTimeMillis()
                    // Sponsored products go in their own section under the others, as a card
                    // with a bigger photo, the price and a "View and buy" button, so they are
                    // clearly ads and clearly lead to buying the product.
                    val (sponsoredItems, otherItems) = state.items.partition { sponsoredProductOf(it) != null }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 560.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(otherItems, key = { it.id }) { item ->
                            NotificationRow(
                                item = item,
                                isNew = state.isNew(item),
                                time = if (item.kind in UNDATED) null else relativeTimeText(item.createdAt, now),
                                onClick = { onOpen(item) }
                            )
                        }
                        if (sponsoredItems.isNotEmpty()) {
                            item(key = "sponsored_header") { SponsoredSectionHeader(showDivider = otherItems.isNotEmpty()) }
                        }
                        items(sponsoredItems, key = { it.id }) { item ->
                            val product = sponsoredProductOf(item) ?: return@items
                            SponsoredImpression(
                                product = product,
                                surface = SponsoredEvent.Surface.NOTIFICATIONS,
                                recorder = tracker
                            ) {
                                SponsoredNotificationCard(
                                    item = item,
                                    product = product,
                                    isNew = state.isNew(item),
                                    onClick = {
                                        tracker.recordClick(product, SponsoredEvent.Surface.NOTIFICATIONS)
                                        onOpen(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The sponsored product a notification opens, or null when it is not a sponsored one. */
private fun sponsoredProductOf(item: AppNotification): MarketplaceProduct? =
    (item.target as? NotificationTarget.Product)?.product?.takeIf { it.sponsored }

/** A line and the "SPONSORED" label that set the ads apart from the user's own notifications. */
@Composable
private fun SponsoredSectionHeader(showDivider: Boolean) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = if (showDivider) 8.dp else 0.dp)) {
        if (showDivider) HorizontalDivider(color = OutlineVariant)
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Outlined.Campaign, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
            Text(
                text = stringResource(R.string.common_sponsored),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Primary,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

/**
 * A sponsored product as a small product card: a big photo, who sells it, the price and
 * a "View and buy" button. The whole card opens the product page, where it can be bought.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SponsoredNotificationCard(
    item: AppNotification,
    product: MarketplaceProduct,
    isNew: Boolean,
    onClick: () -> Unit
) {
    val newText = stringResource(R.string.a11y_notification_new)
    val dark = isDarkScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (dark) SurfaceContainerHigh else PrimaryFixed.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, if (dark) PrimaryContainer else PrimaryFixed),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val url = product.imageUrl ?: item.imageUrl
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                } else {
                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = Primary, modifier = Modifier.size(36.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // "New" written, like the other notifications (#229).
                if (isNew) {
                    Text(
                        text = newText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Primary,
                        modifier = Modifier
                            .border(1.dp, Primary, RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.partnerName ?: product.sellerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = euroText(product.price),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                        product.originalPrice?.takeIf { it > product.price }?.let {
                            Text(
                                text = euroText(it),
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                    // Looks like a button and says where the tap goes; the tap is the card's.
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Primary)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.notifications_sponsored_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotifications(error: String?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Outlined.NotificationsNone,
            contentDescription = null,
            tint = OnSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = error ?: stringResource(R.string.notifications_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceVariant
        )
        if (error == null) {
            Text(
                text = stringResource(R.string.notifications_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
internal fun NotificationRow(item: AppNotification, isNew: Boolean, time: String?, onClick: () -> Unit) {
    val newText = stringResource(R.string.a11y_notification_new)
    // One item for TalkBack (the click merges title, "New", time and text). "New" is written
    // next to the title (#229), so it is seen without the tint of the row and read once.
    // Only what opens a screen is tappable; the tip and the energy advice are just read.
    val tappable = item.opensScreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (tappable) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.semantics(mergeDescendants = true) {}
            )
            .background(if (isNew) PrimaryFixed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box {
            val url = item.imageUrl
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceContainerHigh)
                )
            } else {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) { Icon(iconOf(item.kind), contentDescription = null, tint = Primary) }
            }
            if (url != null) {
                Surface(
                    shape = CircleShape,
                    color = Primary,
                    modifier = Modifier.size(20.dp).align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            iconOf(item.kind),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isNew) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isNew) {
                    Text(
                        text = newText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Primary,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .border(1.dp, Primary, RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                time?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                }
            }
            Text(
                text = item.body,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Kinds that are about today, not about a moment: no "5 min ago". */
private val UNDATED = setOf("sponsored", "tip", "energy")

private fun iconOf(kind: String): ImageVector = when (kind) {
    "offer" -> Icons.Outlined.LocalOffer
    "offer_accepted" -> Icons.Outlined.CheckCircle
    "offer_declined" -> Icons.Outlined.HighlightOff
    "price_drop" -> Icons.AutoMirrored.Outlined.TrendingDown
    "price_change" -> Icons.AutoMirrored.Outlined.TrendingUp
    "sponsored" -> Icons.Outlined.Campaign
    "sale" -> Icons.Outlined.Sell
    "money_available" -> Icons.Outlined.AccountBalanceWallet
    "parcel_ready" -> Icons.Outlined.Inventory2
    "tip" -> Icons.Outlined.Lightbulb
    "energy" -> Icons.Outlined.Bolt
    else -> Icons.Outlined.ChatBubbleOutline
}
