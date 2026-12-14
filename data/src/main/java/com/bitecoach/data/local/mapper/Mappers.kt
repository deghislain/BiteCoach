package com.bitecoach.data.local.mapper

import com.bitecoach.data.local.entity.FamilyMemberEntity
import com.bitecoach.data.local.entity.GroceryListEntity
import com.bitecoach.data.local.entity.ListItemEntity
import com.bitecoach.data.local.entity.PriceDealEntity
import com.bitecoach.data.local.entity.ProductEntity
import com.bitecoach.data.local.entity.UserEntity
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember
import com.bitecoach.domain.model.GroceryList
import com.bitecoach.domain.model.ListItem
import com.bitecoach.domain.model.NutritionFacts
import com.bitecoach.domain.model.PriceDeal
import com.bitecoach.domain.model.Product
import com.bitecoach.domain.model.User
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

private val json = Json { ignoreUnknownKeys = true }

// ── User ──────────────────────────────────────────────────────────────────────
fun UserEntity.toDomain(members: List<FamilyMemberEntity>) = User(
    id              = userId,
    email           = email,
    name            = name,
    age             = age,
    weightKg        = weightKg,
    illnesses       = illnesses.split(",").filter { it.isNotBlank() },
    dietGoal        = DietGoal.valueOf(dietGoal),
    familyMembers   = members.map { it.toDomain() },
    postalCode      = postalCode,
    locale          = locale,
    scrapeDayOfWeek = scrapeDayOfWeek,
    scrapeHour      = scrapeHour,
    scrapeMinute    = scrapeMinute,
)

fun User.toEntity() = UserEntity(
    userId          = id,
    email           = email,
    name            = name,
    age             = age,
    weightKg        = weightKg,
    illnesses       = illnesses.joinToString(","),
    dietGoal        = dietGoal.name,
    postalCode      = postalCode,
    locale          = locale,
    scrapeDayOfWeek = scrapeDayOfWeek,
    scrapeHour      = scrapeHour,
    scrapeMinute    = scrapeMinute,
)

// ── FamilyMember ──────────────────────────────────────────────────────────────
fun FamilyMemberEntity.toDomain() = FamilyMember(id, userId, name, age, weightKg)
fun FamilyMember.toEntity()       = FamilyMemberEntity(id, userId, name, age, weightKg)

// ── Product ───────────────────────────────────────────────────────────────────
fun ProductEntity.toDomain() = Product(
    id             = productId,
    userId         = userId,
    name           = name,
    description    = description,
    price          = price,
    storeName      = storeName,
    quantity       = quantity,
    nutritionFacts = nutritionJson?.let { runCatching { json.decodeFromString<NutritionFacts>(it) }.getOrNull() },
    labelImagePath = labelImagePath,
    createdAt      = createdAt,
)

fun Product.toEntity() = ProductEntity(
    productId      = id,
    userId         = userId,
    name           = name,
    description    = description,
    price          = price,
    storeName      = storeName,
    quantity       = quantity,
    nutritionJson  = nutritionFacts?.let { json.encodeToString(it) },
    labelImagePath = labelImagePath,
    createdAt      = createdAt,
)

// ── GroceryList ───────────────────────────────────────────────────────────────
fun GroceryListEntity.toDomain() = GroceryList(listId, userId, name, createdDate)
fun GroceryList.toEntity()       = GroceryListEntity(id, userId, name, createdDate)

// ── PriceDeal ─────────────────────────────────────────────────────────────────
fun PriceDealEntity.toDomain() = PriceDeal(dealId, userId, productName, storeName, originalPrice, dealPrice, scrapedAt)
fun PriceDeal.toEntity()       = PriceDealEntity(id, userId, productName, storeName, originalPrice, dealPrice, scrapedAt)

