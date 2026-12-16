package com.hodowo.ui

import com.hodowo.ui.components.FieldMessage
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hodowo.data.CartGroup
import com.hodowo.data.CartLine
import com.hodowo.data.CartSummary
import com.hodowo.data.CheckoutSession
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.data.DeliveryOption
import com.hodowo.data.PickupPoint
import com.hodowo.data.ShippingAddress
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import com.hodowo.data.PAYMENT_CARD
import com.hodowo.data.PAYMENT_GOOGLE_PAY
import com.hodowo.data.PAYMENT_KLARNA
import com.hodowo.data.SELLER_COMMUNITY
import com.hodowo.ui.theme.Error
import com.hodowo.ui.theme.ErrorContainer
import com.hodowo.ui.theme.OnErrorContainer
import com.hodowo.ui.theme.OnPrimary
import com.hodowo.ui.theme.OnSecondaryContainer
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryContainer
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.Secondary
import com.hodowo.ui.theme.SecondaryContainer
import com.hodowo.ui.theme.SecondaryFixed
import com.hodowo.ui.theme.Surface as SurfaceColor
import com.hodowo.ui.theme.SurfaceContainer
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.ui.theme.isDarkScheme
import com.hodowo.viewmodel.CartUiState
import com.hodowo.viewmodel.CartViewModel
import com.hodowo.viewmodel.CheckoutViewModel
import com.hodowo.viewmodel.PaymentOutcome
import com.hodowo.viewmodel.ShippingProblem
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.PaymentSheetResultCallback
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalResources
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.MinTouchTarget
import com.hodowo.ui.components.focusRing
import androidx.compose.ui.text.input.ImeAction

/**
 * "Shopping Cart & Checkout" screen (#142, #143), following the Stitch design: the cart split
 * by seller, a tick on every line to choose what to buy now, the delivery of each seller
 * (standard or express shipping, or local pickup), the order summary, the payment method and
 * the sticky "Place Order" button that opens the Stripe PaymentSheet.
 *
 * Every price, shipping cost and total comes from the backend quote, so the screen shows
 * exactly what the checkout charges. Shipping is simulated: no carrier is booked.
 * Text sizes come from the app typography (MaterialTheme.typography).
 */
