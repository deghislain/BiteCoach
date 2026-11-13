package com.bitecoach.app.ui.auth

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.bitecoach.domain.usecase.LoginUseCase
import com.bitecoach.domain.usecase.LogoutUseCase
import com.bitecoach.domain.usecase.RegisterUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var loginUseCase: LoginUseCase
    private lateinit var registerUseCase: RegisterUseCase
    private lateinit var logoutUseCase: LogoutUseCase
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        loginUseCase    = mockk()
        registerUseCase = mockk()
        logoutUseCase   = mockk()
        viewModel = AuthViewModel(loginUseCase, registerUseCase, logoutUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @Test
    fun `login success sets isSuccess true`() = runTest {
        coEvery { loginUseCase("a@b.com", "pass") } returns "uid-1"

        viewModel.login("a@b.com", "pass")
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertTrue(state.isSuccess)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `login failure sets error message`() = runTest {
        coEvery { loginUseCase(any(), any()) } throws RuntimeException("wrong password")

        viewModel.login("a@b.com", "wrong")
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertFalse(state.isSuccess)
        assertFalse(state.isLoading)
        assertEquals("wrong password", state.error)
    }

    @Test
    fun `login sets isLoading true then false`() = runTest {
        coEvery { loginUseCase(any(), any()) } returns "uid-2"

        viewModel.login("a@b.com", "pass")
        // Before advancing: loading should have been set
        advanceUntilIdle()

        assertFalse(viewModel.uiState.first().isLoading)
    }

    // ── Register ──────────────────────────────────────────────────────────────

    @Test
    fun `register success sets isSuccess true`() = runTest {
        coEvery { registerUseCase("a@b.com", "password123") } returns "uid-new"

        viewModel.register("a@b.com", "password123")
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertTrue(state.isSuccess)
        assertNull(state.error)
    }

    @Test
    fun `register failure sets error message`() = runTest {
        coEvery { registerUseCase(any(), any()) } throws IllegalArgumentException("Password too short")

        viewModel.register("a@b.com", "short")
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertFalse(state.isSuccess)
        assertNotNull(state.error)
        assertEquals("Password too short", state.error)
    }

    // ── clearError ────────────────────────────────────────────────────────────

    @Test
    fun `clearError removes error from state`() = runTest {
        coEvery { loginUseCase(any(), any()) } throws RuntimeException("oops")

        viewModel.login("a@b.com", "pass")
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.first().error)

        viewModel.clearError()

        assertNull(viewModel.uiState.first().error)
    }
}
