package dev.seiya.cupline.data.seed

import kotlinx.serialization.Serializable

@Serializable
data class SeedIngredient(
    val id: Long,
    val name: String,
    val nameEn: String? = null,
    val category: String,
    val abv: Double? = null,
    val aliases: List<String> = emptyList(),
)

@Serializable
data class SeedRecipe(
    val seedKey: String,
    val name: String,
    val nameEn: String? = null,
    val tagline: String? = null,
    val method: String = "build",
    val glass: String? = null,
    val ice: String? = null,
    val garnish: String? = null,
    val tags: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val abv: Double? = null,
    val why: String? = null,
    val ingredients: List<SeedItem> = emptyList(),
)

@Serializable
data class SeedItem(
    val name: String,
    val amount: Double? = null,
    val unit: String? = null,
    val role: String = "辅料",
    val optional: Boolean = false,
)
