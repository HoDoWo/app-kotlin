package com.hodowo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.AiQuota
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil

/** Whole seconds until [untilMillis], rounded up so a window never shows 0 too early. */
internal fun secondsUntil(untilMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Long =
    if (untilMillis == null) 0L
    else ceil((untilMillis - nowMillis).toDouble() / 1000.0).toLong().coerceAtLeast(0L)

/** `m:ss`, the same in English and Italian. */
internal fun formatCountdown(seconds: Long): String =
    String.format(Locale.ROOT, "%d:%02d", seconds.coerceAtLeast(0L) / 60, seconds.coerceAtLeast(0L) % 60)

/**
 * Re-composes once a second while a quota window is running. Zero means the
 * window is over (or there is no window), so screens can clear the notice.
 */
@Composable
internal fun rememberSecondsLeft(untilMillis: Long?): Long {
    var left by remember(untilMillis) { mutableLongStateOf(secondsUntil(untilMillis)) }
    LaunchedEffect(untilMillis) {
        if (untilMillis == null) return@LaunchedEffect
        while (secondsUntil(untilMillis) > 0) {
            delay(1000L)
            left = secondsUntil(untilMillis)
        }
        left = 0L
    }
    return left
}

/** Small chip with the remaining allowance and the reset countdown of one scope. */
@Composable
internal fun AiQuotaChip(
    quota: AiQuota?,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier
) {
    if (quota == null) return
    val seconds = rememberSecondsLeft(quota.resetAtMillis)
    Text(
        text = stringResource(labelRes, quota.remaining.coerceAtLeast(0), quota.limit, formatCountdown(seconds)),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
    if (quota.activeUsers > AI_BUSY_USERS) {
        Text(
            text = stringResource(R.string.ai_quota_busy),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

/** Above two active users the backend starts lowering the per-user limit. */
private const val AI_BUSY_USERS = 2
