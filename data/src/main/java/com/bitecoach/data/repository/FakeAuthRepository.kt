package com.bitecoach.data.repository

import com.bitecoach.domain.repository.AuthRepository
import java.util.UUID
import javax.inject.Inject

/**
 * In-memory AuthRepository used during development / offline testing.
 *
 * Rules:
 *  - register(email, password) succeeds for any non-blank email/password
 *    and stores the account in memory for the lifetime of the process.
 *  - login(email, password) succeeds only if the same email+password were
 *    previously registered (or pre-seeded in [SEED_ACCOUNTS]).
 *  - Duplicate registration for an already-registered email throws, mirroring
 *    the Firebase behaviour the rest of the app expects.
 *  - Returns deterministic UUIDs derived from the email so the UID is stable
 *    across login/register calls within the same process.
 */
class FakeAuthRepository @Inject constructor() : AuthRepository {

    private data class Account(val email: String, val password: String, val uid: String)

    private val accounts = mutableMapOf<String, Account>().also { map ->
        SEED_ACCOUNTS.forEach { map[it.email] = it }
    }
    private var currentUid: String?   = null
    private var currentEmail: String? = null

    override suspend fun register(email: String, password: String): String {
        if (accounts.containsKey(email)) {
            error("The email address is already in use by another account.")
        }
        val uid = UUID.nameUUIDFromBytes(email.toByteArray()).toString()
        accounts[email] = Account(email, password, uid)
        currentUid   = uid
        currentEmail = email
        return uid
    }

    override suspend fun login(email: String, password: String): String {
        val account = accounts[email]
            ?: error("There is no user record corresponding to this email.")
        if (account.password != password) {
            error("The password is invalid.")
        }
        currentUid   = account.uid
        currentEmail = account.email
        return account.uid
    }

    override suspend fun logout() {
        currentUid   = null
        currentEmail = null
    }

    override fun currentUserId(): String?    = currentUid
    override fun currentUserEmail(): String? = currentEmail

    override fun isLoggedIn(): Boolean = currentUid != null

    companion object {
        /** Pre-seeded dev accounts — add more here as needed. */
        private val SEED_ACCOUNTS = listOf(
            Account("dev@bitecoach.com", "password123", "fake-uid-dev-001"),
        )
    }
}
