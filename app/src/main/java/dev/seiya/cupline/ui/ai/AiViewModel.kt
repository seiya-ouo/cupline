package dev.seiya.cupline.ui.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.core.ai.AiCandidate
import dev.seiya.cupline.core.ai.AiConfig
import dev.seiya.cupline.core.ai.AiInventoryItem
import dev.seiya.cupline.core.ai.AiPrefs
import dev.seiya.cupline.core.ai.AiResponseParser
import dev.seiya.cupline.core.flavor.FlavorAxis
import dev.seiya.cupline.core.flavor.FlavorProfile
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import dev.seiya.cupline.data.remote.AiClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AiViewModel(private val container: AppContainer) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = AiClient()

    val inventory = container.barRepository.observeInventory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** true = AI 从酒柜里挑（可指定必用材料）；false = 只用勾选材料。 */
    var aiSelectsMaterials by mutableStateOf(true)
        private set

    /** 自选模式：从材料风味出发，用户微调后的目标风味。 */
    var flavorTargets by mutableStateOf<Map<FlavorAxis, Int>>(emptyMap())
        private set
    var flavorCustomized by mutableStateOf(false)
        private set
    private var lastFlavorSelection: Set<Long> = emptySet()
    val selected = container.materialSelection.selected
    val selectedFlavors = combine(inventory, selected) { items, ids ->
        items.filter { it.id in ids }
    }.mapLatest { items ->
        items.map { item ->
            SelectedFlavor(
                name = item.name,
                profile = container.flavorRepository.profile(item.name, item.category),
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    var exclude by mutableStateOf<Set<String>>(emptySet())
        private set

    var alcoholCap by mutableIntStateOf(100)
        private set
    val cupMl = container.settingsRepository.cupMl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 500)

    var sweetness by mutableIntStateOf(0)
        private set
    var sourness by mutableIntStateOf(0)
        private set
    var bitterness by mutableIntStateOf(0)
        private set
    var booziness by mutableStateOf("中")
        private set
    var mouthfeelTags by mutableStateOf<Set<String>>(emptySet())
        private set
    var scene by mutableStateOf("独饮")
        private set
    var count by mutableIntStateOf(3)
        private set

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var candidates by mutableStateOf<List<AiCandidate>>(emptyList())
        private set
    var fallback by mutableStateOf<List<LocalRecommendation>>(emptyList())
        private set
    var savedMessage by mutableStateOf<String?>(null)
        private set
    var hasKey by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            container.settingsRepository.hasApiKey.collect { hasKey = it }
        }
        viewModelScope.launch {
            container.barRepository.observeInventory().collect { list ->
                val available = list.filter { it.inStock }.map { it.id }.toSet()
                container.materialSelection.retain(available)
            }
        }
    }

    fun updateAiSelectsMaterials(value: Boolean) {
        aiSelectsMaterials = value
    }

    fun toggleItem(id: Long) {
        container.materialSelection.toggle(id)
    }

    fun syncFlavorBase(selectedIds: Set<Long>, base: Map<FlavorAxis, Int>) {
        if (selectedIds != lastFlavorSelection) {
            lastFlavorSelection = selectedIds
            flavorTargets = base
            flavorCustomized = false
        } else if (!flavorCustomized) {
            flavorTargets = base
        }
    }

    fun applyFlavorTargets(targets: Map<FlavorAxis, Int>) {
        flavorTargets = targets
        flavorCustomized = true
    }

    fun toggleExclude(name: String) {
        exclude = if (name in exclude) exclude - name else exclude + name
    }

    fun clearExclude() { exclude = emptySet() }

    fun updateAlcoholCap(value: Int) { alcoholCap = value }

    fun updateSweetness(value: Int) { sweetness = value.coerceIn(0, 5) }
    fun updateSourness(value: Int) { sourness = value.coerceIn(0, 5) }
    fun updateBitterness(value: Int) { bitterness = value.coerceIn(0, 5) }
    fun updateBooziness(value: String) { booziness = value }
    fun toggleMouthfeel(value: String) {
        mouthfeelTags = if (value in mouthfeelTags) mouthfeelTags - value else mouthfeelTags + value
    }
    fun updateScene(value: String) { scene = value }
    fun updateCount(value: Int) { count = value }

    fun clearMessage() { error = null; savedMessage = null }

    fun generate() {
        if (loading) return
        viewModelScope.launch {
            loading = true
            error = null
            savedMessage = null
            candidates = emptyList()
            fallback = emptyList()

            val config: AiConfig = container.settingsRepository.aiConfig()
            if (config.apiKey.isBlank()) {
                error = "还没有配置 API Key，先去「AI 设置」填一个。"
                fallback = localFallback()
                loading = false
                return@launch
            }

            val inStockItems = inventory.value.filter { it.inStock }
            if (inStockItems.isEmpty()) {
                error = "酒柜还是空的，先去酒柜添加材料。"
                loading = false
                return@launch
            }

            val selectedIds = container.materialSelection.selected.value
            val selectedItems = inStockItems.filter { it.id in selectedIds }
            val useItems = if (aiSelectsMaterials) inStockItems else selectedItems
            if (useItems.isEmpty()) {
                error = "先在酒柜里勾选至少一种材料，或切到「AI 推荐」。"
                loading = false
                return@launch
            }
            val mustUse = if (aiSelectsMaterials) selectedItems.map { it.name } else emptyList()

            val auto = aiSelectsMaterials
            val prefs = AiPrefs(
                aiSelectsMaterials = aiSelectsMaterials,
                mustUse = mustUse,
                exclude = if (auto) emptyList() else exclude.toList(),
                alcoholCap = alcoholCap,
                cupMl = cupMl.value,
                // 自选模式的风味完全由材料画像决定；AI 推荐模式不显示调节项
                sweetness = 0,
                sourness = 0,
                bitterness = 0,
                booziness = when {
                    alcoholCap == 0 -> "低"
                    auto -> "中"
                    else -> booziness
                },
                mouthfeelTags = if (auto) emptyList() else mouthfeelTags.toList(),
                scene = if (auto) "独饮" else scene,
                count = if (auto) 3 else count,
                flavorTargets = if (auto) {
                    emptyMap()
                } else {
                    flavorTargets.mapKeys { it.key.key }.mapValues { it.value }
                },
            )
            val flavorByName = useItems.associate { item ->
                item.name to container.flavorRepository.profile(item.name, item.category)
            }
            val payload = useItems.map { item ->
                AiInventoryItem(
                    name = item.name,
                    nameEn = item.nameEn,
                    abv = item.abv,
                    flavor = flavorByName[item.name],
                )
            }
            val inventoryAbv = useItems.associate { it.name to it.abv }
            val outcome = client.generate(config, prefs, payload)

            if (outcome.error != null) {
                error = outcome.error
                fallback = localFallback()
                loading = false
                return@launch
            }

            val parsed = AiResponseParser.parse(outcome.content.orEmpty(), inventoryAbv, prefs)
            if (!parsed.ok) {
                error = parsed.errors.take(2).joinToString("；").ifBlank { "生成内容不合法" }
                fallback = localFallback()
            } else {
                candidates = parsed.candidates
            }
            loading = false
        }
    }

    fun save(candidate: AiCandidate) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val recipe = RecipeEntity(
                name = candidate.name,
                nameEn = candidate.nameEn,
                tagline = candidate.tagline,
                source = "ai",
                method = candidate.method.uppercase(),
                glass = candidate.glass,
                ice = candidate.ice,
                garnish = candidate.garnish,
                tags = "[]",
                steps = json.encodeToString(candidate.steps),
                taste = json.encodeToString(candidate.taste),
                why = candidate.why,
                abvReference = candidate.abv,
                updatedAt = now,
            )
            val items = candidate.ingredients.mapIndexed { index, ing ->
                RecipeItemEntity(
                    recipeId = 0,
                    nameSnapshot = ing.name,
                    amount = ing.amount,
                    unit = ing.unit,
                    role = ing.role,
                    sort = index,
                )
            }
            container.recipeRepository.createRecipe(recipe, items)
            savedMessage = "已保存到配方库：${candidate.name}"
        }
    }

    private suspend fun localFallback(): List<LocalRecommendation> {
        val stockNames = inventory.value.filter { it.inStock }.map { it.name }.toSet()
        if (stockNames.isEmpty()) return emptyList()
        val recipes = container.recipeRepository.observeRecipes().first()
        return recipes.mapNotNull { recipe ->
            val items = container.recipeRepository.itemsOf(recipe.id)
                .filter { it.role != "装饰" && !it.optional }
            if (items.isEmpty()) {
                null
            } else {
                LocalRecommendation(
                    recipe = recipe,
                    coverage = items.count { it.nameSnapshot in stockNames }.toDouble() / items.size,
                    ratio = ratioOf(items),
                )
            }
        }.sortedByDescending { it.coverage }.take(5)
    }

    private fun ratioOf(items: List<RecipeItemEntity>): String {
        val withAmount = items.filter { (it.amount ?: 0.0) > 0 }.take(4)
        if (withAmount.isEmpty()) return ""
        val base = withAmount.minOf { it.amount ?: 0.0 }
        if (base <= 0.0) return ""
        return withAmount.joinToString(" : ") { item ->
            val value = (item.amount ?: 0.0) / base
            "${item.nameSnapshot} ${if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)}"
        }
    }

    companion object {
        fun factory(container: AppContainer): androidx.lifecycle.ViewModelProvider.Factory =
            viewModelFactory { initializer { AiViewModel(container) } }
    }
}

data class LocalRecommendation(
    val recipe: RecipeEntity,
    val coverage: Double,
    val ratio: String,
)

data class SelectedFlavor(
    val name: String,
    val profile: FlavorProfile,
)
