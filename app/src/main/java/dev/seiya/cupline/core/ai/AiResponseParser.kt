package dev.seiya.cupline.core.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/**
 * 解析并校验 AI 返回的 JSON。硬约束必须全部通过：
 * 材料白名单/排除、补货上限、材料数、ABV 上限/无酒精、冷热与做法、工具、
 * 杯量上限、步骤数、风味五维。软偏好不判失败。
 */
object AiResponseParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val carbonatedWords = listOf("气泡", "苏打", "汤力", "可乐", "香槟", "起泡", "雪碧", "汽水", "姜啤")

    data class Result(
        val candidates: List<AiCandidate> = emptyList(),
        val errors: List<String> = emptyList(),
    ) {
        val ok: Boolean get() = errors.isEmpty() && candidates.isNotEmpty()
    }

    fun parse(raw: String, inventory: Set<String>, prefs: AiPrefs): Result =
        parse(raw, inventory.associateWith { null }, prefs)

    fun parse(raw: String, inventory: Map<String, Double?>, prefs: AiPrefs): Result {
        val cleaned = stripFence(raw)
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return Result(errors = listOf("返回内容不是 JSON 对象"))
        val body = cleaned.substring(start, end + 1)

        val sanitized = runCatching {
            body
                .replace(Regex(",\\s*]"), "]")
                .replace(Regex(",\\s*\\}"), "}")
        }.getOrDefault(body)
        val root = parseRoot(sanitized)
            ?: return Result(errors = listOf("JSON 解析失败：返回内容不完整或格式错误"))

        val recipes = root["recipes"] as? JsonArray
            ?: return Result(errors = listOf("缺少 recipes 数组"))

        val errors = mutableListOf<String>()
        val candidates = mutableListOf<AiCandidate>()

        if (recipes.isEmpty()) {
            errors += "没有解析到可用候选"
        }

        val purchaseLimit = if (prefs.onlyInventory) 0 else prefs.purchaseLimit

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
                val ingredientAbv = inventory[ingName]
                val maxMl = if (role == "基酒" || (ingredientAbv != null && ingredientAbv > 0)) 120.0 else 400.0
                if (role != "装饰" && ml != 0.0 && (ml < 1 || ml > maxMl)) {
                    errors += "$prefix「$ingName」用量 ${"%.1f".format(ml)} ml 超范围"
                }
                val inInventory = ingName in inventory
                if (prefs.aiSelectsMaterials) {
                    if (!inInventory) errors += "$prefix「$ingName」不在材料库"
                } else {
                    if (!inInventory && !needsPurchase) {
                        errors += "$prefix「$ingName」不在酒柜且未标补货"
                    }
                    if (inInventory && needsPurchase) {
                        errors += "$prefix「$ingName」已在酒柜，不应标补货"
                    }
                }
                if (fromInventory && inventory.isNotEmpty() && ingName !in inventory) {
                    errors += "$prefix「$ingName」标为已有，但不在酒柜里"
                }
                if (prefs.exclude.any { it.isNotBlank() && ingName.contains(it, ignoreCase = true) }) {
                    errors += "$prefix 出现排除材料「$ingName」"
                }
                if (needsPurchase) purchases++
                ingredients += AiIngredient(ingName, amount, unit, role, fromInventory, needsPurchase)
            }
            if (!prefs.aiSelectsMaterials) {
                if (purchases > purchaseLimit) {
                    errors += "$prefix 需补货 $purchases 样，超过上限 $purchaseLimit"
                }
                if (purchases > 2) errors += "$prefix 需补货材料超过 2 个"
            }

            val steps = (obj["steps"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content } ?: emptyList()
            if (steps.size !in 3..6) errors += "$prefix 步骤应为 3–6 条"

            val method = obj.str("method")?.lowercase()
            if (method !in setOf("shake", "stir", "build", "blend", "shake_build", "stir_build")) {
                errors += "$prefix 做法非法：$method"
            }
            if ((method == "shake" || method == "shake_build") && "摇壶" !in prefs.tools) {
                errors += "$prefix 用了摇和，但没勾选摇壶"
            }
            if (method == "blend" && "料理机" !in prefs.tools) {
                errors += "$prefix 用了搅打，但没有料理机"
            }
            if (prefs.temperature == "热饮") {
                if (method !in setOf("build", "stir", "stir_build")) {
                    errors += "$prefix 热饮不能用摇和/搅打"
                }
                val iceText = obj.str("ice").orEmpty()
                if (iceText.contains("冰")) errors += "$prefix 热饮不应加冰"
                if (ingredients.any { ing -> carbonatedWords.any { it in ing.name } }) {
                    errors += "$prefix 热饮不应使用气泡类材料"
                }
            }

            val tasteObj = obj["taste"] as? JsonObject
            val taste = TASTE_KEYS.mapNotNull { k -> tasteObj?.int(k)?.let { k to it } }.toMap()
            if (taste.size != 5) errors += "$prefix 风味应为五维"

            val abv = obj.double("abv_estimate")
            if (abv == null) {
                errors += "$prefix 缺少 ABV 估算"
            } else {
                if (abv < 0 || abv > 40) errors += "$prefix ABV 超出 0–40%"
                if (abv > prefs.alcoholCap) {
                    errors += "$prefix ABV ${"%.0f".format(abv)}% 超过上限 ${prefs.alcoholCap}%"
                }
            }
            if (prefs.alcoholCap == 0) {
                val hasAlcohol = ingredients.any { ing ->
                    val ingredientAbv = inventory[ing.name]
                    (ingredientAbv != null && ingredientAbv > 0) || (ingredientAbv == null && ing.role == "基酒")
                }
                if (hasAlcohol) errors += "$prefix 无酒精模式下出现了含酒精材料"
                if (abv != null && abv > 0.5) errors += "$prefix 无酒精模式下 ABV 应为 0"
            }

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
            if (ingredients.isEmpty()) errors += "$prefix 没有材料"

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

    private fun parseRoot(body: String): JsonObject? {
        runCatching { json.parseToJsonElement(body) as JsonObject }.getOrNull()?.let { return it }
        return repairRecipes(body)
    }

    /**
     * 模型偶尔会截断最后一个对象或带尾逗号。这里按大括号配对提取每个完整 recipe，
     * 丢弃残缺部分，包装成合法的 {"recipes":[...]} 再走校验。
     */
    private fun repairRecipes(body: String): JsonObject? {
        val key = body.indexOf("\"recipes\"")
        if (key < 0) return null
        val start = body.indexOf('[', key)
        if (start < 0) return null

        val objects = mutableListOf<JsonObject>()
        var depth = 0
        var inString = false
        var escaped = false
        var objStart = -1

        var i = start + 1
        while (i < body.length) {
            val c = body[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                i++
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objStart = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            runCatching {
                                json.parseToJsonElement(body.substring(objStart, i + 1)) as JsonObject
                            }.getOrNull()?.let { objects += it }
                            objStart = -1
                        }
                    }
                }
                ']' -> if (depth == 0) break
            }
            i++
        }

        if (objects.isEmpty()) return null
        return JsonObject(mapOf("recipes" to JsonArray(objects)))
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
