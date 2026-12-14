package com.bitecoach.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response DTO returned by the Cloud Function `getDeals` endpoint.
 *
 * Fields map directly to the Flipp flyer JSON item structure returned by:
 *   GET https://flipp.com/api/flyers?locale={locale}&postal_code={postalCode}&show_storefronts=true
 *
 * The Cloud Function projects the raw Flipp response onto this flat structure
 * before returning it to the client, so the client remains independent of
 * Flipp's internal response shape.
 *
 * Adding a new country / locale requires no change here — only the
 * Cloud Function's Flipp locale parameter and the allowed-values list
 * in the UI's locale picker need updating.
 */
@Serializable
data class PriceDealDto(
    /** Product display name as supplied by the retailer, e.g. "Organic 2% Milk 2L". */
    val productName: String,

    /** Retailer chain name, e.g. "Loblaws", "Walmart", "Lidl". */
    val storeName: String,

    /** Regular shelf price before the promotion (may be 0.0 if not provided by retailer). */
    val originalPrice: Double,

    /** Promotional / sale price. */
    val dealPrice: Double,

    /**
     * Epoch-millis timestamp when the Cloud Function fetched this deal from Flipp.
     * Used for cache expiry and the [PriceDeal.scrapedAt] field in Room.
     */
    val scrapedAt: Long,

    // ── Flipp-specific enrichment fields ─────────────────────────────────────

    /** Product category as classified by Flipp, e.g. "Dairy", "Produce", "Frozen". */
    @SerialName("category") val category: String = "",

    /** Unit of measure: "each", "kg", "lb", "L", "mL", "g", etc. */
    @SerialName("unit_type") val unitType: String = "",

    /** ISO-8601 date string for the first day the deal is valid, e.g. "2026-12-15". */
    @SerialName("valid_from") val validFrom: String = "",

    /** ISO-8601 date string for the last day the deal is valid, e.g. "2026-12-21". */
    @SerialName("valid_to") val validTo: String = "",

    /** URL of the product thumbnail image served by Flipp's CDN. May be empty. */
    @SerialName("image_url") val imageUrl: String = "",
)
