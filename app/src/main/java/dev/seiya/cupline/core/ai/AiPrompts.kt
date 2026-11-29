package dev.seiya.cupline.core.ai

import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object AiPrompts {

    val system: String = """
        你是"杯线"App 里的家庭调酒顾问。你只输出 JSON，不输出任何解释文字。

        硬约束（必须满足，违反即作废）：
        1. 所有材料必须严格来自 inventory，并逐字使用 inventory 里的 name；
           exclude 中的材料绝对不能出现；不要使用任何需要额外购买的材料。
        2. must_use 中的材料必须出现在每一杯里。
        3. 成品 ABV（含稀释）不得超过 alcohol_cap；alcohol_cap=0 表示无酒精，
           禁止任何含酒精材料，abv_estimate 必须为 0。
        4. 做法只能是 shake / stir / build / blend / shake_build / stir_build；
           steps 3–6 条，每条 ≤40 字；风味五维（甜酸苦酒感香气）1–5 必须齐全。
        5. 成品液体体积（含稀释）按杯量设计：加冰时控制在 cup.capacity_ml 的 65–80%，
           给冰块留空间，不要把液体直接倒满容量；不加冰时可到 85–100%。
           steps 中写清目标 ml（例如"加至约 350 ml"），不要依赖刻度线。
        6. 基酒类单样 10–120 ml；果汁/气泡水/糖浆等非酒精辅料单样可达 400 ml。
        7. 是否加冰由你按配方决定（steps/ice 里体现），不要额外声明冷热类型。

        材料风味提示（可能不完全准确，只作搭配参考，不是硬约束）：
        - inventory 里的 flavor 字段是材料的主要风味（如"酸 3 · 果香 4"）；名称明显冲突时以名称为准。
        - 用它控制所选材料之间的平衡，不要机械照搬。

        软偏好（尽量贴近，不满足不判失败）：
        - sweetness / sourness / bitterness（0=不限，1–5）为目标强度；
        - booziness（低/中/高）在不超 ABV 上限前提下调整酒感；
        - mouthfeel_tags 尽量体现；
        - flavor_targets 是用户微调后的目标风味（axis→1–5），尽量让成品贴近这些强度；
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
        inventory: List<AiInventoryItem>,
    ): String {
        val inventoryJson = buildJsonArray {
            inventory.forEach { item ->
                add(
                    buildJsonObject {
                        put("name", item.name)
                        if (!item.nameEn.isNullOrBlank()) put("name_en", item.nameEn)
                        if (item.abv != null) put("abv", item.abv)
                        item.flavor?.takeIf { !it.isEmpty }?.let {
                            put("flavor", it.summary())
                        }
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
            put("mouthfeel_tags", buildJsonArray { prefs.mouthfeelTags.forEach { add(it) } })
            if (prefs.flavorTargets.isNotEmpty()) {
                put("flavor_targets", buildJsonObject {
                    prefs.flavorTargets.forEach { (axis, value) -> put(axis, value) }
                })
            }
            put("exclude", buildJsonArray { prefs.exclude.forEach { add(it) } })
            put("count", prefs.count)
            put("mode", if (prefs.aiSelectsMaterials) "ai_select" else "my_bar")
        }
        val mustUseJson = buildJsonArray { prefs.mustUse.forEach { add(it) } }
        val cupJson = buildJsonObject {
            put("capacity_ml", prefs.cupMl)
        }
        val constraintsJson = buildJsonObject {
            put("alcohol_cap", prefs.alcoholCap)
        }
        return buildJsonObject {
            put("inventory", inventoryJson)
            put("must_use", mustUseJson)
            put("preferences", prefsJson)
            put("cup", cupJson)
            put("constraints", constraintsJson)
            put("count", prefs.count)
        }.toString()
    }
}
