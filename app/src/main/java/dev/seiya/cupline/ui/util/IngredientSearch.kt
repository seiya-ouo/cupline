package dev.seiya.cupline.ui.util

import dev.seiya.cupline.data.local.IngredientDictEntity

object IngredientSearch {

    /** 名称 / 英文名 / 别名任一命中；空查询视为全部。 */
    fun matches(item: IngredientDictEntity, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (item.name.contains(q, ignoreCase = true)) return true
        if (item.nameEn?.contains(q, ignoreCase = true) == true) return true
        return JsonFields.stringList(item.aliases).any { it.contains(q, ignoreCase = true) }
    }

    fun filter(
        items: List<IngredientDictEntity>,
        query: String,
        category: String? = null,
    ): List<IngredientDictEntity> = items.filter { item ->
        (category == null || item.category == category) && matches(item, query)
    }
}