@Composable
fun CartScreen(
    viewModel: CartViewModel,
    checkoutViewModel: CheckoutViewModel,
    onBack: () -> Unit,
    onBrowse: () -> Unit,
    /** Opens the Product Detail page of a cart line (#111). */
    onOpenProduct: (CartLine) -> Unit = {},
    /** The order confirmation page (#144); without it a dialog confirms the order. */
    onOrderPlaced: ((CheckoutSession) -> Unit)? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val state by viewModel.uiState.collectAsState()
    val checkout by checkoutViewModel.uiState.collectAsState()

    // Stripe PaymentSheet (#143): it must be created on every composition, before it is used.
    val paymentCallback = remember(checkoutViewModel) {
        PaymentSheetResultCallback { result -> checkoutViewModel.onPaymentResult(result.toOutcome()) }
    }
    val paymentSheet = remember(paymentCallback) { PaymentSheet.Builder(paymentCallback) }.build()

    // The app's own theme choice (light, dark, system), not only the phone's (#215).
    val darkTheme = isDarkScheme
    LaunchedEffect(checkout.paymentToPresent) {
        val request = checkout.paymentToPresent ?: return@LaunchedEffect
        PaymentConfiguration.init(context, request.publishableKey)
        val configuration = PaymentSheet.Configuration.Builder(merchantDisplayName = "Howdowo").apply {
            appearance(paymentSheetAppearance(darkTheme))
            if (request.paymentMethod == PAYMENT_GOOGLE_PAY) {
                googlePay(
                    PaymentSheet.GooglePayConfiguration(
                        environment = PaymentSheet.GooglePayConfiguration.Environment.Test,
                        countryCode = "ES",
                        currencyCode = "EUR"
                    )
                )
            }
        }.build()
        paymentSheet.presentWithPaymentIntent(request.clientSecret, configuration)
        checkoutViewModel.onPaymentPresented()
    }
    LaunchedEffect(checkout.message) {
        checkout.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_LONG).show()
            checkoutViewModel.consumeMessage()
        }
    }
    LaunchedEffect(checkout.placedOrder) {
        val order = checkout.placedOrder
        if (order != null && onOrderPlaced != null) {
            checkoutViewModel.dismissConfirmation()
            onOrderPlaced(order)
        }
    }
    if (onOrderPlaced == null) {
        checkout.placedOrder?.let { order ->
            OrderPlacedDialog(order = order, onDismiss = { checkoutViewModel.dismissConfirmation() })
        }
    }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceColor)) {
        CartTopBar(onBack = onBack)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.cart.items.isEmpty() ->
                    CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.Center))

                state.error != null && state.cart.items.isEmpty() ->
                    CartMessage(
                        text = marketText(state.error.orEmpty()),
                        buttonLabel = stringResource(R.string.common_retry),
                        onClick = { viewModel.load() },
                        modifier = Modifier.align(Alignment.Center)
                    )

                state.cart.items.isEmpty() ->
                    CartMessage(
                        text = stringResource(R.string.cart_empty),
                        buttonLabel = stringResource(R.string.cart_browse),
                        onClick = onBrowse,
                        modifier = Modifier.align(Alignment.Center)
                    )

                else -> AdaptiveContent(maxWidth = 1000.dp) {
                    CartContent(state = state, viewModel = viewModel, onOpenProduct = onOpenProduct)
                }
            }
        }

        if (state.cart.items.isNotEmpty()) {
            CheckoutBar(
                summary = state.cart.summary,
                currency = state.cart.currency,
                isQuoting = state.isQuoting,
                isPreparing = checkout.isPreparing,
                shippingProblem = state.shippingProblem,
                onCheckout = { checkoutViewModel.placeOrder(viewModel.selection()) }
            )
        }
    }

    state.pointPicker?.let { picker ->
        PickupPointSheet(
            service = picker.service,
            startZip = state.address.zip,
            points = picker.points,
            isLoading = picker.isLoading,
            failed = picker.failed,
            onSearch = viewModel::searchPoints,
            onPick = viewModel::pickPoint,
            onDismiss = viewModel::closePointPicker
        )
    }
}

@Composable
private fun CartContent(state: CartUiState, viewModel: CartViewModel, onOpenProduct: (CartLine) -> Unit) {
    val cart = state.cart
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CartMetaRow(
                itemCount = cart.itemCount,
                allSelected = state.allSelected,
                enabled = state.updatingLineId == null,
                onSelectAll = { viewModel.selectAll(!state.allSelected) },
                onEmptyCart = { viewModel.clear() }
            )
        }
        cart.groups.forEach { group ->
            item(key = "group-${group.sellerId}") { GroupHeader(group) }
            items(state.linesOf(group), key = { it.cartItemId }) { line ->
                CartLineCard(
                    line = line,
                    currency = cart.currency,
                    isUpdating = state.updatingLineId == line.cartItemId,
                    onToggle = { viewModel.toggleSelected(line) },
                    onIncrease = { viewModel.increase(line) },
                    onDecrease = { viewModel.decrease(line) },
                    onRemove = { viewModel.remove(line) },
                    onOpen = { onOpenProduct(line) }
                )
            }
            item(key = "delivery-${group.sellerId}") {
                DeliveryCard(
                    group = group,
                    currency = cart.currency,
                    enabled = !state.isQuoting,
                    point = state.pickupPoints[group.sellerId],
                    onChoose = { method -> viewModel.chooseDelivery(group.sellerId, method) },
                    onChoosePoint = { viewModel.openPointPicker(group) }
                )
            }
        }
        // Lines the backend did not group (an older backend answer): still shown and buyable.
        val grouped = cart.groups.flatMap { it.cartItemIds }.toSet()
        val ungrouped = cart.items.filter { it.available && it.cartItemId !in grouped }
        items(ungrouped, key = { it.cartItemId }) { line ->
            CartLineCard(
                line = line,
                currency = cart.currency,
                isUpdating = state.updatingLineId == line.cartItemId,
                onToggle = { viewModel.toggleSelected(line) },
                onIncrease = { viewModel.increase(line) },
                onDecrease = { viewModel.decrease(line) },
                onRemove = { viewModel.remove(line) },
                onOpen = { onOpenProduct(line) }
            )
        }
        val unavailable = state.unavailableLines
        if (unavailable.isNotEmpty()) {
            item(key = "unavailable") { UnavailableBanner() }
            items(unavailable, key = { it.cartItemId }) { line ->
                CartLineCard(
                    line = line,
                    currency = cart.currency,
                    isUpdating = state.updatingLineId == line.cartItemId,
                    onToggle = {},
                    onIncrease = {},
                    onDecrease = { viewModel.decrease(line) },
                    onRemove = { viewModel.remove(line) },
                    onOpen = { onOpenProduct(line) }
                )
            }
        }
        if (state.shippedGroups.isNotEmpty()) {
            item(key = "address") {
                ShippingAddressCard(
                    address = state.address,
                    needsStreet = state.needsHomeAddress,
                    onChange = viewModel::updateAddress
                )
            }
        }
        item(key = "summary") { OrderSummary(summary = cart.summary, currency = cart.currency) }
        item(key = "payment") {
            PaymentMethods(
                methods = cart.paymentMethods,
                chosen = state.paymentMethod,
                onChoose = viewModel::choosePaymentMethod
            )
        }
    }
}

