package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class LoadProfileUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) {
    /** Emits the current user's profile, or `null` if not found. Returns empty flow if not logged in. */
    operator fun invoke(): Flow<User?> {
        val userId = authRepository.currentUserId() ?: return flowOf(null)
        return userRepository.getUser(userId)
    }
}

class SaveProfileUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) {
    /**
     * Validates and persists the user profile.
     * @throws IllegalArgumentException on validation failures.
     */
    suspend operator fun invoke(
        name: String,
        ageText: String,
        weightText: String,
        illnessesText: String,
        dietGoal: DietGoal,
        familyMembers: List<FamilyMember>,
    ) {
        val userId = authRepository.currentUserId()
            ?: error("Not logged in")
        val email = authRepository.currentUserEmail() ?: ""

        require(name.isNotBlank())         { "Name must not be blank" }
        val age = ageText.toIntOrNull()
        require(age != null && age > 0)    { "Age must be a positive number" }
        val weight = weightText.toDoubleOrNull()
        require(weight != null && weight > 0) { "Weight must be a positive number" }

        val illnesses = illnessesText
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        // Preserve any previously saved postalCode/locale — profile save must not
        // overwrite location settings the user configured in the Settings screen.
        val existing = userRepository.getUser(userId).firstOrNull()

        userRepository.saveUser(
            User(
                id            = userId,
                email         = email,
                name          = name.trim(),
                age           = age,
                weightKg      = weight,
                illnesses     = illnesses,
                dietGoal      = dietGoal,
                // ensure every member carries the correct userId (new rows have empty string)
                familyMembers = familyMembers.map { it.copy(userId = userId) },
                postalCode      = existing?.postalCode      ?: "",
                locale          = existing?.locale          ?: "en-CA",
                scrapeDayOfWeek = existing?.scrapeDayOfWeek ?: 1,
                scrapeHour      = existing?.scrapeHour      ?: 8,
                scrapeMinute    = existing?.scrapeMinute    ?: 0,
            )
        )
    }
}
