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
import dev.seiya.cupline.core.ai.AiPrefs
import dev.seiya.cupline.core.ai.AiResponseParser
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeItemEntity
import dev.seiya.cupline.data.remote.AiClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AiViewModel(private val container: AppContainer) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = AiClient()

    val inventory = container.barRepository.observeInventory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // 材料（事实）
    var aiSelectsMaterials by mutableStateOf(false)
        private set
    var selected by mutableStateOf<Set<Long>>(emptySet())
        private set
    var onlyInventory by mutableStateOf(true)
        private set
    var purchaseLimit by mutableIntStateOf(0)
        private set
    var exclude by mutableStateOf<Set<String>>(emptySet())
        private set

    // 硬约束
    var alcoholCap by mutableIntStateOf(100)
        private set
    var temperature by mutableStateOf("不限")
        private set
    var tools by mutableStateOf(setOf("摇壶", "料理机"))
        private set
    var cupMl by mutableIntStateOf(500)
        private set
    var cupTickMl by mutableIntStateOf(25)
        private set

    // 软偏好
    var sweetness by mutableIntStateOf(0)
        private set
    var sourness by mutableIntStateOf(0)
        private set
    var bitterness by mutableIntStateOf(0)
        private set
    var booziness by mutableStateOf("中")
        private set
    var aromaTags by mutableStateOf<Set<String>>(emptySet())
        private set
    var mouthfeelTags by mutableStateOf<Set<String>>(emptySet())
        private set
    var complexity by mutableStateOf("不限")
        private set
    var scene by mutableStateOf("独饮")
        private set

    // 出品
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
                if (selected.isEmpty()) selected = list.filter { it.inStock }.map { it.id }.toSet()
                if (list.isEmpty()) aiSelectsMaterials = true
            }
        }
    }

    fun updateAiSelectsMaterials(value: Boolean) {
        aiSelectsMaterials = value
    }

    fun toggleItem(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun updateOnlyInventory(value: Boolean) {
        onlyInventory = value
        if (value) purchaseLimit = 0
    }

    fun updatePurchaseLimit(value: Int) {
        purchaseLimit = value.coerceIn(0, 2)
        onlyInventory = purchaseLimit == 0
    }

    fun toggleExclude(name: String) {
        exclude = if (name in exclude) exclude - name else exclude + name
    }

    fun clearExclude() { exclude = emptySet() }

    fun updateAlcoholCap(value: Int) { alcoholCap = value }
    fun updateTemperature(value: String) {
        temperature = value
        if (value == "热饮") {
            tools = emptySet()
        } else if (tools.isEmpty()) {
            tools = setOf("摇壶", "料理机")
        }
    }
    fun toggleTool(value: String) {
        tools = if (value in tools) tools - value else tools + value
    }
    fun updateCupMl(value: Int) { cupMl = value.coerceIn(80, 900) }
    fun updateCupTick(value: Int) { cupTickMl = value.coerceIn(5, 100) }

    fun updateSweetness(value: Int) { sweetness = value.coerceIn(0, 5) }
    fun updateSourness(value: Int) { sourness = value.coerceIn(0, 5) }
    fun updateBitterness(value: Int) { bitterness = value.coerceIn(0, 5) }
    fun updateBooziness(value: String) { booziness = value }
    fun toggleAroma(value: String) {
        aromaTags = if (value in aromaTags) aromaTags - value else aromaTags + value
    }
    fun toggleMouthfeel(value: String) {
        mouthfeelTags = if (value in mouthfeelTags) mouthfeelTags - value else mouthfeelTags + value
    }
    fun updateComplexity(value: String) { complexity = value }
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

            val selectedItems = inventory.value.filter { it.id in selected }
            if (!aiSelectsMaterials && selectedItems.isEmpty()) {
                error = "先在酒柜里勾选至少一种材料，或切换到「AI 帮我选材料」。"
                loading = false
                return@launch
            }

            val myBar = inventory.value.filter { it.inStock }.map { it.name }
            val dict = if (aiSelectsMaterials) {
                container.barRepository.observeDict().first()
            } else {
                emptyList()
            }
            val catalogItems = if (aiSelectsMaterials) {
                dict.map { Triple(it.name, it.nameEn, it.abvDefault) }
            } else {
                selectedItems.map { Triple(it.name, it.nameEn, it.abv) }
            }

            val prefs = AiPrefs(
                aiSelectsMaterials = aiSelectsMaterials,
                myBar = myBar,
                onlyInventory = if (aiSelectsMaterials) false else onlyInventory,
                purchaseLimit = if (aiSelectsMaterials) 99 else purchaseLimit,
                exclude = exclude.toList(),
                alcoholCap = alcoholCap,
                temperature = temperature,
                tools = tools.toList(),
                cupMl = cupMl,
                cupTickMl = cupTickMl,
                sweetness = sweetness,
                sourness = sourness,
                bitterness = bitterness,
                booziness = booziness,
                aromaTags = aromaTags.toList(),
                mouthfeelTags = mouthfeelTags.toList(),
                complexity = complexity,
                scene = scene,
                count = count,
            )
            val payload = catalogItems
            val inventoryAbv = if (aiSelectsMaterials) {
                dict.associate { it.name to it.abvDefault }
            } else {
                selectedItems.associate { it.name to it.abv }
            }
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