@Composable
private fun CartTopBar(onBack: () -> Unit) {
    Surface(color = SurfaceColor.copy(alpha = 0.95f), shadowElevation = 1.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back), tint = OnSurface)
            }
            Text(
                text = stringResource(R.string.cart_title),
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

/** "2 Items in Cart", "Select all" and "Empty Cart". */
@Composable
private fun CartMetaRow(
    itemCount: Int,
    allSelected: Boolean,
    enabled: Boolean,
    onSelectAll: () -> Unit,
    onEmptyCart: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // The number and the label are read as one ("2 Items in Cart"), and again when it changes.
            val itemsLabel = pluralStringResource(R.plurals.cart_items_label, itemCount)
            Box(
                modifier = Modifier.size(24.dp).background(PrimaryFixed, CircleShape).clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                Text(text = "$itemCount", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Primary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = itemsLabel,
                style = MaterialTheme.typography.titleSmall,
                color = OnSurface,
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = "$itemCount $itemsLabel"
                    liveRegion = LiveRegionMode.Polite
                }
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled, role = Role.Button, onClick = onEmptyCart)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, tint = Error, modifier = Modifier.size(16.dp))
                Text(text = stringResource(R.string.cart_empty_cart), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Error)
            }
        }
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .selectable(selected = allSelected, role = Role.Checkbox, onClick = onSelectAll),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = allSelected, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Primary),
                modifier = Modifier.padding(4.dp))
            Text(text = stringResource(R.string.cart_select_all), style = MaterialTheme.typography.labelLarge, color = OnSurface)
        }
    }
}

