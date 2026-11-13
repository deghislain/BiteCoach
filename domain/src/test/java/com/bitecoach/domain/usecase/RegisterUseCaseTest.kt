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

class RegisterUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var registerUseCase: RegisterUseCase

    @Before
    fun setUp() {
        authRepository  = mockk()
        registerUseCase = RegisterUseCase(authRepository)
    }

    @Test
    fun `invoke with valid credentials calls repository and returns uid`() = runTest {
        coEvery { authRepository.register("user@example.com", "securePass1") } returns "uid-new"

        val result = registerUseCase("user@example.com", "securePass1")

        assertEquals("uid-new", result)
        coVerify(exactly = 1) { authRepository.register("user@example.com", "securePass1") }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with blank email throws`() = runTest {
        registerUseCase("", "securePass1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with password shorter than 8 chars throws`() = runTest {
        registerUseCase("user@example.com", "short")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invoke with invalid email format throws`() = runTest {
        registerUseCase("not-an-email", "securePass1")
    }

    @Test
    fun `invoke with exactly 8 char password succeeds`() = runTest {
        coEvery { authRepository.register("user@example.com", "12345678") } returns "uid-ok"

        val result = registerUseCase("user@example.com", "12345678")

        assertEquals("uid-ok", result)
    }

    @Test
    fun `invoke trims email whitespace`() = runTest {
        coEvery { authRepository.register("user@example.com", "securePass1") } returns "uid-trim"

        registerUseCase("  user@example.com  ", "securePass1")

        coVerify { authRepository.register("user@example.com", "securePass1") }
    }
}
