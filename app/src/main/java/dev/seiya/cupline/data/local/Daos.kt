package dev.seiya.cupline.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BarDao {
    @Query("SELECT * FROM inventory_item ORDER BY inStock DESC, category, name")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_item WHERE id = :id")
    suspend fun getItem(id: Long): InventoryItemEntity?

    @Upsert
    suspend fun upsertItem(item: InventoryItemEntity)

    @Delete
    suspend fun deleteItem(item: InventoryItemEntity)

    @Query("UPDATE inventory_item SET inStock = :inStock WHERE id = :id")
    suspend fun setInStock(id: Long, inStock: Boolean)

    @Query("SELECT * FROM ingredient_dict ORDER BY category, name")
    fun observeDict(): Flow<List<IngredientDictEntity>>

    @Query(
        "SELECT * FROM ingredient_dict WHERE name LIKE '%' || :q || '%' " +
            "OR IFNULL(nameEn, '') LIKE '%' || :q || '%' ORDER BY category, name"
    )
    suspend fun searchDict(q: String): List<IngredientDictEntity>

    @Query("SELECT COUNT(*) FROM ingredient_dict")
    suspend fun dictCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDict(items: List<IngredientDictEntity>)

    @Upsert
    suspend fun upsertDict(items: List<IngredientDictEntity>)

    @Query("SELECT * FROM inventory_item WHERE dictId = :dictId LIMIT 1")
    suspend fun findByDictId(dictId: Long): InventoryItemEntity?
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipe WHERE hidden = 0 ORDER BY favorite DESC, name")
    fun observeRecipes(): Flow<List<RecipeEntity>>

    @Query(
        "SELECT r.*, (SELECT COUNT(*) FROM recipe_item i WHERE i.recipeId = r.id AND i.role != '装饰') AS ingredientCount " +
            "FROM recipe r WHERE r.hidden = 0 ORDER BY r.favorite DESC, r.name",
    )
    fun observeRecipesWithCount(): Flow<List<RecipeWithCount>>

    @Query("SELECT * FROM recipe WHERE id = :id")
    suspend fun getRecipe(id: Long): RecipeEntity?

    @Query("SELECT * FROM recipe WHERE seedKey = :seedKey LIMIT 1")
    suspend fun getBySeedKey(seedKey: String): RecipeEntity?

    @Query("SELECT * FROM recipe_item WHERE recipeId = :recipeId ORDER BY sort, id")
    suspend fun itemsOf(recipeId: Long): List<RecipeItemEntity>

    @Insert
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertItems(items: List<RecipeItemEntity>)

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipe_item WHERE recipeId = :recipeId")
    suspend fun clearItems(recipeId: Long)

    @Query("UPDATE recipe SET favorite = :favorite, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, now: Long)

    @Query("UPDATE recipe SET hidden = 1, updatedAt = :now WHERE id = :id")
    suspend fun hide(id: Long, now: Long)

    @Query("SELECT COUNT(*) FROM recipe")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM recipe_item WHERE ingredientId = :ingredientId")
    suspend fun usageCount(ingredientId: Long): Int
}

data class RecipeWithCount(
    @Embedded val recipe: RecipeEntity,
    val ingredientCount: Int,
)

@Dao
interface FlavorDao {
    @Query("SELECT * FROM ingredient_flavor WHERE name = :name LIMIT 1")
    suspend fun get(name: String): IngredientFlavorEntity?

    @Query("SELECT * FROM ingredient_flavor")
    fun observeAll(): Flow<List<IngredientFlavorEntity>>

    @Upsert
    suspend fun upsert(item: IngredientFlavorEntity)

    @Query("DELETE FROM ingredient_flavor WHERE name = :name")
    suspend fun delete(name: String)
}
