package com.bitecoach.domain.usecase

import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.model.Recommendation
import com.bitecoach.domain.model.RecommendationType
import com.bitecoach.domain.repository.PriceRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Task 4.4 — Cheapest-store logic.
 *
 * For each item in [newItems], queries [PriceRepository] to find the cheapest
 * available deal. Returns a [Recommendation] card only when a deal exists that
 * is strictly cheaper than the product's current recorded price.
 */
class PriceSuggestionUseCase @Inject constructor(
    private val priceRepository: PriceRepository,
) {
    suspend operator fun invoke(
        userId: String,
        newItems: List<ListItem>,
    ): List<Recommendation> {
        if (newItems.isEmpty()) return emptyList()
        val allDeals = priceRepository.getDealsForUser(userId).first()
        return buildPriceSuggestions(newItems, allDeals)
    }

    internal fun buildPriceSuggestions(
        newItems: List<ListItem>,
        deals: List<PriceDeal>,
    ): List<Recommendation> = newItems.mapNotNull { item ->
        val matchingDeals = deals.filter { deal ->
            deal.productName.equals(item.product.name, ignoreCase = true) &&
            deal.dealPrice < item.product.price
        }
        val bestDeal = matchingDeals.minByOrNull { it.dealPrice } ?: return@mapNotNull null
        val saving   = item.product.price - bestDeal.dealPrice
        Recommendation(
            type        = RecommendationType.PRICE,
            title       = "Better price for ${item.product.name}",
            body        = "\"${bestDeal.storeName}\" currently offers ${item.product.name} for " +
                          "€${bestDeal.dealPrice} (you usually pay €${item.product.price}).",
            productName = item.product.name,
            storeName   = bestDeal.storeName,
            saving      = saving,
        )
    }
}
