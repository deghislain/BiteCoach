package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.model.RecommendationType
import com.bitecoach.domain.repository.PriceRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PriceSuggestionUseCaseTest {

    private lateinit var priceRepository: PriceRepository
    private lateinit var useCase: PriceSuggestionUseCase

    private val userId = "uid-test"

    @Before
    fun setUp() {
        priceRepository = mockk()
        useCase = PriceSuggestionUseCase(priceRepository)
    }

    @Test
    fun `returns empty list when no items provided`() = runTest {
        val result = useCase(userId, emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `returns empty list when no matching deals exist`() = runTest {
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(emptyList())

        val result = useCase(userId, listOf(item("Milk", 1.50)))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `returns recommendation when a cheaper deal matches a list item`() = runTest {
        val deal = PriceDeal(
            userId        = userId,
            productName   = "Milk",
            storeName     = "CheapMart",
            originalPrice = 1.50,
            dealPrice     = 1.10,
        )
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(listOf(deal))

        val result = useCase(userId, listOf(item("Milk", 1.50)))

        assertEquals(1, result.size)
        assertEquals(RecommendationType.PRICE, result.first().type)
        assertEquals("Milk", result.first().productName)
        assertEquals("CheapMart", result.first().storeName)
        assertEquals(0.40, result.first().saving!!, 0.001)
    }

    @Test
    fun `ignores deal when deal price is not cheaper than current price`() = runTest {
        val deal = PriceDeal(
            userId        = userId,
            productName   = "Butter",
            storeName     = "ExpensiveMart",
            originalPrice = 2.00,
            dealPrice     = 2.50,          // more expensive
        )
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(listOf(deal))

        val result = useCase(userId, listOf(item("Butter", 2.00)))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `picks the cheapest deal when multiple deals match the same product`() = runTest {
        val deals = listOf(
            PriceDeal(userId = userId, productName = "Eggs", storeName = "Store A",
                      originalPrice = 3.00, dealPrice = 2.50),
            PriceDeal(userId = userId, productName = "Eggs", storeName = "Store B",
                      originalPrice = 3.00, dealPrice = 2.00),
            PriceDeal(userId = userId, productName = "Eggs", storeName = "Store C",
                      originalPrice = 3.00, dealPrice = 2.80),
        )
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(deals)

        val result = useCase(userId, listOf(item("Eggs", 3.00)))

        assertEquals(1, result.size)
        assertEquals("Store B", result.first().storeName)
    }

    @Test
    fun `matching is case-insensitive`() = runTest {
        val deal = PriceDeal(
            userId        = userId,
            productName   = "WHOLE MILK",
            storeName     = "FreshMart",
            originalPrice = 1.80,
            dealPrice     = 1.40,
        )
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(listOf(deal))

        val result = useCase(userId, listOf(item("whole milk", 1.80)))

        assertEquals(1, result.size)
    }

    @Test
    fun `produces one recommendation per item when all have deals`() = runTest {
        val deals = listOf(
            PriceDeal(userId = userId, productName = "Apple",  storeName = "S1",
                      originalPrice = 1.0, dealPrice = 0.80),
            PriceDeal(userId = userId, productName = "Banana", storeName = "S2",
                      originalPrice = 0.5, dealPrice = 0.30),
        )
        coEvery { priceRepository.getDealsForUser(userId) } returns flowOf(deals)

        val items = listOf(item("Apple", 1.0), item("Banana", 0.5))
        val result = useCase(userId, items)

        assertEquals(2, result.size)
    }

    @Test
    fun `buildPriceSuggestions is deterministic without repository`() {
        val deals = listOf(
            PriceDeal(userId = userId, productName = "Cheese", storeName = "Deli",
                      originalPrice = 5.0, dealPrice = 3.5),
        )
        val result = useCase.buildPriceSuggestions(listOf(item("Cheese", 5.0)), deals)

        assertEquals(1, result.size)
        assertEquals(1.5, result.first().saving!!, 0.001)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun item(name: String, price: Double): ListItem {
        val product = Product(
            userId    = userId,
            name      = name,
            price     = price,
            storeName = "DefaultStore",
            quantity  = "1 unit",
        )
        val list = GroceryList(id = 1L, userId = userId, name = "Test", createdDate = 0L)
        return ListItem(listId = list.id, product = product)
    }
}
