package com.hodowo.ui

import com.hodowo.ui.components.FieldMessage
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.formatIban
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.PayoutsUiState
import com.hodowo.viewmodel.PayoutsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.ui.text.input.ImeAction

/** Where the seller is paid (IBAN checked with mod-97) and the money of their sales (test mode). */
@Composable
fun PayoutsScreen(viewModel: PayoutsViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val saved = stringResource(R.string.payouts_saved)
    val withdrawn = stringResource(R.string.payouts_withdrawn)
    val failed = stringResource(R.string.payouts_failed)
    val nameChanged = stringResource(R.string.payouts_error_name_changed)

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            val text = when (it) {
                PayoutsViewModel.MESSAGE_SAVED -> saved
                PayoutsViewModel.MESSAGE_WITHDRAWN -> withdrawn
                PayoutsViewModel.MESSAGE_NAME_CHANGED -> nameChanged
                else -> failed
            }
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = stringResource(R.string.payouts_section),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                    }
                }
            )
        }
    ) { padding ->
        AdaptiveContent(modifier = Modifier.fillMaxSize().padding(padding), maxWidth = 700.dp) {
            if (state.isLoading && state.balance.method == null && !state.editing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                return@AdaptiveContent
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.loadFailed) {
                    Text(
                        stringResource(R.string.payouts_load_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    TextButton(onClick = viewModel::load) { Text(stringResource(R.string.common_retry)) }
                }
                BalanceCard(state, onWithdraw = viewModel::withdraw)
                BankCard(state, viewModel)
                if (state.balance.payouts.isNotEmpty()) History(state)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.payouts_test_note), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(state: PayoutsUiState, onWithdraw: () -> Unit) {
    val balance = state.balance
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.payouts_available), style = MaterialTheme.typography.labelLarge, color = OnSurfaceVariant)
            Text(
                priceText(balance.availableCents, CURRENCY),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Primary
            )
            Row {
                Text(
                    stringResource(R.string.payouts_pending, priceText(balance.pendingCents, CURRENCY)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(stringResource(R.string.payouts_pending_hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            Button(
                onClick = onWithdraw,
                enabled = state.canWithdraw,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                val withdrawLabel = stringResource(R.string.payouts_withdraw, priceText(balance.availableCents, CURRENCY))
                if (state.isWithdrawing) {
                    // Keeps the button named while the spinner replaces its text.
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp).semantics { contentDescription = withdrawLabel }
                    )
                } else {
                    Text(withdrawLabel)
                }
            }
            when {
                balance.method == null -> Text(
                    stringResource(R.string.payouts_add_iban_first),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                balance.availableCents < balance.minWithdrawalCents -> Text(
                    stringResource(R.string.payouts_min, priceText(balance.minWithdrawalCents, CURRENCY)),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BankCard(state: PayoutsUiState, viewModel: PayoutsViewModel) {
    val method = state.balance.method
    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceContainerLowest, shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.payouts_method_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (method != null && !state.editing) {
                Text(method.holder, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(method.ibanMasked, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.payouts_verified), style = MaterialTheme.typography.labelMedium, color = Primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::edit) { Text(stringResource(R.string.payouts_change)) }
                    TextButton(onClick = viewModel::removeMethod) { Text(stringResource(R.string.payouts_remove)) }
                }
            } else {
                val holderError = state.holderError?.let { reason -> holderErrorText(reason, state.suggestedHolder) }
                val ibanError = state.ibanError?.let { stringResource(ibanErrorRes(it)) }
                OutlinedTextField(
                    value = state.holder,
                    onValueChange = viewModel::onHolderChange,
                    label = { Text(stringResource(R.string.payouts_holder)) },
                    singleLine = true,
                    isError = state.holderError != null,
                    supportingText = {
                        FieldMessage(
                            text = holderError ?: stringResource(R.string.payouts_holder_hint),
                            isError = holderError != null
                        )
                    },
                    // Next goes on to the IBAN, in the order shown (#227).
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().semantics { holderError?.let { error(it) } }
                )
                state.suggestedHolder?.let { suggestion ->
                    TextButton(onClick = viewModel::useSuggestedHolder, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.payouts_use_account_name, suggestion))
                    }
                }
                OutlinedTextField(
                    value = formatIban(state.iban),
                    onValueChange = viewModel::onIbanChange,
                    label = { Text(stringResource(R.string.payouts_iban)) },
                    placeholder = { Text(stringResource(R.string.payouts_iban_placeholder)) },
                    singleLine = true,
                    isError = state.ibanError != null,
                    supportingText = if (ibanError != null) {
                        { FieldMessage(ibanError, isError = true) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth().semantics { ibanError?.let { error(it) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::save,
                        enabled = !state.isSaving && state.holder.isNotBlank() && state.iban.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.payouts_save))
                    }
                    if (method != null) {
                        TextButton(onClick = viewModel::cancelEdit) { Text(stringResource(R.string.common_cancel)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun History(state: PayoutsUiState) {
    val format = SimpleDateFormat("d MMM yyyy, HH:mm", currentLocale())
    Column(
        Modifier.fillMaxWidth().background(SurfaceContainerLow, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.payouts_history),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() }
        )
        state.balance.payouts.forEach { payout ->
            Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.payouts_to_iban, payout.ibanLast4), style = MaterialTheme.typography.bodyMedium)
                    Text(format.format(Date(payout.createdAt)), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
                Text(priceText(payout.amountCents, CURRENCY), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider()
        }
    }
}

/** Why the holder was refused: not valid, or not the account's own name (Verification of Payee, test). */
@Composable
private fun holderErrorText(reason: String, suggestion: String?): String = when (reason) {
    "name_mismatch" -> stringResource(R.string.payouts_error_name_mismatch)
    "close_match" -> stringResource(R.string.payouts_error_close_match, suggestion.orEmpty())
    "account_name_missing", "account_name_incomplete" -> stringResource(R.string.payouts_error_name_missing)
    else -> stringResource(R.string.payouts_error_holder)
}

@StringRes
private fun ibanErrorRes(reason: String): Int = when (reason) {
    "country" -> R.string.payouts_error_country
    "length" -> R.string.payouts_error_length
    "checksum" -> R.string.payouts_error_checksum
    else -> R.string.payouts_error_format
}

private const val CURRENCY = "eur"
