package com.hodowo.ui

import com.hodowo.ui.theme.Primary
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import com.hodowo.ui.components.cappedFontSize
import com.hodowo.ui.components.isLargeFontScale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hodowo.data.DeliveryWindow
import com.hodowo.data.Order
import com.hodowo.data.OrderItem
import com.hodowo.data.OrderStatus
import com.hodowo.data.Shipment
import com.hodowo.ui.theme.Background
import com.hodowo.ui.theme.ErrorContainer
import com.hodowo.ui.theme.OnErrorContainer
import com.hodowo.ui.theme.OnPrimary
import com.hodowo.ui.theme.OnSecondaryContainer
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OnTertiaryFixed
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.Secondary
import com.hodowo.ui.theme.SecondaryContainer
import com.hodowo.ui.theme.SurfaceContainer
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.ui.theme.TertiaryFixed
import com.hodowo.viewmodel.OrderConfirmationState
import com.hodowo.viewmodel.OrderFilter
import com.hodowo.viewmodel.OrdersViewModel
import com.hodowo.viewmodel.PickupScanState
import com.hodowo.viewmodel.Purchase
import com.hodowo.viewmodel.PurchaseHistoryState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.heightIn
import com.hodowo.data.PICKUP_KIND_LOCAL
import com.hodowo.data.PickupCode
import com.hodowo.data.formatPickupCode
import com.hodowo.ui.components.focusRing

// The deep indigo of the HoDoWo mockups.
// The order accents follow the theme (#214).
private val OrdersPrimary: Color @Composable get() = Primary
private val OrdersPrimaryContainer: Color @Composable get() = Primary

// ====================== Order confirmation ======================

/**
 * Shown right after paying (#144): order code, date, status (followed until Stripe confirms),
 * one section per seller with its items and delivery, the payment summary and the next steps.
 */
@Composable
fun OrderConfirmationScreen(
    viewModel: OrdersViewModel,
    onViewOrders: () -> Unit,
    onBackToMarket: () -> Unit,
    onOpenItem: (OrderItem, Order) -> Unit
) {
    val state by viewModel.confirmation.collectAsState()
    val session = state.session

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        OrdersTopBar(title = stringResource(R.string.orders_confirmation), onBack = onBackToMarket)
        if (session == null) {
            // Nothing to confirm (e.g. the app was restarted): the history has every purchase.
            OrdersMessage(
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                title = stringResource(R.string.orders_in_history_title),
                text = stringResource(R.string.orders_in_history_body),
                action = stringResource(R.string.orders_view_mine),
                onAction = onViewOrders
            )
        } else {
            ConfirmationBody(
                state = state,
                viewModel = viewModel,
                onViewOrders = onViewOrders,
                onBackToMarket = onBackToMarket,
                onOpenItem = onOpenItem
            )
        }
    }
}

@Composable
private fun ColumnScope.ConfirmationBody(
    state: OrderConfirmationState,
    viewModel: OrdersViewModel,
    onViewOrders: () -> Unit,
    onBackToMarket: () -> Unit,
    onOpenItem: (OrderItem, Order) -> Unit
) {
    val scan by viewModel.pickupScan.collectAsState()
    val session = state.session ?: return
    Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConfirmationHero(state)
            ProgressCard(state.status)

            if (state.isLoading && state.orders.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrdersPrimary)
                }
            }
            state.error?.let { error ->
                InlineError(text = marketText(error), onRetry = viewModel::retryConfirmation)
            }
            if (state.orders.isNotEmpty()) {
                SectionTitle(
                    icon = Icons.Default.Inventory2,
                    title = if (state.orders.size == 1) {
                        stringResource(R.string.orders_your_items)
                    } else {
                        pluralStringResource(R.plurals.orders_your_items_sellers, state.orders.size, state.orders.size)
                    }
                )
                state.orders.forEach { order ->
                    SellerOrderCard(
                        order = order,
                        onOpenItem = { onOpenItem(it, order) },
                        scan = scan,
                        onSimulateScan = viewModel::collectAtPoint
                    )
                }
            }

            PaymentSummaryCard(
                subtotalCents = state.orders.takeIf { it.isNotEmpty() }?.sumOf { it.subtotalCents } ?: session.subtotalCents,
                shippingCents = state.orders.takeIf { it.isNotEmpty() }?.sumOf { it.shippingCents } ?: session.shippingCents,
                totalCents = state.orders.takeIf { it.isNotEmpty() }?.sumOf { it.totalCents } ?: session.totalCents,
                currency = session.currency,
                paymentMethod = session.paymentMethod,
                simulated = state.simulated,
                paid = state.status == OrderStatus.PAID
            )

            Button(
                onClick = onViewOrders,
                colors = ButtonDefaults.buttonColors(containerColor = OrdersPrimaryContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.orders_view_mine), fontWeight = FontWeight.SemiBold)
            }
            Surface(
                onClick = onBackToMarket,
                shape = RoundedCornerShape(12.dp),
                color = SurfaceContainer,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = OnSurface, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.orders_back_to_market), color = OnSurface, fontWeight = FontWeight.SemiBold)
                }
            }
        }
}

