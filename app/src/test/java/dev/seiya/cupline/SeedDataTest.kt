package dev.seiya.cupline

import dev.seiya.cupline.data.seed.SeedIngredient
import dev.seiya.cupline.data.seed.SeedRecipe
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeedDataTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun ingredients_json_is_valid() {
        val text = File("src/main/assets/seed/ingredients.json").readText()
        val list = json.decodeFromString<List<SeedIngredient>>(text)
        assertEquals(231, list.size)
        assertTrue(list.all { it.name.isNotBlank() })
        assertEquals(231, list.map { it.id }.distinct().size)
    }

    @Test
    fun recipes_json_has_30_valid_recipes() {
        val text = File("src/main/assets/seed/recipes.json").readText()
        val list = json.decodeFromString<List<SeedRecipe>>(text)
        assertEquals(60, list.size)
        assertEquals(60, list.map { it.seedKey }.distinct().size)
        list.forEach { recipe ->
            assertTrue("${recipe.seedKey} 没有材料", recipe.ingredients.isNotEmpty())
            assertTrue("${recipe.seedKey} 没有步骤", recipe.steps.isNotEmpty())
            assertTrue("${recipe.seedKey} 没有中文名", recipe.name.isNotBlank())
            recipe.ingredients.forEach { item ->
                assertTrue("${recipe.seedKey} 材料名为空", item.name.isNotBlank())
                if (item.role != "装饰" && !item.optional) {
                    assertTrue(
                        "${recipe.seedKey}/${item.name} 缺用量",
                        item.amount != null && item.amount > 0,
                    )
                }
            }
        }
    }
}
