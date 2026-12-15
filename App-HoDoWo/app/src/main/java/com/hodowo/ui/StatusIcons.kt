package com.hodowo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hodowo.data.OrderStatus
import com.hodowo.viewmodel.ListingStatus

/*
 * One icon per status (#229), shown next to its name in the status pills. The pills are
 * also coloured (green paid, amber pending, red failed…), but with a colour-vision
 * deficiency or in grayscale those colours can look alike: the icon and the text stay.
 */

/** The icon of an order status: paid, processing, failed, cancelled or unknown. */
internal fun OrderStatus.icon(): ImageVector = when (this) {
    OrderStatus.PAID -> Icons.Filled.CheckCircle
    OrderStatus.PENDING -> Icons.Filled.HourglassTop
    OrderStatus.FAILED -> Icons.Filled.ErrorOutline
    OrderStatus.CANCELLED -> Icons.Filled.Block
    OrderStatus.UNKNOWN -> Icons.AutoMirrored.Filled.HelpOutline
}

/** The icon of a listing status: on sale or sold. */
internal fun ListingStatus.icon(): ImageVector = when (this) {
    ListingStatus.ACTIVE -> Icons.Filled.Sell
    ListingStatus.SOLD -> Icons.Filled.TaskAlt
}

/**
 * A small status pill: the status icon, then its name, on a pale background. The icon is
 * decorative for TalkBack (the name is read).
 */
@Composable
internal fun StatusPill(text: String, icon: ImageVector, contentColor: Color, containerColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(containerColor, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(12.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = contentColor)
    }
}
