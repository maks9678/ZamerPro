package com.example.zamerpro.ui

import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.net.ApiException
import com.example.zamerpro.testutil.FakeChatApi
import com.example.zamerpro.testutil.FakeSessionStore
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.chat.ChatViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChatViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val api = FakeChatApi().apply {
        members.add(Member("me", "+79000000001", "Я", true))
        members.add(Member("worker", "+79000000002", "Пётр", false))
    }
    private val viewModel = ChatViewModel("site", null, api, FakeSessionStore())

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
        val chat = ChatViewModel("site", "worker", api, FakeSessionStore())

        chat.sync()

        assertEquals("Пётр", chat.state.value.title)
    }
}
