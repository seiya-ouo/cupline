package dev.seiya.cupline.data.repo

import dev.seiya.cupline.data.local.BarDao
import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.data.local.InventoryItemEntity
import kotlinx.coroutines.flow.Flow

class BarRepository(private val dao: BarDao) {

    fun observeInventory(): Flow<List<InventoryItemEntity>> = dao.observeInventory()

    fun observeDict(): Flow<List<IngredientDictEntity>> = dao.observeDict()

    suspend fun searchDict(query: String): List<IngredientDictEntity> =
        if (query.isBlank()) emptyList() else dao.searchDict(query.trim())

    suspend fun addFromDict(dict: IngredientDictEntity) {
        if (dao.findByDictId(dict.id) != null) return
        dao.upsertItem(
            InventoryItemEntity(
                dictId = dict.id,
                name = dict.name,
                nameEn = dict.nameEn,
                category = dict.category,
                abv = dict.abvDefault,
            )
        )
    }

    suspend fun addCustom(name: String, category: String, abv: Double?) {
        dao.upsertItem(
            InventoryItemEntity(
                name = name.trim(),
                category = category,
                abv = abv,
            )
        )
    }

    suspend fun updateItem(item: InventoryItemEntity) = dao.upsertItem(item)

    suspend fun setInStock(id: Long, inStock: Boolean) = dao.setInStock(id, inStock)

    suspend fun delete(item: InventoryItemEntity) = dao.deleteItem(item)

    suspend fun getItem(id: Long): InventoryItemEntity? = dao.getItem(id)

    suspend fun usageCount(ingredientId: Long): Int = 0
}
