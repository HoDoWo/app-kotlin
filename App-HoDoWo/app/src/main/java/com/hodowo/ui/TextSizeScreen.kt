package com.hodowo.ui

import com.hodowo.ui.components.selectedChipIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.appFontScale
import com.hodowo.viewmodel.DEFAULT_TEXT_SCALE
import com.hodowo.viewmodel.MAX_TEXT_SCALE
import com.hodowo.viewmodel.MIN_TEXT_SCALE
import com.hodowo.viewmodel.TEXT_SCALE_SLIDER_STEPS
import com.hodowo.viewmodel.TextSizeOption
import com.hodowo.viewmodel.snapTextScale
import com.hodowo.viewmodel.textSizePercent
import androidx.compose.ui.semantics.heading

/**
 * Text size (#216): a slider from 85 % to 200 % in 5 % steps, quick presets, a live
 * preview and Reset. The preview follows the slider at once; the whole app changes
 * when the finger lifts (or a preset / Reset is chosen), so the screen does not jump
 * under the finger. The size multiplies the phone's own text size (#212).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TextSizeScreen(storedScale: Float, onScaleChosen: (Float) -> Unit, onBack: () -> Unit) {
    var scale by rememberSaveable { mutableFloatStateOf(snapTextScale(storedScale)) }
    // A change made elsewhere (e.g. Reset in Settings) moves the slider too.
    LaunchedEffect(storedScale) { scale = snapTextScale(storedScale) }
    val choose: (Float) -> Unit = { chosen ->
        scale = snapTextScale(chosen)
        onScaleChosen(scale)
    }
    val percent = stringResource(R.string.settings_text_size_custom, textSizePercent(scale))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_text_size)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = percent,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { choose(DEFAULT_TEXT_SCALE) },
                    enabled = scale != DEFAULT_TEXT_SCALE
                ) {
                    Text(stringResource(R.string.settings_text_size_reset))
                }
            }

            val sliderLabel = stringResource(R.string.settings_text_size)
            Slider(
                value = scale,
                onValueChange = { scale = snapTextScale(it) },
                onValueChangeFinished = { onScaleChosen(scale) },
                valueRange = MIN_TEXT_SCALE..MAX_TEXT_SCALE,
                steps = TEXT_SCALE_SLIDER_STEPS,
                modifier = Modifier.semantics {
                    contentDescription = sliderLabel
                    stateDescription = percent
                }
            )

            Text(
                stringResource(R.string.settings_text_size_presets),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextSizeOption.entries.forEach { option ->
                    FilterChip(
                        selected = scale == option.scale,
                        onClick = { choose(option.scale) },
                        label = { Text(stringResource(option.label())) },
                        leadingIcon = selectedChipIcon(scale == option.scale)
                    )
                }
            }

            Text(
                stringResource(R.string.settings_text_size_preview_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )
            TextSizePreview(scale)

            Text(
                stringResource(R.string.settings_text_size_system_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A sample of the app at [scale]: body text, a button and a form field. */
@Composable
private fun TextSizePreview(scale: Float) {
    // The app around this card is already scaled by the stored size: the preview starts
    // again from the phone's size, so the two are never multiplied together.
    val systemScale = LocalConfiguration.current.fontScale
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, appFontScale(systemScale, scale))) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(stringResource(R.string.settings_text_size_preview), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = {}) { Text(stringResource(R.string.settings_text_size_preview_button)) }
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.settings_text_size_preview_field)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
