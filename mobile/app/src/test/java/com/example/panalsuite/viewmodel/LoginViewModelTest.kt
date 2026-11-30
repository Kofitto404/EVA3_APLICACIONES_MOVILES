package com.example.panalsuite.viewmodel

import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.repository.AuthRepository
import com.example.panalsuite.util.MainDispatcherRule
import com.example.panalsuite.util.commonUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val viewModel = LoginViewModel(auth)

    @Test
    fun `initial state is idle`() {
        assertEquals(LoginUiState(), viewModel.state.value)
    }

    @Test
    fun `blank identifier shows an error without calling the server`() {
        viewModel.login("   ", "clave")
        assertEquals("Ingresa tu correo y contraseña", viewModel.state.value.error)
        coVerify(exactly = 0) { auth.login(any(), any()) }
    }

    @Test
    fun `empty password shows an error without calling the server`() {
        viewModel.login("ana@x.cl", "")
        assertEquals("Ingresa tu correo y contraseña", viewModel.state.value.error)
        coVerify(exactly = 0) { auth.login(any(), any()) }
    }

    @Test
    fun `successful login exposes the user`() {
        coEvery { auth.login("ana@x.cl", "clave") } returns ApiResult.Success(commonUser)

        viewModel.login("ana@x.cl", "clave")

        val state = viewModel.state.value
        assertEquals(commonUser, state.user)
        assertFalse(state.loading)
        assertNull(state.error)
    }

    @Test
    fun `failed login exposes the server message`() {
        coEvery { auth.login(any(), any()) } returns ApiResult.Failure("Credenciales inválidas", 401)

        viewModel.login("ana@x.cl", "mala")

        val state = viewModel.state.value
        assertEquals("Credenciales inválidas", state.error)
        assertNull(state.user)
        assertFalse(state.loading)
    }

    @Test
    fun `a second login is ignored while the first one is loading`() {
        val gate = CompletableDeferred<ApiResult<com.example.panalsuite.model.User>>()
        coEvery { auth.login(any(), any()) } coAnswers { gate.await() }

        viewModel.login("ana@x.cl", "clave")
        assertTrue(viewModel.state.value.loading)
        viewModel.login("ana@x.cl", "clave")

        gate.complete(ApiResult.Success(commonUser))
        coVerify(exactly = 1) { auth.login(any(), any()) }
        assertEquals(commonUser, viewModel.state.value.user)
    }

    @Test
    fun `consumeLogin resets the state`() {
        coEvery { auth.login(any(), any()) } returns ApiResult.Success(commonUser)
        viewModel.login("ana@x.cl", "clave")

        viewModel.consumeLogin()

        assertEquals(LoginUiState(), viewModel.state.value)
    }
}