/** "Official Partner Shipment" with the partner's pill, or the community seller's row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupHeader(group: CartGroup) {
    val community = group.sellerKind == SELLER_COMMUNITY
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        // With large text the partner's pill moves below the title instead of squeezing
        // "Official Partner Shipment" to one letter per line (#218).
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (community) Icons.Default.NearMe else Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = if (community) Secondary else Primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (community) R.string.cart_community_seller else R.string.cart_partner_shipment),
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurface,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (!community) Pill(text = group.sellerName, background = PrimaryFixed, color = Primary)
        }
        if (community) {
            Row(
                modifier = Modifier.fillMaxWidth().background(SurfaceContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // The initials repeat the seller's name next to them.
                Box(
                    modifier = Modifier.size(24.dp).background(SecondaryContainer, CircleShape).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials(group.sellerName),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnSecondaryContainer
                    )
                }
                Text(text = stringResource(R.string.cart_seller, group.sellerName), style = MaterialTheme.typography.labelMedium, color = OnSurface)
            }
        }
    }
}

@Composable
private fun Pill(text: String, background: Color, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.background(background, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }

@Composable
private fun CartMessage(text: String, buttonLabel: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(48.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        OutlinedButton(onClick = onClick) { Text(buttonLabel) }
    }
}

@Composable
private fun UnavailableBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(ErrorContainer, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = OnErrorContainer)
        Text(
            text = stringResource(R.string.cart_unavailable_banner),
            style = MaterialTheme.typography.bodyMedium,
            color = OnErrorContainer,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

@Composable
private fun CartLineCard(
    line: CartLine,
    currency: String,
    isUpdating: Boolean,
    onToggle: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit = {}
) {
    val isUsed = line.productType == "used"
    val badge = stringResource(
        when (line.productType) {
            "used" -> R.string.cart_badge_used
            "part" -> R.string.cart_badge_part
            else -> R.string.cart_badge_new
        }
    )
    val lineTitle = line.title.ifBlank { stringResource(R.string.cart_product) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The tick says which product it buys, not just "checkbox".
            Checkbox(
                checked = line.selected,
                onCheckedChange = { onToggle() },
                enabled = line.available && !isUpdating,
                colors = CheckboxDefaults.colors(checkedColor = Primary),
                modifier = Modifier.semantics { contentDescription = lineTitle }
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (line.selected || !line.available) 1f else 0.6f)
                    .clickable(onClickLabel = stringResource(R.string.partners_open_product), onClick = onOpen),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(SurfaceContainerLow)
                ) {
                    AsyncImage(
                        model = line.imageUrl,
                        contentDescription = line.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUsed) Secondary else Primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(SurfaceContainerLowest.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = line.title.ifBlank { stringResource(R.string.cart_product) },
                            style = MaterialTheme.typography.titleSmall,
                            color = OnSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        // Full 48dp button (#227); the icon keeps its size.
                        IconButton(onClick = onRemove, enabled = !isUpdating, modifier = Modifier.focusRing()) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.cart_remove_item), tint = OnSurfaceVariant,
                                modifier = Modifier.size(18.dp))
                        }
                    }
                    if (line.subtitle.isNotBlank()) {
                        Text(text = line.subtitle, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    LineNotes(line = line, currency = currency)
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LinePrice(line = line, currency = currency, modifier = Modifier.weight(1f))
                        if (isUpdating) {
                            CircularProgressIndicator(color = Primary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            QuantityStepper(quantity = line.quantity, canIncrease = line.available,
                                onDecrease = onDecrease, onIncrease = onIncrease)
                        }
                    }
                }
            }
        }
    }
}

/** Price of the line, or "Not available" when the backend can no longer sell it. */
@Composable
private fun LinePrice(line: CartLine, currency: String, modifier: Modifier = Modifier) {
    val linePrice = line.priceCents
    if (!line.available || linePrice == null) {
        // With an error icon, not only in red (#229).
        FieldMessage(
            text = stringResource(R.string.cart_not_available),
            isError = true,
            style = MaterialTheme.typography.titleSmall,
            color = Error,
            modifier = modifier
        )
    } else {
        Text(text = priceText(linePrice, currency), style = MaterialTheme.typography.titleMedium, color = OnSurface,
            modifier = modifier)
    }
}

/** Small grey line under the title: unit price, why it is unavailable, or a price change. */
@Composable
private fun LineNotes(line: CartLine, currency: String) {
    val unitPrice = line.unitPriceCents
    val addedPrice = line.addedPriceCents
    val note = when {
        !line.available -> line.unavailableReason?.replaceFirstChar { it.uppercase() } ?: stringResource(R.string.cart_cannot_buy)
        line.offerId != null && line.listPriceCents != null ->
            stringResource(R.string.cart_offer_accepted, priceText(line.listPriceCents, currency))
        line.priceChanged && addedPrice != null -> stringResource(R.string.cart_price_changed, priceText(addedPrice, currency))
        line.quantity > 1 && unitPrice != null -> stringResource(R.string.cart_unit_price, line.quantity, priceText(unitPrice, currency))
        else -> null
    }
    if (note != null) {
        Text(text = note, style = MaterialTheme.typography.labelSmall, color = if (!line.available) Error else OnSurfaceVariant)
    }
}

