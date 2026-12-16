package com.hodowo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.ui.theme.Rating
import com.hodowo.ui.theme.Success

/**
 * A sample of the app (#224, #225): the colours that carry meaning (brand, error,
 * confirmation, rating stars), a photo-like gradient, text, a link, an error, a
 * confirmation and a button. Used to preview the colour tint and the colour filters.
 * The button does nothing: it is only there to be looked at.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColourSampleCard(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Swatch(MaterialTheme.colorScheme.primary, stringResource(R.string.colour_sample_brand))
                Swatch(MaterialTheme.colorScheme.error, stringResource(R.string.colour_sample_error))
                Swatch(Success, stringResource(R.string.colour_sample_ok))
                Swatch(Rating, stringResource(R.string.colour_sample_rating))
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1976D2), Color(0xFF2E7D32), Color(0xFFE65100))),
                        RoundedCornerShape(8.dp)
                    )
            )
            Text(stringResource(R.string.settings_tint_preview_heading), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_tint_preview_body), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.settings_tint_preview_secondary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.settings_tint_preview_link),
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                color = MaterialTheme.colorScheme.primary
            )
            StatusLine(Icons.Default.Error, MaterialTheme.colorScheme.error, stringResource(R.string.settings_tint_preview_error))
            StatusLine(Icons.Default.CheckCircle, Success, stringResource(R.string.settings_tint_preview_success))
            Button(onClick = {}) { Text(stringResource(R.string.settings_tint_preview_button)) }
        }
    }
}

/** A colour of the app with the name of what it means. */
@Composable
private fun Swatch(colour: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(16.dp)
                .background(colour, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun StatusLine(icon: ImageVector, colour: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = colour, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colour)
    }
}
