package dev.seiya.cupline.ui.ai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.ai.AI_TOOLS
import dev.seiya.cupline.core.ai.AiCandidate
import dev.seiya.cupline.core.ai.CUP_CAPACITY_PRESETS
import dev.seiya.cupline.core.ai.TASTE_KEYS
import dev.seiya.cupline.core.ai.TASTE_LABELS
import dev.seiya.cupline.data.local.InventoryItemEntity
import dev.seiya.cupline.data.local.RecipeEntity
import kotlin.math.roundToInt

private val AROMA_TAGS = listOf("果香", "草本", "香料", "花香", "咖啡")
private val MOUTHFEEL_TAGS = listOf("清爽", "圆润", "奶油", "辛辣", "烟熏")
private val SCENES = listOf("餐前", "佐餐", "派对", "独饮", "睡前", "解暑")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
) {
    val vm: AiViewModel = viewModel(factory = AiViewModel.factory(container))
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    var showExclude by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI 调酒师") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "AI 设置")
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
            if (!vm.hasKey) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("还没有接入 AI", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(
                            "填一个自己的 API Key（默认 DeepSeek），杯线就会按你的酒柜推荐配比。Key 只存本机。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                        Button(onClick = onOpenSettings) { Text("去配置") }
                    }
                }
            }

            SectionTitle("材料")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !vm.aiSelectsMaterials,
                    onClick = { vm.updateAiSelectsMaterials(false) },
                    label = { Text("用我的酒柜") },
                )
                FilterChip(
                    selected = vm.aiSelectsMaterials,
                    onClick = { vm.updateAiSelectsMaterials(true) },
                    label = { Text("AI 帮我选材料") },
                )
            }
            if (vm.aiSelectsMaterials) {
                Text(
                    "不熟悉材料也没关系：AI 会从内置材料库里挑，可能包含你没有的，结果会标「需购买」。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    inventory.forEach { item ->
                        FilterChip(
                            selected = item.id in vm.selected,
                            onClick = { vm.toggleItem(item.id) },
                            label = { Text(item.name) },
                        )
                    }
                    if (inventory.isEmpty()) {
                        Text("酒柜还是空的，可以切到「AI 帮我选材料」。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "缺料补货",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.width(64.dp),
                    )
                    listOf(0 to "仅现有", 1 to "补 1 样", 2 to "补 2 样").forEach { (value, label) ->
                        FilterChip(
                            selected = vm.purchaseLimit == value,
                            onClick = { vm.updatePurchaseLimit(value) },
                            label = { Text(label) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (vm.exclude.isEmpty()) "没有排除材料"
                    else "已排除 ${vm.exclude.size} 种：${vm.exclude.joinToString("、")}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showExclude = true }) { Text("排除材料") }
            }

            SectionTitle("硬约束（不满足会重生成）")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "酒精上限",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(64.dp),
                )
                listOf(0 to "无酒精", 10 to "≤10%", 20 to "≤20%", 100 to "不限").forEach { (value, label) ->
                    FilterChip(
                        selected = vm.alcoholCap == value,
                        onClick = { vm.updateAlcoholCap(value) },
                        label = { Text(label) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "温度",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(64.dp),
                )
                listOf("不限", "冷饮", "热饮").forEach { value ->
                    FilterChip(
                        selected = vm.temperature == value,
                        onClick = { vm.updateTemperature(value) },
                        label = { Text(value) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CUP_CAPACITY_PRESETS.forEach { ml ->
                    FilterChip(
                        selected = vm.cupMl == ml,
                        onClick = { vm.updateCupMl(ml) },
                        label = { Text("$ml ml") },
                    )
                }
                Text("量杯/容器容量", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            var cupText by remember(vm.cupMl) { mutableStateOf(vm.cupMl.toString()) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = cupText,
                    onValueChange = { input ->
                        cupText = input.filter { it.isDigit() }.take(3)
                        cupText.toIntOrNull()?.let { vm.updateCupMl(it) }
                    },
                    label = { Text("量杯容量 ml") },
                    singleLine = true,
                    modifier = Modifier.width(130.dp),
                )
                Text("刻度", fontSize = 12.sp)
                listOf(10, 20, 25, 50).forEach { tick ->
                    FilterChip(
                        selected = vm.cupTickMl == tick,
                        onClick = { vm.updateCupTick(tick) },
                        label = { Text("$tick") },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "设备",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(64.dp),
                )
                AI_TOOLS.forEach { tool ->
                    FilterChip(
                        selected = tool in vm.tools && vm.temperature != "热饮",
                        onClick = { vm.toggleTool(tool) },
                        enabled = vm.temperature != "热饮",
                        label = { Text(tool) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Text("不勾选则禁用对应做法", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when {
                vm.temperature == "热饮" -> Hint("热饮模式：将禁用摇和/料理机、冰与气泡材料")
                vm.alcoholCap == 0 -> Hint("无酒精模式：不会使用任何含酒精材料")
                vm.purchaseLimit > 0 -> Hint("允许补 ${vm.purchaseLimit} 样材料，AI 会标注「需补货」")
            }

            SectionTitle("风味偏好（不满足不会作废）")
            SliderRow("甜度", vm.sweetness, vm::updateSweetness)
            SliderRow("酸度", vm.sourness, vm::updateSourness)
            SliderRow("苦度", vm.bitterness, vm::updateBitterness)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "酒感",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(48.dp),
                )
                listOf("低", "中", "高").forEach { value ->
                    FilterChip(
                        selected = vm.booziness == value,
                        onClick = { vm.updateBooziness(value) },
                        label = { Text(value) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            TagRow("香气", AROMA_TAGS, vm.aromaTags) { vm.toggleAroma(it) }
            TagRow("口感", MOUTHFEEL_TAGS, vm.mouthfeelTags) { vm.toggleMouthfeel(it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "复杂度",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(64.dp),
                )
                listOf("不限", "简单", "中等", "复杂").forEach { value ->
                    FilterChip(
                        selected = vm.complexity == value,
                        onClick = { vm.updateComplexity(value) },
                        label = { Text(value) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "场景",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(64.dp),
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SCENES.forEach { value ->
                        FilterChip(
                            selected = vm.scene == value,
                            onClick = { vm.updateScene(value) },
                            label = { Text(value) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }

            SectionTitle("出品")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("候选数量", modifier = Modifier.weight(1f))
                listOf(2, 3).forEach { n ->
                    FilterChip(
                        selected = vm.count == n,
                        onClick = { vm.updateCount(n) },
                        label = { Text("$n 杯") },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            Button(
                onClick = { vm.generate() },
                enabled = !vm.loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (vm.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.padding(start = 8.dp))
                    Text("生成中…")
                } else {
                    Text("让 AI 推荐配比")
                }
            }

            vm.error?.let { message ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 13.sp,
                    )
                }
            }
            vm.savedMessage?.let { message ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontSize = 13.sp,
                    )
                }
            }

            vm.candidates.forEach { candidate ->
                CandidateCard(
                    candidate = candidate,
                    cupLabel = "量杯 ${vm.cupMl} ml · 每 ${vm.cupTickMl} ml 一格",
                ) { vm.save(candidate) }
            }

            if (vm.candidates.isEmpty() && vm.fallback.isNotEmpty()) {
                SectionTitle("本地推荐（按你的酒柜匹配度）")
                vm.fallback.forEach { local ->
                    LocalRecommendationCard(local) { onOpenRecipe(local.recipe.id) }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showExclude) {
        ExcludeDialog(
            inventory = inventory,
            excluded = vm.exclude,
            onToggle = { vm.toggleExclude(it) },
            onClear = { vm.clearExclude() },
            onDismiss = { showExclude = false },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun Hint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
}

@Composable
private fun SliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.width(48.dp),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..5f,
            steps = 4,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (value == 0) "不限" else "$value",
            fontSize = 12.sp,
            modifier = Modifier.width(32.dp),
        )
    }
}

@Composable
private fun TagRow(label: String, options: List<String>, selected: Set<String>, onToggle: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.width(48.dp),
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            options.forEach { value ->
                FilterChip(
                    selected = value in selected,
                    onClick = { onToggle(value) },
                    label = { Text(value) },
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ExcludeDialog(
    inventory: List<InventoryItemEntity>,
    excluded: Set<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("排除材料") },
        text = {
            if (inventory.isEmpty()) {
                Text("酒柜为空。", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(inventory, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.name in excluded,
                                onCheckedChange = { onToggle(item.name) },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(item.name)
                                Text(
                                    item.category,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        dismissButton = {
            TextButton(onClick = { onClear(); onDismiss() }) { Text("全部取消") }
        },
    )
}

@Composable
private fun CandidateCard(candidate: AiCandidate, cupLabel: String, onSave: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
    ) {
        val totalMl = candidate.ingredients.filter { it.role != "装饰" }.sumOf { ing ->
            val amount = ing.amount ?: 0.0
            when (ing.unit) {
                "part" -> amount * 30
                "dash" -> amount * 0.9
                "tsp", "barspoon" -> amount * 5
                else -> amount
            }
        }
        val nonGarnish = candidate.ingredients.count { it.role != "装饰" }
        val complexity = when {
            nonGarnish <= 3 -> "简单"
            nonGarnish <= 5 -> "中等"
            else -> "复杂"
        }
        val sparkling = candidate.ingredients.any { ing ->
            listOf("气泡", "苏打", "汤力", "可乐", "香槟", "汽水").any { word -> word in ing.name }
        }
        val lengthLabel = if (totalMl >= 150) "长饮" else "短饮"
        val sparkleLabel = if (sparkling) " · 有气泡" else ""
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(candidate.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                candidate.nameEn?.let {
                    Text("  $it", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            candidate.tagline?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            candidate.ingredients.forEach { ing ->
                val amount = when {
                    ing.amount == null -> "适量"
                    ing.unit == "part" -> "%.2f 份".format(ing.amount)
                    ing.unit == "dash" -> "%.0f dash".format(ing.amount)
                    ing.unit == "tsp" -> "%.0f tsp".format(ing.amount)
                    else -> "%.0f ml".format(ing.amount)
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(ing.name, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text(amount, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (ing.needsPurchase) {
                        Text("  需购买", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
            Text(
                text = listOfNotNull(
                    candidate.method.uppercase(),
                    candidate.abv?.let { "约 ${it.toInt()}%" },
                ).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Text(
                text = "成品约 ${"%.0f".format(totalMl)} ml · $complexity · $lengthLabel$sparkleLabel",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 11.sp,
            )
            val ratio = candidateRatio(candidate)
            if (ratio.isNotBlank()) {
                Text(
                    text = "推荐比例：$ratio",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                )
            }
            Text(cupLabel, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
            candidate.steps.forEachIndexed { index, step ->
                Text("${index + 1}. $step", fontSize = 13.sp)
            }
            if (candidate.taste.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TASTE_KEYS.forEach { key ->
                        candidate.taste[key]?.let { v ->
                            Text(
                                "${TASTE_LABELS[key]} $v",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            candidate.why?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("保存到配方库") }
        }
    }
}

private fun candidateRatio(candidate: AiCandidate): String {
    val items = candidate.ingredients.filter { it.role != "装饰" && (it.amount ?: 0.0) > 0 }.take(4)
    if (items.isEmpty()) return ""
    val base = items.minOf { it.amount ?: 0.0 }
    if (base <= 0.0) return ""
    return items.joinToString(" : ") { ing ->
        val value = (ing.amount ?: 0.0) / base
        "${ing.name} ${if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)}"
    }
}

@Composable
private fun LocalRecommendationCard(local: LocalRecommendation, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(local.recipe.name, fontWeight = FontWeight.Medium)
                local.recipe.tagline?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                if (local.ratio.isNotBlank()) {
                    Text(
                        "参考比例：${local.ratio}",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                    )
                }
            }
            Text(
                "匹配 ${(local.coverage * 100).toInt()}%",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp,
            )
        }
    }
}
