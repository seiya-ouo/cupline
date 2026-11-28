package dev.seiya.cupline.core.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object AiPrompts {

    private val json = Json

    val system: String = """
        你是"杯线"App 里的家庭调酒顾问。你只输出 JSON，不输出任何解释文字。

        规则：
        1. 只能使用我提供的 inventory 中的材料；若 only_inventory=true，禁止任何额外材料；
           若允许补货，最多 2 个，并标 needs_purchase=true。
        2. 用量必须是可执行的毫升/滴/茶匙数值，总和 60–250 ml，成品 ABV 5–40%，
           并符合 preferences.strength 指定区间。
        3. 做法只能是 shake / stir / build / blend / shake_build / stir_build。
        4. 严格遵守 preferences：exclude 中的材料不得出现；低糖时糖类合计 ≤15 ml；
           不加气泡时不得出现汽水类。
        5. 优先给出经典鸡尾酒或其合理变体；不要发明无法执行的技法。
        6. 风味自评 1–5 分（甜、酸、苦、酒感、香气），五维齐全。
        7. 成品体积（含摇/搅稀释）必须 ≤ cup.capacity_ml，并尽量接近 85–100%；
           按 cup.tick_ml 的刻度线设计，steps 至少有一条写"倒至 XXX ml 刻度线"。
        8. 遵守 filters：carbonation（有气泡/无气泡）、ice、length（短饮/长饮）、
           max_ingredients（0=不限，否则非装饰材料数不得超过）、sweetness（低糖/正常/偏甜）。
        9. 输出字段严格按下面约定，不要数组外层多余字段。

        字段约定:
        {
          "recipes": [{
            "name": "string（中文）",
            "name_en": "string",
            "tagline": "string（≤20字，为什么适合我）",
            "ingredients": [{"name":"string","amount":number|null,"unit":"ml|dash|tsp|part","role":"基酒|辅料|装饰","from_inventory":boolean,"needs_purchase":boolean}],
            "method": "shake|stir|build|blend|shake_build|stir_build",
            "glass": "string",
            "ice": "string",
            "garnish": "string",
            "steps": ["string（3–6条，≤40字）"],
            "taste": {"sweet":1,"sour":1,"bitter":1,"boozy":1,"aroma":1},
            "abv_estimate": number,
            "why": "string（≤80字）"
          }]
        }
    """.trimIndent()

    fun userMessage(
        prefs: AiPrefs,
        inventory: List<Triple<String, String?, Double?>>,
    ): String {
        val inventoryJson = buildJsonArray {
            inventory.forEach { (name, nameEn, abv) ->
                add(
                    buildJsonObject {
                        put("name", name)
                        if (!nameEn.isNullOrBlank()) put("name_en", nameEn)
                        if (abv != null) put("abv", abv)
                    },
                )
            }
        }
        val prefsJson = buildJsonObject {
            put("taste", buildJsonArray { prefs.taste.forEach { add(it) } })
            put("scene", prefs.scene)
            put("strength", prefs.strength)
            put("exclude", buildJsonArray { prefs.exclude.forEach { add(it) } })
            put("only_inventory", prefs.onlyInventory)
            put("count", prefs.count)
        }
        val cupJson = buildJsonObject {
            put("name", prefs.cupName)
            put("capacity_ml", prefs.cupMl)
            put("tick_ml", prefs.cupTickMl)
        }
        val filtersJson = buildJsonObject {
            put("carbonation", prefs.carbonation)
            put("ice", prefs.ice)
            put("length", prefs.length)
            put("max_ingredients", prefs.maxIngredients)
            put("sweetness", prefs.sweetness)
        }
        return buildJsonObject {
            put("inventory", inventoryJson)
            put("preferences", prefsJson)
            put("cup", cupJson)
            put("filters", filtersJson)
            put("count", prefs.count)
        }.toString()
    }
}
