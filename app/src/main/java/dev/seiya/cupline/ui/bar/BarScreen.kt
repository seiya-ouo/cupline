package dev.seiya.cupline.ui.bar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.data.local.InventoryItemEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarScreen(container: AppContainer, nav: NavController) {
    val vm: BarViewModel = viewModel(factory = BarViewModel.factory(container.barRepository))
    val items by vm.items.collectAsStateWithLifecycle()
    val dict by vm.dict.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("酒柜") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(Icons.Default.Add, contentDescription = "添加材料") }
        },
    ) { padding ->
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    text = "先告诉我你家里有什么酒。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val grouped = items.groupBy { it.category }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                grouped.forEach { (category, list) ->
                    item(key = "header-$category") {
                        Text(
                            text = category,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                        )
                    }
                    items(list, key = { it.id }) { item ->
                        InventoryRow(
                            item = item,
                            onToggle = { vm.toggleStock(item, it) },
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
}

@Composable
private fun InventoryRow(
    item: InventoryItemEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Card(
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
                    item.abv?.let { append(" · ${it.toInt()}%") }
                }
                Text(
                    text = sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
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
    var custom by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("基酒") }
    var abv by remember { mutableStateOf("") }

    val categoryOrder = remember {
        listOf("基酒", "利口酒", "葡萄酒·味美思", "苦精", "果汁", "糖浆", "气泡·苏打", "乳制品·蛋", "香料·装饰", "其他")
            .withIndex().associate { it.value to it.index }
    }
    val common = remember {
        listOf(
            "金酒", "伏特加", "白朗姆", "龙舌兰", "波本", "黑麦威士忌", "干邑",
            "金巴利", "甜味美思", "干味美思", "青柠汁", "柠檬汁", "糖浆", "苏打水", "汤力水", "蛋清", "薄荷", "橙皮",
        ).withIndex().associate { it.value to it.index }
    }
    val ordered = remember(dict, categoryOrder, common) {
        dict.sortedWith(
            compareBy(
                { categoryOrder[it.category] ?: 99 },
                { common[it.name] ?: 999 },
                { it.name },
            ),
        )
    }
    val filtered = remember(query, ordered) {
        if (query.isBlank()) ordered.take(24)
        else ordered.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.nameEn?.contains(query, ignoreCase = true) == true
        }.take(24)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (custom) "自定义材料" else "添加材料") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!custom) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("搜索：金酒 / Gin / 青柠…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(filtered, key = { it.id }) { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.name)
                                    Text(
                                        text = listOfNotNull(d.nameEn, d.category).joinToString(" · "),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                    )
                                }
                                TextButton(onClick = { onPick(d) }) { Text("加入") }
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
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("类别（基酒/利口酒/果汁…）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = abv,
                        onValueChange = { abv = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("酒精度 %（可空）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (custom) onCreate(name, category, abv.toDoubleOrNull())
                    else custom = true
                },
                enabled = !custom || name.isNotBlank(),
            ) { Text(if (custom) "创建" else "自定义") }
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
