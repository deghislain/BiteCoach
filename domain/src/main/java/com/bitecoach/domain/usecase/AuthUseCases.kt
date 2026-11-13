package com.bitecoach.domain.usecase

import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.UserRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(private val authRepository: AuthRepository) {
    /** Returns Firebase UID. Throws [IllegalArgumentException] on blank input. */
    suspend operator fun invoke(email: String, password: String): String {
        require(email.isNotBlank())    { "Email must not be blank" }
        require(password.isNotBlank()) { "Password must not be blank" }
        require(android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            "Email is not valid"
        }
        return authRepository.login(email.trim(), password)
    }
}

class RegisterUseCase @Inject constructor(private val authRepository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): String {
        require(email.isNotBlank())       { "Email must not be blank" }
        require(password.length >= 8)     { "Password must be at least 8 characters" }
        require(android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            "Email is not valid"
        }
        return authRepository.register(email.trim(), password)
    }
}

class LogoutUseCase @Inject constructor(private val authRepository: AuthRepository) {
    suspend operator fun invoke() = authRepository.logout()
}
