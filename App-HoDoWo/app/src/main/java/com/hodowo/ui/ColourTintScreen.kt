package com.hodowo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.ui.accessibility.TintSafety
import com.hodowo.ui.theme.Success
import kotlin.math.roundToInt

/**
 * Colour tint (#224): a warm, cool or rose preset or a custom hue, and an intensity
 * from 0 % up to the strongest that keeps every text in the app WCAG AA
 * ([TintSafety.maxStrength]). The whole app, this screen included, is the preview:
 * dragging a slider shows the tint at once ([onPreview]); it is stored when the finger
 * lifts or a preset is chosen ([onChosen]). [onTurnOff] goes back to no filter.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ColourTintScreen(
    storedTint: Int,
    storedStrength: Float,
    onPreview: (tint: Int, strength: Float) -> Unit,
    onChosen: (tint: Int, strength: Float) -> Unit,
    onTurnOff: () -> Unit,
    onBack: () -> Unit
) {
    var tint by rememberSaveable { mutableIntStateOf(storedTint) }
    var strength by rememberSaveable { mutableFloatStateOf(storedStrength) }
    // A custom hue stays selected while its slider is moved, even across a preset's hue.
    var custom by rememberSaveable { mutableStateOf(TintSafety.presetOf(storedTint) == null) }
    // Kept apart from the colour, so 8-bit rounding of the colour never moves the slider.
    var hue by rememberSaveable { mutableFloatStateOf(TintSafety.hueOf(storedTint)) }
    LaunchedEffect(storedTint, storedStrength) {
        tint = storedTint
        strength = storedStrength
    }
    val maxStrength = remember(tint) { TintSafety.maxStrength(tint) }
    val shownStrength = strength.coerceIn(0f, maxStrength)
    val choose: (Int, Float) -> Unit = { newTint, newStrength ->
        tint = newTint
        strength = newStrength.coerceIn(0f, TintSafety.maxStrength(newTint))
        onChosen(tint, strength)
    }
    val percent = stringResource(R.string.settings_tint_percent, (shownStrength * 100).roundToInt())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_colour_filter_tint)) },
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
            SectionTitle(stringResource(R.string.settings_tint_colour))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TintSafety.Preset.entries.forEach { preset ->
                    FilterChip(
                        selected = !custom && tint == preset.argb,
                        onClick = {
                            custom = false
                            choose(preset.argb, strength)
                        },
                        label = { Text(stringResource(preset.label())) },
                        leadingIcon = { Swatch(Color(preset.argb)) }
                    )
                }
                FilterChip(
                    selected = custom,
                    onClick = {
                        custom = true
                        choose(TintSafety.customTint(hue), strength)
                    },
                    label = { Text(stringResource(R.string.settings_tint_custom)) },
                    leadingIcon = { Swatch(Color(TintSafety.customTint(hue))) }
                )
            }
            if (custom) {
                HueSlider(
                    hue = hue,
                    onHueChange = { newHue ->
                        hue = newHue
                        tint = TintSafety.customTint(newHue)
                        onPreview(tint, strength.coerceIn(0f, TintSafety.maxStrength(tint)))
                    },
                    onHueChosen = { choose(tint, strength) }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.settings_tint_intensity), Modifier.weight(1f))
                Text(percent, style = MaterialTheme.typography.titleMedium)
            }
            val intensityLabel = stringResource(R.string.settings_tint_intensity)
            Slider(
                value = shownStrength,
                onValueChange = {
                    strength = (it * 100).roundToInt() / 100f
                    onPreview(tint, strength)
                },
                onValueChangeFinished = { choose(tint, strength) },
                valueRange = 0f..maxStrength,
                enabled = maxStrength > 0f,
                modifier = Modifier.semantics {
                    contentDescription = intensityLabel
                    stateDescription = percent
                }
            )
            if (maxStrength < 1f) {
                CapNote(
                    maxPercent = (maxStrength * 100).roundToInt(),
                    atCap = shownStrength >= maxStrength
                )
            }

            SectionTitle(stringResource(R.string.settings_tint_preview_title))
            TintPreview()
            Text(
                stringResource(R.string.settings_tint_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onTurnOff, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_tint_turn_off))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

/** The colour of a preset: decorative, the chip's label names it. */
@Composable
private fun Swatch(colour: Color) {
    Box(
        Modifier
            .size(18.dp)
            .background(colour, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}

/** A hue from 0° to 360° over a rainbow of the custom tints it gives. */
@Composable
private fun HueSlider(hue: Float, onHueChange: (Float) -> Unit, onHueChosen: () -> Unit) {
    val rainbow = remember {
        Brush.horizontalGradient((0..360 step 30).map { Color(TintSafety.customTint(it.toFloat())) })
    }
    val label = stringResource(R.string.settings_tint_hue)
    val state = stringResource(R.string.settings_tint_hue_value, hue.roundToInt())
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(12.dp)
                .background(rainbow, RoundedCornerShape(6.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
        )
        Slider(
            value = hue,
            onValueChange = { onHueChange((it / 5f).roundToInt() * 5f) },
            onValueChangeFinished = onHueChosen,
            valueRange = 0f..360f,
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = state
            }
        )
    }
}

/** Why the slider stops before 100 %; at the limit it also says so. */
@Composable
private fun CapNote(maxPercent: Int, atCap: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                stringResource(R.string.settings_tint_capped, maxPercent),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (atCap) {
                Text(
                    stringResource(R.string.settings_tint_at_cap),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** A sample of the app: text, a link, an error, a confirmation, a photo-like gradient and a button. */
@Composable
private fun TintPreview() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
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

@Composable
private fun StatusLine(icon: ImageVector, colour: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = colour, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colour)
    }
}

private fun TintSafety.Preset.label(): Int = when (this) {
    TintSafety.Preset.AMBER -> R.string.settings_tint_amber
    TintSafety.Preset.BLUE -> R.string.settings_tint_blue
    TintSafety.Preset.ROSE -> R.string.settings_tint_rose
}
