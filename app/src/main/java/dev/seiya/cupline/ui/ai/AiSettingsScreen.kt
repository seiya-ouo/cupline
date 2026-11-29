package dev.seiya.cupline.ui.ai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.ai.AiConfig
import dev.seiya.cupline.core.ai.AiPresets
import dev.seiya.cupline.data.remote.AiClient
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val client = remember { AiClient() }
    var provider by remember { mutableStateOf("DeepSeek") }
    var baseUrl by remember { mutableStateOf("https://api.deepseek.com/v1") }
    var model by remember { mutableStateOf("deepseek-chat") }
    var apiKey by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    val savedCupMl by container.settingsRepository.cupMl
        .collectAsStateWithLifecycle(initialValue = 500)
    var cupText by remember(savedCupMl) { mutableStateOf(savedCupMl.toString()) }

    LaunchedEffect(Unit) {
        val config = container.settingsRepository.aiConfig()
        provider = config.provider
        baseUrl = config.baseUrl
        model = config.model
        hasKey = config.apiKey.isNotBlank()
    }

    fun currentConfig(): AiConfig = AiConfig(
        provider = provider,
        baseUrl = baseUrl.trim(),
        model = model.trim(),
        apiKey = apiKey.trim(),
        temperature = 0.4,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI 设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "使用你自己的 API Key（BYOK）。默认 DeepSeek，也可以选其他 OpenAI 兼容服务或本地 Ollama。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )

            Text("出品", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
            OutlinedTextField(
                value = cupText,
                onValueChange = { input ->
                    cupText = input.filter { it.isDigit() }.take(3)
                    cupText.toIntOrNull()?.let { value ->
                        if (value in 80..900) {
                            scope.launch { container.settingsRepository.setCupMl(value) }
                        }
                    }
                },
                label = { Text("量杯容量 ml") },
                supportingText = { Text("AI 按这个容量控制成品体积，80–900 ml") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("服务商", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiPresets.all.forEach { preset ->
                    FilterChip(
                        selected = provider == preset.provider,
                        onClick = {
                            provider = preset.provider
                            if (preset.provider != "自定义") {
                                baseUrl = preset.baseUrl
                                model = preset.model
                            }
                        },
                        label = { Text(preset.provider) },
                    )
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("模型名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = {
                    Text(if (hasKey) "API Key（已保存，留空不修改）" else "API Key")
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            container.settingsRepository.saveAiConfig(currentConfig())
                            if (apiKey.isNotBlank()) hasKey = true
                            apiKey = ""
                            message = "已保存。Key 用 Keystore 加密，只存本机。"
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("保存") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            testing = true
                            message = null
                            val saved = container.settingsRepository.aiConfig()
                            val config = currentConfig().copy(
                                apiKey = apiKey.ifBlank { saved.apiKey },
                            )
                            message = client.test(config)
                            testing = false
                        }
                    },
                    enabled = !testing,
                    modifier = Modifier.weight(1f),
                ) { Text(if (testing) "测试中…" else "测试连接") }
            }

            if (hasKey) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            container.settingsRepository.clearAiKey()
                            hasKey = false
                            apiKey = ""
                            message = "已清除本机保存的 Key。"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("清除已保存的 Key") }
            }

            message?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp,
                )
            }

            Text(
                "提示：Ollama 需要和手机同一局域网，Base URL 填 http://电脑IP:11434/v1。" +
                    "明文 HTTP 只建议在你信任的网络使用；公共网络请用 HTTPS 反向代理。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
}
