package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.GroceryListDao
import com.bitecoach.data.local.dao.ListItemDao
import com.bitecoach.data.local.dao.ListItemWithProduct
import com.bitecoach.data.local.entity.GroceryListEntity
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GroceryRepositoryImplTest {

    private val groceryListDao = mockk<GroceryListDao>(relaxed = true)
    private val listItemDao    = mockk<ListItemDao>(relaxed = true)
    private val repo           = GroceryRepositoryImpl(groceryListDao, listItemDao)

    private fun listEntity(id: Long = 1L) =
        GroceryListEntity(listId = id, userId = "u1", name = "Weekly", createdDate = 1_000L)

    // ── getAllLists ───────────────────────────────────────────────────────────

    @Test
    fun `getAllLists emits mapped domain lists`() = runTest {
        every { groceryListDao.observeAll("u1") } returns flowOf(listOf(listEntity(1L), listEntity(2L)))

        val result = repo.getAllLists("u1").first()

        assertEquals(2, result.size)
        assertEquals(1L, result[0].id)
        assertEquals("Weekly", result[0].name)
    }

    // ── getItemsForList ───────────────────────────────────────────────────────

    @Test
    fun `getItemsForList maps join rows to domain list items`() = runTest {
        val row = ListItemWithProduct(
            itemId = 10L, listId = 1L, qtyOrdered = 2,
            productId = 5L, userId = "u1", name = "Bread",
            description = "", price = 2.0, storeName = "ALDI",
            quantity = "800g", nutritionJson = null, labelImagePath = null,
            createdAt = 0L,
        )
        every { listItemDao.observeItemsForList(1L) } returns flowOf(listOf(row))

        val items = repo.getItemsForList(1L).first()

        assertEquals(1, items.size)
        assertEquals("Bread", items[0].product.name)
        assertEquals(2, items[0].qtyOrdered)
        assertEquals(2.0, items[0].product.price, 0.001)
    }

    // ── observeListTotalPrice ─────────────────────────────────────────────────

    @Test
    fun `observeListTotalPrice forwards dao value`() = runTest {
        every { listItemDao.observeTotalPrice(1L) } returns flowOf(12.75)

        val total = repo.observeListTotalPrice(1L).first()

        assertEquals(12.75, total, 0.001)
    }

    // ── removeItemFromList ────────────────────────────────────────────────────

    @Test
    fun `removeItemFromList delegates to listItemDao deleteById`() = runTest {
        repo.removeItemFromList(42L)

        coVerify { listItemDao.deleteById(42L) }
    }

    // ── deleteList ────────────────────────────────────────────────────────────

    @Test
    fun `deleteList delegates to groceryListDao deleteById`() = runTest {
        repo.deleteList(7L)

        coVerify { groceryListDao.deleteById(7L) }
    }
}
