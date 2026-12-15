package com.hodowo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.hodowo.R
import com.hodowo.data.PickupCode
import com.hodowo.data.SERVICE_LOCKER
import com.hodowo.data.formatPickupCode
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.viewmodel.PickupScanState

/**
 * The buyer's collection code (Backend docs/shipping.md): a QR and 6 digits to show at the
 * pickup point or locker, or to the seller for a local pickup. Before the parcel arrives it
 * says when the code will appear; afterwards that it was collected.
 *
 * [onSimulateScan] (test only, pickup points) plays the point scanning the QR.
 */
@Composable
fun PickupCodeSection(
    pickup: PickupCode,
    service: String?,
    scan: PickupScanState,
    orderId: String,
    onSimulateScan: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().background(SurfaceContainerLow, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            pickup.isCollected -> StatusLine(Icons.Default.CheckCircle, stringResource(R.string.pickup_code_collected))
            !pickup.isReady -> StatusLine(Icons.Default.HourglassTop, stringResource(R.string.pickup_code_waiting))
            else -> {
                val code = pickup.code.orEmpty()
                Text(
                    stringResource(R.string.pickup_code_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
                pickup.qr?.let { content ->
                    QrCode(
                        content = content,
                        contentDescription = stringResource(R.string.pickup_code_qr_description),
                        modifier = Modifier.size(QR_SIZE)
                    )
                }
                Text(
                    formatPickupCode(code),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier.semantics { contentDescription = code.toList().joinToString(" ") }
                )
                Text(
                    stringResource(
                        when {
                            !pickup.atPoint -> R.string.pickup_code_local_hint
                            service == SERVICE_LOCKER -> R.string.pickup_code_locker_hint
                            else -> R.string.pickup_code_point_hint
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                if (pickup.atPoint && onSimulateScan != null) {
                    val busy = scan.collectingId == orderId
                    OutlinedButton(
                        onClick = { onSimulateScan(pickup.qr ?: code) },
                        enabled = scan.collectingId == null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pickup_code_simulate))
                        }
                    }
                    if (scan.orderId == orderId) {
                        val error = when {
                            scan.locked -> stringResource(R.string.pickup_code_locked)
                            scan.attemptsLeft != null -> stringResource(R.string.pickup_code_wrong, scan.attemptsLeft)
                            else -> stringResource(R.string.payouts_failed)
                        }
                        Text(
                            error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

/** A QR drawn as black squares on white, in every theme: scanners need the contrast. */
@Composable
fun QrCode(content: String, contentDescription: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) { qrMatrix(content) }
    Canvas(
        modifier
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val cell = size.minDimension / matrix.width
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    // A hair larger than the cell, so no white lines appear between squares.
                    drawRect(Color.Black, topLeft = Offset(x * cell, y * cell), size = Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}

private fun qrMatrix(content: String): BitMatrix = QRCodeWriter().encode(
    content,
    BarcodeFormat.QR_CODE,
    0,
    0,
    mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
)

private val QR_SIZE = 180.dp
