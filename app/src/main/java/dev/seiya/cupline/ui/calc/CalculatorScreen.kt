package dev.seiya.cupline.ui.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.AnnotatedString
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(container: AppContainer, recipeId: Long, onBack: () -> Unit) {
    var recipe by remember(recipeId) { mutableStateOf<RecipeEntity?>(null) }
    var items by remember(recipeId) { mutableStateOf<List<RecipeItemEntity>>(emptyList()) }
    var servings by remember { mutableDoubleStateOf(1.0) }
    val defaultUnit by container.settingsRepository.defaultUnit.collectAsState(initial = "ml")
    var useOz by remember(defaultUnit) { mutableStateOf(defaultUnit == "oz") }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(recipeId) {
        recipe = container.recipeRepository.getRecipe(recipeId)
        items = container.recipeRepository.itemsOf(recipeId)
    }
    val current = recipe ?: return

    val lines = items.map {
        Line(
            name = it.nameSnapshot,
            amount = it.amount,
            unit = it.unit,
            abvPercent = null,
            role = it.role,
        )
    }
    val computed = DrinkMath.compute(lines, servings = servings, method = Method.from(current.method))
    val abv = current.abvReference

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("配比计算") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(current.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { if (servings > 0.5) servings -= 0.5 }) { Text("−") }
                Text(
                    text = "%.1f 份".format(servings),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedButton(onClick = { if (servings < 10) servings += 0.5 }) { Text("+") }
                FilterChip(selected = !useOz, onClick = { useOz = false }, label = { Text("ml") })
                FilterChip(selected = useOz, onClick = { useOz = true }, label = { Text("oz") })
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    computed.lines.forEachIndexed { index, line ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(line.name, modifier = Modifier.weight(1f))
                            Text(
                                text = if (line.ml > 0) {
                                    val value = if (useOz) Units.fromMl(line.ml, "oz") else line.ml
                                    val unit = if (useOz) "oz" else "ml"
                                    "%.2f %s".format(value, unit)
                                } else "适量",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                            )
                        }
                        if (index != computed.lines.lastIndex) HorizontalDivider(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Metric("稀释前", "%.0f ml".format(computed.totalMl))
                Metric("成品体积", "%.0f ml".format(computed.finalMl))
                Metric("ABV", abv?.let { "约 ${it.toInt()}%" } ?: "—")
            }

            Button(
                onClick = {
                    val text = buildString {
                        append("${current.name}（${"%.1f".format(servings)} 份）\n")
                        computed.lines.filter { it.ml > 0 }.forEach {
                            append("${it.name} ${"%.1f".format(it.ml)} ml\n")
                        }
                        append("合计 ${"%.0f".format(computed.totalMl)} ml")
                    }
                    clipboard.setText(AnnotatedString(text))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("复制配比文本") }

            Text(
                text = "稀释按${Method.from(current.method).label}约 +${(Method.from(current.method).dilution * 100).toInt()}% 估算；ABV 为参考值。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}