@Composable
internal fun QuantityStepper(quantity: Int, canIncrease: Boolean, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    val quantityDescription = stringResource(R.string.a11y_quantity, quantity)
    Row(
        modifier = Modifier.background(SurfaceContainerLow, RoundedCornerShape(8.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepperButton(icon = Icons.Default.Remove, description = stringResource(R.string.cart_decrease), enabled = true, onClick = onDecrease)
        Text(
            text = "$quantity",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp).semantics {
                contentDescription = quantityDescription
                liveRegion = LiveRegionMode.Polite
            }
        )
        StepperButton(icon = Icons.Default.Add, description = stringResource(R.string.cart_increase), enabled = canIncrease, onClick = onIncrease)
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        // 48dp (#227): was 28dp, too small to hit reliably.
        modifier = Modifier.size(MinTouchTarget).clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) OnSurfaceVariant else OnSurfaceVariant.copy(alpha = 0.38f),
            modifier = Modifier.size(16.dp)
        )
    }
}

// ---------- delivery ----------

/** The delivery options of one seller, as radio rows with price and dates. */
@Composable
private fun DeliveryCard(
    group: CartGroup,
    currency: String,
    enabled: Boolean,
    point: PickupPoint?,
    onChoose: (String) -> Unit,
    onChoosePoint: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().background(SurfaceContainerLow, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.cart_delivery),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface,
            modifier = Modifier.semantics { heading() }
        )
        if (group.selectedCount == 0) {
            Text(
                text = stringResource(R.string.cart_tick_to_buy, group.sellerName),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
            return@Column
        }
        if (group.options.any { it.carrier != null }) ParcelLine(group.parcelSize)
        group.options.forEach { option ->
            val selected = option.method == group.method
            DeliveryRow(
                option = option,
                selected = selected,
                pickupArea = group.pickupArea,
                currency = currency,
                enabled = enabled,
                onClick = { onChoose(option.method) }
            )
            if (selected && option.needsPoint) {
                ChosenPointRow(service = option.service, point = point, onChoose = onChoosePoint)
            }
        }
    }
}

/** Who receives the parcels sent with a carrier: the name, and the street for home delivery. */
@Composable
private fun ShippingAddressCard(address: ShippingAddress, needsStreet: Boolean, onChange: (ShippingAddress) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(SurfaceContainerLow, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.ship_address_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        AddressField(address.name, R.string.ship_address_name, KeyboardType.Text) { onChange(address.copy(name = it)) }
        if (needsStreet) {
            AddressField(address.street, R.string.ship_address_street, KeyboardType.Text) { onChange(address.copy(street = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AddressField(address.zip, R.string.ship_address_zip, KeyboardType.Number, Modifier.weight(1f)) {
                    onChange(address.copy(zip = it))
                }
                AddressField(address.city, R.string.ship_address_city, KeyboardType.Text, Modifier.weight(1f)) {
                    onChange(address.copy(city = it))
                }
            }
        }
        AddressField(address.phone, R.string.ship_address_phone, KeyboardType.Phone, imeAction = ImeAction.Done) {
            onChange(address.copy(phone = it.filter { char -> char.isDigit() || char == '+' || char == ' ' }))
        }
    }
}

@Composable
private fun AddressField(
    value: String,
    @StringRes label: Int,
    keyboard: KeyboardType,
    modifier: Modifier = Modifier.fillMaxWidth(),
    // Next goes to the following field in the order shown (#227); the last one says Done.
    imeAction: ImeAction = ImeAction.Next,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(MAX_ADDRESS_FIELD)) },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = imeAction),
        modifier = modifier
    )
}

