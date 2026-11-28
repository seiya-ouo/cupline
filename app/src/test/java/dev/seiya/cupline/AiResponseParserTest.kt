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
          "glass": "高球杯",
          "ice": "满冰",
          "garnish": "青柠角",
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
        val result = AiResponseParser.parse(
            payload(recipe("青柠金汤力"), recipe("金酒苏打")),
            inventory,
            AiPrefs(count = 2),
        )
        assertTrue(result.ok)
        assertEquals(2, result.candidates.size)
        assertEquals("青柠金汤力", result.candidates[0].name)
        assertEquals(11.0, result.candidates[0].abv!!, 0.01)
    }

    @Test
    fun markdown_fence_is_stripped() {
        val fenced = "```json\n" + payload(recipe(), recipe()) + "\n```"
        val result = AiResponseParser.parse(fenced, inventory, AiPrefs(count = 2))
        assertTrue(result.ok)
    }

    @Test
    fun unknown_inventory_item_fails() {
        val result = AiResponseParser.parse(
            payload(recipe(ingredient = "龙舌兰"), recipe()),
            inventory,
            AiPrefs(count = 2),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "不在酒柜" in it })
    }

    @Test
    fun purchase_attempt_with_only_inventory_fails() {
        val body = payload(recipe(), recipe()).replace(
            "\"needs_purchase\": false",
            "\"needs_purchase\": true",
        )
        val result = AiResponseParser.parse(body, inventory, AiPrefs(onlyInventory = true, count = 2))
        assertFalse(result.ok)
        assertTrue(result.errors.any { "补货" in it })
    }

    @Test
    fun invalid_abv_fails() {
        val result = AiResponseParser.parse(
            payload(recipe(abv = 80.0), recipe()),
            inventory,
            AiPrefs(count = 2),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "ABV" in it })
    }

    @Test
    fun too_few_steps_fails() {
        val result = AiResponseParser.parse(
            payload(recipe(steps = 1), recipe()),
            inventory,
            AiPrefs(count = 2),
        )
        assertFalse(result.ok)
        assertTrue(result.errors.any { "步骤" in it })
    }

    @Test
    fun non_json_returns_error() {
        val result = AiResponseParser.parse("抱歉，我无法生成。", inventory, AiPrefs())
        assertFalse(result.ok)
        assertTrue(result.errors.isNotEmpty())
    }
}
