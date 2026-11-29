package dev.seiya.cupline.ui.bar

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.flavor.FlavorAxis
import dev.seiya.cupline.core.flavor.FlavorProfile
import dev.seiya.cupline.core.flavor.FlavorRules
import dev.seiya.cupline.data.remote.AiClient
import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.data.local.InventoryItemEntity
import dev.seiya.cupline.ui.nav.Routes
import dev.seiya.cupline.ui.util.IngredientCategories
import dev.seiya.cupline.ui.util.IngredientSearch
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 只有酒品类才允许填写酒精度。 */
private val ALCOHOLIC_CATEGORIES = setOf("基酒", "利口酒", "葡萄酒·味美思", "苦精")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarScreen(container: AppContainer, nav: NavController) {
    val vm: BarViewModel = viewModel(factory = BarViewModel.factory(container.barRepository))
    val items by vm.items.collectAsStateWithLifecycle()
    val dict by vm.dict.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var sheetCategory by remember { mutableStateOf<String?>(null) }
    var columns by remember { mutableIntStateOf(2) }

    val grouped = items.groupBy { it.category }
        .toList()
        .sortedBy { IngredientCategories.indexOf(it.first) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("酒柜") },
                actions = {
                    TextButton(onClick = { nav.navigate(Routes.MATERIAL_PICKER) }) {
                        Text("选材料")
                    }
                    IconButton(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = "添加材料")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${items.size} 种材料 · 分 ${grouped.size} 类",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Text("列数", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(1, 2, 3).forEach { n ->
                    FilterChip(
                        selected = columns == n,
                        onClick = { columns = n },
                        label = { Text("$n") },
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            if (items.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "先告诉我你家里有什么酒。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, top = 4.dp, end = 16.dp, bottom = 130.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    gridItems(grouped, key = { it.first }) { (category, list) ->
                        CategoryCard(
                            category = category,
                            list = list,
                            onClick = { sheetCategory = category },
                        )
                    }
                }
            }
        }
    }

    sheetCategory?.let { category ->
        val list = items.filter { it.category == category }
        ModalBottomSheet(onDismissRequest = { sheetCategory = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    "$category · ${list.size} 种",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(list, key = { it.id }) { item ->
                        InventoryRow(
                            item = item,
                            onToggle = { vm.toggleStock(item, it) },
                            onEdit = { editing = item },
                            onDelete = { vm.delete(item) },
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddIngredientDialog(
            dict = dict,
            onDismiss = { showAdd = false },
            onPick = { vm.add(it); showAdd = false },
            onCreate = { name, category, abv -> vm.addCustom(name, category, abv); showAdd = false },
        )
    }

    editing?.let { item ->
        InventoryEditDialog(
            container = container,
            item = item,
            onDismiss = { editing = null },
            onSave = { name, category, abv, note ->
                vm.update(item, name, category, abv, note)
                editing = null
            },
        )
    }
}

@Composable
private fun CategoryCard(
    category: String,
    list: List<InventoryItemEntity>,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(category, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                "${list.size} 种 · ${list.count { it.inStock }} 有货",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 11.sp,
            )
            Text(
                list.take(3).joinToString("、") { it.name } +
                    if (list.size > 3) "…" else "",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InventoryRow(
    item: InventoryItemEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = buildString {
                    append(item.category)
                    item.abv?.takeIf { it > 0 }?.let { append(" · ${it.toInt()}%") }
                    item.note?.let { append(" · $it") }
                }
                Text(
                    text = sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(checked = item.inStock, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIngredientDialog(
    dict: List<IngredientDictEntity>,
    onDismiss: () -> Unit,
    onPick: (IngredientDictEntity) -> Unit,
    onCreate: (String, String, Double?) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var custom by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("其他") }
    var abv by remember { mutableStateOf("") }

    val ordered = remember(dict) {
        dict.sortedWith(
            compareBy(
                { IngredientCategories.indexOf(it.category) },
                { it.name },
            ),
        )
    }
    val filtered = remember(query, category, ordered) {
        IngredientSearch.filter(ordered, query, category).take(60)
    }
    val flavorSummaries = remember(dict) {
        dict.associate { it.id to FlavorRules.infer(it.name, it.category).summary(4) }
    }
    val showAbv = categoryInput in ALCOHOLIC_CATEGORIES

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (custom) "自定义材料" else "添加材料") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!custom) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("搜索：苹果汁 / 白桃气泡水 / Gin…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = category == null,
                            onClick = { category = null },
                            label = { Text("全部") },
                        )
                        IngredientCategories.order.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = if (category == c) null else c },
                                label = { Text(c) },
                            )
                        }
                    }
                    Text(
                        "${filtered.size} 种匹配 · 共 ${dict.size} 种内置材料",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { it.id }) { d ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name)
                                    Text(
                                        text = listOfNotNull(d.nameEn, d.category).joinToString(" · "),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                    )
                                    flavorSummaries[d.id]?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            "风味：$it",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                                TextButton(onClick = { onPick(d) }) { Text("加入") }
                            }
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (query.isBlank()) "这个分类下没有材料。" else "没有匹配「$query」。",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                    )
                                    if (query.isNotBlank()) {
                                        Button(onClick = {
                                            name = query.trim()
                                            categoryInput = category ?: "其他"
                                            custom = true
                                        }) { Text("创建「$query」") }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("类别") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IngredientCategories.order.forEach { c ->
                            FilterChip(
                                selected = categoryInput == c,
                                onClick = {
                                    categoryInput = c
                                    if (c !in ALCOHOLIC_CATEGORIES) abv = ""
                                },
                                label = { Text(c) },
                            )
                        }
                    }
                    if (showAbv) {
                        OutlinedTextField(
                            value = abv,
                            onValueChange = { abv = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("酒精度 %（酒品专用，可空）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val preview = FlavorRules.infer(name.trim(), categoryInput)
                    if (name.isNotBlank() && preview.axes.isNotEmpty()) {
                        Text(
                            "预计风味：${preview.summary()}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (custom) {
                        onCreate(name, categoryInput, if (showAbv) abv.toDoubleOrNull() else null)
                    } else {
                        name = query.trim()
                        categoryInput = category ?: "其他"
                        custom = true
                    }
                },
                enabled = !custom || name.isNotBlank(),
            ) { Text(if (custom) "创建并加入" else "自定义") }
        },
        dismissButton = {
            Row {
                if (custom) {
                    TextButton(onClick = { custom = false }) { Text("返回搜索") }
                }
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        },
    )
}

@Composable
private fun InventoryEditDialog(
    container: AppContainer,
    item: InventoryItemEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, Double?, String?) -> Unit,
) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var abv by remember(item.id) { mutableStateOf(item.abv?.toString().orEmpty()) }
    var note by remember(item.id) { mutableStateOf(item.note.orEmpty()) }
    val showAbv = category in ALCOHOLIC_CATEGORIES

    var flavor by remember { mutableStateOf<FlavorProfile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var aiSuggestion by remember { mutableStateOf<FlavorProfile?>(null) }
    var flavorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(name, category) {
        flavor = container.flavorRepository.profile(name.trim(), category)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑材料") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("类别") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IngredientCategories.order.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = {
                                category = c
                                if (c !in ALCOHOLIC_CATEGORIES) abv = ""
                            },
                            label = { Text(c) },
                        )
                    }
                }
                if (showAbv) {
                    OutlinedTextField(
                        value = abv,
                        onValueChange = { abv = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("酒精度 %（可空）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注/品牌（可空）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("风味", fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showEditor = true }) { Text("手动修改") }
                    TextButton(
                        onClick = {
                            scope.launch {
                                aiBusy = true
                                flavorMessage = null
                                val config = container.settingsRepository.aiConfig()
                                if (config.apiKey.isBlank()) {
                                    flavorMessage = "先在我的 → AI 设置里配置 Key"
                                } else {
                                    when (val outcome = AiClient().judgeFlavor(
                                        config = config,
                                        name = name.trim(),
                                        category = category,
                                        note = note.ifBlank { null },
                                    )) {
                                        else -> if (outcome.ok) {
                                            val currentAxes = flavor?.significantAxes().orEmpty()
                                            val aiAxes = FlavorProfile(outcome.axes).significantAxes()
                                            if (aiAxes == currentAxes) {
                                                flavorMessage = "AI 判断与当前一致，无需修改。"
                                            } else {
                                                aiSuggestion = FlavorProfile(
                                                    axes = outcome.axes,
                                                    source = "ai",
                                                    confidence = "medium",
                                                )
                                            }
                                        } else {
                                            flavorMessage = outcome.error
                                        }
                                    }
                                }
                                aiBusy = false
                            }
                        },
                        enabled = !aiBusy,
                    ) { Text(if (aiBusy) "判断中…" else "AI 校准") }
                }
                val current = flavor
                if (current == null || current.isEmpty) {
                    Text(
                        "暂未识别，可手动设置或让 AI 判断。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FlavorAxis.entries.forEach { axis ->
                            current.axes[axis]?.let { value ->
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
                            "来源：${current.sourceLabel()} · 置信 ${
                                when (current.confidence) {
                                    "high" -> "高"
                                    "medium" -> "中"
                                    else -> "低"
                                }
                            }",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                        if (current.source != "rule") {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        container.flavorRepository.reset(name.trim())
                                        flavor = FlavorRules.infer(name.trim(), category)
                                    }
                                },
                            ) { Text("恢复规则判断", fontSize = 11.sp) }
                        }
                    }
                }
                flavorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        name,
                        category,
                        if (showAbv) abv.toDoubleOrNull() else null,
                        note,
                    )
                },
                enabled = name.isNotBlank(),
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )

    if (showEditor) {
        FlavorEditorDialog(
            initial = flavor ?: FlavorProfile(),
            onSave = { axes ->
                scope.launch {
                    val profile = FlavorProfile(axes = axes, source = "user", confidence = "high")
                    container.flavorRepository.saveUser(name.trim(), profile)
                    flavor = profile
                    showEditor = false
                }
            },
            onDismiss = { showEditor = false },
        )
    }

    aiSuggestion?.let { suggestion ->
        AlertDialog(
            onDismissRequest = { aiSuggestion = null },
            title = { Text("AI 风味建议") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("当前：${flavor?.summary().orEmpty().ifBlank { "未识别" }}")
                    Text("AI：${suggestion.summary()}")
                    Text(
                        "应用后会覆盖当前风味画像。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            container.flavorRepository.saveAi(name.trim(), suggestion)
                            flavor = suggestion
                            aiSuggestion = null
                        }
                    },
                ) { Text("应用") }
            },
            dismissButton = {
                TextButton(onClick = { aiSuggestion = null }) { Text("保留当前") }
            },
        )
    }
}

@Composable
private fun FlavorEditorDialog(
    initial: FlavorProfile,
    onSave: (Map<FlavorAxis, Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var values by remember { mutableStateOf(initial.axes.toMap()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑风味") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FlavorAxis.entries.forEach { axis ->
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
            TextButton(onClick = { onSave(values.filterValues { it > 0 }) }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