private const val MAX_ADDRESS_FIELD = 80

@Composable
private fun DeliveryRow(
    option: DeliveryOption,
    selected: Boolean,
    pickupArea: String?,
    currency: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val icon = when {
        option.carrier != null -> serviceIcon(option.service)
        option.method == "express" -> Icons.Default.Bolt
        option.method == "pickup" -> Icons.Default.PinDrop
        else -> Icons.Default.LocalShipping
    }
    val window = option.delivery?.let { stringResource(R.string.cart_estimated_delivery, deliveryWindowText(it)) }
    val detail = (if (option.carrier != null) listOfNotNull(serviceText(option.service), window).joinToString(" · ") else window)
        ?: if (pickupArea != null && selected) {
            stringResource(R.string.cart_pickup_area, pickupArea)
        } else {
            stringResource(R.string.cart_pickup_arrange)
        }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) SurfaceContainerLowest else Color.Transparent)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled, colors = RadioButtonDefaults.colors(selectedColor = Primary))
        Spacer(modifier = Modifier.width(8.dp))
        Icon(imageVector = icon, contentDescription = null, tint = if (selected) Primary else OnSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = deliveryMethodLabel(option.method, option.label), style = MaterialTheme.typography.labelLarge, color = OnSurface)
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
        }
        Text(
            text = if (option.priceCents == 0) stringResource(R.string.cart_free) else priceText(option.priceCents, currency),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (option.priceCents == 0) Primary else OnSurface
        )
    }
}

// ---------- summary and payment ----------

@Composable
private fun OrderSummary(summary: CartSummary, currency: String) {
    val count = summary.selectedItemCount
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.cart_order_summary),
                style = MaterialTheme.typography.titleSmall,
                color = OnSurface,
                modifier = Modifier.semantics { heading() }
            )
            SummaryRow(
                label = pluralStringResource(R.plurals.cart_subtotal, count, count),
                value = priceText(summary.subtotalCents, currency)
            )
            SummaryRow(
                label = stringResource(R.string.cart_shipping),
                value = if (summary.shippingCents == 0) stringResource(R.string.cart_free) else priceText(summary.shippingCents, currency),
                highlight = summary.shippingCents == 0
            )
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SurfaceContainerHigh))
            // "Total, VAT included, 120 €" as one item, read again when the quote changes it.
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.cart_total), style = MaterialTheme.typography.titleMedium, color = OnSurface)
                    Text(
                        text = stringResource(R.string.cart_vat_included, priceText(summary.vatIncludedCents, currency)),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = priceText(summary.totalCents, currency),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            color = if (highlight) Primary else OnSurface)
    }
}

/** Name of a delivery method in the app language; a method the app does not know keeps the server's label. */
@Composable
private fun deliveryMethodLabel(method: String, serverLabel: String): String = when (method) {
    "pickup" -> stringResource(R.string.orders_method_pickup)
    "express" -> stringResource(R.string.orders_method_express)
    "standard" -> stringResource(R.string.orders_method_standard)
    else -> serverLabel
}

private data class PaymentChoice(@StringRes val title: Int, @StringRes val detail: Int, val icon: ImageVector)

private val PAYMENT_CHOICES = mapOf(
    PAYMENT_CARD to PaymentChoice(R.string.cart_pay_card, R.string.cart_pay_card_detail, Icons.Default.CreditCard),
    PAYMENT_GOOGLE_PAY to PaymentChoice(R.string.cart_pay_google, R.string.cart_pay_google_detail, Icons.Default.Contactless),
    PAYMENT_KLARNA to PaymentChoice(R.string.cart_pay_klarna, R.string.cart_pay_klarna_detail, Icons.Default.Payments)
)

