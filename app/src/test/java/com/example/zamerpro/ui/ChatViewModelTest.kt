package com.example.zamerpro.ui

import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.chat.OutgoingFile
import com.example.zamerpro.data.net.ApiException
import com.example.zamerpro.testutil.FakeChatApi
import com.example.zamerpro.testutil.FakeSessionStore
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.chat.ChatViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class ChatViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val api = FakeChatApi().apply {
        members.add(Member("me", "+79000000001", "Я", true))
        members.add(Member("worker", "+79000000002", "Пётр", false))
    }
    private val cache = File("build/test-cache")
    private val viewModel = ChatViewModel("site", null, api, FakeSessionStore(), cache)

    private fun file(mime: String, size: Long = 10) = OutgoingFile(mime, size) { ByteArray(0).inputStream() }

    private fun texts() = viewModel.state.value.messages.map { it.text }

    @Test
    fun `new messages are appended once`() = runTest {
        api.receive("worker", "раз")
        viewModel.sync()
        api.receive("worker", "два")
        viewModel.sync()
        viewModel.sync()

        assertEquals(listOf("раз", "два"), texts())
    }

    @Test
    fun `sending does not skip a message that arrived before it`() = runTest {
        api.receive("worker", "первое")
        viewModel.sync()
        api.receive("worker", "пока я печатал")

        viewModel.onDraftChange("мой ответ")
        viewModel.send()
        viewModel.sync()

        assertEquals(listOf("первое", "пока я печатал", "мой ответ"), texts())
        assertEquals("", viewModel.state.value.draft)
    }

    @Test
    fun `failed send keeps the text and retries with the same id`() = runTest {
        api.failure = ApiException("Нет связи с сервером")
        viewModel.onDraftChange("трещина в стене")
        viewModel.send()
        assertEquals("трещина в стене", viewModel.state.value.draft)

        api.failure = null
        viewModel.send()

        assertEquals(2, api.clientIds.size)
        assertEquals(api.clientIds[0], api.clientIds[1])
        assertEquals("", viewModel.state.value.draft)
    }

    @Test
    fun `private chat is titled by the other person`() = runTest {
        val chat = ChatViewModel("site", "worker", api, FakeSessionStore(), cache)

        chat.sync()

        assertEquals("Пётр", chat.state.value.title)
    }

    @Test
    fun `unsupported and oversized files are not attached`() = runTest {
        viewModel.attach(listOf(file("image/heic"), file("image/jpeg", 11L * 1024 * 1024), file("video/mp4")))

        assertEquals(listOf("video/mp4"), viewModel.state.value.pending.map { it.file.mime })
        assertNotNull(viewModel.state.value.error)
    }

    @Test
    fun `retry after a failed send does not upload the file again`() = runTest {
        api.sendFailure = ApiException("Нет связи с сервером")
        viewModel.attach(listOf(file("image/jpeg")))
        viewModel.send()
        assertEquals(1, viewModel.state.value.pending.size)

        api.sendFailure = null
        viewModel.send()

        assertEquals(1, api.uploads)
        assertEquals(api.clientIds[0], api.clientIds[1])
        assertEquals(listOf("file"), api.sentAttachments)
        assertTrue(viewModel.state.value.pending.isEmpty())
    }

    @Test
    fun `polling clears its own error but not a send error`() = runTest {
        api.failure = ApiException("Нет связи с сервером")
        viewModel.sync()
        api.failure = null
        viewModel.sync()
        assertNull(viewModel.state.value.error)

        api.sendFailure = ApiException("Слишком длинный текст")
        viewModel.onDraftChange("текст")
        viewModel.send()
        viewModel.sync()

        assertEquals("Слишком длинный текст", viewModel.state.value.error)
    }
}
