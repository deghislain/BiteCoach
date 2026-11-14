package com.bitecoach.data.repository

import com.bitecoach.data.security.SecureTokenStore
import com.bitecoach.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val secureTokenStore: SecureTokenStore,
) : AuthRepository {

    override suspend fun login(email: String, password: String): String {
        val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        val user   = result.user ?: error("Login succeeded but user was null")
        // Persist ID token for AuthInterceptor
        val token  = user.getIdToken(false).await().token
        if (token != null) secureTokenStore.saveIdToken(token)
        return user.uid
    }

    override suspend fun register(email: String, password: String): String {
        val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        val user   = result.user ?: error("Registration succeeded but user was null")
        val token  = user.getIdToken(false).await().token
        if (token != null) secureTokenStore.saveIdToken(token)
        return user.uid
    }

    override suspend fun logout() {
        secureTokenStore.clearAll()
        firebaseAuth.signOut()
    }

    override fun currentUserId(): String?    = firebaseAuth.currentUser?.uid
    override fun currentUserEmail(): String? = firebaseAuth.currentUser?.email
    override fun isLoggedIn(): Boolean       = firebaseAuth.currentUser != null
}
