package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SaveProfileUseCaseTest {

    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: SaveProfileUseCase

    @Before
    fun setUp() {
        userRepository = mockk(relaxed = true)
        authRepository = mockk()
        every { authRepository.currentUserId() }    returns "uid-123"
        every { authRepository.currentUserEmail() } returns "test@example.com"
        useCase = SaveProfileUseCase(userRepository, authRepository)
    }

    @Test
    fun `valid input saves user with correct fields`() = runTest {
        val saved = slot<User>()
        coEvery { userRepository.saveUser(capture(saved)) } returns Unit

        useCase("Alice", "30", "65.5", "", DietGoal.LOSE_WEIGHT, emptyList())

        with(saved.captured) {
            assertEquals("Alice",             name)
            assertEquals(30,                  age)
            assertEquals(65.5,                weightKg, 0.001)
            assertEquals(DietGoal.LOSE_WEIGHT, dietGoal)
            assertEquals("uid-123",           id)
            assertEquals("test@example.com",  email)
        }
    }

    @Test
    fun `illnesses string is split and trimmed`() = runTest {
        val saved = slot<User>()
        coEvery { userRepository.saveUser(capture(saved)) } returns Unit

        useCase("Bob", "25", "80.0", " diabetes , hypertension ", DietGoal.EAT_HEALTHIER, emptyList())

        assertEquals(listOf("diabetes", "hypertension"), saved.captured.illnesses)
    }

    @Test
    fun `family members get userId injected`() = runTest {
        val saved = slot<User>()
        coEvery { userRepository.saveUser(capture(saved)) } returns Unit
        val members = listOf(FamilyMember(userId = "", name = "Child", age = 10, weightKg = 35.0))

        useCase("Bob", "40", "80.0", "", DietGoal.EAT_HEALTHIER, members)

        assertEquals("uid-123", saved.captured.familyMembers.first().userId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `blank name throws`() = runTest {
        useCase("", "30", "65.0", "", DietGoal.EAT_HEALTHIER, emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `non-numeric age throws`() = runTest {
        useCase("Alice", "abc", "65.0", "", DietGoal.EAT_HEALTHIER, emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero age throws`() = runTest {
        useCase("Alice", "0", "65.0", "", DietGoal.EAT_HEALTHIER, emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `non-numeric weight throws`() = runTest {
        useCase("Alice", "30", "heavy", "", DietGoal.EAT_HEALTHIER, emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `zero weight throws`() = runTest {
        useCase("Alice", "30", "0", "", DietGoal.EAT_HEALTHIER, emptyList())
    }

    @Test(expected = IllegalStateException::class)
    fun `not logged in throws`() = runTest {
        every { authRepository.currentUserId() } returns null
        useCase("Alice", "30", "65.0", "", DietGoal.EAT_HEALTHIER, emptyList())
    }
}

class LoadProfileUseCaseTest {

    private lateinit var userRepository: UserRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var useCase: LoadProfileUseCase

    @Before
    fun setUp() {
        userRepository = mockk()
        authRepository = mockk()
        useCase = LoadProfileUseCase(userRepository, authRepository)
    }

    @Test
    fun `returns user flow when logged in`() = runTest {
        val user = User("uid-1", "a@b.com", "Alice", 30, 65.0)
        every { authRepository.currentUserId() }         returns "uid-1"
        every { userRepository.getUser("uid-1") }        returns flowOf(user)

        val result = mutableListOf<User?>()
        useCase().collect { result.add(it) }

        assertEquals(listOf(user), result)
    }

    @Test
    fun `returns flow of null when not logged in`() = runTest {
        every { authRepository.currentUserId() } returns null

        val result = mutableListOf<User?>()
        useCase().collect { result.add(it) }

        assertEquals(listOf<User?>(null), result)
    }
}
