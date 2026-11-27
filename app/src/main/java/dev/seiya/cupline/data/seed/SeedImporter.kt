package dev.seiya.cupline.data.seed

import android.content.Context
import dev.seiya.cupline.data.local.AppDatabase
import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 首次启动导入内置字典与 30 款配方。
 * M1 用 assets JSON 导入；后续可换成预置 Room DB（createFromAsset）。
 */
class SeedImporter(
    private val context: Context,
    private val db: AppDatabase,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun importIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        if (db.barDao().dictCount() > 0) return@withContext false

        val ingredients = readIngredients()
        val recipes = readRecipes()

        val dict = ingredients.map { seed ->
            IngredientDictEntity(
                id = seed.id,
                name = seed.name,
                nameEn = seed.nameEn,
                aliases = json.encodeToString(seed.aliases),
                category = seed.category,
                abvDefault = seed.abv,
                isBuiltin = true,
            )
        }
        db.barDao().insertDict(dict)

        val byName = dict.associateBy { it.name }
        recipes.forEach { seed ->
            val recipeId = db.recipeDao().insertRecipe(
                RecipeEntity(
                    seedKey = seed.seedKey,
                    name = seed.name,
                    nameEn = seed.nameEn,
                    tagline = seed.tagline,
                    source = "builtin",
                    method = seed.method.uppercase(),
                    glass = seed.glass,
                    ice = seed.ice,
                    garnish = seed.garnish,
                    tags = json.encodeToString(seed.tags),
                    steps = json.encodeToString(seed.steps),
                    why = seed.why,
                    abvReference = seed.abv,
                )
            )
            val items = seed.ingredients.mapIndexed { index, item ->
                RecipeItemEntity(
                    recipeId = recipeId,
                    ingredientId = byName[item.name]?.id,
                    nameSnapshot = item.name,
                    amount = item.amount,
                    unit = item.unit,
                    role = item.role,
                    optional = item.optional,
                    sort = index,
                )
            }
            db.recipeDao().insertItems(items)
        }
        true
    }

    private fun readIngredients(): List<SeedIngredient> {
        val text = context.assets.open("seed/ingredients.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(text)
    }

    private fun readRecipes(): List<SeedRecipe> {
        val text = context.assets.open("seed/recipes.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(text)
    }
}
