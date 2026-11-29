package dev.seiya.cupline.ui.recipes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.data.local.RecipeWithCount
import dev.seiya.cupline.ui.util.JsonFields

private val TASTE_FILTERS = listOf("清爽", "酸甜", "酒感强", "苦涩", "甜润", "香气突出", "果味", "奶味", "咖啡", "辛辣")
private val METHOD_FILTERS = listOf("摇" to "shake", "搅" to "stir", "直调" to "build", "摇+直调" to "shake_build")
private val SOURCE_FILTERS = listOf("经典" to "classic", "自建" to "user", "AI" to "ai")
private val COMPLEXITY_FILTERS = listOf("简单", "中等", "复杂")
private val SORTS = listOf("推荐", "ABV 低→高", "ABV 高→低", "复杂→简单")

private fun complexityOf(count: Int): String = when {
    count <= 3 -> "简单"
    count <= 5 -> "中等"
    else -> "复杂"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    container: AppContainer,
    onOpenRecipe: (Long) -> Unit,
    onCreate: () -> Unit,
) {
    val vm: RecipeListViewModel = viewModel(
        factory = RecipeListViewModel.factory(container.recipeRepository),
    )
    val recipes by vm.recipesWithCount.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filterOpen by remember { mutableStateOf(false) }
    var tastes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var strength by remember { mutableStateOf<String?>(null) }
    var complexity by remember { mutableStateOf<String?>(null) }
    var method by remember { mutableStateOf<String?>(null) }
    var source by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf("推荐") }

    val filterCount = tastes.size + listOfNotNull(strength, complexity, method, source).size +
        (if (favoritesOnly) 1 else 0) + (if (sort != "推荐") 1 else 0)

    val filtered = remember(query, recipes, tastes, strength, complexity, method, source, favoritesOnly, sort) {
        recipes.filter { rc ->
            val r = rc.recipe
            val tags = JsonFields.stringList(r.tags)
            (query.isBlank() ||
                r.name.contains(query, ignoreCase = true) ||
                r.nameEn?.contains(query, ignoreCase = true) == true ||
                tags.any { it.contains(query, ignoreCase = true) }) &&
                (tastes.isEmpty() || tags.any { it in tastes }) &&
                (strength == null || when (strength) {
                    "低" -> r.abvReference != null && r.abvReference < 12
                    "中" -> r.abvReference != null && r.abvReference in 12.0..20.0
                    "高" -> r.abvReference != null && r.abvReference > 20
                    else -> true
                }) &&
                (complexity == null || complexityOf(rc.ingredientCount) == complexity) &&
                (method == null || r.method.equals(method, ignoreCase = true)) &&
                (source == null || r.source == source) &&
                (!favoritesOnly || r.favorite)
        }.sortedWith(
            when (sort) {
                "ABV 低→高" -> compareBy(nullsLast()) { it.recipe.abvReference }
                "ABV 高→低" -> compareByDescending(nullsFirst()) { it.recipe.abvReference }
                "复杂→简单" -> compareByDescending { it.ingredientCount }
                else -> compareByDescending<RecipeWithCount> { it.recipe.favorite }.thenBy { it.recipe.name }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("配方") },
                actions = {
                    IconButton(onClick = { filterOpen = true }) {
                        BadgedBox(
                            badge = {
                                if (filterCount > 0) {
                                    Badge { Text("$filterCount") }
                                }
                            },
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = "筛选")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreate,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(Icons.Default.Add, contentDescription = "新建配方") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索配方 / 材料 / 标签…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${filtered.size} 款",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                if (filterCount > 0) {
                    TextButton(onClick = {
                        tastes = emptySet(); strength = null; complexity = null
                        method = null; source = null; favoritesOnly = false; sort = "推荐"
                    }) { Text("清除筛选") }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, top = 0.dp, end = 16.dp, bottom = 130.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.recipe.id }) { rc ->
                    RecipeCard(
                        rc = rc,
                        onClick = { onOpenRecipe(rc.recipe.id) },
                        onFavorite = { vm.toggleFavorite(rc.recipe) },
                    )
                }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "没有匹配的配方，试试放宽筛选。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
        }
    }

    if (filterOpen) {
        ModalBottomSheet(onDismissRequest = { filterOpen = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("筛选", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)

                Text("口感", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TASTE_FILTERS.forEach { value ->
                        FilterChip(
                            selected = value in tastes,
                            onClick = { tastes = if (value in tastes) tastes - value else tastes + value },
                            label = { Text(value) },
                        )
                    }
                }

                Text("酒精度", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("低", "中", "高").forEach { value ->
                        FilterChip(
                            selected = strength == value,
                            onClick = { strength = if (strength == value) null else value },
                            label = { Text(value) },
                        )
                    }
                }

                Text("复杂度", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    COMPLEXITY_FILTERS.forEach { value ->
                        FilterChip(
                            selected = complexity == value,
                            onClick = { complexity = if (complexity == value) null else value },
                            label = { Text(value) },
                        )
                    }
                }

                Text("做法", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    METHOD_FILTERS.forEach { (label, value) ->
                        FilterChip(
                            selected = method == value,
                            onClick = { method = if (method == value) null else value },
                            label = { Text(label) },
                        )
                    }
                }

                Text("来源", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SOURCE_FILTERS.forEach { (label, value) ->
                        FilterChip(
                            selected = source == value,
                            onClick = { source = if (source == value) null else value },
                            label = { Text(label) },
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("只看收藏", modifier = Modifier.weight(1f))
                    Switch(checked = favoritesOnly, onCheckedChange = { favoritesOnly = it })
                }

                Text("排序", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SORTS.forEach { value ->
                        FilterChip(
                            selected = sort == value,
                            onClick = { sort = value },
                            label = { Text(value) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = {
                        tastes = emptySet(); strength = null; complexity = null
                        method = null; source = null; favoritesOnly = false; sort = "推荐"
                    }) { Text("重置") }
                    Button(
                        onClick = { filterOpen = false },
                        modifier = Modifier.weight(1f),
                    ) { Text("查看 ${filtered.size} 款") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeCard(rc: RecipeWithCount, onClick: () -> Unit, onFavorite: () -> Unit) {
    val recipe = rc.recipe
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = recipe.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    recipe.nameEn?.let {
                        Text(
                            text = "  $it",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                recipe.tagline?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    JsonFields.stringList(recipe.tags).take(3).forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag, fontSize = 11.sp) })
                    }
                }
                Text(
                    text = buildString {
                        append("${rc.ingredientCount} 种材料")
                        append(" · ${complexityOf(rc.ingredientCount)}")
                        recipe.abvReference?.let { append(" · 约 ${it.toInt()}%") }
                    },
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    imageVector = if (recipe.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "收藏",
                    tint = if (recipe.favorite) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
