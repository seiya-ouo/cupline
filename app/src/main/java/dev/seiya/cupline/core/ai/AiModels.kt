package dev.seiya.cupline.core.ai

data class AiConfig(
    val provider: String = "DeepSeek",
    val baseUrl: String = "https://api.deepseek.com/v1",
    val model: String = "deepseek-chat",
    val apiKey: String = "",
    val temperature: Double = 0.4,
)

/**
 * AI 生成请求。
 * 材料只能来自酒柜：aiSelectsMaterials=true 时由 AI 从酒柜里挑，
 * 此时 mustUse 是用户指定"必须出现"的材料；false 时只用勾选的材料。
 */
data class AiPrefs(
    val aiSelectsMaterials: Boolean = true,
    val mustUse: List<String> = emptyList(),
    val exclude: List<String> = emptyList(),
    val alcoholCap: Int = 100,           // 0=无酒精，10 / 20 / 100
    val cupMl: Int = 500,
    val sweetness: Int = 0,              // 0=不限，1–5
    val sourness: Int = 0,
    val bitterness: Int = 0,
    val booziness: String = "中",         // 低 / 中 / 高
    val mouthfeelTags: List<String> = emptyList(),
    val scene: String = "独饮",
    val count: Int = 3,
    val flavorTargets: Map<String, Int> = emptyMap(), // 自选模式微调后的目标风味
)

data class AiIngredient(
    val name: String,
    val amount: Double?,
    val unit: String?,
    val role: String,
    val fromInventory: Boolean,
    val needsPurchase: Boolean,
)

data class AiCandidate(
    val name: String,
    val nameEn: String?,
    val tagline: String?,
    val ingredients: List<AiIngredient>,
    val method: String,
    val glass: String?,
    val ice: String?,
    val garnish: String?,
    val steps: List<String>,
    val taste: Map<String, Int>,
    val abv: Double?,
    val why: String?,
)

data class AiPreset(val provider: String, val baseUrl: String, val model: String)

object AiPresets {
    val all = listOf(
        AiPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        AiPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        AiPreset("Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
        AiPreset("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
        AiPreset("硅基流动", "https://api.siliconflow.cn/v1", "Qwen/Qwen2.5-7B-Instruct"),
        AiPreset("通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"),
        AiPreset("Ollama（局域网）", "http://192.168.1.100:11434/v1", "qwen2.5:7b"),
        AiPreset("自定义", "", ""),
    )
}

/** 风味五维，顺序固定用于展示。 */
val TASTE_KEYS = listOf("sweet", "sour", "bitter", "boozy", "aroma")
val TASTE_LABELS = mapOf(
    "sweet" to "甜",
    "sour" to "酸",
    "bitter" to "苦",
    "boozy" to "酒感",
    "aroma" to "香气",
)

/** AI 生成时传给模型的材料条目；flavor 只是提示，不是硬约束。 */
data class AiInventoryItem(
    val name: String,
    val nameEn: String?,
    val abv: Double?,
    val flavor: dev.seiya.cupline.core.flavor.FlavorProfile? = null,
)
