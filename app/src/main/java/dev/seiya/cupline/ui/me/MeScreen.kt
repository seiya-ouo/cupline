package dev.seiya.cupline.ui.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seiya.cupline.AppContainer
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeScreen(container: AppContainer, onOpenTheme: () -> Unit, onOpenAiSettings: () -> Unit) {
    val inventory by container.barRepository.observeInventory()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val recipes by container.recipeRepository.observeRecipes()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val unit by container.settingsRepository.defaultUnit
        .collectAsStateWithLifecycle(initialValue = "ml")
    val theme by container.settingsRepository.themeMode
        .collectAsStateWithLifecycle(initialValue = "dark")
    val cupMl by container.settingsRepository.cupMl
        .collectAsStateWithLifecycle(initialValue = 500)
    var cupText by remember(cupMl) { mutableStateOf(cupMl.toString()) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的") },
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
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "cupline",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("杯线 · Android 调酒配比", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Stat("酒柜", "${inventory.size}")
                        Stat("配方", "${recipes.size}")
                        Stat("版本", "0.1.0")
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("偏好", fontWeight = FontWeight.SemiBold)

                    Text("默认单位", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = unit == "ml", onClick = {
                            scope.launch { container.settingsRepository.setDefaultUnit("ml") }
                        }, label = { Text("ml") })
                        FilterChip(selected = unit == "oz", onClick = {
                            scope.launch { container.settingsRepository.setDefaultUnit("oz") }
                        }, label = { Text("oz") })
                    }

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
                        label = { Text("量杯容量 ml（AI 用）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("主题", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(
                                when (theme) {
                                    "light" -> "浅色"
                                    "system" -> "跟随系统"
                                    else -> "深色"
                                },
                                fontSize = 14.sp,
                            )
                        }
                        TextButton(onClick = onOpenTheme) { Text("主题设置") }
                    }
                }
            }

            Card(
                onClick = onOpenAiSettings,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("AI 设置", fontWeight = FontWeight.SemiBold)
                        Text(
                            "服务商、模型、API Key",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        "›",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 22.sp,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("关于", fontWeight = FontWeight.SemiBold)
                    SettingRow("数据与隐私", "全部本地存储，无账号、无云同步")
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingRow("AI（BYOK）", "Key 仅存本机，不上传")
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingRow("理性饮酒", "18+ · 请勿酒后驾驶")
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    SettingRow("开源协议", "MIT · github.com/seiya-ouo/cupline")
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(Modifier.padding(end = 28.dp)) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String) {
    Column {
        Text(title, fontSize = 14.sp)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}
