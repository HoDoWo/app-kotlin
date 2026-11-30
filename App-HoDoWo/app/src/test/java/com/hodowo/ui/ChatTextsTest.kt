package com.hodowo.ui

import com.hodowo.R
import com.hodowo.viewmodel.ChatText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The chat's own progress and error texts are shown translated; server texts as they are (#231). */
class ChatTextsTest {

    @Test
    fun ownTextsHaveAResource() {
        assertEquals(R.string.chat_step_identifying, chatTextRes(ChatText.STEP_IDENTIFYING))
        assertEquals(R.string.chat_step_searching, chatTextRes(ChatText.STEP_SEARCHING))
        assertEquals(R.string.chat_step_panel, chatTextRes(ChatText.STEP_PANEL))
        assertEquals(R.string.chat_step_photo, chatTextRes(ChatText.STEP_PHOTO))
        assertEquals(R.string.chat_error_send, chatTextRes(ChatText.ERROR_SEND))
        assertEquals(R.string.chat_error_image, chatTextRes(ChatText.ERROR_IMAGE))
        assertEquals(R.string.chat_error_photo_first, chatTextRes(ChatText.ERROR_PHOTO_FIRST))
        assertEquals(R.string.chat_error_controls, chatTextRes(ChatText.ERROR_CONTROLS))
    }

    @Test
    fun serverTextsAreKept() {
        assertNull(chatTextRes("Backend timeout (504)"))
    }
}
