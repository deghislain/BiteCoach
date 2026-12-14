package com.bitecoach.domain.model

import kotlinx.serialization.Serializable

/**
 * Core domain models — plain Kotlin data classes, no Android/Room dependencies.
 */

enum class DietGoal { EAT_HEALTHIER, LOSE_WEIGHT, GAIN_WEIGHT }

data class User(
    val id: String,              // Firebase UID
    val email: String,
    val name: String,
    val age: Int,
    val weightKg: Double,
    val illnesses: List<String> = emptyList(),
    val dietGoal: DietGoal      = DietGoal.EAT_HEALTHIER,
    val familyMembers: List<FamilyMember> = emptyList(),
    /**
     * Postal / ZIP code used to query the Flipp flyer API for nearby store flyers.
     * Format varies by country: "H3B 1A1" (CA), "10001" (US), "75001" (FR), etc.
     */
    val postalCode: String       = "",
    /**
     * BCP-47 locale tag that controls both the Flipp API `locale` parameter and
     * the currency / language of surfaced deals.
     *
     * Supported values today:  "en-CA", "fr-CA"
     * Planned:                 "en-US", "en-GB", "fr-FR", "de-DE", "nl-NL", …
     *
     * Default is Canadian English so existing accounts are unaffected.
     */
    val locale: String           = "en-CA",
    /**
     * ISO day-of-week (1 = Monday … 7 = Sunday) for the weekly Flipp price check.
     * Stored as Int so it's serialization-agnostic; mapped to [java.time.DayOfWeek] in the app layer.
     */
    val scrapeDayOfWeek: Int     = 1,   // Monday
    /** Hour of day (0–23) for the weekly price check. */
    val scrapeHour: Int          = 8,
    /** Minute of hour (0, 15, 30, or 45) for the weekly price check. */
    val scrapeMinute: Int        = 0,
)

data class FamilyMember(
    val id: Long   = 0,
    val userId: String,
    val name: String,
    val age: Int,
    val weightKg: Double,
)

@Serializable
data class NutritionFacts(
    val calories: Double    = 0.0,  // kcal per serving
    val fatG: Double        = 0.0,
    val saturatedFatG: Double = 0.0,
    val sugarG: Double      = 0.0,
    val saltG: Double       = 0.0,
    val proteinG: Double    = 0.0,
    val carbsG: Double      = 0.0,
    val fibreG: Double      = 0.0,
    val servingSizeG: Double = 100.0,
)

data class Product(
    val id: Long              = 0,
    val userId: String,
    val name: String,
    val description: String   = "",
    val price: Double,
    val storeName: String,
    val quantity: String,       // e.g. "1 kg", "500 ml"
    val nutritionFacts: NutritionFacts? = null,
    val labelImagePath: String? = null,
    val createdAt: Long         = System.currentTimeMillis(),
)

data class GroceryList(
    val id: Long              = 0,
    val userId: String,
    val name: String,
    val createdDate: Long,       // epoch millis
)

data class ListItem(
    val id: Long              = 0,
    val listId: Long,
    val product: Product,
    val qtyOrdered: Int       = 1,
)

data class PriceDeal(
    val id: Long              = 0,
    val userId: String,
    val productName: String,
    val storeName: String,
    val originalPrice: Double,
    val dealPrice: Double,
    val scrapedAt: Long        = System.currentTimeMillis(),
)

/** Recommendation card surfaced to the user. */
data class Recommendation(
    val type: RecommendationType,
    val title: String,
    val body: String,
    val productName: String? = null,
    val storeName: String?   = null,
    val saving: Double?      = null,
)

enum class RecommendationType { DIET, PRICE }

/** A single turn in the persistent coach conversation. */
data class CoachMessage(
    val id: Long      = 0,
    val userId: String,
    /** "user" or "assistant" — mirrors Groq role names. */
    val role: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
)