@Composable
private fun ConfirmationHero(state: OrderConfirmationState) {
    val context = LocalContext.current
    val copiedText = stringResource(R.string.orders_code_copied)
    val status = state.status
    val session = state.session ?: return
    val (icon, label, headline, text) = when (status) {
        OrderStatus.PAID -> HeroText(
            Icons.Default.CheckCircle,
            stringResource(if (state.simulated) R.string.orders_purchase_recorded else R.string.orders_payment_confirmed),
            stringResource(R.string.orders_confirmed),
            stringResource(R.string.orders_confirmed_body)
        )
        OrderStatus.FAILED, OrderStatus.CANCELLED -> HeroText(
            Icons.Default.ErrorOutline,
            stringResource(R.string.orders_not_completed),
            stringResource(
                if (status == OrderStatus.CANCELLED) R.string.orders_payment_cancelled_title else R.string.orders_payment_failed_title
            ),
            stringResource(R.string.orders_not_charged)
        )
        else -> HeroText(
            Icons.Default.HourglassTop,
            stringResource(R.string.orders_processing),
            stringResource(R.string.orders_almost_done),
            stringResource(R.string.orders_stripe_confirming)
        )
    }
    val positive = status == OrderStatus.PAID
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .background(if (positive) OrdersPrimaryContainer else SurfaceContainerHigh, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (positive) OnPrimary else OrdersPrimary,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = OrdersPrimary)
            Text(
                headline,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = OnSurface,
                textAlign = TextAlign.Center,
                // The payment status changes on its own while Stripe confirms.
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant, textAlign = TextAlign.Center)
            if (state.simulated) {
                Spacer(Modifier.height(10.dp))
                SimulatedBadge()
            }
            Spacer(Modifier.height(16.dp))
            // Side by side, or one under the other with large text so the order code
            // is not split over two lines ("#F1AD3B1 / 9") (#218).
            val stacked = isLargeFontScale()
            val orderTile: @Composable (Modifier) -> Unit = { tileModifier ->
                MetaTile(label = stringResource(R.string.orders_order), modifier = tileModifier) {
                    val code = "#" + session.checkoutId.take(8).uppercase()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(code, fontWeight = FontWeight.SemiBold, color = OnSurface)
                        // A 48dp button (#227) around the small copy icon.
                        IconButton(onClick = { copyToClipboard(context, code, copiedText) }, modifier = Modifier.focusRing()) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.orders_copy_code),
                                tint = Secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            val dateTile: @Composable (Modifier) -> Unit = { tileModifier ->
                MetaTile(label = stringResource(R.string.orders_date_time), modifier = tileModifier) {
                    val placedAt = state.orders.maxOfOrNull { it.createdAt }?.takeIf { it > 0 } ?: System.currentTimeMillis()
                    Text(formatDateTime(placedAt), fontWeight = FontWeight.SemiBold, color = OnSurface)
                }
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    orderTile(Modifier.fillMaxWidth())
                    dateTile(Modifier.fillMaxWidth())
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    orderTile(Modifier.weight(1f))
                    dateTile(Modifier.weight(1f))
                }
            }
        }
    }
}

private data class HeroText(val icon: ImageVector, val label: String, val headline: String, val text: String)

private fun copyToClipboard(context: Context, text: String, copiedMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text))
    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
}

