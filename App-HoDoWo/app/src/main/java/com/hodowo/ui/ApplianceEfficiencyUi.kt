package com.hodowo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.ApplianceEfficiency
import com.hodowo.data.DEFAULT_PRICE_PER_KWH
import com.hodowo.data.formatPriceInput
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.viewmodel.EfficiencyResult

/**
 * Compact line on an appliance card (#22): energy class badge, yearly kWh and
 * the estimated yearly cost. "No data" is said in words instead of inventing
 * numbers, and the class badge is not the only cue (the label says "Energy class").
 */
@Composable
fun EfficiencyCardLine(
    efficiency: EfficiencyResult?,
    pricePerKwh: Double = DEFAULT_PRICE_PER_KWH,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (efficiency) {
        null, EfficiencyResult.Loading -> Unit
        is EfficiencyResult.Failed -> Text(
            stringResource(R.string.efficiency_card_unavailable),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = modifier
        )
        is EfficiencyResult.Loaded -> {
            val data = efficiency.efficiency
            if (!data.found) {
                Text(
                    stringResource(R.string.efficiency_card_no_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                    modifier = modifier
                )
            } else {
                Row(
                    modifier = modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnergyClassBadge(data.energyClass)
                    val kwh = data.annualKwh?.let { value ->
                        val digits = if (value % 1.0 == 0.0) 0 else 1
                        decimalText(value, digits)
                    }
                    val cost = data.annualKwh?.let { euroText(it * pricePerKwh) }
                    if (kwh != null && cost != null) {
                        Text(
                            stringResource(R.string.efficiency_card_summary, kwh, cost),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            stringResource(R.string.efficiency_class_label) + ": " + (data.energyClass ?: "—"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** Energy class letter with the class wording for screen readers and a theme-safe tint. */
@Composable
fun EnergyClassBadge(energyClass: String?, modifier: Modifier = Modifier) {
    val color = when (energyClass?.trim()?.firstOrNull()?.uppercaseChar()) {
        'A' -> MaterialTheme.colorScheme.primary
        'B', 'C' -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val description = stringResource(R.string.efficiency_energy_class, energyClass ?: "—")
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        modifier = modifier.clearAndSetSemantics { contentDescription = description }
    ) {
        Text(
            text = energyClass ?: "—",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/**
 * Details of one model: label numbers, best class in the category, a configurable
 * price per kWh that updates the yearly cost, a link to better models and clear
 * loading, "no data" and error states.
 */
@Composable
fun ApplianceEfficiencyDialog(
    applianceTitle: String,
    result: EfficiencyResult?,
    pricePerKwh: Double,
    onPriceChanged: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenBetterModels: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val closeLabel = stringResource(R.string.efficiency_close)
    val loaded = (result as? EfficiencyResult.Loaded)?.efficiency
    val canOpenBetter = loaded?.let { data ->
        data.found && data.category != null && data.bestClass != null &&
            !data.bestClass.equals(data.energyClass, ignoreCase = true)
    } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.windowColourVisionFilter(),
        title = {
            Text(
                stringResource(R.string.efficiency_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    applianceTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                when (result) {
                    null, EfficiencyResult.Loading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.efficiency_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                    is EfficiencyResult.Failed -> {
                        Text(
                            stringResource(R.string.efficiency_error_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            result.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                    }
                    is EfficiencyResult.Loaded -> EfficiencyDetails(
                        data = result.efficiency,
                        pricePerKwh = pricePerKwh,
                        onPriceChanged = onPriceChanged
                    )
                }
            }
        },
        confirmButton = {
            when {
                result is EfficiencyResult.Failed -> TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.efficiency_retry))
                }
                canOpenBetter && loaded?.category != null -> Button(
                    onClick = { onOpenBetterModels(loaded.category) }
                ) { Text(stringResource(R.string.efficiency_see_better)) }
                else -> TextButton(onClick = onDismiss) { Text(closeLabel) }
            }
        },
        dismissButton = if (canOpenBetter || result is EfficiencyResult.Failed) {
            {
                if (result is EfficiencyResult.Failed || canOpenBetter) {
                    TextButton(onClick = onDismiss) { Text(closeLabel) }
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun EfficiencyDetails(
    data: ApplianceEfficiency,
    pricePerKwh: Double,
    onPriceChanged: (String) -> Unit
) {
    if (!data.found) {
        Text(
            stringResource(R.string.efficiency_no_data_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.efficiency_no_data_body),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant
        )
        return
    }

    val locale = currentLocale()
    var priceInput by rememberSaveable { mutableStateOf(formatPriceInput(pricePerKwh, locale)) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        EnergyClassBadge(data.energyClass)
        Text(
            stringResource(R.string.efficiency_class_label),
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant
        )
    }
    data.annualKwh?.let { value ->
        val digits = if (value % 1.0 == 0.0) 0 else 1
        Text(stringResource(R.string.efficiency_annual_kwh, decimalText(value, digits)))
    }
    data.waterL?.let { Text(stringResource(R.string.efficiency_water, decimalText(it, 0))) }
    data.noiseDb?.let { Text(stringResource(R.string.efficiency_noise, decimalText(it, 0))) }

    OutlinedTextField(
        value = priceInput,
        onValueChange = { input ->
            if (input.length <= 6 && input.all { it.isDigit() || it == '.' || it == ',' }) {
                priceInput = input
                onPriceChanged(input)
            }
        },
        label = { Text(stringResource(R.string.efficiency_price_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
    data.annualKwh?.let { kwh ->
        Text(
            stringResource(R.string.efficiency_yearly_cost, euroText(kwh * pricePerKwh)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
    data.bestClass?.let { best ->
        val text = if (best.equals(data.energyClass, ignoreCase = true)) {
            stringResource(R.string.efficiency_already_best)
        } else {
            stringResource(R.string.efficiency_best_class, best)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
    }
}
