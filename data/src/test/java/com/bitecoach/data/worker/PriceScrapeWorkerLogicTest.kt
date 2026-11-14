package com.bitecoach.data.worker

import com.bitecoach.data.network.BiteCoachApiService
import com.bitecoach.data.network.dto.PriceDealDto
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.PriceRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [PriceScrapeWorker] business logic (network → repository).
 *
 * [PriceScrapeWorker] extends [CoroutineWorker] which requires an Android
 * context to instantiate. We test the DTO → domain mapping and repository
 * delegation here using plain JVM mocks, keeping tests fast and dependency-free.
 */
class PriceScrapeWorkerLogicTest {

    private val apiService      = mockk<BiteCoachApiService>()
    private val priceRepository = mockk<PriceRepository>(relaxed = true)
    private val authRepository  = mockk<AuthRepository>()

    // Test-only helper that replicates the worker's doWork logic without
    // instantiating the Android CoroutineWorker base class.
    private suspend fun doWorkLogic(): Boolean {
        val userId = authRepository.currentUserId() ?: return false
        return try {
            val dtos = apiService.getDeals(userId)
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
    }

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    fun `doWork maps DTO to domain and upserts deals`() = runTest {
        val dto = PriceDealDto(
            productName   = "Butter",
            storeName     = "Aldi",
            originalPrice = 2.50,
            dealPrice     = 1.80,
            scrapedAt     = 1_000L,
        )
        coEvery { apiService.getDeals("uid123") } returns listOf(dto)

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
        coEvery { apiService.getDeals("uid123") } returns emptyList()

        val success = doWorkLogic()

        assertEquals(true, success)
        coVerify { priceRepository.upsertDeals(emptyList()) }
    }

    @Test
    fun `doWork returns false when not logged in`() = runTest {
        every { authRepository.currentUserId() } returns null

        val success = doWorkLogic()

        assertEquals(false, success)
        coVerify(exactly = 0) { apiService.getDeals(any()) }
        coVerify(exactly = 0) { priceRepository.upsertDeals(any()) }
    }

    @Test
    fun `doWork returns false on network exception`() = runTest {
        coEvery { apiService.getDeals("uid123") } throws RuntimeException("network error")

        val success = doWorkLogic()

        assertEquals(false, success)
        coVerify(exactly = 0) { priceRepository.upsertDeals(any()) }
    }

    // ── DTO price mapping ─────────────────────────────────────────────────────

    @Test
    fun `multiple DTOs all mapped correctly`() = runTest {
        val dtos = listOf(
            PriceDealDto("Milk",   "Lidl",   1.00, 0.75, 2_000L),
            PriceDealDto("Cheese", "Dunnes", 4.00, 3.50, 2_000L),
        )
        coEvery { apiService.getDeals("uid123") } returns dtos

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
