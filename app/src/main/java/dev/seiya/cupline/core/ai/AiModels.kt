package dev.seiya.cupline.core.ai

data class AiConfig(
    val provider: String = "DeepSeek",
    val baseUrl: String = "https://api.deepseek.com/v1",
    val model: String = "deepseek-chat",
    val apiKey: String = "",
    val temperature: Double = 0.4,
)

/**
 * AI 生成请求。按「硬约束（可校验）/ 软偏好（只影响排序）/ 出品规格」组织。
 */
data class AiPrefs(
    // 事实 / 材料
    val aiSelectsMaterials: Boolean = false,
    val myBar: List<String> = emptyList(),
    val onlyInventory: Boolean = true,
    val purchaseLimit: Int = 0,          // 0–2，仅 onlyInventory=false 时生效
    val exclude: List<String> = emptyList(),

    // 硬约束
    val alcoholCap: Int = 100,           // 0=无酒精，10 / 20 / 100
    val temperature: String = "不限",     // 冷饮 / 热饮 / 不限
    val tools: List<String> = listOf("摇壶", "料理机"),
    val cupMl: Int = 500,                // 量杯/容器容量
    val cupTickMl: Int = 25,

    // 软偏好
    val sweetness: Int = 0,              // 0=不限，1–5
    val sourness: Int = 0,
    val bitterness: Int = 0,
    val booziness: String = "中",         // 低 / 中 / 高（在不超 ABV 上限前提下）
    val aromaTags: List<String> = emptyList(),
    val mouthfeelTags: List<String> = emptyList(),
    val complexity: String = "不限",      // 简单 / 中等 / 复杂 / 不限
    val scene: String = "独饮",

    // 出品
    val count: Int = 3,
)

val CUP_CAPACITY_PRESETS = listOf(300, 500, 700)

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

/** 可选工具，用于限制做法。 */
val AI_TOOLS = listOf("摇壶", "料理机")