@Composable
private fun PaymentMethods(methods: List<String>, chosen: String, onChoose: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = stringResource(R.string.cart_select_payment),
            style = MaterialTheme.typography.titleSmall,
            color = OnSurface,
            modifier = Modifier.semantics { heading() }
        )
        methods.mapNotNull { method -> PAYMENT_CHOICES[method]?.let { method to it } }.forEach { (method, choice) ->
            val selected = method == chosen
            Card(
                modifier = Modifier.fillMaxWidth()
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onChoose(method) }),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                border = if (selected) BorderStroke(1.5.dp, Primary) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).background(SurfaceContainer, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = choice.icon, contentDescription = null, tint = if (selected) Primary else OnSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(choice.title), style = MaterialTheme.typography.titleSmall, color = OnSurface)
                        Text(text = stringResource(choice.detail), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                    }
                    RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Primary))
                }
            }
        }
        Pill(text = stringResource(R.string.cart_test_mode_note), background = SecondaryFixed, color = OnSurface)
    }
}

/** Sticky bottom bar: secure-payment note and the "Place Order" button. */
@Composable
private fun CheckoutBar(
    summary: CartSummary,
    currency: String,
    isQuoting: Boolean,
    isPreparing: Boolean,
    shippingProblem: ShippingProblem?,
    onCheckout: () -> Unit
) {
    Surface(color = SurfaceColor.copy(alpha = 0.95f), shadowElevation = 8.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.cart_secure_stripe),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(text = stringResource(R.string.cart_test_mode), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Primary)
            }
            shippingProblem?.let { problem ->
                Text(
                    text = when (problem) {
                        ShippingProblem.Name -> stringResource(R.string.ship_missing_name)
                        ShippingProblem.HomeAddress -> stringResource(R.string.ship_missing_address)
                        is ShippingProblem.Point -> stringResource(R.string.ship_missing_point, problem.sellerName)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Button(
                onClick = onCheckout,
                enabled = summary.canCheckout && !isQuoting && !isPreparing && shippingProblem == null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryContainer, contentColor = OnPrimary)
            ) {
                when {
                    isPreparing -> {
                        CircularProgressIndicator(color = OnPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.cart_securing), style = MaterialTheme.typography.labelLarge)
                    }
                    summary.selectedItemCount == 0 -> Text(text = stringResource(R.string.cart_select_items), style = MaterialTheme.typography.labelLarge)
                    else -> {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cart_place_order, priceText(summary.totalCents, currency)),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/** Confirmation after the payment (or the simulated purchase when the server has no Stripe keys). */
@Composable
private fun OrderPlacedDialog(order: CheckoutSession, onDismiss: () -> Unit) {
    val orders = order.orderIds.size
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = null, tint = Primary) },
        title = { Text(text = stringResource(R.string.cart_order_placed), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.cart_total_paid, priceText(order.totalCents, order.currency)).let { paid ->
                        if (orders > 1) pluralStringResource(R.plurals.cart_orders_per_seller, orders, paid, orders) else paid
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (order.shippingCents > 0) {
                    Text(
                        text = stringResource(R.string.cart_including_shipping, priceText(order.shippingCents, order.currency)),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(if (order.simulated) R.string.cart_simulated else R.string.cart_test_paid),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok)) } }
    )
}

/** Stripe result to the app's own type, so the ViewModel does not depend on Stripe. */
private fun PaymentSheetResult.toOutcome(): PaymentOutcome = when (this) {
    is PaymentSheetResult.Completed -> PaymentOutcome.Completed
    is PaymentSheetResult.Canceled -> PaymentOutcome.Canceled
    is PaymentSheetResult.Failed -> PaymentOutcome.Failed(error.message)
    else -> PaymentOutcome.Failed(null)
}

/**
 * Stripe follows the phone's dark mode, not the theme chosen in the app's settings, so with
 * the app in dark mode and the phone in light mode the payment sheet was white (#215). The
 * same palette is given for both of Stripe's modes, so it always matches the app.
 */
private fun paymentSheetAppearance(dark: Boolean): PaymentSheet.Appearance {
    val colors = if (dark) PaymentSheet.Colors.defaultDark else PaymentSheet.Colors.defaultLight
    return PaymentSheet.Appearance(colorsLight = colors, colorsDark = colors)
}
