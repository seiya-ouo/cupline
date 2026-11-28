package dev.seiya.cupline

import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.ui.util.IngredientSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientSearchTest {

    private val apple = IngredientDictEntity(
        id = 1,
        name = "苹果汁",
        nameEn = "Apple Juice",
        aliases = "[\"苹果\",\"苹果果汁\"]",
        category = "果汁",
    )
    private val peachSoda = IngredientDictEntity(
        id = 2,
        name = "白桃味气泡水",
        nameEn = "White Peach Sparkling Water",
        aliases = "[\"白桃气泡水\",\"桃子气泡水\",\"白桃味苏打\"]",
        category = "气泡·苏打",
    )
    private val gin = IngredientDictEntity(
        id = 3,
        name = "金酒",
        nameEn = "Gin",
        aliases = "[\"杜松子酒\"]",
        category = "基酒",
    )
    private val dict = listOf(apple, peachSoda, gin)

    @Test
    fun chinese_exact_name_matches() {
        assertEquals(listOf(apple), IngredientSearch.filter(dict, "苹果汁"))
        assertEquals(listOf(peachSoda), IngredientSearch.filter(dict, "白桃味气泡水"))
    }

    @Test
    fun chinese_alias_and_partial_matches() {
        assertEquals(listOf(peachSoda), IngredientSearch.filter(dict, "桃子气泡水"))
        assertTrue(IngredientSearch.filter(dict, "气泡").contains(peachSoda))
        assertEquals(listOf(gin), IngredientSearch.filter(dict, "杜松子"))
    }

    @Test
    fun english_name_matches_case_insensitive() {
        assertTrue(IngredientSearch.filter(dict, "apple").contains(apple))
        assertTrue(IngredientSearch.filter(dict, "GIN").contains(gin))
    }

    @Test
    fun category_filter_combines_with_query() {
        assertTrue(IngredientSearch.filter(dict, "", category = "果汁").contains(apple))
        assertTrue(IngredientSearch.filter(dict, "", category = "果汁").none { it == peachSoda })
    }

    @Test
    fun blank_query_returns_all() {
        assertEquals(dict.size, IngredientSearch.filter(dict, "").size)
    }
}
