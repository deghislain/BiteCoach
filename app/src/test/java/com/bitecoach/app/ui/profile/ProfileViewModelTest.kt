package com.bitecoach.app.ui.profile

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember
import com.bitecoach.domain.model.User
import com.bitecoach.domain.usecase.LoadProfileUseCase
import com.bitecoach.domain.usecase.SaveProfileUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var loadProfileUseCase: LoadProfileUseCase
    private lateinit var saveProfileUseCase: SaveProfileUseCase
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        loadProfileUseCase = mockk()
        saveProfileUseCase = mockk(relaxed = true)
        // Default: no existing profile
        every { loadProfileUseCase() } returns flowOf(null)
        viewModel = ProfileViewModel(loadProfileUseCase, saveProfileUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Init / load ───────────────────────────────────────────────────────────

    @Test
    fun `init loads existing profile into state`() = runTest {
        val user = User("uid-1", "a@b.com", "Alice", 30, 65.5,
            listOf("diabetes"), DietGoal.LOSE_WEIGHT, emptyList())
        every { loadProfileUseCase() } returns flowOf(user)
        viewModel = ProfileViewModel(loadProfileUseCase, saveProfileUseCase)

        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Alice",              state.name)
        assertEquals("30",                 state.age)
        assertEquals("65.5",               state.weight)
        assertEquals("diabetes",           state.illnesses)
        assertEquals(DietGoal.LOSE_WEIGHT, state.dietGoal)
    }

    @Test
    fun `init with no profile leaves state at defaults`() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertTrue(state.name.isEmpty())
        assertTrue(state.age.isEmpty())
        assertFalse(state.saved)
        assertNull(state.error)
    }

    // ── Field mutations ───────────────────────────────────────────────────────

    @Test
    fun `onNameChange updates name and clears error`() = runTest {
        viewModel.onNameChange("Bob")
        assertEquals("Bob", viewModel.uiState.first().name)
        assertNull(viewModel.uiState.first().error)
    }

    @Test
    fun `onAgeChange updates age`() = runTest {
        viewModel.onAgeChange("25")
        assertEquals("25", viewModel.uiState.first().age)
    }

    @Test
    fun `onWeightChange updates weight`() = runTest {
        viewModel.onWeightChange("80.5")
        assertEquals("80.5", viewModel.uiState.first().weight)
    }

    @Test
    fun `onDietGoalChange updates diet goal`() = runTest {
        viewModel.onDietGoalChange(DietGoal.GAIN_WEIGHT)
        assertEquals(DietGoal.GAIN_WEIGHT, viewModel.uiState.first().dietGoal)
    }

    // ── Family members ────────────────────────────────────────────────────────

    @Test
    fun `addFamilyMember appends blank member`() = runTest {
        viewModel.addFamilyMember()
        assertEquals(1, viewModel.uiState.first().familyMembers.size)
    }

    @Test
    fun `removeFamilyMember removes correct index`() = runTest {
        viewModel.addFamilyMember()
        viewModel.addFamilyMember()
        viewModel.removeFamilyMember(0)
        assertEquals(1, viewModel.uiState.first().familyMembers.size)
    }

    @Test
    fun `updateFamilyMember replaces member at index`() = runTest {
        viewModel.addFamilyMember()
        val updated = FamilyMember(userId = "uid-1", name = "Child", age = 10, weightKg = 30.0)
        viewModel.updateFamilyMember(0, updated)
        assertEquals("Child", viewModel.uiState.first().familyMembers.first().name)
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    @Test
    fun `save success sets saved true and clears loading`() = runTest {
        coEvery { saveProfileUseCase(any(), any(), any(), any(), any(), any()) } returns Unit
        viewModel.onNameChange("Alice")
        viewModel.onAgeChange("30")
        viewModel.onWeightChange("65.0")

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertTrue(state.saved)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `save failure sets error and clears loading`() = runTest {
        coEvery { saveProfileUseCase(any(), any(), any(), any(), any(), any()) } throws
            IllegalArgumentException("Age must be a positive number")

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertFalse(state.saved)
        assertFalse(state.isLoading)
        assertNotNull(state.error)
        assertEquals("Age must be a positive number", state.error)
    }

    @Test
    fun `save delegates to use case with correct arguments`() = runTest {
        coEvery { saveProfileUseCase(any(), any(), any(), any(), any(), any()) } returns Unit
        viewModel.onNameChange("Carol")
        viewModel.onAgeChange("40")
        viewModel.onWeightChange("70.0")
        viewModel.onIllnessesChange("asthma")
        viewModel.onDietGoalChange(DietGoal.GAIN_WEIGHT)

        viewModel.save()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            saveProfileUseCase(
                name          = "Carol",
                ageText       = "40",
                weightText    = "70.0",
                illnessesText = "asthma",
                dietGoal      = DietGoal.GAIN_WEIGHT,
                familyMembers = emptyList(),
            )
        }
    }
}
