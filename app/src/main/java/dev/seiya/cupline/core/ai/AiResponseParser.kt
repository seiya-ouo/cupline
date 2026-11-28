package dev.seiya.cupline.core.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/**
 * 解析并校验 AI 返回的 JSON。校验规则对齐 PRD §5.3：
 * 2–3 个候选、材料白名单、用量区间、ABV 区间、only_inventory 时不得补货、步骤 3–6 条等。
 */
object AiResponseParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    data class Result(
        val candidates: List<AiCandidate> = emptyList(),
        val errors: List<String> = emptyList(),
    ) {
        val ok: Boolean get() = errors.isEmpty() && candidates.isNotEmpty()
    }

    fun parse(raw: String, inventory: Set<String>, prefs: AiPrefs): Result {
        val cleaned = stripFence(raw)
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return Result(errors = listOf("返回内容不是 JSON 对象"))
        val body = cleaned.substring(start, end + 1)

        val root = runCatching { json.parseToJsonElement(body) as JsonObject }
            .getOrElse { return Result(errors = listOf("JSON 解析失败：${it.message?.take(80)}")) }

        val recipes = root["recipes"] as? JsonArray
            ?: return Result(errors = listOf("缺少 recipes 数组"))

        val errors = mutableListOf<String>()
        val candidates = mutableListOf<AiCandidate>()

        if (recipes.size !in 2..3) {
            if (prefs.count in 2..3 && recipes.size != prefs.count) {
                errors += "候选数量应为 ${prefs.count} 个，实际 ${recipes.size} 个"
            }
        }

        recipes.forEachIndexed { index, element ->
            val obj = element as? JsonObject ?: run {
                errors += "第 ${index + 1} 个候选不是对象"
                return@forEachIndexed
            }
            val prefix = "第 ${index + 1} 杯"
            val name = obj.str("name")
            if (name.isNullOrBlank()) errors += "$prefix 缺少名称"

            val ingArray = obj["ingredients"] as? JsonArray ?: run {
                errors += "$prefix 缺少 ingredients"
                return@forEachIndexed
            }
            val ingredients = mutableListOf<AiIngredient>()
            var purchases = 0
            ingArray.forEach { ie ->
                val io = ie as? JsonObject ?: return@forEach
                val ingName = io.str("name") ?: return@forEach
                val amount = io.double("amount")
                val unit = io.str("unit")
                val role = io.str("role") ?: "辅料"
                val fromInventory = io.bool("from_inventory") ?: false
                val needsPurchase = io.bool("needs_purchase") ?: false
                val ml = when (unit) {
                    "part" -> (amount ?: 0.0) * 30
                    "dash" -> (amount ?: 0.0) * 0.9
                    "tsp", "barspoon" -> (amount ?: 0.0) * 5
                    else -> amount ?: 0.0
                }
                if (role != "装饰" && ml != 0.0 && (ml < 1 || ml > 120)) {
                    errors += "$prefix「$ingName」用量 ${"%.1f".format(ml)} ml 超范围"
                }
                if (fromInventory && inventory.isNotEmpty() && ingName !in inventory) {
                    errors += "$prefix「$ingName」标为已有，但不在酒柜里"
                }
                if (needsPurchase) purchases++
                ingredients += AiIngredient(ingName, amount, unit, role, fromInventory, needsPurchase)
            }
            if (prefs.onlyInventory && purchases > 0) {
                errors += "$prefix 用了「仅现有材料」却要求补货 $purchases 样"
            }
            if (purchases > 2) errors += "$prefix 需补货材料超过 2 个"

            val steps = (obj["steps"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content } ?: emptyList()
            if (steps.size !in 3..6) errors += "$prefix 步骤应为 3–6 条"

            val method = obj.str("method")?.lowercase()
            if (method !in setOf("shake", "stir", "build", "blend", "shake_build", "stir_build")) {
                errors += "$prefix 做法非法：$method"
            }

            val tasteObj = obj["taste"] as? JsonObject
            val taste = TASTE_KEYS.mapNotNull { k -> tasteObj?.int(k)?.let { k to it } }.toMap()
            if (taste.size != 5) errors += "$prefix 风味应为五维"

            val abv = obj.double("abv_estimate")
            if (abv != null && (abv < 5 || abv > 40)) errors += "$prefix ABV ${"%.0f".format(abv)}% 超范围"

            if (ingredients.isEmpty()) errors += "$prefix 没有材料"

            val methodDilution = when (method) {
                "shake" -> 0.20
                "stir" -> 0.15
                "build" -> 0.10
                "blend" -> 0.20
                "shake_build" -> 0.15
                "stir_build" -> 0.125
                else -> 0.10
            }
            val liquidMl = ingredients.filter { it.role != "装饰" }.sumOf { ing ->
                val amount = ing.amount ?: 0.0
                when (ing.unit) {
                    "part" -> amount * 30
                    "dash" -> amount * 0.9
                    "tsp", "barspoon" -> amount * 5
                    else -> amount
                }
            }
            val finalMl = liquidMl * (1 + methodDilution)
            if (prefs.cupMl > 0 && finalMl > prefs.cupMl * 1.05) {
                errors += "$prefix 成品 ${"%.0f".format(finalMl)} ml 超过杯量 ${prefs.cupMl} ml"
            }
            val nonGarnish = ingredients.count { it.role != "装饰" }
            if (prefs.maxIngredients > 0 && nonGarnish > prefs.maxIngredients) {
                errors += "$prefix 材料 $nonGarnish 种，超过上限 ${prefs.maxIngredients}"
            }

            if (!name.isNullOrBlank() && ingredients.isNotEmpty()) {
                candidates += AiCandidate(
                    name = name,
                    nameEn = obj.str("name_en"),
                    tagline = obj.str("tagline"),
                    ingredients = ingredients,
                    method = method ?: "build",
                    glass = obj.str("glass"),
                    ice = obj.str("ice"),
                    garnish = obj.str("garnish"),
                    steps = steps,
                    taste = taste,
                    abv = abv,
                    why = obj.str("why"),
                )
            }
        }

        return Result(candidates = candidates, errors = errors.distinct())
    }

    fun stripFence(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            s = s.removePrefix("```json").removePrefix("```JSON").removePrefix("```")
            val close = s.lastIndexOf("```")
            if (close >= 0) s = s.substring(0, close)
        }
        return s.trim()
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
}
