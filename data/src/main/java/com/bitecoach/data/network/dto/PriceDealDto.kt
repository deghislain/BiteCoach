package com.bitecoach.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class PriceDealDto(
    val productName: String,
    val storeName: String,
    val originalPrice: Double,
    val dealPrice: Double,
    val scrapedAt: Long,
)
