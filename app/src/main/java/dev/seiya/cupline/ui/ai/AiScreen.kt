package dev.seiya.cupline.ui.ai

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.ai.AiCandidate
import dev.seiya.cupline.core.ai.AiCups
import dev.seiya.cupline.core.ai.TASTE_KEYS
import dev.seiya.cupline.core.ai.TASTE_LABELS
import dev.seiya.cupline.data.local.RecipeEntity
import kotlinx.coroutines.launch

private val TASTES = listOf("清爽", "酸甜", "酒感强", "苦涩", "甜润", "香气突出")
private val STRENGTHS = listOf("低", "中", "高")
private val SCENES = listOf("餐前", "佐餐", "派对", "独饮", "睡前")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
) {
    val vm: AiViewModel = viewModel(factory = AiViewModel.factory(container))
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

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

            SectionTitle("选择材料（已有 ${inventory.size} 种）")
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
                    Text("酒柜还是空的，先去添加材料。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionTitle("口味")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TASTES.forEach { value ->
                    FilterChip(
                        selected = value in vm.taste,
                        onClick = { vm.toggleTaste(value) },
                        label = { Text(value) },
                    )
                }
            }

            SectionTitle("强度")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STRENGTHS.forEach { value ->
                    FilterChip(
                        selected = vm.strength == value,
                        onClick = { vm.updateStrength(value) },
                        label = { Text(value) },
                    )
                }
            }

            SectionTitle("场景")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SCENES.forEach { value ->
                    FilterChip(
                        selected = vm.scene == value,
                        onClick = { vm.updateScene(value) },
                        label = { Text(value) },
                    )
                }
            }

            SectionTitle("杯型与刻度")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiCups.presets.forEach { cup ->
                    FilterChip(
                        selected = vm.cupName == cup.name,
                        onClick = { vm.updateCup(cup.name, cup.ml) },
                        label = { Text("${cup.name} ${cup.ml}") },
                    )
                }
            }
            var cupText by remember(vm.cupMl) { mutableStateOf(vm.cupMl.toString()) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cupText,
                    onValueChange = { input ->
                        cupText = input.filter { it.isDigit() }.take(3)
                        cupText.toIntOrNull()?.let { vm.updateCupMl(it) }
                    },
                    label = { Text("杯量 ml") },
                    singleLine = true,
                    modifier = Modifier.width(130.dp),
                )
                Text("刻度间隔", fontSize = 13.sp)
                listOf(10, 20, 25, 50).forEach { tick ->
                    FilterChip(
                        selected = vm.cupTickMl == tick,
                        onClick = { vm.updateCupTick(tick) },
                        label = { Text("$tick") },
                    )
                }
            }

            SectionTitle("过滤")
            ChipRow("气泡", listOf("不限", "有气泡", "无气泡"), vm.carbonation) { vm.updateCarbonation(it) }
            ChipRow("冰", listOf("不限", "加冰", "不加冰"), vm.ice) { vm.updateIce(it) }
            ChipRow("长短", listOf("不限", "短饮", "长饮"), vm.length) { vm.updateLength(it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("材料数", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                    modifier = Modifier.width(56.dp))
                listOf(0 to "不限", 4 to "≤4 种", 6 to "≤6 种").forEach { (value, label) ->
                    FilterChip(
                        selected = vm.maxIngredients == value,
                        onClick = { vm.updateMaxIngredients(value) },
                        label = { Text(label) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            ChipRow("甜度", listOf("不限", "低糖", "正常", "偏甜"), vm.sweetness) { vm.updateSweetness(it) }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("仅用现有材料")
                    Text(
                        "关闭后允许 AI 建议补 1–2 样材料",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                Switch(checked = vm.onlyInventory, onCheckedChange = { vm.updateOnlyInventory(it) })
            }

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
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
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
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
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
                CandidateCard(candidate, "${vm.cupMl} ml 杯 · 每 ${vm.cupTickMl} ml 一格") { vm.save(candidate) }
            }

            if (vm.candidates.isEmpty() && vm.fallback.isNotEmpty()) {
                SectionTitle("本地推荐（按你的酒柜匹配度）")
                vm.fallback.forEach { (recipe, coverage) ->
                    LocalRecommendation(recipe, coverage) { onOpenRecipe(recipe.id) }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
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
private fun ChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.width(56.dp),
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun CandidateCard(candidate: AiCandidate, cupLabel: String, onSave: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(candidate.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                candidate.nameEn?.let {
                    Text(
                        "  $it",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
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
                    Text(
                        amount,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (ing.needsPurchase) {
                        Text(
                            "  需补货",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            Text(
                text = listOfNotNull(
                    candidate.method.uppercase(),
                    candidate.glass,
                    candidate.abv?.let { "约 ${it.toInt()}%" },
                ).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Text(
                cupLabel,
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 11.sp,
            )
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
private fun LocalRecommendation(recipe: RecipeEntity, coverage: Double, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(recipe.name, fontWeight = FontWeight.Medium)
                recipe.tagline?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
            Text(
                "匹配 ${(coverage * 100).toInt()}%",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp,
            )
        }
    }
}
