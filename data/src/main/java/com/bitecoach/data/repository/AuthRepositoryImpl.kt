package com.bitecoach.data.repository

import com.bitecoach.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
) : AuthRepository {

    override suspend fun login(email: String, password: String): String {
        val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        return result.user?.uid ?: error("Login succeeded but UID was null")
    }

    override suspend fun register(email: String, password: String): String {
        val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        return result.user?.uid ?: error("Registration succeeded but UID was null")
    }

    override suspend fun logout() {
        firebaseAuth.signOut()
    }

    override fun currentUserId(): String? = firebaseAuth.currentUser?.uid

    override fun isLoggedIn(): Boolean = firebaseAuth.currentUser != null
}
