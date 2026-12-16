package com.hodowo.ui

import com.hodowo.ui.components.FieldMessage
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.hodowo.R
import com.hodowo.data.Order
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.HandoverState
import com.hodowo.viewmodel.LabelState
import com.hodowo.viewmodel.SalesViewModel
import java.io.File

/**
 * "My sales" (Vinted-like test shipping): every sold listing with what to do next. Print the
 * label and drop the parcel off, or hand the item over for a local pickup.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(viewModel: SalesViewModel, onBack: () -> Unit, onOpenPayouts: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val actionFailed = stringResource(R.string.sales_action_failed)
    val labelFailed = stringResource(R.string.sales_label_failed)
    val shareTitle = stringResource(R.string.sales_label_share)

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            val text = if (it == SalesViewModel.MESSAGE_LABEL) labelFailed else actionFailed
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(state.pdfToShare) {
        state.pdfToShare?.let { (orderId, pdf) ->
            sharePdf(context, orderId, pdf, shareTitle)
            viewModel.consumePdf()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = stringResource(R.string.sales_section),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenPayouts) {
                        Icon(Icons.Default.AccountBalance, contentDescription = stringResource(R.string.payouts_title))
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.sales.isNotEmpty(),
            onRefresh = viewModel::load,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                state.isLoading && state.sales.isEmpty() ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.loadFailed && state.sales.isEmpty() ->
                    SalesMessage(stringResource(R.string.sales_load_failed), stringResource(R.string.common_retry), viewModel::load)
                state.sales.isEmpty() ->
                    SalesMessage(stringResource(R.string.sales_empty_body), null) {}
                else -> AdaptiveContent(maxWidth = 800.dp) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.sales, key = { it.orderId }) { sale ->
                            SaleCard(
                                sale = sale,
                                isUpdating = state.updatingId == sale.orderId,
                                onShowLabel = { viewModel.showLabel(sale.orderId) },
                                onShipped = { viewModel.markShipped(sale.orderId) },
                                onHandedOver = { viewModel.startHandover(sale.orderId) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.handover?.let { handover ->
        HandoverDialog(
            handover = handover,
            onCodeChange = viewModel::onHandoverCode,
            onConfirm = viewModel::confirmHandover,
            onDismiss = viewModel::cancelHandover
        )
    }

    state.label?.let { label ->
        LabelDialog(
            label = label,
            onShare = { viewModel.sharePdf(label.orderId) },
            onDismiss = viewModel::closeLabel
        )
    }
}

@Composable
private fun SaleCard(
    sale: Order,
    isUpdating: Boolean,
    onShowLabel: () -> Unit,
    onShipped: () -> Unit,
    onHandedOver: () -> Unit
) {
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sale.items.forEach { item ->
                Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(priceText(item.priceCents, sale.currency), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                stringResource(R.string.sales_earnings, priceText(sale.subtotalCents, sale.currency)),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
            val shipment = sale.shipment
            if (shipment != null) {
                if (shipment.recipientName.isNotBlank()) {
                    Text(stringResource(R.string.sales_buyer, shipment.recipientName), style = MaterialTheme.typography.bodySmall)
                }
                TrackingSection(shipment)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onShowLabel, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.sales_show_label))
                    }
                    if (shipment.canShip) {
                        Button(onClick = onShipped, enabled = !isUpdating, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.sales_dropped_off))
                        }
                    }
                }
                if (shipment.canShip) {
                    Text(
                        stringResource(R.string.sales_drop_off_hint, shipment.carrierName),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.orders_method_pickup), style = MaterialTheme.typography.labelLarge)
                }
                if (sale.handedOverAt == null) {
                    Text(stringResource(R.string.sales_pickup_hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                    Button(onClick = onHandedOver, enabled = !isUpdating, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.sales_handed_over))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.sales_handed_over_done),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Local pickup: the seller types the 6-digit code the buyer shows in their order. Only with it
 * the sale is completed and the money becomes available, so it cannot be released without
 * meeting the buyer.
 */
@Composable
private fun HandoverDialog(
    handover: HandoverState,
    onCodeChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val error = when {
        handover.locked -> stringResource(R.string.pickup_code_locked)
        handover.attemptsLeft != null -> stringResource(R.string.pickup_code_wrong, handover.attemptsLeft)
        handover.failed -> stringResource(R.string.payouts_failed)
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sales_handover_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.sales_handover_body), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = handover.code,
                    onValueChange = onCodeChange,
                    label = { Text(stringResource(R.string.sales_handover_code)) },
                    singleLine = true,
                    enabled = !handover.locked,
                    isError = error != null,
                    supportingText = if (error != null) {
                        { FieldMessage(error, isError = true, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                    } else {
                        null
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = CODE_SPACING),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onConfirm() }),
                    modifier = Modifier.fillMaxWidth().semantics { if (error != null) error(error) }
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = handover.canConfirm) {
                if (handover.isChecking) {
                    // Keeps the button named while the spinner replaces its text.
                    val confirmLabel = stringResource(R.string.sales_handover_confirm)
                    CircularProgressIndicator(
                        Modifier.size(18.dp).semantics { contentDescription = confirmLabel },
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.sales_handover_confirm))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

/** The label as the carrier prints it (PNG), with "Share PDF" to print or send it. */
@Composable
private fun LabelDialog(label: LabelState, onShare: () -> Unit, onDismiss: () -> Unit) {
    val bitmap = remember(label.png) { label.png?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sales_label_title)) },
        text = {
            Box(Modifier.fillMaxWidth().aspectRatio(LABEL_RATIO), contentAlignment = Alignment.Center) {
                when {
                    label.isLoading -> CircularProgressIndicator()
                    bitmap == null -> Text(
                        stringResource(R.string.sales_label_failed),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    else -> Image(
                        bitmap = bitmap,
                        contentDescription = stringResource(R.string.sales_label_title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().background(LABEL_PAPER)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onShare, enabled = bitmap != null) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sales_label_share))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } }
    )
}

@Composable
private fun SalesMessage(text: String, action: String?, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Inventory2, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(48.dp))
        Spacer(Modifier.size(12.dp))
        Text(
            text,
            textAlign = TextAlign.Center,
            color = OnSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (action != null) {
            Spacer(Modifier.size(12.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

/** Saves the PDF in the cache and opens the share sheet (print, mail, drive…). */
private fun sharePdf(context: Context, orderId: String, pdf: ByteArray, title: String) {
    val folder = File(context.cacheDir, LABELS_FOLDER).apply { mkdirs() }
    val file = File(folder, "label-${orderId.take(ID_CHARS)}.pdf").apply { writeBytes(pdf) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = PDF
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

private const val LABELS_FOLDER = "labels"
private val CODE_SPACING = 4.sp
private const val ID_CHARS = 12
private const val PDF = "application/pdf"
private const val LABEL_RATIO = 600f / 900f

/** The label is printed on white paper, also in dark mode. */
private val LABEL_PAPER = androidx.compose.ui.graphics.Color.White
