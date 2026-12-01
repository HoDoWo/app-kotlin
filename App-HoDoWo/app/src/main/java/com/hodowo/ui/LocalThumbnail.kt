package com.hodowo.ui

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.hodowo.R
import com.hodowo.ui.theme.SurfaceContainerLow

/**
 * A photo the user attached to the chat. It can be on the phone (content:// or file://)
 * or, for a chat synced to the account, its uploaded copy (https://): the old decoder only
 * read local files. Coil reads both, scales the photo and decodes it off the main thread.
 *
 * The box always keeps its size: while loading it shows the camera icon, and when the
 * photo cannot be opened any more (deleted, permission gone, upload missing) it says so
 * instead of disappearing.
 */
@Composable
fun LocalThumbnail(uri: Uri, modifier: Modifier = Modifier) {
    var state by remember(uri) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    BoxWithConstraints(
        modifier = modifier.background(SurfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
            onState = { newState ->
                state = newState
                if (newState is AsyncImagePainter.State.Error) {
                    Log.w(TAG, "Cannot open chat photo (${uri.scheme})", newState.result.throwable)
                }
            }
        )
        when (state) {
            is AsyncImagePainter.State.Success -> Unit
            is AsyncImagePainter.State.Error -> PhotoUnavailable(showText = maxWidth >= MIN_WIDTH_FOR_TEXT)
            else -> ThumbnailIcon(Icons.Default.PhotoCamera)
        }
    }
}

@Composable
private fun PhotoUnavailable(showText: Boolean) {
    if (!showText) {
        ThumbnailIcon(Icons.Default.BrokenImage)
        return
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(8.dp)
    ) {
        ThumbnailIcon(Icons.Default.BrokenImage)
        Text(
            text = stringResource(R.string.chat_photo_unavailable),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ThumbnailIcon(icon: ImageVector) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

private const val TAG = "LocalThumbnail"
private val MIN_WIDTH_FOR_TEXT = 120.dp
