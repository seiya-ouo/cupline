package dev.seiya.cupline.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private data class DraftItem(
    val name: String = "",
    val amount: String = "",
    val unit: String = "ml",
    val role: String = "辅料",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditScreen(
    container: AppContainer,
    recipeId: Long,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var glass by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("BUILD") }
    var steps by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf<DraftItem>() }

    LaunchedEffect(recipeId) {
        if (recipeId > 0) {
            container.recipeRepository.getRecipe(recipeId)?.let { r ->
                name = r.name
                nameEn = r.nameEn.orEmpty()
                tagline = r.tagline.orEmpty()
                glass = r.glass.orEmpty()
                method = r.method
                steps = dev.seiya.cupline.ui.util.JsonFields.stringList(r.steps).joinToString("\n")
            }
            container.recipeRepository.itemsOf(recipeId).forEach {
                items.add(
                    DraftItem(
                        name = it.nameSnapshot,
                        amount = it.amount?.toString().orEmpty(),
                        unit = it.unit ?: "ml",
                        role = it.role,
                    )
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (recipeId > 0) "编辑配方" else "新建配方") },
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
            OutlinedTextField(name, { name = it }, label = { Text("名称 *") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(nameEn, { nameEn = it }, label = { Text("英文名") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(tagline, { tagline = it }, label = { Text("一句话描述") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(glass, { glass = it }, label = { Text("杯型") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())

            Text("做法", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SHAKE" to "摇", "STIR" to "搅拌", "BUILD" to "直调", "SHAKE_BUILD" to "摇+直调")
                    .forEach { (key, label) ->
                        FilterChip(selected = method == key, onClick = { method = key },
                            label = { Text(label) })
                    }
            }

            Text("材料", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            items.forEachIndexed { index, item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = item.name,
                        onValueChange = { items[index] = item.copy(name = it) },
                        label = { Text("名称") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = item.amount,
                        onValueChange = {
                            items[index] = item.copy(amount = it.filter { c -> c.isDigit() || c == '.' })
                        },
                        label = { Text("用量") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                        ),
                        modifier = Modifier.weight(0.7f),
                    )
                    OutlinedTextField(
                        value = item.unit,
                        onValueChange = { items[index] = item.copy(unit = it) },
                        label = { Text("单位") },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f),
                    )
                    IconButton(onClick = { items.removeAt(index) }) { Text("✕") }
                }
            }
            OutlinedButton(onClick = { items.add(DraftItem()) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("添加材料")
            }

            OutlinedTextField(
                value = steps,
                onValueChange = { steps = it },
                label = { Text("步骤（一行一步）") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val lines = steps.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val now = System.currentTimeMillis()
                    val entity = RecipeEntity(
                        id = if (recipeId > 0) recipeId else 0,
                        name = name.trim(),
                        nameEn = nameEn.trim().ifBlank { null },
                        tagline = tagline.trim().ifBlank { null },
                        source = "user",
                        method = method,
                        glass = glass.trim().ifBlank { null },
                        tags = "[]",
                        steps = Json.encodeToString(lines),
                        updatedAt = now,
                    )
                    val draftItems = items.mapIndexed { index, d ->
                        RecipeItemEntity(
                            recipeId = entity.id,
                            nameSnapshot = d.name.trim(),
                            amount = d.amount.toDoubleOrNull(),
                            unit = d.unit.trim().ifBlank { null },
                            role = d.role,
                            sort = index,
                        )
                    }.filter { it.nameSnapshot.isNotBlank() }
                    scope.launch {
                        if (recipeId > 0) {
                            container.recipeRepository.updateRecipe(entity, draftItems)
                        } else {
                            container.recipeRepository.createRecipe(entity, draftItems)
                        }
                        onDone()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存") }
        }
    }
}
