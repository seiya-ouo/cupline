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
 * 内置字典与配方同步：
 * - 首次启动全量导入；
 * - 后续启动 upsert 字典（新增材料/别名立即生效），并按 seedKey 补齐新增配方；
 * - 用户酒柜、自建/改过的配方不受影响。
 */
class SeedImporter(
    private val context: Context,
    private val db: AppDatabase,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun importIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val firstRun = db.barDao().dictCount() == 0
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
        db.barDao().upsertDict(dict)

        val byName = dict.associateBy { it.name }
        recipes.forEach { seed ->
            val existing = db.recipeDao().getBySeedKey(seed.seedKey)
            if (existing != null) {
                if (existing.source != "classic") {
                    db.recipeDao().updateRecipe(existing.copy(source = "classic"))
                }
                return@forEach
            }
            val recipeId = db.recipeDao().insertRecipe(
                RecipeEntity(
                    seedKey = seed.seedKey,
                    name = seed.name,
                    nameEn = seed.nameEn,
                    tagline = seed.tagline,
                    source = "classic",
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
        firstRun || recipes.isNotEmpty()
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
