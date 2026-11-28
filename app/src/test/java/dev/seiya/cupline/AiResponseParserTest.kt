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

    @Test
    fun alcohol_cap_is_enforced() {
        val prefs = AiPrefs(count = 2, alcoholCap = 10)
        val result = AiResponseParser.parse(payload(recipe(abv = 18.0), recipe()), inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "超过上限" in it })
    }

    @Test
    fun mocktail_rejects_spirit() {
        val prefs = AiPrefs(count = 2, alcoholCap = 0)
        val result = AiResponseParser.parse(payload(recipe(abv = 11.0), recipe()), inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "无酒精" in it })
    }

    @Test
    fun hot_drink_rejects_shake_and_ice() {
        val prefs = AiPrefs(count = 2, temperature = "热饮")
        val body = payload(recipe(abv = 0.0), recipe(abv = 0.0))
            .replace("\"ice\": \"满冰\"", "\"ice\": \"满冰\"")
            .replace("\"method\": \"build\"", "\"method\": \"shake\"")
        val result = AiResponseParser.parse(body, inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "热饮" in it })
    }

    @Test
    fun method_requires_owned_tool() {
        val prefs = AiPrefs(count = 2, tools = listOf("料理机"))
        val body = payload(recipe(abv = 11.0), recipe()).replace("\"method\": \"build\"", "\"method\": \"shake\"")
        val result = AiResponseParser.parse(body, inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "摇壶" in it })
    }

    @Test
    fun exclude_is_enforced() {
        val prefs = AiPrefs(count = 2, exclude = listOf("金酒"))
        val result = AiResponseParser.parse(payload(recipe(), recipe()), inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "排除材料" in it })
    }

    @Test
    fun purchase_limit_is_enforced() {
        val prefs = AiPrefs(count = 2, onlyInventory = false, purchaseLimit = 1)
        val body = payload(recipe(), recipe())
            .replaceFirst("\"needs_purchase\": false", "\"needs_purchase\": true")
            .replaceFirst("\"needs_purchase\": false", "\"needs_purchase\": true")
        val result = AiResponseParser.parse(body, inventory, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "超过上限" in it })
    }

    @Test
    fun large_mixer_amount_is_allowed() {
        val body = """
            {
              "name": "苏打金酒",
              "ingredients": [
                {"name": "金酒", "amount": 45, "unit": "ml", "role": "基酒", "from_inventory": true, "needs_purchase": false},
                {"name": "苏打水", "amount": 300, "unit": "ml", "role": "辅料", "from_inventory": true, "needs_purchase": false}
              ],
              "method": "build",
              "ice": "满冰",
              "steps": ["加冰", "倒金酒", "补苏打水至刻度线"],
              "taste": {"sweet": 1, "sour": 1, "bitter": 1, "boozy": 2, "aroma": 2},
              "abv_estimate": 5
            }
        """.trimIndent()
        val prefs = AiPrefs(count = 2, cupMl = 500)
        val result = AiResponseParser.parse(payload(body, body), inventory + "苏打水", prefs)
        assertTrue(result.ok)
    }

    @Test
    fun material_outside_inventory_without_purchase_fails() {
        val body = payload(recipe(), recipe()).replace(
            "\"name\": \"金酒\"",
            "\"name\": \"龙舌兰\"",
        ).replace(
            "\"from_inventory\": true",
            "\"from_inventory\": false",
        )
        val result = AiResponseParser.parse(body, inventory, AiPrefs(count = 2))
        assertFalse(result.ok)
        assertTrue(result.errors.any { "不在酒柜" in it || "未标补货" in it })
    }

    @Test
    fun ai_select_mode_allows_catalog_materials_outside_bar() {
        val body = payload(recipe(ingredient = "龙舌兰"), recipe(ingredient = "龙舌兰"))
        val catalog = inventory.associateWith<String, Double?> { null } + ("龙舌兰" to 40.0)
        val prefs = AiPrefs(count = 2, aiSelectsMaterials = true, purchaseLimit = 0)
        val result = AiResponseParser.parse(body, catalog, prefs)
        assertTrue(result.ok)
    }

    @Test
    fun ai_select_mode_rejects_material_outside_catalog() {
        val body = payload(recipe(ingredient = "神秘液体"), recipe())
        val catalog = inventory.associateWith<String, Double?> { null }
        val prefs = AiPrefs(count = 2, aiSelectsMaterials = true)
        val result = AiResponseParser.parse(body, catalog, prefs)
        assertFalse(result.ok)
        assertTrue(result.errors.any { "不在材料库" in it })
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
        val result = AiResponseParser.parse(body, inventory, AiPrefs(count = 2))
        assertTrue(result.ok)
    }
}
