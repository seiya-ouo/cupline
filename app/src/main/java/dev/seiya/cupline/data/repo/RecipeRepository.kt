package dev.seiya.cupline.data.repo

import dev.seiya.cupline.data.local.RecipeDao
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import dev.seiya.cupline.data.local.RecipeWithCount
import kotlinx.coroutines.flow.Flow

class RecipeRepository(private val dao: RecipeDao) {

    fun observeRecipes(): Flow<List<RecipeEntity>> = dao.observeRecipes()

    fun observeRecipesWithCount(): Flow<List<RecipeWithCount>> = dao.observeRecipesWithCount()

    suspend fun getRecipe(id: Long): RecipeEntity? = dao.getRecipe(id)

    suspend fun itemsOf(recipeId: Long): List<RecipeItemEntity> = dao.itemsOf(recipeId)

    suspend fun toggleFavorite(recipe: RecipeEntity) =
        dao.setFavorite(recipe.id, !recipe.favorite, System.currentTimeMillis())

    suspend fun hide(recipe: RecipeEntity) = dao.hide(recipe.id, System.currentTimeMillis())

    suspend fun createRecipe(recipe: RecipeEntity, items: List<RecipeItemEntity>): Long {
        val id = dao.insertRecipe(recipe.copy(source = recipe.source.ifBlank { "user" }))
        dao.insertItems(items.mapIndexed { index, item -> item.copy(recipeId = id, sort = index) })
        return id
    }

    suspend fun updateRecipe(recipe: RecipeEntity, items: List<RecipeItemEntity>) {
        dao.updateRecipe(recipe)
        dao.clearItems(recipe.id)
        dao.insertItems(items.mapIndexed { index, item -> item.copy(recipeId = recipe.id, sort = index) })
    }

    suspend fun count(): Int = dao.count()
}
