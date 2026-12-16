package com.hodowo.ui

import androidx.compose.foundation.border
import com.hodowo.ui.components.FieldMessage
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.hodowo.ui.components.AppModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hodowo.R
import com.hodowo.data.PickupPoint
import com.hodowo.data.SERVICE_HOME
import com.hodowo.data.SERVICE_LOCKER
import com.hodowo.data.SERVICE_PICKUP_POINT
import com.hodowo.data.Shipment
import com.hodowo.data.TRACKING_DELIVERED
import com.hodowo.data.TRACKING_DROPPED_OFF
import com.hodowo.data.TRACKING_IN_TRANSIT
import com.hodowo.data.TRACKING_LABEL_CREATED
import com.hodowo.data.TRACKING_OUT_FOR_DELIVERY
import com.hodowo.data.TRACKING_READY_FOR_PICKUP
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainer
import com.hodowo.ui.theme.SurfaceContainerLow
import java.text.SimpleDateFormat
import java.util.Date
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions

// ---------- parcel sizes (Vinted-like shipping, Backend docs/shipping.md) ----------

/** A parcel size of the sell form: what fits, and the limits the carriers accept. */
data class ParcelSize(
    val id: String,
    @StringRes val name: Int,
    @StringRes val examples: Int,
    val maxKg: Int,
    val maxCm: String
)

val PARCEL_SIZES = listOf(
    ParcelSize("small", R.string.ship_size_small, R.string.ship_size_small_examples, 2, "35×25×10"),
    ParcelSize("medium", R.string.ship_size_medium, R.string.ship_size_medium_examples, 5, "40×30×20"),
    ParcelSize("large", R.string.ship_size_large, R.string.ship_size_large_examples, 15, "60×40×40")
)

@Composable
fun parcelSizeName(id: String?): String =
    stringResource((PARCEL_SIZES.firstOrNull { it.id == id } ?: PARCEL_SIZES[1]).name)

/** The parcel size cards of the sell form. */
@Composable
fun ParcelSizePicker(selected: String?, onSelect: (String) -> Unit, showError: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.ship_parcel_size_title),
            style = MaterialTheme.typography.labelLarge,
            color = OnSurface,
            modifier = Modifier.semantics { heading() }
        )
        Text(stringResource(R.string.ship_parcel_size_hint), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
        PARCEL_SIZES.forEach { size ->
            val isSelected = size.id == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) SurfaceContainer else SurfaceContainerLow, RoundedCornerShape(12.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(size.id) })
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = isSelected, onClick = null)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(size.name), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.ship_size_detail, size.maxKg, size.maxCm),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                    Text(stringResource(size.examples), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
            }
        }
        if (showError) {
            FieldMessage(
                stringResource(R.string.ship_size_required),
                isError = true,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

// ---------- carriers ----------

fun serviceIcon(service: String?): ImageVector = when (service) {
    SERVICE_HOME -> Icons.Default.Home
    SERVICE_LOCKER -> Icons.Default.Lock
    SERVICE_PICKUP_POINT -> Icons.Default.Storefront
    else -> Icons.Default.LocalShipping
}

@Composable
fun serviceText(service: String?): String = stringResource(
    when (service) {
        SERVICE_HOME -> R.string.ship_service_home
        SERVICE_LOCKER -> R.string.ship_service_locker
        else -> R.string.ship_service_point
    }
)

// ---------- tracking ----------

@StringRes
private fun trackingStepRes(code: String?): Int = when (code) {
    TRACKING_LABEL_CREATED -> R.string.track_label_created
    TRACKING_DROPPED_OFF -> R.string.track_dropped_off
    TRACKING_IN_TRANSIT -> R.string.track_in_transit
    TRACKING_OUT_FOR_DELIVERY -> R.string.track_out_for_delivery
    TRACKING_READY_FOR_PICKUP -> R.string.track_ready_for_pickup
    TRACKING_DELIVERED -> R.string.track_delivered
    else -> R.string.track_waiting_payment
}

@Composable
fun trackingStatusText(shipment: Shipment): String = stringResource(trackingStepRes(shipment.status))

/** The steps a parcel goes through, so the timeline also shows the ones still to come. */
private fun allSteps(service: String): List<String> = listOf(
    TRACKING_LABEL_CREATED,
    TRACKING_DROPPED_OFF,
    TRACKING_IN_TRANSIT,
    if (service == SERVICE_HOME) TRACKING_OUT_FOR_DELIVERY else TRACKING_READY_FOR_PICKUP,
    TRACKING_DELIVERED
)

/**
 * Carrier, tracking number and the steps of a test shipment. The buyer sees where to collect it;
 * the timeline opens on demand so the order card stays short.
 */
@Composable
fun TrackingSection(shipment: Shipment, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val copied = stringResource(R.string.track_copied)
    var expanded by rememberSaveable(shipment.trackingNumber) { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxWidth().background(SurfaceContainerLow, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            Icon(serviceIcon(shipment.service), contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(trackingStatusText(shipment), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "${shipment.carrierName} · ${serviceText(shipment.service)} · ${parcelSizeName(shipment.parcelSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.track_number), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                Text(shipment.trackingNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = { copyText(context, shipment.trackingNumber, copied) }) {
                Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.track_copy), tint = Primary)
            }
        }
        shipment.point?.let { point ->
            Text(
                stringResource(R.string.track_collect_at, point.name, point.address, point.hours),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
        if (shipment.canShip && shipment.status != null) {
            Text(stringResource(R.string.track_waiting_seller), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
        }
        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(if (expanded) R.string.track_hide else R.string.track_show))
        }
        if (expanded) TrackingTimeline(shipment)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Science, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.track_test), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
        }
    }
}

