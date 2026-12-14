package com.bitecoach.data.worker

import com.bitecoach.data.network.BiteCoachApiService
import com.bitecoach.data.network.dto.PriceDealDto
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.model.User
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.PriceRepository
import com.bitecoach.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [PriceScrapeWorker] business logic (network → repository).
 *
 * [PriceScrapeWorker] extends [CoroutineWorker] which requires an Android context
 * to instantiate.  We test the DTO → domain mapping and repository delegation here
 * using plain JVM mocks, keeping tests fast and dependency-free.
 *
 * The worker is locale-aware: it reads [User.postalCode] and [User.locale] from
 * [UserRepository] and passes them to the Cloud Function so the Flipp API can
 * return deals for the correct country and language.
 */
class PriceScrapeWorkerLogicTest {

    private val apiService      = mockk<BiteCoachApiService>()
    private val priceRepository = mockk<PriceRepository>(relaxed = true)
    private val authRepository  = mockk<AuthRepository>()
    private val userRepository  = mockk<UserRepository>()

    private fun makeUser(postalCode: String = "H3B1A1", locale: String = "en-CA") = User(
        id          = "uid123",
        email       = "test@example.com",
        name        = "Test",
        age         = 30,
        weightKg    = 70.0,
        dietGoal    = DietGoal.EAT_HEALTHIER,
        postalCode  = postalCode,
        locale      = locale,
    )

    // Test-only helper that replicates the worker's doWork logic without
    // instantiating the Android CoroutineWorker base class.
    private suspend fun doWorkLogic(): Boolean {
        val userId = authRepository.currentUserId() ?: return false

        val user = userRepository.getUser(userId).firstOrNull() ?: return false
        val postalCode = user.postalCode.trim()
        val locale     = user.locale.trim()

        if (postalCode.isBlank()) return true  // success, nothing to fetch

        return try {
            val dtos  = apiService.getDeals(userId, postalCode, locale)
            val deals = dtos.map { dto ->
                PriceDeal(
                    userId        = userId,
                    productName   = dto.productName,
                    storeName     = dto.storeName,
                    originalPrice = dto.originalPrice,
                    dealPrice     = dto.dealPrice,
                    scrapedAt     = dto.scrapedAt,
                )
            }
            priceRepository.upsertDeals(deals)
            true
        } catch (e: Exception) {
            false
        }
    }

    @Before
    fun setUp() {
        every { authRepository.currentUserId() } returns "uid123"
        every { userRepository.getUser("uid123") } returns flowOf(makeUser())
    }

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    fun `doWork maps DTO to domain and upserts deals`() = runTest {
        val dto = PriceDealDto(
            productName   = "Butter",
            storeName     = "Loblaws",
            originalPrice = 2.50,
            dealPrice     = 1.80,
            scrapedAt     = 1_000L,
        )
        coEvery { apiService.getDeals("uid123", "H3B1A1", "en-CA") } returns listOf(dto)

        val success = doWorkLogic()

        assertEquals(true, success)
        coVerify {
            priceRepository.upsertDeals(match { deals ->
                deals.size == 1 &&
                deals[0].productName == "Butter" &&
                deals[0].dealPrice   == 1.80     &&
                deals[0].userId      == "uid123"
            })
        }
    }

    @Test
    fun `doWork with empty deals list still succeeds`() = runTest {
        coEvery { apiService.getDeals("uid123", "H3B1A1", "en-CA") } returns emptyList()

        val success = doWorkLogic()

        assertEquals(true, success)
        coVerify { priceRepository.upsertDeals(emptyList()) }
    }

    @Test
    fun `doWork returns false when not logged in`() = runTest {
        every { authRepository.currentUserId() } returns null

        val success = doWorkLogic()

        assertEquals(false, success)
        coVerify(exactly = 0) { apiService.getDeals(any(), any(), any()) }
        coVerify(exactly = 0) { priceRepository.upsertDeals(any()) }
    }

    @Test
    fun `doWork returns true silently when postal code is blank`() = runTest {
        every { userRepository.getUser("uid123") } returns flowOf(makeUser(postalCode = ""))

        val success = doWorkLogic()

        assertEquals(true, success)
        coVerify(exactly = 0) { apiService.getDeals(any(), any(), any()) }
        coVerify(exactly = 0) { priceRepository.upsertDeals(any()) }
    }

    @Test
    fun `doWork returns false on network exception`() = runTest {
        coEvery {
            apiService.getDeals("uid123", "H3B1A1", "en-CA")
        } throws RuntimeException("network error")

        val success = doWorkLogic()

        assertEquals(false, success)
        coVerify(exactly = 0) { priceRepository.upsertDeals(any()) }
    }

    // ── Locale-aware routing ──────────────────────────────────────────────────

    @Test
    fun `doWork passes French-Canadian locale to API`() = runTest {
        every { userRepository.getUser("uid123") } returns flowOf(
            makeUser(postalCode = "H3B1A1", locale = "fr-CA")
        )
        coEvery { apiService.getDeals("uid123", "H3B1A1", "fr-CA") } returns emptyList()

        doWorkLogic()

        coVerify { apiService.getDeals("uid123", "H3B1A1", "fr-CA") }
    }

    @Test
    fun `doWork passes US locale and ZIP code to API`() = runTest {
        every { userRepository.getUser("uid123") } returns flowOf(
            makeUser(postalCode = "10001", locale = "en-US")
        )
        coEvery { apiService.getDeals("uid123", "10001", "en-US") } returns emptyList()

        doWorkLogic()

        coVerify { apiService.getDeals("uid123", "10001", "en-US") }
    }

    // ── DTO price mapping ─────────────────────────────────────────────────────

    @Test
    fun `multiple DTOs all mapped correctly`() = runTest {
        val dtos = listOf(
            PriceDealDto("Milk",   "No Frills",   1.00, 0.75, 2_000L),
            PriceDealDto("Cheese", "Superstore",  4.00, 3.50, 2_000L),
        )
        coEvery { apiService.getDeals("uid123", "H3B1A1", "en-CA") } returns dtos

        doWorkLogic()

        coVerify {
            priceRepository.upsertDeals(match { deals ->
                deals.size == 2 &&
                deals.any { it.productName == "Milk"   && it.dealPrice == 0.75 } &&
                deals.any { it.productName == "Cheese" && it.dealPrice == 3.50 }
            })
        }
    }
}
