package com.hodowo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.LEVEL_CHEAP
import com.hodowo.data.LEVEL_PEAK
import com.hodowo.data.OffPeak
import com.hodowo.ui.theme.Error
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Tertiary
import com.hodowo.ui.theme.Success
import com.hodowo.ui.theme.SurfaceContainerLow
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale
import androidx.compose.ui.semantics.heading

/**
 * Off-peak electricity on Home (#16): how expensive it is now, the next 24 hours as bars,
 * the cheapest hours and when to start the big appliances. Backend docs/off-peak.md.
 */
@Composable
fun OffPeakCard(offPeak: OffPeak, now: Long) {
    val locale = currentLocale()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = levelColour(offPeak.level))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.energy_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                LevelPill(offPeak.level)
            }
            Text(
                stringResource(R.string.energy_band_until, stringResource(bandName(offPeak.band)), timeText(offPeak.until, now, locale)),
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant
            )
            DayBars(offPeak)
            if (offPeak.level == LEVEL_CHEAP) {
                Text(stringResource(R.string.energy_cheap_now), style = MaterialTheme.typography.bodyMedium)
            } else {
                offPeak.nextCheapFrom?.let {
                    Text(
                        stringResource(R.string.energy_next_cheap, timeText(it, now, locale)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            val from = offPeak.cheapestFrom
            val to = offPeak.cheapestTo
            if (from != null && to != null) {
                val price = offPeak.cheapestAvgEurKwh
                Text(
                    if (price != null) {
                        stringResource(R.string.energy_cheapest_price, timeText(from, now, locale), timeText(to, now, locale), kwhPrice(price, locale))
                    } else {
                        stringResource(R.string.energy_cheapest, timeText(from, now, locale), timeText(to, now, locale))
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            TipsLine(offPeak, now, locale)
            Text(
                stringResource(
                    if (offPeak.source == SOURCE_REE) R.string.energy_source_ree else R.string.energy_source_schedule,
                    offPeak.tariff
                ),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun LevelPill(level: String) {
    val colour = levelColour(level)
    Box(
        Modifier
            .background(colour.copy(alpha = PILL_ALPHA), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        // Neutral text on the coloured wash: coloured text on it drops below AA through the
        // colour filters (#228). The bolt and the bars keep the level colour.
        Text(
            stringResource(levelName(level)),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** The next 24 hours: one bar per hour, as high as the price (or the band), coloured by level. */
@Composable
private fun DayBars(offPeak: OffPeak) {
    val hours: List<Pair<Float, String>> = if (offPeak.prices.isNotEmpty()) {
        val max = offPeak.prices.maxOf { it.eurKwh }.takeIf { it > 0 } ?: 1.0
        offPeak.prices.map { (it.eurKwh / max).toFloat() to it.level }
    } else {
        offPeak.schedule.flatMap { segment ->
            val count = ((segment.to - segment.from) / HOUR_MS).toInt().coerceAtLeast(1)
            List(count) { (BAND_HEIGHT[segment.level] ?: BAND_HEIGHT.getValue("mid")) to segment.level }
        }.take(HOURS)
    }
    val description = stringResource(R.string.energy_chart)
    Row(
        modifier = Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        hours.forEach { (height, level) ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(height.coerceIn(MIN_BAR, 1f))
                    .background(levelColour(level), RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
            )
        }
    }
}

@Composable
private fun TipsLine(offPeak: OffPeak, now: Long, locale: Locale) {
    val tips = offPeak.tips
    if (tips.isEmpty()) return
    val names = tips.map { stringResource(applianceName(it.appliance)) }
        .joinToString(", ")
        .replaceFirstChar { it.titlecase(locale) }
    val start = tips.first().startAt
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(Success, RoundedCornerShape(50)))
        Spacer(Modifier.width(8.dp))
        Text(
            if (start <= now + NOW_SLACK_MS) stringResource(R.string.energy_start_now, names)
            else stringResource(R.string.energy_start_at, names, timeText(start, now, locale)),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun levelColour(level: String): Color = when (level) {
    LEVEL_CHEAP -> Success
    LEVEL_PEAK -> Error
    else -> Tertiary
}

@StringRes
private fun levelName(level: String): Int = when (level) {
    LEVEL_CHEAP -> R.string.energy_level_cheap
    LEVEL_PEAK -> R.string.energy_level_peak
    else -> R.string.energy_level_mid
}

@StringRes
private fun bandName(band: String): Int = when (band) {
    "valle" -> R.string.energy_band_valle
    "punta" -> R.string.energy_band_punta
    "F1" -> R.string.energy_band_f1
    "F2" -> R.string.energy_band_f2
    "F3" -> R.string.energy_band_f3
    else -> R.string.energy_band_llano
}

@StringRes
private fun applianceName(appliance: String): Int = when (appliance) {
    "dishwasher" -> R.string.energy_dishwasher
    "dryer" -> R.string.energy_dryer
    "oven" -> R.string.energy_oven
    else -> R.string.energy_washer
}

/** "14:00", or "tomorrow 00:00" when it is not today. */
@Composable
private fun timeText(at: Long, now: Long, locale: Locale): String {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(Date(at))
    return if (sameDay(at, now)) time else stringResource(R.string.energy_tomorrow, time)
}

private fun sameDay(a: Long, b: Long): Boolean {
    val first = Calendar.getInstance().apply { timeInMillis = a }
    val second = Calendar.getInstance().apply { timeInMillis = b }
    return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
        first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
}

/** "0,061 €" in Spanish, "€0.061" in English: prices per kWh need three decimals. */
internal fun kwhPrice(value: Double, locale: Locale): String =
    NumberFormat.getCurrencyInstance(locale).apply {
        currency = Currency.getInstance("EUR")
        minimumFractionDigits = 3
        maximumFractionDigits = 3
    }.format(value)

private const val SOURCE_REE = "ree"
private const val HOURS = 24
private const val HOUR_MS = 3_600_000L
private const val NOW_SLACK_MS = 60_000L
private const val MIN_BAR = 0.12f
private const val PILL_ALPHA = 0.15f
private val BAND_HEIGHT = mapOf(LEVEL_CHEAP to 0.35f, "mid" to 0.65f, LEVEL_PEAK to 1f)
