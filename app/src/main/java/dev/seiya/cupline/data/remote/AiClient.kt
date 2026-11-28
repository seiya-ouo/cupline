package dev.seiya.cupline.data.remote

import dev.seiya.cupline.core.ai.AiConfig
import dev.seiya.cupline.core.ai.AiIngredient
import dev.seiya.cupline.core.ai.AiPrefs
import dev.seiya.cupline.core.ai.AiPrompts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class AiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val media = "application/json; charset=utf-8".toMediaType()

    data class Outcome(val content: String? = null, val error: String? = null)

    suspend fun generate(
        config: AiConfig,
        prefs: AiPrefs,
        inventory: List<Triple<String, String?, Double?>>,
    ): Outcome = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) return@withContext Outcome(error = "还没有填写 API Key")
        if (config.baseUrl.isBlank()) return@withContext Outcome(error = "还没有填写 Base URL")

        val body = buildJsonObject {
            put("model", config.model)
            put("temperature", config.temperature)
            put("max_tokens", 2400)
            put("stream", false)
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", AiPrompts.system)
                        },
                    )
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", AiPrompts.userMessage(prefs, inventory))
                        },
                    )
                },
            )
            if (supportsJsonMode(config.baseUrl)) {
                put("response_format", buildJsonObject { put("type", "json_object") })
            }
        }.toString()

        val request = Request.Builder()
            .url(chatUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(media))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Outcome(error = httpError(response.code, text))
                } else {
                    val content = extractContent(text)
                    if (content.isNullOrBlank()) {
                        Outcome(
                            error = extractError(text)
                                ?: "接口返回中没有 content（检查模型名/额度/是否被截断）",
                        )
                    } else {
                        Outcome(content = content)
                    }
                }
            }
        }.getOrElse { Outcome(error = "网络错误：${it.message?.take(100)}") }
    }

    /** 测速：发一条 1 token 的请求，返回给 UI 的提示文本。 */
    suspend fun test(config: AiConfig): String = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) return@withContext "请先填写 API Key"
        val body = buildJsonObject {
            put("model", config.model)
            put("max_tokens", 1)
            put("stream", false)
            put(
                "messages",
                buildJsonArray {
                    add(buildJsonObject { put("role", "user"); put("content", "ping") })
                },
            )
        }.toString()
        val request = Request.Builder()
            .url(chatUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .post(body.toRequestBody(media))
            .build()
        val started = System.currentTimeMillis()
        runCatching {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    "连接成功 · ${System.currentTimeMillis() - started} ms"
                } else {
                    httpError(response.code, text)
                }
            }
        }.getOrElse { "连接失败：${it.message?.take(100)}" }
    }

    private fun chatUrl(baseUrl: String): String {
        val base = baseUrl.trim().trimEnd('/')
        return if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
    }

    private fun supportsJsonMode(baseUrl: String): Boolean {
        val b = baseUrl.lowercase()
        return listOf("deepseek", "openai.com", "moonshot", "bigmodel", "siliconflow").any { it in b }
    }

    private fun extractContent(text: String): String? = runCatching {
        val root = json.parseToJsonElement(text) as JsonObject
        val choices = root["choices"]?.let { it as? kotlinx.serialization.json.JsonArray } ?: return@runCatching null
        val first = choices.firstOrNull()?.jsonObject ?: return@runCatching null
        val message = first["message"]?.jsonObject ?: return@runCatching null
        message["content"]?.jsonPrimitive?.content
    }.getOrNull()

    private fun extractError(text: String): String? = runCatching {
        val root = json.parseToJsonElement(text) as JsonObject
        val err = root["error"] as? JsonObject ?: return@runCatching null
        val message = (err["message"] as? JsonPrimitive)?.content
        val code = (err["code"] as? JsonPrimitive)?.content
        listOfNotNull(code, message).joinToString("：").takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun httpError(code: Int, body: String): String {
        val snippet = body.take(120).replace("\n", " ")
        return when (code) {
            401 -> "API Key 无效（401），去设置里检查"
            403 -> "没有权限（403）：$snippet"
            404 -> "接口地址不对（404），检查 Base URL"
            429 -> "请求太频繁或额度用完（429），稍后再试"
            else -> "HTTP $code：$snippet"
        }
    }
}
