package com.bitecoach.data.repository

import com.bitecoach.data.security.SecureTokenStore
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GetTokenResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryImplTest {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var secureTokenStore: SecureTokenStore
    private lateinit var repository: AuthRepositoryImpl

    // Reusable mocks
    private val mockUser: FirebaseUser     = mockk(relaxed = true)
    private val mockAuthResult: AuthResult = mockk()
    private val mockTokenResult: GetTokenResult = mockk()

    @Before
    fun setUp() {
        firebaseAuth      = mockk(relaxed = true)
        secureTokenStore  = mockk(relaxed = true)
        repository        = AuthRepositoryImpl(firebaseAuth, secureTokenStore)

        every { mockAuthResult.user }       returns mockUser
        every { mockUser.uid }              returns "test-uid"
        every { mockTokenResult.token }     returns "id-token-abc"
    }

    @Test
    fun `login returns uid and saves id token`() = runTest {
        every { firebaseAuth.signInWithEmailAndPassword(any(), any()) } returns Tasks.forResult(mockAuthResult)
        every { mockUser.getIdToken(false) } returns Tasks.forResult(mockTokenResult)

        val uid = repository.login("a@b.com", "pass")

        assertEquals("test-uid", uid)
        verify { secureTokenStore.saveIdToken("id-token-abc") }
    }

    @Test(expected = IllegalStateException::class)
    fun `login throws when user is null`() = runTest {
        val nullUserResult: AuthResult = mockk()
        every { nullUserResult.user } returns null
        every { firebaseAuth.signInWithEmailAndPassword(any(), any()) } returns Tasks.forResult(nullUserResult)

        repository.login("a@b.com", "pass")
    }

    @Test
    fun `register returns uid and saves id token`() = runTest {
        every { firebaseAuth.createUserWithEmailAndPassword(any(), any()) } returns Tasks.forResult(mockAuthResult)
        every { mockUser.getIdToken(false) } returns Tasks.forResult(mockTokenResult)

        val uid = repository.register("a@b.com", "password123")

        assertEquals("test-uid", uid)
        verify { secureTokenStore.saveIdToken("id-token-abc") }
    }

    @Test
    fun `logout clears token store and signs out`() = runTest {
        repository.logout()

        verify(exactly = 1) { secureTokenStore.clearAll() }
        verify(exactly = 1) { firebaseAuth.signOut() }
    }

    @Test
    fun `isLoggedIn returns false when no current user`() {
        every { firebaseAuth.currentUser } returns null
        assertFalse(repository.isLoggedIn())
    }

    @Test
    fun `isLoggedIn returns true when current user exists`() {
        every { firebaseAuth.currentUser } returns mockUser
        assertTrue(repository.isLoggedIn())
    }

    @Test
    fun `currentUserId returns null when not logged in`() {
        every { firebaseAuth.currentUser } returns null
        assertNull(repository.currentUserId())
    }

    @Test
    fun `currentUserId returns uid when logged in`() {
        every { firebaseAuth.currentUser } returns mockUser
        assertEquals("test-uid", repository.currentUserId())
    }
}
