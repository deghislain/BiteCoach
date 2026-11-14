package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AskNutritionCoachUseCaseTest {

    private lateinit var groqRepository: GroqRepository
    private lateinit var userRepository: UserRepository
    private lateinit var useCase: AskNutritionCoachUseCase

    private val testUser = User(
        id        = "uid-1",
        email     = "alice@example.com",
        name      = "Alice",
        age       = 30,
        weightKg  = 65.0,
        illnesses = listOf("diabetes"),
        dietGoal  = DietGoal.LOSE_WEIGHT,
    )

    @Before
    fun setUp() {
        groqRepository = mockk()
        userRepository = mockk()
        coEvery { userRepository.getUser("uid-1") } returns flowOf(testUser)
        useCase = AskNutritionCoachUseCase(groqRepository, userRepository)
    }

    @Test
    fun `forwards question to groq and returns reply`() = runTest {
        coEvery { groqRepository.chat(any(), any()) } returns "Great question! Eat more fibre."

        val result = useCase(userId = "uid-1", question = "How much fibre should I eat?")

        assertEquals("Great question! Eat more fibre.", result)
    }

    @Test
    fun `system prompt contains user diet goal`() = runTest {
        var capturedSystem = ""
        coEvery { groqRepository.chat(any(), any()) } answers {
            capturedSystem = firstArg()
            "ok"
        }

        useCase(userId = "uid-1", question = "Any tips?")

        assert(capturedSystem.contains("LOSE_WEIGHT")) {
            "System prompt should include diet goal but was:\n$capturedSystem"
        }
    }

    @Test
    fun `system prompt contains illness`() = runTest {
        var capturedSystem = ""
        coEvery { groqRepository.chat(any(), any()) } answers {
            capturedSystem = firstArg()
            "ok"
        }

        useCase(userId = "uid-1", question = "Is bread ok?")

        assert(capturedSystem.contains("diabetes")) {
            "System prompt should contain illness but was:\n$capturedSystem"
        }
    }

    @Test
    fun `nutrition context is prepended to user message when provided`() = runTest {
        var capturedUser = ""
        coEvery { groqRepository.chat(any(), any()) } answers {
            capturedUser = secondArg()
            "ok"
        }
        val facts = NutritionFacts(calories = 350.0, proteinG = 10.0)

        useCase(userId = "uid-1", question = "Is this good?", context = facts)

        assert(capturedUser.contains("350")) {
            "User message should contain calorie count but was:\n$capturedUser"
        }
        assert(capturedUser.contains("Is this good?")) {
            "User message should contain the original question but was:\n$capturedUser"
        }
    }

    @Test
    fun `when no context provided user message is passed through unchanged`() = runTest {
        var capturedUser = ""
        coEvery { groqRepository.chat(any(), any()) } answers {
            capturedUser = secondArg()
            "ok"
        }

        useCase(userId = "uid-1", question = "What is a healthy breakfast?")

        assertEquals("What is a healthy breakfast?", capturedUser)
    }

    @Test
    fun `groq is called exactly once per invocation`() = runTest {
        coEvery { groqRepository.chat(any(), any()) } returns "reply"

        useCase(userId = "uid-1", question = "Test question")

        coVerify(exactly = 1) { groqRepository.chat(any(), any()) }
    }
}
