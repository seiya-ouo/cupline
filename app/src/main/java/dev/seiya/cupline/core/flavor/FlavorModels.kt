package dev.seiya.cupline.core.flavor

enum class FlavorAxis(val key: String, val label: String, val hint: String) {
    SWEET("sweet", "甜", "甜味强度"),
    SOUR("sour", "酸", "酸味强度"),
    BITTER("bitter", "苦", "苦味强度"),
    SALTY("salty", "咸", "咸味强度"),
    UMAMI("umami", "鲜", "鲜味/谷氨酸感"),
    SPICY("spicy", "辣", "辣椒素带来的灼辣感"),
    FIZZ("fizz", "气泡", "碳酸气泡感"),
    CREAMY("creamy", "奶油", "奶脂/顺滑感"),
    SMOKY("smoky", "烟熏", "烟熏/泥煤/烘烤感"),
    HERBAL("herbal", "草本", "草本/植物/香料感"),
    FRUITY("fruity", "果香", "水果香气"),
    FLORAL("floral", "花香", "花香/花香调"),
    BODY("body", "醇厚", "口感厚度/粘稠度，不是酒精度"),
}

data class FlavorProfile(
    val axes: Map<FlavorAxis, Int> = emptyMap(),
    val source: String = "rule",
    val confidence: String = "low",
) {
    val isEmpty: Boolean get() = axes.isEmpty()

    /** 只比较 2 分以上的明显风味，1 分视为噪音。 */
    fun significantAxes(): Map<FlavorAxis, Int> = axes.filterValues { it >= 2 }

    fun summary(limit: Int = 6): String = FlavorAxis.entries
        .mapNotNull { axis -> axes[axis]?.let { axis.label to it } }
        .take(limit)
        .joinToString(" · ") { (label, value) -> "$label $value" }

    fun sourceLabel(): String = when (source) {
        "user" -> "手动设置"
        "ai" -> "AI 校准"
        "seed" -> "内置画像"
        "rule" -> "规则判断"
        else -> source
    }
}

object FlavorRules {

    private val keywords: Map<FlavorAxis, List<String>> = mapOf(
        FlavorAxis.SWEET to listOf("糖", "糖浆", "蜂蜜", "甜", "蜜", "枫", "焦糖", "奶油利口"),
        FlavorAxis.SOUR to listOf("柠檬", "青柠", "酸", "醋", "百香果", "洛神", "酸梅", "蔓越莓", "柚子"),
        FlavorAxis.BITTER to listOf("苦精", "苦", "金巴利", "西娜", "汤力", "咖啡", "可可", "巧克力"),
        FlavorAxis.SALTY to listOf("盐", "咸", "橄榄", "酱油", "味噌", "海带"),
        FlavorAxis.UMAMI to listOf("酱油", "味噌", "番茄", "蘑菇", "海带", "牛肉", "鸡精"),
        FlavorAxis.SPICY to listOf("辣椒", "辣酱", "辣", "姜", "胡椒", "芥末", "tabasco", "wasabi", "辣味"),
        FlavorAxis.FIZZ to listOf("苏打", "气泡", "碳酸", "汤力", "可乐", "啤酒", "香槟", "起泡", "sparkling"),
        FlavorAxis.CREAMY to listOf("奶油", "牛奶", "椰奶", "鸡蛋", "酸奶", "百利甜", "炼乳"),
        FlavorAxis.SMOKY to listOf("烟熏", "泥煤", "培根", "梅斯卡尔", "mezcal", "拉弗格", "烟"),
        FlavorAxis.HERBAL to listOf("薄荷", "罗勒", "迷迭香", "百里香", "苦艾", "金酒", "味美思", "杜松", "草本"),
        FlavorAxis.FRUITY to listOf("果汁", "橙", "苹果", "菠萝", "桃", "莓", "葡萄", "芒果", "百香果", "荔枝", "柚子", "香蕉", "椰"),
        FlavorAxis.FLORAL to listOf("花", "玫瑰", "接骨木", "紫罗兰", "薰衣草", "洋甘菊", "桂花"),
    )

    private val categoryDefaults: Map<String, Map<FlavorAxis, Int>> = mapOf(
        "基酒" to mapOf(FlavorAxis.BODY to 3),
        "利口酒" to mapOf(FlavorAxis.SWEET to 2, FlavorAxis.BODY to 2),
        "葡萄酒·味美思" to mapOf(FlavorAxis.SOUR to 1, FlavorAxis.FRUITY to 2, FlavorAxis.BODY to 2),
        "苦精" to mapOf(FlavorAxis.BITTER to 3, FlavorAxis.HERBAL to 2),
        "果汁" to mapOf(FlavorAxis.SOUR to 2, FlavorAxis.FRUITY to 3, FlavorAxis.SWEET to 1),
        "糖浆" to mapOf(FlavorAxis.SWEET to 4),
        "气泡·苏打" to mapOf(FlavorAxis.FIZZ to 4),
        "乳制品·蛋" to mapOf(FlavorAxis.CREAMY to 3),
        "香料·装饰" to mapOf(FlavorAxis.HERBAL to 1),
    )

    fun infer(name: String, category: String): FlavorProfile {
        val text = name.lowercase()
        val values = mutableMapOf<FlavorAxis, Int>()
        var hit = false

        keywords.forEach { (axis, words) ->
            if (words.any { it.lowercase() in text }) {
                values[axis] = 3
                hit = true
            }
        }

        // 辣椒酱 / 辣酱这类：辣为主，同时带咸鲜
        if (values[FlavorAxis.SPICY] != null && ("酱" in name || "辣椒" in name)) {
            values[FlavorAxis.SPICY] = 4
            values[FlavorAxis.SALTY] = 2
            values[FlavorAxis.UMAMI] = 2
        }

        categoryDefaults[category]?.forEach { (axis, value) ->
            values[axis] = maxOf(values[axis] ?: 0, value)
        }

        val confidence = when {
            hit -> "medium"
            values.isNotEmpty() -> "low"
            else -> "low"
        }
        return FlavorProfile(axes = values, source = "rule", confidence = confidence)
    }
}

/** 多个材料的风味取每轴最大值，表示「这组材料能提供的主要风味」。 */
fun aggregateFlavors(profiles: List<FlavorProfile>): FlavorProfile {
    if (profiles.isEmpty()) return FlavorProfile()
    val axes = mutableMapOf<FlavorAxis, Int>()
    profiles.forEach { profile ->
        profile.axes.forEach { (axis, value) ->
            axes[axis] = maxOf(axes[axis] ?: 0, value)
        }
    }
    return FlavorProfile(axes = axes, source = "materials", confidence = "medium")
}
