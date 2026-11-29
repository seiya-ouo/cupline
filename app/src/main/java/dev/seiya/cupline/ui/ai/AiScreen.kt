package dev.seiya.cupline.ui.ai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import dev.seiya.cupline.core.ai.AiCandidate
import dev.seiya.cupline.core.ai.TASTE_KEYS
import dev.seiya.cupline.core.ai.TASTE_LABELS
import dev.seiya.cupline.core.flavor.FlavorAxis
import dev.seiya.cupline.core.flavor.aggregateFlavors
import dev.seiya.cupline.data.local.InventoryItemEntity
import dev.seiya.cupline.data.local.RecipeEntity
import kotlin.math.roundToInt

private val MOUTHFEEL_TAGS = listOf("清爽", "圆润", "奶油", "辛辣", "烟熏")
private val SCENES = listOf("餐前", "佐餐", "派对", "独饮", "睡前", "解暑")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenMaterialPicker: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
) {
    val vm: AiViewModel = viewModel(factory = AiViewModel.factory(container))
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val selectedFlavors by vm.selectedFlavors.collectAsStateWithLifecycle()
    val materialAggregate = aggregateFlavors(selectedFlavors.map { it.profile })
    var showFlavorTuning by remember { mutableStateOf(false) }
    LaunchedEffect(selected, materialAggregate.axes) {
        vm.syncFlavorBase(selected, materialAggregate.axes)
    }
    val cupMl by vm.cupMl.collectAsStateWithLifecycle()
    var showExclude by remember { mutableStateOf(false) }

    Scaffold { padding ->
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

            SectionTitle("材料（来自酒柜）")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("自选 / 推荐", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(
                    checked = vm.aiSelectsMaterials,
                    onCheckedChange = { vm.updateAiSelectsMaterials(it) },
                )
                Text(
                    text = if (vm.aiSelectsMaterials) {
                        "AI 从整个酒柜搭配；已勾选的材料作为必须用到"
                    } else {
                        "只使用你在酒柜勾选的材料"
                    },
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
            val selectedNames = inventory.filter { it.id in selected }.map { it.name }
            val selectionHint = when {
                inventory.isEmpty() -> "酒柜是空的，先去添加材料。"
                selectedNames.isNotEmpty() ->
                    "已选 ${selectedNames.size} 种：${selectedNames.take(4).joinToString("、")}${if (selectedNames.size > 4) "…" else ""}"
                !vm.aiSelectsMaterials -> "自选模式需要至少选择 1 种材料。"
                else -> null
            }
            selectionHint?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            OutlinedButton(
                onClick = onOpenMaterialPicker,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (selectedNames.isEmpty()) "去酒柜选材料" else "调整已选材料")
            }

            if (vm.aiSelectsMaterials) {
                Text(
                    "AI 推荐模式：风味、酒感由 AI 根据酒柜决定，不显示调节项；切到自选可手动调整。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            } else {
                val aggregate = materialAggregate
                val selectedStock = inventory.filter { it.id in selected }
                val hasAlcoholicSelection = selectedStock.any { (it.abv ?: 0.0) > 0.0 }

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

            SectionTitle("风味（来自所选材料）")
            val shownFlavors = vm.flavorTargets.ifEmpty { aggregate.axes }
            if (shownFlavors.isEmpty()) {
                Text(
                    "所选材料暂未识别风味，可在酒柜 → 编辑材料里校准。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    shownFlavors.entries
                        .filter { it.value >= 2 }
                        .sortedByDescending { it.value }
                        .forEach { (axis, value) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    "${axis.label} $value",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (vm.flavorCustomized) {
                        "已按微调后的目标风味生成。"
                    } else {
                        "材料风味作为初始目标，可再微调。"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { showFlavorTuning = true },
                    enabled = aggregate.axes.isNotEmpty(),
                ) { Text("微调") }
            }

            if (vm.alcoholCap == 0 && hasAlcoholicSelection) {
                Text(
                    "所选材料含酒精，与「无酒精」冲突；请换材料或调整酒精上限。",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                )
            }

            if (vm.alcoholCap > 0 && hasAlcoholicSelection) {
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
            } else if (vm.alcoholCap == 0) {
                Text(
                    "无酒精模式：不显示酒感。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
            TagRow("口感", MOUTHFEEL_TAGS, vm.mouthfeelTags) { vm.toggleMouthfeel(it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "场景",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.width(48.dp),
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
                    cupMl = cupMl,
                    cupLabel = "量杯 ${cupMl} ml",
                ) { vm.save(candidate) }
            }

            if (vm.candidates.isEmpty() && vm.fallback.isNotEmpty()) {
                SectionTitle("本地推荐（按你的酒柜匹配度）")
                vm.fallback.forEach { local ->
                    LocalRecommendationCard(local) { onOpenRecipe(local.recipe.id) }
                }
            }

            Spacer(Modifier.height(120.dp))
        }
    }

    if (showFlavorTuning) {
        FlavorTargetDialog(
            base = materialAggregate.axes,
            initial = vm.flavorTargets,
            onSave = {
                vm.applyFlavorTargets(it)
                showFlavorTuning = false
            },
            onDismiss = { showFlavorTuning = false },
        )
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
private fun FlavorTargetDialog(
    base: Map<FlavorAxis, Int>,
    initial: Map<FlavorAxis, Int>,
    onSave: (Map<FlavorAxis, Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var values by remember { mutableStateOf(if (initial.isNotEmpty()) initial else base) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("微调风味") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "只显示所选材料提供的风味，按材料强度从高到低排列。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                val axes = base.entries
                    .filter { it.value > 0 }
                    .sortedByDescending { it.value }
                    .map { it.key }
                axes.forEach { axis ->
                    val value = values[axis] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(axis.label, fontSize = 13.sp, modifier = Modifier.width(48.dp))
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { newValue ->
                                values = values + (axis to newValue.roundToInt())
                            },
                            valueRange = 0f..5f,
                            steps = 4,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (value == 0) "—" else "$value",
                            fontSize = 12.sp,
                            modifier = Modifier.width(22.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(values.filterValues { it > 0 }) }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun CandidateCard(candidate: AiCandidate, cupMl: Int, cupLabel: String, onSave: () -> Unit) {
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
        val hasIce = candidate.ingredients.any { it.name.contains("冰") } ||
            candidate.ice?.contains("冰") == true
        val temperature = if (hasIce) "冷饮" else "常温"
        val lengthLabel = if (totalMl >= 150) "长饮" else "短饮"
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
                text = "成品约 ${"%.0f".format(totalMl)} ml · $lengthLabel · $temperature",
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
            if (totalMl > cupMl) {
                Text(
                    text = "⚠ 液体约 ${"%.0f".format(totalMl)} ml，超过量杯 ${cupMl} ml；建议减量或换大杯（配方已保留）",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                )
            } else if (hasIce && totalMl > cupMl * 0.8) {
                Text(
                    text = "含冰时建议液体不超过 ${"%.0f".format(cupMl * 0.8)} ml，给冰块留空间",
                    color = MaterialTheme.colorScheme.tertiary,
                    fontSize = 11.sp,
                )
            }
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
