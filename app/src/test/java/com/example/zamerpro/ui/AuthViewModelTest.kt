package com.example.zamerpro.ui

import com.example.zamerpro.data.auth.AuthApi
import com.example.zamerpro.data.auth.AuthException
import com.example.zamerpro.data.auth.Session
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.di.Result
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.auth.AuthStep
import com.example.zamerpro.ui.auth.AuthViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private class FakeApi : AuthApi {
        var requestedPhone: String? = null
        var verifyResult: Result<String> = Result.Success("token")
        var deleteResult: Result<Unit> = Result.Success(Unit)

        override suspend fun requestCode(phone: String): Result<Unit> {
            requestedPhone = phone
            return Result.Success(Unit)
        }

        override suspend fun verify(phone: String, code: String) = verifyResult
        override suspend fun logout(token: String): Result<Unit> =
            Result.Error(AuthException("Нет связи с сервером"))

        override suspend fun deleteAccount(token: String) = deleteResult
    }

    private class MemoryStore(var session: Session? = null) : SessionStore {
        override fun load() = session
        override fun save(session: Session) {
            this.session = session
        }
        override fun clear() {
            session = null
        }
    }

    private val api = FakeApi()
    private val store = MemoryStore()

    private fun enterCode() = AuthViewModel(api, store).apply {
        onPhoneChange("8 912 345-67-89")
        requestCode()
        onCodeChange("123456")
    }

    @Test
    fun `code login saves the session`() = runTest {
        val viewModel = enterCode()

        viewModel.confirmCode()

        assertEquals("+79123456789", api.requestedPhone)
        assertEquals(Session("+79123456789", "token"), store.session)
        assertEquals(AuthStep.SIGNED_IN, viewModel.state.value.step)
    }

    @Test
    fun `wrong code keeps the user on the code step`() = runTest {
        api.verifyResult = Result.Error(AuthException("Неверный код", 401))
        val viewModel = enterCode()

        viewModel.confirmCode()

        assertEquals(AuthStep.CODE, viewModel.state.value.step)
        assertEquals("Неверный код", viewModel.state.value.error)
        assertNull(store.session)
    }

    @Test
    fun `bad number is not sent to the server`() = runTest {
        val viewModel = AuthViewModel(api, store)
        viewModel.onPhoneChange("123")

        viewModel.requestCode()

        assertNull(api.requestedPhone)
        assertEquals(AuthStep.PHONE, viewModel.state.value.step)
    }

    @Test
    fun `logout works without a server`() = runTest {
        store.session = Session("+79123456789", "token")
        val viewModel = AuthViewModel(api, store)

        viewModel.logout()

        assertNull(store.session)
        assertEquals(AuthStep.PHONE, viewModel.state.value.step)
    }

    @Test
    fun `failed account deletion keeps the session`() = runTest {
        store.session = Session("+79123456789", "token")
        api.deleteResult = Result.Error(AuthException("Нет связи с сервером"))
        val viewModel = AuthViewModel(api, store)

        viewModel.deleteAccount()

        assertEquals("token", store.session?.token)
        assertEquals(AuthStep.SIGNED_IN, viewModel.state.value.step)
    }
}
