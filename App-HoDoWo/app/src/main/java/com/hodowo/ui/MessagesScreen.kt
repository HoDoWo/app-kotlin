package com.hodowo.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hodowo.data.Conversation
import com.hodowo.data.ConversationMessage
import com.hodowo.data.Offer
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.Error
import com.hodowo.ui.theme.OnPrimary
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.MessagesViewModel
import kotlinx.coroutines.delay
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalResources
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.focusRing
import com.hodowo.ui.components.tabMovesFocus
import com.hodowo.ui.components.sendOnEnter
import androidx.compose.ui.focus.focusProperties

private const val CURRENCY = "eur"
private const val POLL_MILLIS = 10_000L

/**
 * Messages between buyers and sellers: the inbox, or the open conversation with
 * its offer card. While a conversation is open it is reloaded every few seconds.
 *
 * Supports filtering chats for a specific public seller profile ([sellerName]) with an appliance selector dialog.
 */
@Composable
fun MessagesScreen(
    viewModel: MessagesViewModel,
    onBack: () -> Unit,
    /** An accepted offer was put in the cart: show the cart to pay. */
    onOpenCart: () -> Unit,
    /** Filter chats to a specific seller when navigating from a public profile (#250). */
    sellerName: String? = null,
    /** Appliances posted by this specific seller (ID to title pairs). */
    sellerAppliances: List<Pair<String, String>> = emptyList(),
    /** Action to start a new chat with the seller for a specific appliance ID. */
    onStartNewChatWithSeller: ((sellerName: String, applianceId: String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(Unit) { viewModel.loadInbox() }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(state.openCart) {
        if (state.openCart) {
            viewModel.onCartOpened()
            onOpenCart()
        }
    }

    val open = state.open
    if (open != null) {
        BackHandler { viewModel.close() }
        LaunchedEffect(open.id) {
            while (true) {
                delay(POLL_MILLIS)
                viewModel.refreshOpen()
            }
        }
        ConversationContent(
            conversation = open,
            isSending = state.isSending,
            askOffer = state.askOffer,
            onOfferDialogShown = viewModel::onOfferDialogShown,
            onBack = viewModel::close,
            onSend = viewModel::send,
            onOffer = viewModel::makeOffer,
            onAccept = viewModel::acceptOffer,
            onDecline = viewModel::declineOffer,
            onPay = viewModel::payOffer
        )
    } else {
        BackHandler(onBack = onBack)
        InboxContent(
            conversations = state.conversations,
            isLoading = state.isLoading || state.isOpening,
            error = state.error,
            sellerName = sellerName,
            sellerAppliances = sellerAppliances,
            onBack = onBack,
            onRetry = viewModel::loadInbox,
            onOpen = viewModel::openConversation,
            onStartNewChatWithSeller = onStartNewChatWithSeller
        )
    }
}

// ---------- inbox ----------

@Composable
private fun InboxContent(
    conversations: List<Conversation>,
    isLoading: Boolean,
    error: String?,
    sellerName: String? = null,
    sellerAppliances: List<Pair<String, String>> = emptyList(),
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (String) -> Unit,
    onStartNewChatWithSeller: ((sellerName: String, applianceId: String) -> Unit)? = null
) {
    var showAppliancePicker by remember { mutableStateOf(false) }

    val filteredConversations = remember(conversations, sellerName) {
        if (sellerName.isNullOrBlank()) conversations
        else conversations.filter { it.otherName.equals(sellerName, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        AppTopBar(
            subtitle = if (!sellerName.isNullOrBlank()) {
                stringResource(R.string.messages_section_with, sellerName.uppercase(currentLocale()))
            } else {
                stringResource(R.string.messages_section)
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                }
            }
        )
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isLoading && filteredConversations.isEmpty() -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                error != null && filteredConversations.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        marketText(error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.common_try_again)) }
                }
                filteredConversations.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = OnSurfaceVariant,
                        modifier = Modifier.size(44.dp))
                    Text(
                        if (!sellerName.isNullOrBlank()) {
                            stringResource(R.string.messages_none_with, sellerName)
                        } else {
                            stringResource(R.string.messages_none)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        stringResource(
                            if (!sellerName.isNullOrBlank()) R.string.messages_start_with_body else R.string.messages_none_body
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                    if (!sellerName.isNullOrBlank() && onStartNewChatWithSeller != null) {
                        Button(
                            onClick = { showAppliancePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.messages_start_new), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> Column {
                    if (!sellerName.isNullOrBlank() && onStartNewChatWithSeller != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.messages_conversations_with, sellerName),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Button(
                                    onClick = { showAppliancePicker = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.chat_new), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(filteredConversations, key = { it.id }) { conversation ->
                            InboxRow(conversation = conversation, onClick = { onOpen(conversation.id) })
                            HorizontalDivider(color = OutlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(start = 84.dp))
                        }
                    }
                }
            }
        }
    }

    // Appliance Selector Dialog when starting a new chat with a seller
    if (showAppliancePicker && !sellerName.isNullOrBlank()) {
        val generalInquiry = stringResource(R.string.messages_general_inquiry, sellerName)
        val options = remember(sellerAppliances, sellerName, generalInquiry) {
            sellerAppliances.ifEmpty {
                listOf("demo-used-1" to generalInquiry)
            }
        }
        var selectedApplianceId by remember(options) { mutableStateOf(options.first().first) }

        AlertDialog(
            onDismissRequest = { showAppliancePicker = false },
            title = { Text(stringResource(R.string.messages_new_chat_with, sellerName)) },
            text = {
                Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.messages_which_item),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )

                    options.forEach { (id, label) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedApplianceId == id) Primary.copy(alpha = 0.12f) else SurfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selectedApplianceId == id) Primary else OutlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = selectedApplianceId == id, role = Role.RadioButton) { selectedApplianceId = id }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // The whole card is the choice; the radio itself stays out of the TalkBack order.
                                RadioButton(
                                    selected = selectedApplianceId == id,
                                    onClick = { selectedApplianceId = id },
                                    // Nor in the keyboard order: Tab stops once, on the card (#227).
                                    modifier = Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selectedApplianceId == id) FontWeight.Bold else FontWeight.Normal,
                                    color = OnSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAppliancePicker = false
                        onStartNewChatWithSeller?.invoke(sellerName, selectedApplianceId)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(stringResource(R.string.messages_start_chat), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppliancePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun InboxRow(conversation: Conversation, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ListingThumbnail(conversation.listing.imageUrl, size = 56)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conversation.otherName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (conversation.unread > 0) FontWeight.Bold else FontWeight.SemiBold,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(relativeTimeText(conversation.updatedAt, System.currentTimeMillis()).orEmpty(), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            }
            Text(
                text = stringResource(
                    if (conversation.buying) R.string.messages_buying else R.string.messages_selling,
                    conversation.listing.title
                ),
                style = MaterialTheme.typography.labelMedium,
                color = Primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conversation.lastMessage?.let { if (it.mine) stringResource(R.string.messages_you, it.text) else it.text }
                        ?: stringResource(R.string.messages_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (conversation.unread > 0) OnSurface else OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (conversation.unread > 0) {
                    val unreadLabel = pluralStringResource(R.plurals.a11y_unread_messages, conversation.unread, conversation.unread)
                    Badge(
                        containerColor = Primary,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = unreadLabel }
                    ) { Text("${conversation.unread}", color = OnPrimary) }
                }
            }
        }
    }
}

@Composable
private fun ListingThumbnail(url: String?, size: Int) {
    Box(
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNullOrBlank()) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = OnSurfaceVariant)
        } else {
            AsyncImage(
                model = imageData(url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// ---------- conversation ----------

@Composable
private fun ConversationContent(
    conversation: Conversation,
    isSending: Boolean,
    askOffer: Boolean,
    onOfferDialogShown: () -> Unit,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onOffer: (String) -> Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onPay: () -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    var showOfferDialog by remember(askOffer) { mutableStateOf(askOffer) }
    var offerInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(askOffer) {
        if (askOffer) onOfferDialogShown()
    }

    LaunchedEffect(conversation.messages.size) {
        if (conversation.messages.isNotEmpty()) listState.animateScrollToItem(conversation.messages.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        AppTopBar(
            subtitle = conversation.otherName.uppercase(),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                }
            }
        )

        ConversationHeader(conversation = conversation, onOpenOfferDialog = { showOfferDialog = true })

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(conversation.messages, key = { it.id }) { message ->
                MessageBubble(message = message, sellerName = conversation.otherName)
            }
        }

        ConversationInputRow(
            text = textInput,
            onTextChange = { textInput = it },
            isSending = isSending,
            onSend = {
                onSend(textInput)
                textInput = ""
            }
        )
    }

    if (showOfferDialog) {
        AlertDialog(
            onDismissRequest = { showOfferDialog = false },
            title = { Text(stringResource(R.string.messages_make_offer_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.messages_offer_body, conversation.otherName), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = offerInput,
                        onValueChange = { offerInput = it },
                        label = { Text(stringResource(R.string.messages_offer_amount)) },
                        placeholder = { Text("85") },
                        leadingIcon = { Text(euroSign()) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onOffer(offerInput)) showOfferDialog = false
                    }
                ) { Text(stringResource(R.string.messages_send_offer)) }
            },
            dismissButton = {
                TextButton(onClick = { showOfferDialog = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun ConversationHeader(conversation: Conversation, onOpenOfferDialog: () -> Unit) {
    Surface(
        color = SurfaceContainerLowest,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ListingThumbnail(conversation.listing.imageUrl, size = 48)
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(
                    text = conversation.listing.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                conversation.listing.priceCents?.let { cents ->
                    Text(
                        text = priceText(cents, CURRENCY),
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary
                    )
                }
            }

            if (conversation.canOffer) {
                OutlinedButton(onClick = onOpenOfferDialog, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.LocalOffer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.messages_make_offer))
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ConversationMessage, sellerName: String) {
    val isMine = message.mine
    val alignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    val bg = if (isMine) Primary else SurfaceContainerLow
    val textColor = if (isMine) OnPrimary else OnSurface
    // Who wrote it shows only by the side and colour of the bubble, so say it.
    val time = message.createdAt?.let { relativeTimeText(it, System.currentTimeMillis()) }
    val spoken = listOfNotNull(
        if (isMine) stringResource(R.string.messages_you, message.text)
        else stringResource(R.string.a11y_message_from, sellerName, message.text),
        time?.takeIf { it.isNotBlank() }
    ).joinToString(", ")

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = bg,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clearAndSetSemantics { contentDescription = spoken }
            ) {
                Text(text = message.text, style = MaterialTheme.typography.bodyMedium, color = textColor)
                message.createdAt?.let { ts ->
                    Text(
                        text = relativeTimeText(ts, System.currentTimeMillis()).orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.End).padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationInputRow(
    text: String,
    onTextChange: (String) -> Unit,
    isSending: Boolean,
    onSend: () -> Unit
) {
    Surface(
        color = SurfaceContainerLowest,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth().imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text(stringResource(R.string.messages_write)) },
                // Hardware keyboard (#227): Enter sends, Shift+Enter new line, Tab leaves the field.
                modifier = Modifier
                    .weight(1f)
                    .tabMovesFocus()
                    .sendOnEnter(canSend = text.isNotBlank() && !isSending, onSend = onSend),
                maxLines = 4,
                shape = RoundedCornerShape(20.dp)
            )

            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank() && !isSending,
                // 48dp to tap (#227) around the 44dp round button.
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .focusRing()
                    .size(44.dp)
                    .background(if (text.isNotBlank()) Primary else SurfaceContainerLow, CircleShape)
            ) {
                if (isSending) {
                    // Keeps the button named while the spinner replaces its icon.
                    val sendLabel = stringResource(R.string.messages_send)
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp).semantics { contentDescription = sendLabel },
                        color = OnPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.messages_send),
                        tint = if (text.isNotBlank()) OnPrimary else OnSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
