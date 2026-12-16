package com.hodowo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import com.hodowo.ui.theme.OnPrimary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.focusRing
import com.hodowo.ui.components.tabMovesFocus
import com.hodowo.ui.components.sendOnEnter
import com.hodowo.ui.components.isActivationKey
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.draw.clip

/**
 * Persistent Bottom Chat & Voice Repair Dock with Speech-to-Text hold-to-talk.
 */
@Composable
fun PersistentBottomChatDock(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickGallery: () -> Unit,
    isSending: Boolean,
    /** The 10-minute AI quota is exhausted: sending is disabled until it refreshes. */
    isRateLimited: Boolean = false,
    isListening: Boolean = false,
    onMicPress: () -> Unit = {},
    onMicRelease: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, SurfaceContainerHigh.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                color = SurfaceContainerLowest,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SurfaceContainerHigh, RoundedCornerShape(28.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Camera Action
                    IconButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.focusRing()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = stringResource(R.string.dock_take_photo),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Attach File / Gallery Action
                    IconButton(
                        onClick = onPickGallery,
                        modifier = Modifier.focusRing()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = stringResource(R.string.dock_attach_image),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Text Input Field / Listening Placeholder
                    Box(modifier = Modifier.weight(1f)) {
                        if (text.isEmpty()) {
                            Text(
                                text = stringResource(if (isListening) R.string.dock_listening else R.string.dock_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isListening) Primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                fontWeight = if (isListening) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = onTextChange,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            maxLines = 4,
                            // Hardware keyboard (#227): Enter sends, Shift+Enter new line, Tab leaves the field.
                            modifier = Modifier
                                .fillMaxWidth()
                                .tabMovesFocus()
                                .sendOnEnter(canSend = text.isNotBlank() && !isSending && !isRateLimited, onSend = onSend)
                        )
                    }

                    // Hold-to-Talk Microphone Button
                    val activeMicColor = MaterialTheme.colorScheme.error
                    val animatedMicBg by animateColorAsState(
                        targetValue = if (isListening) activeMicColor else Color.Transparent,
                        label = MIC_BACKGROUND_ANIMATION
                    )
                    val animatedMicScale by animateFloatAsState(
                        targetValue = if (isListening) 1.15f else 1.0f,
                        label = MIC_SCALE_ANIMATION
                    )

                    // Press and hold is hard with TalkBack: there a double tap starts dictation and
                    // another one stops it, and the state says whether it is listening.
                    val micState = stringResource(
                        if (isListening) R.string.a11y_chat_mic_listening else R.string.a11y_chat_mic_not_listening
                    )
                    val micAction = stringResource(
                        if (isListening) R.string.a11y_chat_mic_stop else R.string.a11y_chat_mic_start
                    )
                    Surface(
                        shape = CircleShape,
                        color = animatedMicBg,
                        modifier = Modifier
                            // 48dp to tap (#227); the round button keeps its 36dp look.
                            .minimumInteractiveComponentSize()
                            .focusRing()
                            // A keyboard or switch starts dictation with Enter / Space and stops it the same way.
                            .onKeyEvent { event ->
                                if (!event.isActivationKey()) return@onKeyEvent false
                                if (event.type == KeyEventType.KeyUp) {
                                    if (isListening) onMicRelease() else onMicPress()
                                }
                                true
                            }
                            .focusable()
                            .size(36.dp)
                            .scale(animatedMicScale)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                stateDescription = micState
                                onClick(label = micAction) {
                                    if (isListening) onMicRelease() else onMicPress()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onMicPress()
                                        try {
                                            awaitRelease()
                                        } finally {
                                            onMicRelease()
                                        }
                                    }
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(R.string.dock_hold_to_speak),
                                tint = if (isListening) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Send Button
                    Surface(
                        shape = CircleShape,
                        color = if (text.isNotBlank() && !isSending && !isRateLimited) Primary
                        else Primary.copy(alpha = 0.4f),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = text.isNotBlank() && !isSending && !isRateLimited, role = Role.Button) { onSend() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.common_send),
                                tint = OnPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Names of the mic animations in the Compose tools (not shown to the user). */
private const val MIC_BACKGROUND_ANIMATION = "micBg"
private const val MIC_SCALE_ANIMATION = "micScale"
