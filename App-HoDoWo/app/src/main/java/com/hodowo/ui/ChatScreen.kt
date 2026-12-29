package com.hodowo.ui

import com.hodowo.ui.components.selectionOutlineWidth
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hodowo.R
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.components.NotificationIconButton
import com.hodowo.ui.components.ProfileAvatar
import com.hodowo.ui.components.SpeechToTextHelper
import com.hodowo.ui.theme.Outline
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.data.MarketplaceProduct
import com.hodowo.viewmodel.ChatViewModel
import com.hodowo.viewmodel.Feedback
import com.hodowo.viewmodel.Message
import com.hodowo.viewmodel.SuggestedPart
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.focusRing
import com.hodowo.ui.components.tabMovesFocus
import com.hodowo.ui.components.initialFocusWithKeyboard

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onOpenCamera: () -> Unit,
    onOpenAuth: () -> Unit,
    /** "Buy part" of the part suggested by a diagnosis (#149). */
    onBuyPart: (SuggestedPart) -> Unit = {},
    /** Opens the Product Detail of a product the chat recommends for a shopping request. */
    onOpenRecommendedProduct: (MarketplaceProduct) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    // Read here: the click handlers below cannot call stringResource.
    val micHoldText = stringResource(R.string.chat_mic_hold)
    val micPermissionText = stringResource(R.string.chat_mic_permission)
    val waitAnswerText = stringResource(R.string.chat_wait_answer)

    // Dynamic AI quota: the chip counts down to the 10-minute refresh and the
    // rate-limited banner disappears as soon as the window opens again.
    LaunchedEffect(Unit) { viewModel.refreshQuota() }
    val retryAt = state.rateLimitedUntilMillis
    val secondsLeft = rememberSecondsLeft(retryAt)
    LaunchedEffect(retryAt, secondsLeft) {
        if (retryAt != null && secondsLeft == 0L) viewModel.clearRateLimit()
    }

    var inputText by remember { mutableStateOf("") }
    var baseTextBeforeSpeech by remember { mutableStateOf("") }
    var dislikeTargetId by remember { mutableStateOf<Long?>(null) }
    var dislikeComment by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<Message?>(null) }
    var editText by remember { mutableStateOf("") }

    var fullscreenImageUrl by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    // Audio recording permission launcher
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, micHoldText, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, micPermissionText, Toast.LENGTH_SHORT).show()
        }
    }

    // Speech-to-Text helper instance
    val speechToTextHelper = remember {
        SpeechToTextHelper(
            context = context,
            onPartialResult = { partial ->
                inputText = if (baseTextBeforeSpeech.isBlank()) partial else "$baseTextBeforeSpeech $partial"
            },
            onFinalResult = { final ->
                inputText = if (baseTextBeforeSpeech.isBlank()) final else "$baseTextBeforeSpeech $final"
            },
            onError = { err ->
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val isListening by speechToTextHelper.isListening.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            speechToTextHelper.destroy()
        }
    }

    // System gallery picker to upload image from device
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setSelectedImage(uri)
        }
    }

    // Scroll to bottom when new messages arrive
    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length, state.currentStep) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // --- TOP APP BANNER (shared component) ---
            AppTopBar(
                subtitle = stringResource(R.string.chat_section),
                actions = {
                    IconButton(onClick = { showHistory = true }, modifier = Modifier.focusRing()) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = stringResource(R.string.chat_history),
                            tint = Primary
                        )
                    }
                    IconButton(onClick = { viewModel.startNewChat() }, modifier = Modifier.focusRing()) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.chat_new),
                            tint = Primary
                        )
                    }
                    NotificationIconButton()
                    ProfileAvatar(
                        name = "",
                        size = 34,
                        onClick = onOpenAuth,
                        photoUrl = state.userProfile?.photoUrl
                    )
                }
            )

            // --- ACTIVE APPLIANCE TELEMETRY HEADER ---
            val latestManual = state.messages.lastOrNull { it.manualGuide != null }?.manualGuide

            ActiveApplianceTelemetryHeader(
                applianceName = latestManual?.applianceName ?: state.appliance?.name
                    ?: stringResource(R.string.chat_new_appliance),
                statusText = when {
                    state.isAnalyzing -> stringResource(R.string.chat_analyzing)
                    latestManual != null -> latestManual.issueTitle
                    state.appliance != null -> stringResource(R.string.chat_ready)
                    else -> stringResource(R.string.chat_new_issue)
                },
                onMore = { showHistory = true }
            )

            AiQuotaChip(
                quota = state.chatQuota,
                labelRes = R.string.ai_quota_chat,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            // --- CHAT MESSAGE STREAM ---
            AdaptiveContent(modifier = Modifier.weight(1f), maxWidth = 1000.dp) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // When the conversation started, in the user's locale.
                    state.messages.firstOrNull()?.let { first ->
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatConversationStart(first.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Message Items
                    val lastQuestionId = state.messages.lastOrNull { it.isUser }?.id
                    items(
                        items = state.messages,
                        key = { it.id }
                    ) { message ->
                        if (message.isUser) {
                            // Only the last question can be asked again, and not while an answer arrives.
                            val canResend = message.id == lastQuestionId && !state.isSending && !state.isAnalyzing
                            UserMessageItem(
                                message = message,
                                onRegenerate = if (canResend) {
                                    { viewModel.regenerateMessage(message.id) }
                                } else {
                                    null
                                },
                                onEdit = if (canResend && !message.text.isNullOrBlank()) {
                                    {
                                        editText = message.text.orEmpty()
                                        editingMessage = message
                                    }
                                } else {
                                    null
                                }
                            )
                        } else {
                            AiMessageItem(
                                message = message,
                                currentStepText = state.currentStep?.let { chatText(it) },
                                isSending = state.isSending,
                                onLike = { viewModel.setFeedback(message.id, Feedback.LIKE) },
                                onDislike = {
                                    dislikeComment = ""
                                    dislikeTargetId = message.id
                                },
                                onToggleBookmark = { viewModel.toggleBookmark(message.id) },
                                onImageClick = { url -> fullscreenImageUrl = url },
                                onBuyPart = onBuyPart,
                                onOpenRecommendedProduct = onOpenRecommendedProduct
                            )
                        }
                    }
                }
            }

            // --- DYNAMIC AI LIMIT: 10-minute countdown after a 429 ---
            if (retryAt != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_quota_wait_chat, formatCountdown(secondsLeft)),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // --- ERROR BANNER (if any) ---
            state.error?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = chatText(err),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            // Announced by TalkBack when it appears.
                            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        IconButton(onClick = { viewModel.clearError() }, modifier = Modifier.focusRing()) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_dismiss), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // --- SELECTED IMAGE PREVIEW CHIP (Before sending) ---
            AnimatedVisibility(visible = state.selectedImageUri != null) {
                state.selectedImageUri?.let { uri ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SurfaceContainerLowest,
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier.border(1.dp, SurfaceContainerHigh, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // The visible "Photo attached" text next to it already says it (#226).
                                LocalThumbnail(uri = uri, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)), contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.chat_photo_attached),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { viewModel.clearSelectedImage() },
                                    modifier = Modifier.focusRing()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.chat_remove_photo), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // --- PERSISTENT BOTTOM CHAT DOCK (Floating Pill) ---
            PersistentBottomChatDock(
                text = inputText,
                onTextChange = { inputText = it },
                onSend = {
                    viewModel.sendTextMessage(inputText)
                    inputText = ""
                },
                onOpenCamera = onOpenCamera,
                onPickGallery = { galleryLauncher.launch("image/*") },
                isSending = state.isSending,
                isRateLimited = retryAt != null,
                isListening = isListening,
                onMicPress = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasPermission) {
                        baseTextBeforeSpeech = inputText
                        speechToTextHelper.startListening()
                    } else {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onMicRelease = {
                    speechToTextHelper.stopListening()
                }
            )
        }

        // --- FULLSCREEN IMAGE VIEWER (zoom + download) ---
        fullscreenImageUrl?.let { url ->
            FullscreenImageViewer(url = url, onDismiss = { fullscreenImageUrl = null })
        }
    }

    // --- CHAT HISTORY MENU ---
    if (showHistory) {
        ChatHistorySheet(
            sessions = state.chatSessions,
            currentChatId = state.currentChatId,
            now = System.currentTimeMillis(),
            onOpen = { chatId ->
                if (state.isSending) {
                    Toast.makeText(context, waitAnswerText, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.openChat(chatId)
                    showHistory = false
                }
            },
            onDelete = viewModel::deleteChat,
            onNewChat = {
                viewModel.startNewChat()
                showHistory = false
            },
            onDismiss = { showHistory = false }
        )
    }

    // Edit the last question and ask it again
    editingMessage?.let { target ->
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text(stringResource(R.string.chat_edit_title)) },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    maxLines = 6,
                    // Keyboard (#227): focus starts here, Tab goes on to the buttons.
                    modifier = Modifier.initialFocusWithKeyboard().fillMaxWidth().tabMovesFocus()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editText.isNotBlank(),
                    onClick = {
                        viewModel.editMessage(target.id, editText)
                        editingMessage = null
                    }
                ) {
                    Text(stringResource(R.string.common_send))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
            modifier = Modifier.windowColourVisionFilter()
        )
    }

    // Dislike feedback dialog
    dislikeTargetId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { dislikeTargetId = null },
            title = { Text(stringResource(R.string.chat_feedback_title)) },
            text = {
                OutlinedTextField(
                    value = dislikeComment,
                    onValueChange = { dislikeComment = it },
                    placeholder = { Text(stringResource(R.string.chat_feedback_hint)) },
                    maxLines = 4,
                    modifier = Modifier.initialFocusWithKeyboard().fillMaxWidth().tabMovesFocus()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setFeedback(targetId, Feedback.DISLIKE, dislikeComment)
                        dislikeTargetId = null
                    }
                ) {
                    Text(stringResource(R.string.common_send))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setFeedback(targetId, Feedback.DISLIKE)
                        dislikeTargetId = null
                    }
                ) {
                    Text(stringResource(R.string.common_skip))
                }
            },
            modifier = Modifier.windowColourVisionFilter()
        )
    }
}


/**
 * Sticky Active Appliance Telemetry Header.
 */
@Composable
private fun ActiveApplianceTelemetryHeader(
    applianceName: String,
    statusText: String,
    onMore: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceContainerHigh.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = applianceName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (statusText.contains("Error", ignoreCase = true)) MaterialTheme.colorScheme.error
                    else Primary,
                    fontWeight = FontWeight.SemiBold,
                    // "Analyzing..." and the issue found are announced when they change.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            IconButton(onClick = onMore) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = stringResource(R.string.chat_history),
                    tint = Primary
                )
            }
        }
    }
}



@Composable
fun FeedbackPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    /** What TalkBack says instead of [text], when [text] alone is unclear ("Yes" with no question). */
    accessibilityLabel: String? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) selectedColor.copy(alpha = 0.15f) else Color.Transparent,
        // Chosen: a thicker outline as well as the tint (#229).
        border = androidx.compose.foundation.BorderStroke(
            selectionOutlineWidth(isSelected),
            if (isSelected) selectedColor else Outline
        ),
        // A choice: TalkBack says whether it is selected.
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick)
            .then(
                if (accessibilityLabel != null) Modifier.semantics { contentDescription = accessibilityLabel }
                else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
