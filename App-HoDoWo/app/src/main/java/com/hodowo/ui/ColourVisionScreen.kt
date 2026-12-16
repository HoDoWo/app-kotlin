package com.hodowo.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.ColourVisionMode
import com.hodowo.ui.accessibility.PauseColourVisionFilter
import com.hodowo.ui.accessibility.colourVisionColorFilter
import com.hodowo.ui.accessibility.colourVisionFilter

/** Side by side needs this much width per sample at 100 % text; larger text needs more. */
private val SAMPLE_MIN_WIDTH = 160.dp
private val SCREEN_PADDING = 16.dp

/**
 * Colour filters (#225): every filter can be tried on a sample of the app before it is
 * applied. The app-wide filter is paused on this screen, so "Without filter" is really
 * unfiltered and "With filter" shows only the filter being tried. With the compare
 * switch off, only the filtered sample is shown, full width.
 *
 * Nothing is stored until [onApply]. The colour tint uses the stored tint colour and
 * intensity ([tint], [tintStrength]); they are chosen on the next screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColourVisionScreen(
    storedMode: ColourVisionMode,
    tint: Int,
    tintStrength: Float,
    onApply: (ColourVisionMode) -> Unit,
    onBack: () -> Unit
) {
    PauseColourVisionFilter()
    var candidate by rememberSaveable { mutableStateOf(storedMode) }
    var compare by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_colour_filter)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(SCREEN_PADDING)
        ) {
            Text(
                stringResource(R.string.colour_preview_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ModeList(selected = candidate, onSelect = { candidate = it })

            SectionTitle(stringResource(R.string.settings_tint_preview_title))
            CompareRow(checked = compare, onChange = { compare = it })
            Preview(mode = candidate, tint = tint, tintStrength = tintStrength, compare = compare)

            Button(
                onClick = { onApply(candidate) },
                enabled = candidate != storedMode,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(
                        when {
                            candidate == storedMode -> R.string.colour_preview_in_use
                            candidate == ColourVisionMode.NONE -> R.string.colour_preview_turn_off
                            else -> R.string.colour_preview_apply
                        }
                    )
                )
            }
            Text(
                stringResource(R.string.settings_colour_filter_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ComfortAidNote(
                onOpenColourCorrection = { context.openColourCorrectionSettings() },
                onOpenAccessibility = { context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
            )
        }
    }
}

@Composable
private fun ModeList(selected: ColourVisionMode, onSelect: (ColourVisionMode) -> Unit) {
    Column(Modifier.selectableGroup()) {
        ColourVisionMode.entries.forEach { mode ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = mode == selected, role = Role.RadioButton, onClick = { onSelect(mode) })
            ) {
                RadioButton(selected = mode == selected, onClick = null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text(stringResource(mode.label()), style = MaterialTheme.typography.bodyLarge)
                    mode.summary()?.let {
                        Text(
                            stringResource(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val state = stringResource(if (checked) R.string.settings_on else R.string.settings_off)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .semantics { stateDescription = state }
    ) {
        Text(stringResource(R.string.colour_preview_compare), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(SCREEN_PADDING))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/**
 * The sample without and with the filter. Side by side when both fit at the current
 * text size, one above the other otherwise (large text, narrow phones).
 */
@Composable
private fun Preview(mode: ColourVisionMode, tint: Int, tintStrength: Float, compare: Boolean) {
    val filter = remember(mode, tint, tintStrength) { colourVisionColorFilter(mode, tint, tintStrength) }
    val withLabel = stringResource(R.string.colour_preview_with, stringResource(mode.label()))
    val withoutLabel = stringResource(R.string.colour_preview_without)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sideBySide = maxWidth >= (SAMPLE_MIN_WIDTH * 2 + 12.dp) * fontScale
        when {
            !compare -> LabelledSample(withLabel, Modifier.colourVisionFilter(filter))
            sideBySide -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LabelledSample(withoutLabel, Modifier, Modifier.weight(1f))
                LabelledSample(withLabel, Modifier.colourVisionFilter(filter), Modifier.weight(1f))
            }
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabelledSample(withoutLabel, Modifier)
                LabelledSample(withLabel, Modifier.colourVisionFilter(filter))
            }
        }
    }
}

/**
 * A titled sample. For TalkBack it is one item that says what it shows: its colours
 * cannot be read out, and its button does nothing.
 */
@Composable
private fun LabelledSample(label: String, sampleModifier: Modifier, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.colour_preview_sample_description, label)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = description }
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        ColourSampleCard(sampleModifier)
    }
}

/** Filters are a comfort aid; the phone's own colour correction works everywhere. */
@Composable
private fun ComfortAidNote(onOpenColourCorrection: () -> Unit, onOpenAccessibility: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(SCREEN_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.colour_preview_aid_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(stringResource(R.string.colour_preview_aid_body), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onOpenColourCorrection, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.colour_preview_open_correction))
            }
            OutlinedButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.colour_preview_open_accessibility))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

/**
 * Android's Colour correction page. Its action is not public API and some phones do not
 * have it: then the Accessibility settings, where it is listed, open instead.
 */
private const val ACTION_COLOUR_CORRECTION = "android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS"

internal fun Context.openColourCorrectionSettings() {
    if (!openSystemSettings(ACTION_COLOUR_CORRECTION)) openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}

/** Opens a page of the system settings; false when this phone has none for [action]. */
internal fun Context.openSystemSettings(action: String): Boolean =
    try {
        startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
