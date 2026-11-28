package dev.seiya.cupline.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.calc.DrinkMath
import dev.seiya.cupline.core.calc.Line
import dev.seiya.cupline.core.calc.Method
import dev.seiya.cupline.core.calc.Units
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import dev.seiya.cupline.ui.util.JsonFields
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    container: AppContainer,
    recipeId: Long,
    onBack: () -> Unit,
    onCalc: () -> Unit,
    onEdit: () -> Unit,
) {
    var recipe by remember(recipeId) { mutableStateOf<RecipeEntity?>(null) }
    var items by remember(recipeId) { mutableStateOf<List<RecipeItemEntity>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(recipeId) {
        recipe = container.recipeRepository.getRecipe(recipeId)
        items = container.recipeRepository.itemsOf(recipeId)
    }

    val current = recipe ?: return
    val method = Method.from(current.method)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            container.recipeRepository.toggleFavorite(current)
                            recipe = container.recipeRepository.getRecipe(recipeId)
                        }
                    }) {
                        Icon(
                            imageVector = if (current.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "收藏",
                            tint = if (current.favorite) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑")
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            current.tagline?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(method.label) })
                current.glass?.let { AssistChip(onClick = {}, label = { Text(it) }) }
                current.abvReference?.let {
                    AssistChip(onClick = {}, label = { Text("约 ${it.toInt()}%") })
                }
            }
            val tags = JsonFields.stringList(current.tags)
            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag, fontSize = 11.sp) })
                    }
                }
            }

            Text(
                text = "${items.count { it.role != "装饰" }} 种材料 · " +
                    when {
                        items.count { it.role != "装饰" } <= 3 -> "简单"
                        items.count { it.role != "装饰" } <= 5 -> "中等"
                        else -> "复杂"
                    },
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp,
            )

            Text("配比", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEachIndexed { index, item ->
                        val ml = item.amount?.let { Units.toMl(it, item.unit) }
                        Row(Modifier.fillMaxWidth()) {
                            Text(item.nameSnapshot, modifier = Modifier.weight(1f))
                            Text(
                                text = buildString {
                                    if (ml != null) {
                                        append("%.1f ml".format(ml))
                                        append("  ·  %.2f oz".format(ml / 29.5735))
                                    } else append("适量")
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                            )
                        }
                        if (index != items.lastIndex) HorizontalDivider(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }

            Text("步骤", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            JsonFields.stringList(current.steps).forEachIndexed { index, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${index + 1}",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(step, fontSize = 14.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onCalc, modifier = Modifier.weight(1f)) { Text("开始配比") }
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("编辑配方") }
            }
        }
    }
}
