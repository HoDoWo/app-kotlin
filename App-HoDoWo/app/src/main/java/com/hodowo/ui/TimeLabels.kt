package com.hodowo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.hodowo.R
import com.hodowo.viewmodel.RelativeTime
import com.hodowo.viewmodel.relativeTime
import java.text.SimpleDateFormat
import java.util.Date

/**
 * "Just now", "5 min ago", "2h ago", "Yesterday", "3 days ago" or the date, in the
 * app language (#231). Null when the time is unknown.
 */
@Composable
fun relativeTimeText(createdAtMillis: Long?, nowMillis: Long): String? =
    relativeTime(createdAtMillis, nowMillis)?.let { relativeTimeText(it) }

@Composable
fun relativeTimeText(time: RelativeTime): String = when (time) {
    RelativeTime.JustNow -> stringResource(R.string.time_just_now)
    is RelativeTime.Minutes -> pluralStringResource(R.plurals.time_minutes_ago, time.count, time.count)
    is RelativeTime.Hours -> pluralStringResource(R.plurals.time_hours_ago, time.count, time.count)
    RelativeTime.Yesterday -> stringResource(R.string.time_yesterday)
    is RelativeTime.Days -> pluralStringResource(R.plurals.time_days_ago, time.count, time.count)
    is RelativeTime.OnDate -> SimpleDateFormat("d MMM", currentLocale()).format(Date(time.millis))
}

/**
 * When a listing was posted ("2 days ago") in the app language (#236); [fallback] (the
 * backend's English "2d ago") only when the time is unknown.
 */
@Composable
fun postedText(createdAt: Long?, fallback: String): String =
    relativeTimeText(createdAt, System.currentTimeMillis()) ?: fallback
