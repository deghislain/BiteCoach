package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.CoachMessage
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.ChatRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AskNutritionCoachUseCaseTest {

    private lateinit var groqRepository: GroqRepository
    private lateinit var userRepository: UserRepository
    private lateinit var groceryRepository: GroceryRepository
    private lateinit var chatRepository: ChatRepository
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
        groqRepository  = mockk()
        userRepository  = mockk()
        groceryRepository = mockk()
        chatRepository  = mockk()

        // Default stubs for all tests
        coEvery { userRepository.getUser("uid-1") } returns flowOf(testUser)
        // No grocery lists by default → list context is null
        every { groceryRepository.getAllLists("uid-1") } returns flowOf(emptyList())
        // No prior history by default
        coEvery { chatRepository.getRecentForGroq("uid-1") } returns emptyList()
        coEvery { chatRepository.save(any()) } returns Unit
        coEvery { chatRepository.count("uid-1") } returns 2   // below HARD_LIMIT
        // chatWithHistory is the path the use-case always takes now
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } returns "default reply"

        useCase = AskNutritionCoachUseCase(
            groqRepository  = groqRepository,
            userRepository  = userRepository,
            groceryRepository = groceryRepository,
            chatRepository  = chatRepository,
        )
    }

    @Test
    fun `forwards question to groq and returns reply`() = runTest {
        coEvery {
            groqRepository.chatWithHistory(any(), any(), any())
        } returns "Great question! Eat more fibre."

        val result = useCase(userId = "uid-1", question = "How much fibre should I eat?")

        assertEquals("Great question! Eat more fibre.", result)
    }

    @Test
    fun `system prompt contains user diet goal`() = runTest {
        var capturedSystem = ""
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } answers {
            capturedSystem = firstArg()
            "ok"
        }

        useCase(userId = "uid-1", question = "Any tips?")

        assert(capturedSystem.contains("lose weight")) {
            "System prompt should include diet goal but was:\n$capturedSystem"
        }
    }

    @Test
    fun `system prompt contains illness`() = runTest {
        var capturedSystem = ""
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } answers {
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
        var capturedUserMsg = ""
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } answers {
            capturedUserMsg = thirdArg()
            "ok"
        }
        val facts = NutritionFacts(calories = 350.0, proteinG = 10.0)

        useCase(userId = "uid-1", question = "Is this good?", context = facts)

        assert(capturedUserMsg.contains("350")) {
            "User message should contain calorie count but was:\n$capturedUserMsg"
        }
        assert(capturedUserMsg.contains("Is this good?")) {
            "User message should contain the original question but was:\n$capturedUserMsg"
        }
    }

    @Test
    fun `when no context provided user message is passed through unchanged`() = runTest {
        var capturedUserMsg = ""
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } answers {
            capturedUserMsg = thirdArg()
            "ok"
        }

        useCase(userId = "uid-1", question = "What is a healthy breakfast?")

        assertEquals("What is a healthy breakfast?", capturedUserMsg)
    }

    @Test
    fun `groq is called exactly once per invocation`() = runTest {
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } returns "reply"

        useCase(userId = "uid-1", question = "Test question")

        coVerify(exactly = 1) { groqRepository.chatWithHistory(any(), any(), any()) }
    }

    @Test
    fun `prior history is passed to groq in chronological order`() = runTest {
        val history = listOf(
            CoachMessage(id = 1, userId = "uid-1", role = "user",      content = "Hello coach"),
            CoachMessage(id = 2, userId = "uid-1", role = "assistant", content = "Hi! How can I help?"),
        )
        coEvery { chatRepository.getRecentForGroq("uid-1") } returns history

        var capturedHistory: List<CoachMessage> = emptyList()
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } answers {
            capturedHistory = secondArg()
            "reply"
        }

        useCase(userId = "uid-1", question = "What should I eat?")

        assertEquals(2, capturedHistory.size)
        assertEquals("user",      capturedHistory[0].role)
        assertEquals("assistant", capturedHistory[1].role)
        assertEquals("Hello coach",       capturedHistory[0].content)
        assertEquals("Hi! How can I help?", capturedHistory[1].content)
    }

    @Test
    fun `both user and assistant turns are persisted after groq reply`() = runTest {
        coEvery { groqRepository.chatWithHistory(any(), any(), any()) } returns "Eat more vegetables."

        useCase(userId = "uid-1", question = "What should I eat?")

        // save() must be called twice — once for user turn, once for assistant turn
        coVerify(exactly = 2) { chatRepository.save(any()) }
        coVerify { chatRepository.save(match { it.role == "user" && it.content.contains("What should I eat?") }) }
        coVerify { chatRepository.save(match { it.role == "assistant" && it.content == "Eat more vegetables." }) }
    }
}
