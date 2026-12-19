package com.hodowo.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.Donation
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.Background
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.ui.theme.isDarkScheme
import com.hodowo.viewmodel.DonationMessage
import com.hodowo.viewmodel.DonationsViewModel
import com.hodowo.viewmodel.PaymentOutcome
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.PaymentSheetResultCallback
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

/**
 * "Support us" (#20): a one-off donation with preset or custom amount, paid in
 * Stripe's PaymentSheet (card data never passes through the app), a thank-you
 * dialog and the user's own donation history. Donations are never orders.
 */
@Composable
fun DonationsScreen(
    viewModel: DonationsViewModel,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    var amountText by rememberSaveable { mutableStateOf(DEFAULT_AMOUNT_TEXT) }
    val amountCents = parseDonationCents(amountText)

    LaunchedEffect(Unit) { viewModel.loadHistory() }

    // Stripe PaymentSheet: created on every composition, before it is used.
    val paymentCallback = remember(viewModel) {
        PaymentSheetResultCallback { result -> viewModel.onPaymentResult(result.toDonationOutcome()) }
    }
    val paymentSheet = remember(paymentCallback) { PaymentSheet.Builder(paymentCallback) }.build()
    val darkTheme = isDarkScheme
    LaunchedEffect(state.paymentToPresent) {
        val request = state.paymentToPresent ?: return@LaunchedEffect
        PaymentConfiguration.init(context, request.publishableKey)
        val configuration = PaymentSheet.Configuration.Builder(merchantDisplayName = "Howdowo")
            .apply { appearance(donationsPaymentAppearance(darkTheme)) }
            .build()
        paymentSheet.presentWithPaymentIntent(request.clientSecret, configuration)
        viewModel.onPaymentPresented()
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        val text = when (message) {
            DonationMessage.NotConfigured -> resources.getString(R.string.donations_not_configured)
            DonationMessage.InvalidAmount -> resources.getString(R.string.donations_invalid_amount)
            DonationMessage.Cancelled -> resources.getString(R.string.donations_cancelled)
            is DonationMessage.Failed -> resources.getString(R.string.donations_failed) +
                (message.detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
            is DonationMessage.Error -> resources.getString(R.string.donations_start_failed) +
                (message.detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        viewModel.consumeMessage()
    }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        DonationsTopBar(onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { DonationIntroCard() }
            item {
                DonationAmountCard(
                    amountText = amountText,
                    onAmountChange = { input ->
                        if (input.length <= MAX_AMOUNT_INPUT && input.all { it.isDigit() || it == '.' || it == ',' }) {
                            amountText = input
                        }
                    },
                    amountCents = amountCents,
                    isPreparing = state.isPreparing,
                    onDonate = { amountCents?.let(viewModel::donate) }
                )
            }
            item {
                Text(
                    stringResource(R.string.donations_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            when {
                state.isLoadingHistory && state.donations.isEmpty() -> item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.donations_history_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                state.historyError != null && state.donations.isEmpty() -> item {
                    HistoryProblem(onRetry = { viewModel.loadHistory(force = true) })
                }
                state.historyLoaded && state.donations.isEmpty() -> item {
                    Text(
                        stringResource(R.string.donations_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(state.donations, key = { it.donationId }) { donation ->
                DonationRow(donation)
            }
        }
    }

    state.completedDonation?.let { donation ->
        AlertDialog(
            onDismissRequest = viewModel::dismissThankYou,
            icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
            title = { Text(stringResource(R.string.donations_thanks_title)) },
            text = {
                Text(stringResource(R.string.donations_thanks_body, priceText(donation.amountCents, donation.currency)))
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissThankYou) { Text(stringResource(R.string.donations_close)) }
            },
            modifier = Modifier.windowColourVisionFilter()
        )
    }
}

@Composable
private fun DonationsTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.common_go_back),
                tint = OnSurface
            )
        }
        Text(
            stringResource(R.string.donations_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface
        )
    }
}

@Composable
private fun DonationIntroCard() {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.donations_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                stringResource(R.string.donations_intro_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DonationAmountCard(
    amountText: String,
    onAmountChange: (String) -> Unit,
    amountCents: Int?,
    isPreparing: Boolean,
    onDonate: () -> Unit
) {
    val invalid = amountText.isNotBlank() && amountCents == null
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.donations_amount_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRESET_EUROS.forEach { euros ->
                    FilterChip(
                        selected = amountText.trim() == euros.toString(),
                        onClick = { onAmountChange(euros.toString()) },
                        label = {
                            Text(
                                stringResource(R.string.donations_amount_preset, euros),
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChange,
                label = { Text(stringResource(R.string.donations_amount_label)) },
                prefix = { Text("€") },
                singleLine = true,
                isError = invalid,
                supportingText = if (invalid) {
                    { Text(stringResource(R.string.donations_invalid_amount)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.donations_secure),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onDonate,
                enabled = amountCents != null && !isPreparing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (isPreparing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.donations_preparing))
                } else {
                    Text(
                        if (amountCents != null) {
                            stringResource(R.string.donations_donate, priceText(amountCents))
                        } else {
                            stringResource(R.string.donations_donate_generic)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryProblem(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.donations_history_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.donations_retry)) }
    }
}

@Composable
private fun DonationRow(donation: Donation) {
    val statusColor = when (donation.status) {
        "paid" -> MaterialTheme.colorScheme.primary
        "failed" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val statusLabel = when (donation.status) {
        "paid" -> stringResource(R.string.donations_status_paid)
        "failed" -> stringResource(R.string.donations_status_failed)
        "pending" -> stringResource(R.string.donations_status_pending)
        else -> donation.status
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    priceText(donation.amountCents, donation.currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                donation.createdAt?.let { millis ->
                    Text(
                        SimpleDateFormat("d MMM yyyy", currentLocale()).format(Date(millis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }
            }
            Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.12f)) {
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private const val DEFAULT_AMOUNT_TEXT = "5"
private const val MAX_AMOUNT_INPUT = 7
private val PRESET_EUROS = listOf(2, 5, 10)

/**
 * Reads the amount field as euros (comma or dot) and converts it to cents within
 * the backend limits (1 € to 500 €; null when it is empty, invalid or out of range).
 */
internal fun parseDonationCents(text: String): Int? {
    val normalized = text.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val value = normalized.toDoubleOrNull() ?: return null
    if (!value.isFinite() || value < 1.0 || value > 500.0) return null
    val cents = (value * 100).roundToInt()
    return cents.takeIf { it in DonationsViewModel.MIN_CENTS..DonationsViewModel.MAX_CENTS }
}

/** Stripe result to the app's own type, so the ViewModel does not depend on Stripe. */
private fun PaymentSheetResult.toDonationOutcome(): PaymentOutcome = when (this) {
    is PaymentSheetResult.Completed -> PaymentOutcome.Completed
    is PaymentSheetResult.Canceled -> PaymentOutcome.Canceled
    is PaymentSheetResult.Failed -> PaymentOutcome.Failed(error.message)
}

/** Same palette in both Stripe modes so the sheet matches the app's chosen theme. */
private fun donationsPaymentAppearance(dark: Boolean): PaymentSheet.Appearance {
    val colors = if (dark) PaymentSheet.Colors.defaultDark else PaymentSheet.Colors.defaultLight
    return PaymentSheet.Appearance(colorsLight = colors, colorsDark = colors)
}
