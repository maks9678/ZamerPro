package com.example.zamerpro.ui

import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.chat.Site
import com.example.zamerpro.data.net.ApiException
import com.example.zamerpro.testutil.FakeChatApi
import com.example.zamerpro.testutil.FakeSessionStore
import com.example.zamerpro.testutil.FakeSiteLinkStore
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.sites.SiteViewModel
import com.example.zamerpro.ui.sites.SitesViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SitesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val api = FakeChatApi()
    private val store = FakeSessionStore()
    private val links = FakeSiteLinkStore()
    private val viewModel = SitesViewModel(api, store, links)

    @Test
    fun `house is shared only once`() = runTest {
        viewModel.shareHouse("house", "Дом")
        viewModel.shareHouse("house", "Дом")

        assertEquals(1, api.sites.size)
        assertEquals("site1", viewModel.state.value.openSiteId)
    }

    @Test
    fun `deleted shared site is created again`() = runTest {
        links.link("+79000000001", "house", "gone")

        viewModel.shareHouse("house", "Дом")

        assertEquals("site1", links.siteFor("+79000000001", "house"))
    }

    @Test
    fun `expired session signs out`() = runTest {
        api.failure = ApiException("Войдите заново", 401)

        viewModel.refresh()

        assertNull(store.session)
        assertFalse(viewModel.state.value.signedIn)
    }

    @Test
    fun `network error keeps the session`() = runTest {
        api.failure = ApiException("Нет связи с сервером")

        viewModel.refresh()

        assertEquals("Нет связи с сервером", viewModel.state.value.error)
        assertTrue(viewModel.state.value.signedIn)
    }

    @Test
    fun `owner is recognised and invites a normalized number`() = runTest {
        api.sites.add(Site("s", "Дом", "me"))
        api.members.add(Member("me", "+79000000001", "", true))
        val site = SiteViewModel("s", api, store)

        site.refresh()
        site.invite("8 912 345-67-89")

        assertTrue(site.state.value.isOwner)
        assertEquals(listOf("+79123456789"), api.invited)
    }

    @Test
    fun `screen closes when the site is gone`() = runTest {
        val site = SiteViewModel("s", api, store)

        site.refresh()

        assertTrue(site.state.value.closed)
    }
}
