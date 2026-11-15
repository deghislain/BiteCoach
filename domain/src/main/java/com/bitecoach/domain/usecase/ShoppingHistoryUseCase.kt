package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.repository.GroceryRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Task 4.1 — Aggregates the grocery lists and their items from the last 90 days
 * for a given user. Returns a [Result] containing the lists and all their items.
 */
class ShoppingHistoryUseCase @Inject constructor(
    private val groceryRepository: GroceryRepository,
) {
    data class History(
        val lists: List<GroceryList>,
        val items: List<ListItem>,
    )

    suspend operator fun invoke(userId: String, windowDays: Int = 90): History {
        val fromEpoch = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(windowDays.toLong())
        val lists = groceryRepository.getListsInRange(userId, fromEpoch).first()
        val items = lists.flatMap { list ->
            groceryRepository.getItemsForList(list.id).first()
        }
        return History(lists = lists, items = items)
    }
}
