package com.bitecoach.domain.usecase

import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.UserRepository
import javax.inject.Inject

/** RFC-5322-compatible email regex; works on JVM and Android without framework classes. */
private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

class LoginUseCase @Inject constructor(private val authRepository: AuthRepository) {
    /** Returns Firebase UID. Throws [IllegalArgumentException] on blank input. */
    suspend operator fun invoke(email: String, password: String): String {
        require(email.isNotBlank())            { "Email must not be blank" }
        require(password.isNotBlank())         { "Password must not be blank" }
        require(email.trim().matches(EMAIL_REGEX)) { "Email is not valid" }
        return authRepository.login(email.trim(), password)
    }
}

class RegisterUseCase @Inject constructor(private val authRepository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): String {
        require(email.isNotBlank())                { "Email must not be blank" }
        require(password.length >= 8)              { "Password must be at least 8 characters" }
        require(email.trim().matches(EMAIL_REGEX)) { "Email is not valid" }
        return authRepository.register(email.trim(), password)
    }
}

class LogoutUseCase @Inject constructor(private val authRepository: AuthRepository) {
    suspend operator fun invoke() = authRepository.logout()
}
