package dev.seiya.cupline

import dev.seiya.cupline.core.ai.AiPrefs
import dev.seiya.cupline.core.ai.AiResponseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseParserTest {

    private val inventory = setOf("金酒", "青柠汁", "糖浆", "苏打水")

    private fun recipe(
        name: String = "青柠金汤力",
        ingredient: String = "金酒",
        abv: Double = 11.0,
        steps: Int = 4,
    ) = """
        {
          "name": "$name",
          "name_en": "Test",
          "tagline": "清爽低度",
          "ingredients": [
            {"name": "$ingredient", "amount": 45, "unit": "ml", "role": "基酒", "from_inventory": true, "needs_purchase": false},
            {"name": "青柠汁", "amount": 10, "unit": "ml", "role": "辅料", "from_inventory": true, "needs_purchase": false}
          ],
          "method": "build",
          "ice": "满冰",
          "steps": [${(1..steps).joinToString(",") { "\"步骤$it\"" }}],
          "taste": {"sweet": 1, "sour": 2, "bitter": 2, "boozy": 2, "aroma": 3},
          "abv_estimate": $abv,
          "why": "适合餐前"
        }
    """.trimIndent()

    private fun payload(vararg recipes: String) =
        """{"recipes": [${recipes.joinToString(",")}]}"""

    @Test
    fun valid_payload_is_accepted() {
        val result = AiResponseParser.parse(payload(recipe(), recipe("金酒苏打")), inventory, AiPrefs(count = 2))
        assertTrue(result.ok)
        assertEquals(2, result.candidates.size)
    }

    @Test
    fun markdown_fence_is_stripped() {
        val fenced = "```json\n" + payload(recipe(), recipe()) + "\n```"
        assertTrue(AiResponseParser.parse(fenced, inventory, AiPrefs(count = 2)).ok)
    }

    @Test
    fun material_outside_bar_fails() {
        val result = AiResponseParser.parse(payload(recipe(ingredient = "龙舌兰"), recipe()), inventory, AiPrefs(count = 2))
        assertFalse(result.ok)
        assertTrue(result.errors.any { "不在酒柜" in it })
    }

    @Test
    fun alcohol_cap_is_enforced() {
        val result = AiResponseParser.parse(
            payload(recipe(abv = 18.0), recipe()),
            inventory,
            AiPrefs(count = 2, alcoholCap = 10),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "超过上限" in it })
    }

    @Test
    fun exclude_is_enforced() {
        val result = AiResponseParser.parse(
            payload(recipe(), recipe()),
            inventory,
            AiPrefs(count = 2, exclude = listOf("金酒")),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "排除材料" in it })
    }

    @Test
    fun must_use_material_is_required() {
        val result = AiResponseParser.parse(
            payload(recipe(), recipe()),
            inventory,
            AiPrefs(count = 2, mustUse = listOf("苏打水")),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "指定材料" in it })
    }

    @Test
    fun truncated_last_recipe_is_repaired() {
        val full = payload(recipe("A"), recipe("B"), recipe("C"))
        val cut = full.substring(0, full.length - 50)
        val result = AiResponseParser.parse(cut, inventory, AiPrefs(count = 2))
        assertTrue(result.ok)
        assertEquals(2, result.candidates.size)
    }

    @Test
    fun trailing_comma_is_tolerated() {
        val body = payload(recipe(), recipe()).replace("}]}", ",}]}")
        assertTrue(AiResponseParser.parse(body, inventory, AiPrefs(count = 2)).ok)
    }

    @Test
    fun non_json_returns_error() {
        val result = AiResponseParser.parse("抱歉，我无法生成。", inventory, AiPrefs())
        assertFalse(result.ok)
        assertTrue(result.errors.isNotEmpty())
    }

    @Test
    fun over_cup_volume_is_kept_not_rejected() {
        val result = AiResponseParser.parse(
            payload(recipe(), recipe()),
            inventory,
            AiPrefs(count = 2, cupMl = 50),
        )
        assertTrue(result.ok)
        assertEquals(2, result.candidates.size)
    }
}
