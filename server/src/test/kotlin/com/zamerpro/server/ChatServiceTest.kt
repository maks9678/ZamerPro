package com.zamerpro.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.concurrent.thread

class ChatServiceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val db = testDatabase()
    private val chat by lazy { ChatService(db, folder.root) }
    private val owner = User("owner", "+79000000001")
    private val worker = User("worker", "+79000000002")
    private val other = User("other", "+79000000003")
    private var nextClientId = 0

    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 1, 2, 3)

    @Before
    fun addUsers() = db.transaction {
        listOf(owner, worker, other).forEach {
            update("INSERT INTO users (id, phone) VALUES (?, ?)", it.id, it.phone)
        }
    }

    private fun siteWith(vararg users: User): String {
        val site = chat.createSite(owner, "Дом").id
        users.forEach {
            chat.invite(owner, site, it.phone)
            chat.answerInvite(it, site, accept = true)
        }
        return site
    }

    private fun send(user: User, site: String, to: User?, text: String, files: List<String> = emptyList()) =
        chat.send(user, site, "c${nextClientId++}", to?.id, text, files)

    private fun assertFails(error: ChatError, block: () -> Unit) =
        assertEquals(error, assertThrows(ChatException::class.java) { block() }.error)

    @Test
    fun `invited user gets access only after accepting`() {
        val site = siteWith()
        chat.invite(owner, site, worker.phone)

        assertFails(ChatError.NOT_FOUND) { chat.members(worker, site) }
        assertEquals(site, chat.invitesFor(worker).single().siteId)

        chat.answerInvite(worker, site, accept = true)
        assertEquals(2, chat.members(worker, site).size)
    }

    @Test
    fun `declined or foreign invite gives nothing`() {
        val site = siteWith()
        chat.invite(owner, site, worker.phone)

        assertFails(ChatError.NOT_FOUND) { chat.answerInvite(other, site, accept = true) }
        chat.answerInvite(worker, site, accept = false)

        assertTrue(chat.sitesOf(worker).isEmpty())
        assertTrue(chat.invitesFor(worker).isEmpty())
    }

    @Test
    fun `only the owner manages members`() {
        val site = siteWith(worker, other)

        assertFails(ChatError.FORBIDDEN) { chat.invite(worker, site, "+79000000004") }
        assertFails(ChatError.FORBIDDEN) { chat.removeMember(worker, site, other.id) }
        assertFails(ChatError.FORBIDDEN) { chat.deleteSite(worker, site) }
        assertFails(ChatError.INVALID) { chat.removeMember(owner, site, owner.id) }
    }

    @Test
    fun `group messages reach everyone and private ones only two people`() {
        val site = siteWith(worker, other)
        send(owner, site, null, "всем")
        send(worker, site, other, "лично")

        assertEquals(listOf("всем"), chat.messages(other, site, null).map { it.text })
        assertEquals(listOf("лично"), chat.messages(other, site, worker.id).map { it.text })
        assertTrue(chat.messages(owner, site, worker.id).isEmpty())
        assertTrue(chat.messages(owner, site, other.id).isEmpty())
    }

    @Test
    fun `removed member loses access`() {
        val site = siteWith(worker)
        chat.removeMember(owner, site, worker.id)

        assertFails(ChatError.NOT_FOUND) { chat.messages(worker, site, null) }
        assertFails(ChatError.NOT_FOUND) { send(worker, site, null, "привет") }
        assertFails(ChatError.NOT_FOUND) { send(owner, site, worker, "привет") }
    }

    @Test
    fun `retry with the same client id does not duplicate`() {
        val site = siteWith()

        val first = chat.send(owner, site, "same", null, "раз")
        val second = chat.send(owner, site, "same", null, "раз")

        assertEquals(first, second)
        assertEquals(1, chat.messages(owner, site, null).size)
    }

    @Test
    fun `data survives a restart`() {
        val site = siteWith(worker)
        val photo = chat.upload(owner, site, MediaType.JPEG, jpeg.inputStream())
        send(owner, site, null, "трещина", listOf(photo.id))

        val restarted = ChatService(db, folder.root)

        val message = restarted.messages(worker, site, null).single()
        assertEquals("трещина", message.text)
        assertEquals(listOf(photo), message.attachments)
    }

    @Test
    fun `failed send leaves nothing behind`() {
        val site = siteWith()

        assertFails(ChatError.NOT_FOUND) { send(owner, site, null, "текст", listOf("нет такого")) }

        assertTrue(chat.messages(owner, site, null).isEmpty())
    }

    @Test
    fun `parallel sends keep every message once`() {
        val site = siteWith(worker)
        val threads = (1..20).map { index ->
            thread { chat.send(if (index % 2 == 0) owner else worker, site, "p$index", null, "$index") }
        }
        threads.forEach { it.join() }

        val seqs = chat.messages(owner, site, null).map { it.seq }
        assertEquals(20, seqs.toSet().size)
        assertEquals(seqs.sorted(), seqs)
    }

    @Test
    fun `history is paged`() {
        val site = siteWith()
        val sent = (1..5).map { send(owner, site, null, "$it") }
        fun texts(list: List<Message>) = list.map { it.text }

        assertEquals(listOf("4", "5"), texts(chat.messages(owner, site, null, limit = 2)))
        assertEquals(listOf("2", "3"), texts(chat.messages(owner, site, null, before = sent[3].seq, limit = 2)))
        assertEquals(listOf("3", "4"), texts(chat.messages(owner, site, null, after = sent[1].seq, limit = 2)))
    }

    @Test
    fun `private photo is hidden from others`() {
        val site = siteWith(worker, other)
        val photo = chat.upload(owner, site, MediaType.JPEG, jpeg.inputStream())

        assertFails(ChatError.NOT_FOUND) { chat.download(worker, site, photo.id) }
        send(owner, site, worker, "", listOf(photo.id))

        assertEquals(jpeg.size.toLong(), chat.download(worker, site, photo.id).length())
        assertFails(ChatError.NOT_FOUND) { chat.download(other, site, photo.id) }
    }

    @Test
    fun `someone else's file cannot be attached`() {
        val site = siteWith(worker)
        val photo = chat.upload(owner, site, MediaType.JPEG, jpeg.inputStream())

        assertFails(ChatError.NOT_FOUND) { send(worker, site, null, "", listOf(photo.id)) }
    }

    @Test
    fun `wrong or oversized file is rejected and removed`() {
        val site = siteWith()
        val huge = jpeg.copyOf((MediaType.JPEG.maxBytes + 1).toInt())

        assertFails(ChatError.INVALID) { chat.upload(owner, site, MediaType.PNG, jpeg.inputStream()) }
        assertFails(ChatError.TOO_LARGE) { chat.upload(owner, site, MediaType.JPEG, huge.inputStream()) }
        assertTrue(folder.root.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `deleting the owner removes the site with files`() {
        val site = siteWith(worker)
        val photo = chat.upload(worker, site, MediaType.JPEG, jpeg.inputStream())
        val file = chat.download(worker, site, photo.id)

        chat.deleteUser(owner)

        assertFalse(file.exists())
        assertTrue(chat.sitesOf(worker).isEmpty())
    }
}
