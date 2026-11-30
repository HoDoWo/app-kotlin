package com.hodowo.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hodowo.R
import com.hodowo.viewmodel.ChatText

/** Resource of a progress or error text of the chat state, or null when it came from the server. */
@StringRes
fun chatTextRes(text: String): Int? = when (text) {
    ChatText.STEP_IDENTIFYING -> R.string.chat_step_identifying
    ChatText.STEP_SEARCHING -> R.string.chat_step_searching
    ChatText.STEP_PANEL -> R.string.chat_step_panel
    ChatText.STEP_PHOTO -> R.string.chat_step_photo
    ChatText.ERROR_SEND -> R.string.chat_error_send
    ChatText.ERROR_IMAGE -> R.string.chat_error_image
    ChatText.ERROR_PHOTO_FIRST -> R.string.chat_error_photo_first
    ChatText.ERROR_CONTROLS -> R.string.chat_error_controls
    else -> null
}

/** [text] in the app language when it is one of the chat's own texts; server texts are shown as they are. */
@Composable
fun chatText(text: String): String = chatTextRes(text)?.let { stringResource(it) } ?: text
