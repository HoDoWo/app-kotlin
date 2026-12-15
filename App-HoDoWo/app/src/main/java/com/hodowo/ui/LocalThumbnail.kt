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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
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
 *
 * For TalkBack the whole box is one image: [contentDescription] while it loads or shows the
 * photo, "Photo unavailable" when it cannot be opened. Pass null where a visible text next
 * to it already says it is a photo.
 */
@Composable
fun LocalThumbnail(
    uri: Uri,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(R.string.chat_photo_attached)
) {
    var state by remember(uri) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val description = if (state is AsyncImagePainter.State.Error) {
        stringResource(R.string.chat_photo_unavailable)
    } else {
        contentDescription
    }

    BoxWithConstraints(
        modifier = modifier
            .background(SurfaceContainerLow)
            .then(
                if (description != null) {
                    Modifier.clearAndSetSemantics {
                        this.contentDescription = description
                        role = Role.Image
                    }
                } else {
                    Modifier
                }
            ),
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
