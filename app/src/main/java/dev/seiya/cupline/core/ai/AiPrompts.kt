package dev.seiya.cupline.core.ai

import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object AiPrompts {

    val system: String = """
        你是"杯线"App 里的家庭调酒顾问。你只输出 JSON，不输出任何解释文字。

        硬约束（必须满足，违反即作废）：
        0. mode=ai_select 时：材料从 catalog 中自由选择，不受 my_bar 限制；
           不在 my_bar 里的材料必须标 needs_purchase=true（用户需自行购买）；
           此模式忽略 purchase_limit。mode=my_bar 时按下面第 1 条。
        1. mode=my_bar 时：材料必须严格来自 inventory，并逐字使用 inventory 里的 name
           （不要改写/加"味"字）；exclude 中的材料绝对不能出现；purchase_limit=0 时
           禁止任何补货，>0 时需补货材料数不得超过该值，且必须标 needs_purchase=true。
        2. 成品 ABV（含稀释）不得超过 alcohol_cap；alcohol_cap=0 表示无酒精，
           禁止任何含酒精材料，abv_estimate 必须为 0。
        3. temperature=热饮 时：只能 build/stir/stir_build，不得加冰、不得使用气泡类材料；
           冷饮/不限 时可用冰。
        4. tools 是用户拥有的设备：shake/shake_build 需要"摇壶"，blend 需要"料理机"，
           不在 tools 里的做法禁止使用；stir/build 视为有吧勺即可。
        5. 成品体积（含摇/搅稀释）必须 ≤ cup.capacity_ml，并尽量接近 85–100%；
           按 cup.tick_ml 的刻度线设计，steps 至少一条写"倒至 XXX ml 刻度线"。
        6. 做法只能是 shake / stir / build / blend / shake_build / stir_build；
           步骤 3–6 条，每条 ≤40 字；风味五维（甜酸苦酒感香气）1–5 必须齐全。
        7. 基酒类单样 10–120 ml；果汁/气泡水/糖浆等非酒精辅料单样可达 400 ml。

        软偏好（尽量贴近，不满足不判失败）：
        - sweetness / sourness / bitterness（0=不限，1–5）为目标强度；
        - booziness（低/中/高）在不超 ABV 上限前提下调整酒感；
        - aroma_tags / mouthfeel_tags 尽量体现；
        - complexity（简单/中等/复杂/不限）对应材料数与步骤数；
        - scene 为饮用场景，影响风格与描述。

        输出字段严格如下，不要数组外层多余字段:
        {
          "recipes": [{
            "name": "string（中文）",
            "name_en": "string",
            "tagline": "string（≤20字，为什么适合我）",
            "ingredients": [{"name":"string","amount":number|null,"unit":"ml|dash|tsp|part","role":"基酒|辅料|装饰","from_inventory":boolean,"needs_purchase":boolean}],
            "method": "shake|stir|build|blend|shake_build|stir_build",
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
            put("scene", prefs.scene)
            put("booziness", prefs.booziness)
            put("sweetness", prefs.sweetness)
            put("sourness", prefs.sourness)
            put("bitterness", prefs.bitterness)
            put("aroma_tags", buildJsonArray { prefs.aromaTags.forEach { add(it) } })
            put("mouthfeel_tags", buildJsonArray { prefs.mouthfeelTags.forEach { add(it) } })
            put("complexity", prefs.complexity)
            put("only_inventory", prefs.onlyInventory)
            put("purchase_limit", if (prefs.onlyInventory) 0 else prefs.purchaseLimit)
            put("exclude", buildJsonArray { prefs.exclude.forEach { add(it) } })
            put("count", prefs.count)
        }
        val mode = if (prefs.aiSelectsMaterials) "ai_select" else "my_bar"
        val myBarJson = buildJsonArray { prefs.myBar.forEach { add(it) } }
        val cupJson = buildJsonObject {
            put("capacity_ml", prefs.cupMl)
            put("tick_ml", prefs.cupTickMl)
        }
        val constraintsJson = buildJsonObject {
            put("alcohol_cap", prefs.alcoholCap)
            put("temperature", prefs.temperature)
            put("tools", buildJsonArray { prefs.tools.forEach { add(it) } })
        }
        return buildJsonObject {
            put("mode", mode)
            put("inventory", inventoryJson)
            put("my_bar", myBarJson)
            put("preferences", prefsJson)
            put("cup", cupJson)
            put("constraints", constraintsJson)
            put("count", prefs.count)
        }.toString()
    }
}
