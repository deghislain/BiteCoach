package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.ProductDao
import com.bitecoach.data.local.entity.ProductEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductRepositoryImplTest {

    private val dao  = mockk<ProductDao>(relaxed = true)
    private val repo = ProductRepositoryImpl(dao)

    private fun entity(id: Long = 1L, name: String = "Milk") = ProductEntity(
        productId = id, userId = "u1", name = name, description = "",
        price = 1.5, storeName = "Lidl", quantity = "1L",
    )

    // ── searchProducts ────────────────────────────────────────────────────────

    @Test
    fun `searchProducts delegates to FTS when query is 2+ chars`() = runTest {
        val entities = listOf(entity(name = "Milk"))
        every { dao.searchFts("u1", "mi") } returns flowOf(entities)

        val result = repo.searchProducts("u1", "mi").first()

        assertEquals(1, result.size)
        assertEquals("Milk", result[0].name)
        coVerify(exactly = 0) { dao.searchLike(any(), any()) }
    }

    @Test
    fun `searchProducts falls back to LIKE for single char`() = runTest {
        val entities = listOf(entity(name = "Milk"))
        every { dao.searchLike("u1", "m") } returns flowOf(entities)

        val result = repo.searchProducts("u1", "m").first()

        assertEquals(1, result.size)
        coVerify(exactly = 0) { dao.searchFts(any(), any()) }
    }

    @Test
    fun `searchProducts returns empty for no matches`() = runTest {
        every { dao.searchFts("u1", "xyz") } returns flowOf(emptyList())

        val result = repo.searchProducts("u1", "xyz").first()

        assertEquals(0, result.size)
    }

    // ── upsertProduct ─────────────────────────────────────────────────────────

    @Test
    fun `upsertProduct calls dao upsert once`() = runTest {
        val product = entity().let {
            com.bitecoach.domain.model.Product(
                userId = "u1", name = "Milk", price = 1.5,
                storeName = "Lidl", quantity = "1L",
            )
        }
        coEvery { dao.upsert(any()) } returns 1L

        repo.upsertProduct(product)

        coVerify(exactly = 1) { dao.upsert(any()) }
    }

    // ── getProductById ────────────────────────────────────────────────────────

    @Test
    fun `getProductById returns null when not found`() = runTest {
        coEvery { dao.findById(99L) } returns null

        assertNull(repo.getProductById(99L))
    }

    @Test
    fun `getProductById maps entity to domain correctly`() = runTest {
        coEvery { dao.findById(1L) } returns entity(id = 1L, name = "Cheese")

        val product = repo.getProductById(1L)

        assertEquals("Cheese", product?.name)
        assertEquals(1L, product?.id)
    }
}