@Composable
private fun TrackingTimeline(shipment: Shipment) {
    val reached = shipment.events.associate { it.code to it.at }
    val format = SimpleDateFormat("d MMM, HH:mm", currentLocale())
    val doneText = stringResource(R.string.a11y_track_step_done)
    val pendingText = stringResource(R.string.a11y_track_step_pending)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        allSteps(shipment.service).forEach { code ->
            val at = reached[code]
            // A reached step has a filled dot, a pending one an empty ring (#229), and TalkBack says it.
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    stateDescription = if (at != null) doneText else pendingText
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    if (at != null) {
                        Modifier.size(12.dp).background(Primary, CircleShape)
                    } else {
                        Modifier.size(12.dp).border(2.dp, OutlineVariant, CircleShape)
                    }
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(trackingStepRes(code)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (at != null) OnSurface else OnSurfaceVariant,
                    fontWeight = if (code == shipment.status) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (at != null) {
                    Text(format.format(Date(at)), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
            }
        }
    }
}

private fun copyText(context: Context, text: String, message: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, text))
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private const val CLIP_LABEL = "Tracking"

// ---------- pickup points ----------

/** Where the buyer collects the parcel: the chosen point, or a button to choose one. */
@Composable
fun ChosenPointRow(service: String?, point: PickupPoint?, onChoose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 40.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (point == null) {
            Button(onClick = onChoose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(if (service == SERVICE_LOCKER) R.string.ship_choose_locker else R.string.ship_choose_point))
            }
        } else {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(point.name, style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(R.string.ship_point_detail, point.address, point.hours),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
            TextButton(onClick = onChoose, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ship_change)) }
        }
    }
}

/** Points of one carrier near a postcode: the buyer types the postcode and picks one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupPointSheet(
    service: String?,
    startZip: String,
    points: List<PickupPoint>,
    isLoading: Boolean,
    failed: Boolean,
    onSearch: (String) -> Unit,
    onPick: (PickupPoint) -> Unit,
    onDismiss: () -> Unit
) {
    var zip by rememberSaveable { mutableStateOf(startZip) }
    LaunchedEffect(Unit) { if (zip.isNotBlank()) onSearch(zip) }
    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(if (service == SERVICE_LOCKER) R.string.ship_lockers_title else R.string.ship_points_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = zip,
                    onValueChange = { zip = it.take(MAX_ZIP) },
                    label = { Text(stringResource(R.string.ship_address_zip)) },
                    singleLine = true,
                    // The keyboard's Search key (or Enter) searches, as the button does (#227).
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (zip.isNotBlank()) onSearch(zip) }),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onSearch(zip) }, enabled = zip.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.ship_search))
                }
            }
            when {
                isLoading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                failed -> Text(
                    stringResource(R.string.ship_points_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                else -> LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(points, key = { it.id }) { point ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = { onPick(point) })
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(serviceIcon(service), contentDescription = null, tint = Primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(point.name, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    stringResource(R.string.ship_point_detail, point.address, point.hours),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariant
                                )
                            }
                            Text(
                                stringResource(R.string.ship_distance_m, point.distanceMeters),
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}

private const val MAX_ZIP = 10

/** A small "parcel" icon line, used by the cart and the sales. */
@Composable
fun ParcelLine(size: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Inventory2, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.ship_parcel_of, parcelSizeName(size)), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
    }
}
