package dev.seiya.cupline.core.ai

data class AiConfig(
    val provider: String = "DeepSeek",
    val baseUrl: String = "https://api.deepseek.com/v1",
    val model: String = "deepseek-chat",
    val apiKey: String = "",
    val temperature: Double = 0.4,
)

data class AiPrefs(
    val taste: List<String> = emptyList(),
    val strength: String = "中",
    val scene: String = "独饮",
    val onlyInventory: Boolean = true,
    val exclude: List<String> = emptyList(),
    val count: Int = 3,
    val cupName: String = "高球杯",
    val cupMl: Int = 300,
    val cupTickMl: Int = 25,
    val carbonation: String = "不限",
    val ice: String = "不限",
    val length: String = "不限",
    val maxIngredients: Int = 0,
    val sweetness: String = "不限",
)

data class AiCup(val name: String, val ml: Int)

object AiCups {
    val presets = listOf(
        AiCup("高球杯", 300),
        AiCup("柯林杯", 350),
        AiCup("洛克杯", 300),
        AiCup("马天尼杯", 150),
        AiCup("玛格丽特杯", 200),
        AiCup("飓风杯", 450),
        AiCup("香槟杯", 200),
        AiCup("咖啡杯", 250),
    )
}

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