@Composable
private fun MetaTile(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .background(SurfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .semantics(mergeDescendants = true) {}
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Secondary, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun SimulatedBadge() {
    Row(
        modifier = Modifier
            .background(TertiaryFixed, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.Science, contentDescription = null, tint = OnTertiaryFixed, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.orders_simulated_badge), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OnTertiaryFixed)
    }
}

/** Placed → paid → shipped / ready → delivered. The backend tracks the first two today. */
@Composable
private fun ProgressCard(status: OrderStatus) {
    if (status == OrderStatus.FAILED || status == OrderStatus.CANCELLED) return
    val steps = listOf(
        stringResource(R.string.orders_step_placed),
        stringResource(R.string.orders_step_paid),
        stringResource(R.string.orders_step_on_way),
        stringResource(R.string.orders_step_delivered)
    )
    val current = if (status == OrderStatus.PAID) 1 else 0
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = OrdersPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.orders_progress), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
                Text(
                    stringResource(R.string.orders_step_of, current + 1, steps.size),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnSecondaryContainer,
                    modifier = Modifier
                        .background(SecondaryContainer, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                steps.indices.forEach { index ->
                    val done = index <= current
                    Box(
                        modifier = Modifier
                            .size(if (index == current) 30.dp else 26.dp)
                            .background(if (done) OrdersPrimaryContainer else SurfaceContainerHigh, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (index < current || (index == current && status == OrderStatus.PAID)) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(16.dp))
                        } else if (index == current) {
                            Box(Modifier.size(10.dp).background(OnPrimary, CircleShape))
                        }
                    }
                    if (index < steps.lastIndex) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(3.dp)
                                .background(if (index < current) OrdersPrimaryContainer else SurfaceContainerHigh)
                        )
                    }
                }
            }
            Row {
                steps.forEachIndexed { index, step ->
                    Text(
                        step,
                        // Four labels share one row: capped so "Delivered" is not cut (#218).
                        fontSize = cappedFontSize(11.sp),
                        fontWeight = if (index == current) FontWeight.Bold else FontWeight.Medium,
                        color = if (index <= current) OrdersPrimary else Secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** One seller's part of the purchase: how it arrives and what is in it. */
@Composable
private fun SellerOrderCard(
    order: Order,
    onOpenItem: (OrderItem) -> Unit,
    scan: PickupScanState,
    onSimulateScan: (String, String) -> Unit
) {
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).background(SurfaceContainer, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (order.isPickup) Icons.Default.Storefront else Icons.Default.LocalShipping,
                        contentDescription = null,
                        tint = OrdersPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        (order.shipment?.carrierName ?: methodLabel(order.shippingMethod)).uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Secondary,
                        letterSpacing = 0.5.sp
                    )
                    Text(order.sellerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                deliveryLabel(order)?.let {
                    Text(
                        it,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OrdersPrimary,
                        modifier = Modifier
                            .background(SurfaceContainer, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            order.items.forEach { item -> OrderItemRow(item = item, currency = order.currency, onClick = { onOpenItem(item) }) }
            order.shipment?.let { TrackingSection(it) }
            if (order.isPickup) {
                Text(
                    order.pickupZip?.let { stringResource(R.string.orders_arrange_pickup_area, order.sellerName, it) }
                        ?: stringResource(R.string.orders_arrange_pickup, order.sellerName),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
            order.pickup?.let { pickup ->
                PickupCodeSection(
                    pickup = pickup,
                    service = order.shipment?.service,
                    scan = scan,
                    orderId = order.orderId,
                    onSimulateScan = { code -> onSimulateScan(order.orderId, code) }
                )
            }
        }
    }
}

/** Tracking timeline and step pills of a parcel. */
@Composable
private fun TrackingSection(shipment: Shipment) {
    val events = shipment.events
    Surface(shape = RoundedCornerShape(12.dp), color = SurfaceContainerLow) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = OrdersPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.orders_tracking),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Secondary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        shipment.carrierName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    shipment.trackingNumber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OrdersPrimary,
                    modifier = Modifier
                        .background(SurfaceContainerLowest, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (events.isEmpty()) {
                Text(
                    stringResource(R.string.orders_tracking_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            } else {
                events.reversed().forEachIndexed { index, event ->
                    val latest = index == 0
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 4.dp)
                                .size(8.dp)
                                .background(if (latest) OrdersPrimary else OutlineVariant, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                trackingEventLabel(event.code),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (latest) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (latest) OnSurface else OnSurfaceVariant
                            )
                            if (event.at > 0) {
                                Text(formatDateTime(event.at), fontSize = 10.sp, color = Secondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun trackingEventLabel(code: String): String = stringResource(
    when (code) {
        "label_created" -> R.string.tracking_event_label_created
        "dropped_off" -> R.string.tracking_event_dropped_off
        "in_transit" -> R.string.tracking_event_in_transit
        "out_for_delivery" -> R.string.tracking_event_out_for_delivery
        "ready_for_pickup" -> R.string.tracking_event_ready_for_pickup
        "delivered" -> R.string.tracking_event_delivered
        else -> R.string.orders_step_on_way
    }
)

/** The buyer's pickup code card (pickup point / locker / local pickup). */
@Composable
private fun PickupCodeSection(
    pickup: PickupCode,
    service: String?,
    scan: PickupScanState,
    orderId: String,
    onSimulateScan: (String) -> Unit
) {
    val context = LocalContext.current
    val isLocal = pickup.kind == PICKUP_KIND_LOCAL
    val isLocker = service == "locker"
    val isScanning = scan.scanningOrderId == orderId
    val attemptsLeft = scan.attemptsLeft(orderId)

    Surface(shape = RoundedCornerShape(12.dp), color = SurfaceContainerLow) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(if (isLocal) R.string.pickup_code_local_title else R.string.pickup_code_point_title).uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Secondary,
                letterSpacing = 0.5.sp
            )

            when {
                pickup.isCollected -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OrdersPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(if (isLocal) R.string.pickup_code_local_collected else R.string.pickup_code_point_collected),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = OnSurface
                        )
                    }
                }
                pickup.isReady -> {
                    val codeText = pickup.code?.let { formatPickupCode(it) }.orEmpty()
                    val copiedMsg = stringResource(R.string.pickup_code_copied)
                    Text(
                        stringResource(
                            when {
                                isLocal -> R.string.pickup_code_local_ready_body
                                isLocker -> R.string.pickup_code_locker_ready_body
                                else -> R.string.pickup_code_point_ready_body
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().background(SurfaceContainerLowest, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            codeText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = OrdersPrimary
                        )
                        IconButton(onClick = { copyToClipboard(context, pickup.code.orEmpty(), copiedMsg) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.orders_copy_code), tint = Secondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Test terminal button for local pickup and pickup points
                    Surface(
                        onClick = { if (!isScanning) onSimulateScan(pickup.code.orEmpty()) },
                        shape = RoundedCornerShape(8.dp),
                        color = OrdersPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = OnPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Science, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(if (isLocal) R.string.pickup_code_local_simulate else R.string.pickup_code_point_simulate),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnPrimary
                                )
                            }
                        }
                    }
                }
                else -> {
                    Text(
                        stringResource(if (isLocal) R.string.pickup_code_local_waiting_body else R.string.pickup_code_point_waiting_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            }

            if (attemptsLeft != null && attemptsLeft < 5) {
                Text(
                    stringResource(R.string.pickup_code_attempts_left, attemptsLeft),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun OrderItemRow(item: OrderItem, currency: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(SurfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            if (item.imageUrl != null) {
                AsyncImage(
                    model = item.imageUrl,
                    // The title is read right after, as part of the same row.
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Inventory2, contentDescription = null, tint = OutlineVariant)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                typeLabel(item.productType),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Secondary
            )
            Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(priceText(item.priceCents, currency), fontWeight = FontWeight.SemiBold, color = OnSurface)
            Text(stringResource(R.string.orders_qty, item.quantity), style = MaterialTheme.typography.bodySmall, color = Secondary)
        }
    }
}

@Composable
private fun PaymentSummaryCard(
    subtotalCents: Int,
    shippingCents: Int,
    totalCents: Int,
    currency: String,
    paymentMethod: String?,
    simulated: Boolean,
    paid: Boolean
) {
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.orders_payment_summary), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
                Icon(Icons.Default.CreditCard, contentDescription = null, tint = Secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (simulated) stringResource(R.string.orders_simulated) else paymentMethodLabel(paymentMethod),
                    fontSize = 11.sp,
                    color = Secondary
                )
            }
            SummaryRow(stringResource(R.string.orders_subtotal), priceText(subtotalCents, currency))
            SummaryRow(
                stringResource(R.string.cart_shipping),
                if (shippingCents == 0) stringResource(R.string.orders_free) else priceText(shippingCents, currency),
                highlight = shippingCents == 0
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(SurfaceContainerLow))
            Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (paid && !simulated) R.string.orders_total_paid else R.string.orders_total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.orders_vat_included), fontSize = 11.sp, color = Secondary)
                }
                Text(
                    priceText(totalCents, currency),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OrdersPrimary
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = if (highlight) OrdersPrimary else OnSurface)
    }
}

// ====================== Purchase history ======================

/** Every purchase (#144): search, status chips, pull to refresh, empty and error states. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseHistoryScreen(
    viewModel: OrdersViewModel,
    onBack: () -> Unit,
    onBrowse: () -> Unit,
    onOpenItem: (OrderItem, Order) -> Unit
) {
    val state by viewModel.history.collectAsState()
    val scan by viewModel.pickupScan.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadHistory(refresh = state.loaded) }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        OrdersTopBar(title = stringResource(R.string.orders_history), onBack = onBack)
        TextField(
            value = state.query,
            onValueChange = viewModel::onQueryChanged,
            placeholder = { Text(stringResource(R.string.orders_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = OnSurfaceVariant) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChanged("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_clear_search), tint = OnSurfaceVariant)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceContainer,
                unfocusedContainerColor = SurfaceContainerLow,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        StatusChips(state = state, onSelect = viewModel::onFilterSelected)

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadHistory(refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            when {
                state.isLoading && !state.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrdersPrimary)
                }
                state.error != null && state.purchases.isEmpty() -> OrdersMessage(
                    icon = Icons.Default.WifiOff,
                    title = stringResource(R.string.orders_load_failed),
                    text = marketText(state.error.orEmpty()),
                    action = stringResource(R.string.common_retry),
                    onAction = { viewModel.loadHistory() }
                )
                state.purchases.isEmpty() -> OrdersMessage(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = stringResource(R.string.orders_none_title),
                    text = stringResource(R.string.orders_none_body),
                    action = stringResource(R.string.cart_browse),
                    onAction = onBrowse
                )
                state.visible.isEmpty() -> OrdersMessage(
                    icon = Icons.Default.Search,
                    title = stringResource(R.string.orders_not_found),
                    text = stringResource(R.string.orders_not_found_body),
                    action = stringResource(R.string.orders_show_all),
                    onAction = {
                        viewModel.onQueryChanged("")
                        viewModel.onFilterSelected(OrderFilter.ALL)
                    }
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    state.error?.let { error ->
                        item { InlineError(text = marketText(error), onRetry = { viewModel.loadHistory(refresh = true) }) }
                    }
                    items(state.visible, key = { it.checkoutId }) { purchase ->
                        PurchaseCard(
                            purchase = purchase,
                            onOpenItem = onOpenItem,
                            scan = scan,
                            onSimulateScan = viewModel::collectAtPoint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChips(state: PurchaseHistoryState, onSelect: (OrderFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OrderFilter.entries.forEach { filter ->
            val selected = filter == state.filter
            val count = state.count(filter)
            Surface(
                selected = selected,
                onClick = { onSelect(filter) },
                shape = RoundedCornerShape(50),
                color = if (selected) OrdersPrimaryContainer else SurfaceContainer,
                shadowElevation = if (selected) 2.dp else 0.dp
            ) {
                Text(
                    text = stringResource(filter.labelRes()).let { label ->
                        if (state.loaded) stringResource(R.string.orders_filter_count, label, count) else label
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) OnPrimary else OnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun PurchaseCard(
    purchase: Purchase,
    onOpenItem: (OrderItem, Order) -> Unit,
    scan: PickupScanState,
    onSimulateScan: (String, String) -> Unit
) {
    Surface(shape = RoundedCornerShape(20.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceContainerLow)
                    .padding(16.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(purchase.code, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            dayLabel(purchase.createdAt),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OrdersPrimary,
                            modifier = Modifier
                                .background(PrimaryFixed, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        stringResource(
                            R.string.orders_items_sellers,
                            pluralStringResource(R.plurals.orders_item_count, purchase.itemCount, purchase.itemCount),
                            pluralStringResource(R.plurals.orders_seller_count, purchase.orders.size, purchase.orders.size)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        priceText(purchase.totalCents, purchase.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusChip(purchase.status)
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (purchase.simulated) SimulatedBadge()
                purchase.orders.forEach { order ->
                    Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (order.isPickup) Icons.Default.Storefront else Icons.Default.LocalShipping,
                            contentDescription = null,
                            tint = Secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            order.sellerName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            listOfNotNull(
                                order.shipment?.carrierName ?: methodLabel(order.shippingMethod),
                                deliveryLabel(order)
                            ).joinToString(" · "),
                            fontSize = 11.sp,
                            color = OnSurfaceVariant
                        )
                    }
                    order.items.forEach { item ->
                        OrderItemRow(item = item, currency = order.currency, onClick = { onOpenItem(item, order) })
                    }
                    order.shipment?.let { TrackingSection(it) }
                    order.pickup?.let { pickup ->
                        PickupCodeSection(
                            pickup = pickup,
                            service = order.shipment?.service,
                            scan = scan,
                            orderId = order.orderId,
                            onSimulateScan = { code -> onSimulateScan(order.orderId, code) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: OrderStatus) {
    val (background, content) = when (status) {
        OrderStatus.PAID -> SecondaryContainer to OnSecondaryContainer
        OrderStatus.PENDING -> TertiaryFixed to OnTertiaryFixed
        OrderStatus.FAILED, OrderStatus.CANCELLED -> ErrorContainer to OnErrorContainer
        OrderStatus.UNKNOWN -> SurfaceContainerHigh to OnSurfaceVariant
    }
    // An icon per status as well as the colour (#229): failed and cancelled share the red.
    StatusPill(text = stringResource(status.labelRes()), icon = status.icon(), contentColor = content, containerColor = background)
}

// ====================== shared ======================

@Composable
private fun OrdersTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back), tint = OnSurface)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun SectionTitle(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(icon, contentDescription = null, tint = Secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun InlineError(text: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ErrorContainer, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = OnErrorContainer,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry), color = OnErrorContainer, fontWeight = FontWeight.SemiBold) }
    }
}

/** Empty and error states; scrollable so pull to refresh works on them too. */
@Composable
private fun OrdersMessage(icon: ImageVector, title: String, text: String, action: String?, onAction: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(56.dp).background(SurfaceContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = OnSurfaceVariant)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = OrdersPrimary),
                shape = RoundedCornerShape(12.dp)
            ) { Text(action) }
        }
    }
}

@Composable
private fun methodLabel(method: String?): String = stringResource(
    when (method) {
        "pickup" -> R.string.orders_method_pickup
        "express" -> R.string.orders_method_express
        "standard" -> R.string.orders_method_standard
        else -> R.string.orders_method_delivery
    }
)

@Composable
private fun deliveryLabel(order: Order): String? {
    val from = order.deliveryFrom ?: return null
    return deliveryWindowText(DeliveryWindow(from, order.deliveryTo ?: from)).takeIf { it.isNotBlank() }
}

@Composable
private fun typeLabel(productType: String): String = stringResource(
    when (productType) {
        "used" -> R.string.orders_type_used
        "part" -> R.string.orders_type_part
        else -> R.string.orders_type_new
    }
)

/** Brand names stay as they are; only the generic "Card" is translated. */
@Composable
private fun paymentMethodLabel(method: String?): String = when (method) {
    "google_pay" -> GOOGLE_PAY
    "klarna" -> KLARNA
    "card" -> stringResource(R.string.orders_pay_card)
    else -> STRIPE
}

private const val GOOGLE_PAY = "Google Pay"
private const val KLARNA = "Klarna"
private const val STRIPE = "Stripe"
private const val CLIP_LABEL = "Order"

@Composable
private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", currentLocale()).format(Date(millis))

/** "Today", "Yesterday" or the date. */
@Composable
private fun dayLabel(millis: Long): String {
    val day = Calendar.getInstance().apply { timeInMillis = millis }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun sameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        millis <= 0 -> ""
        sameDay(day, today) -> stringResource(R.string.time_today)
        sameDay(day, yesterday) -> stringResource(R.string.time_yesterday)
        else -> SimpleDateFormat("d MMM yyyy", currentLocale()).format(Date(millis))
    }
}
