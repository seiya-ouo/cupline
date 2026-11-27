package dev.seiya.cupline.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "ingredient_dict", indices = [Index("name")])
data class IngredientDictEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val nameEn: String? = null,
    val aliases: String = "[]",
    val category: String,
    val abvDefault: Double? = null,
    val isBuiltin: Boolean = true,
)

@Entity(tableName = "inventory_item", indices = [Index("dictId"), Index("name")])
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dictId: Long? = null,
    val name: String,
    val nameEn: String? = null,
    val category: String,
    val abv: Double? = null,
    val inStock: Boolean = true,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recipe", indices = [Index("seedKey", unique = true), Index("source")])
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seedKey: String? = null,
    val name: String,
    val nameEn: String? = null,
    val tagline: String? = null,
    val source: String = "user",
    val method: String = "build",
    val methodNote: String? = null,
    val glass: String? = null,
    val ice: String? = null,
    val garnish: String? = null,
    val tags: String = "[]",
    val steps: String = "[]",
    val taste: String = "{}",
    val why: String? = null,
    val abvReference: Double? = null,
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "recipe_item",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId"), Index("ingredientId")],
)
data class RecipeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val ingredientId: Long? = null,
    val nameSnapshot: String,
    val amount: Double? = null,
    val unit: String? = null,
    val role: String = "辅料",
    val optional: Boolean = false,
    val sort: Int = 0,
)
