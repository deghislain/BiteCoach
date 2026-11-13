package com.bitecoach.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.bitecoach.domain.repository.AuthRepository

class LoginUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var loginUseCase: LoginUseCase

    @Before
    fun setUp() {
        authRepository = mockk()
        loginUseCase   = LoginUseCase(authRepository)
    }

    @Test
    fun `invoke with valid credentials calls repository and returns uid`() = runTest {
        coEvery { authRepository.login("user@example.com", "password123") } returns "uid-abc"

        val result = loginUseCase("user@example.com", "password123")

        assertEquals("uid-abc", result)
        coVerify(exactly = 1) { authRepository.login("user@example.com", "password123") }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with blank email throws`() = runTest {
        loginUseCase("", "password123")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with blank password throws`() = runTest {
        loginUseCase("user@example.com", "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with invalid email format throws`() = runTest {
        loginUseCase("not-an-email", "password123")
    }

    @Test
    fun `invoke trims whitespace from email before calling repository`() = runTest {
        coEvery { authRepository.login("user@example.com", "password123") } returns "uid-xyz"

        loginUseCase("  user@example.com  ", "password123")

        coVerify { authRepository.login("user@example.com", "password123") }
    }

    @Test
    fun `invoke propagates repository exception`() = runTest {
        coEvery { authRepository.login(any(), any()) } throws RuntimeException("Firebase error")

        val ex = runCatching { loginUseCase("user@example.com", "password123") }.exceptionOrNull()
        assertTrue(ex is RuntimeException)
        assertEquals("Firebase error", ex?.message)
    }
}
