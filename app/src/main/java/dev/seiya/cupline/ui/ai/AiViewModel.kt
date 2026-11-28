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

    var selected by androidx.compose.runtime.mutableStateOf<Set<Long>>(emptySet())
        private set
    var taste by androidx.compose.runtime.mutableStateOf(setOf("清爽"))
        private set
    var strength by androidx.compose.runtime.mutableStateOf("中")
        private set
    var scene by androidx.compose.runtime.mutableStateOf("独饮")
        private set
    var onlyInventory by androidx.compose.runtime.mutableStateOf(true)
        private set
    var count by androidx.compose.runtime.mutableIntStateOf(3)
        private set
    var cupName by androidx.compose.runtime.mutableStateOf("高球杯")
        private set
    var cupMl by androidx.compose.runtime.mutableIntStateOf(300)
        private set
    var cupTickMl by androidx.compose.runtime.mutableIntStateOf(25)
        private set
    var carbonation by androidx.compose.runtime.mutableStateOf("不限")
        private set
    var ice by androidx.compose.runtime.mutableStateOf("不限")
        private set
    var length by androidx.compose.runtime.mutableStateOf("不限")
        private set
    var maxIngredients by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    var sweetness by androidx.compose.runtime.mutableStateOf("不限")
        private set

    var loading by androidx.compose.runtime.mutableStateOf(false)
        private set
    var error by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    var candidates by androidx.compose.runtime.mutableStateOf<List<AiCandidate>>(emptyList())
        private set
    var fallback by androidx.compose.runtime.mutableStateOf<List<Pair<RecipeEntity, Double>>>(emptyList())
        private set
    var savedMessage by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    var hasKey by androidx.compose.runtime.mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            container.settingsRepository.hasApiKey.collect { hasKey = it }
        }
        viewModelScope.launch {
            container.barRepository.observeInventory().collect { list ->
                if (selected.isEmpty()) selected = list.filter { it.inStock }.map { it.id }.toSet()
            }
        }
    }

    fun toggleItem(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun toggleTaste(value: String) {
        taste = if (value in taste) taste - value else taste + value
    }

    fun updateStrength(value: String) { strength = value }
    fun updateScene(value: String) { scene = value }
    fun updateOnlyInventory(value: Boolean) { onlyInventory = value }
    fun updateCount(value: Int) { count = value }
    fun updateCup(name: String, ml: Int) {
        cupName = name
        cupMl = ml.coerceIn(80, 900)
    }
    fun updateCupMl(value: Int) { cupMl = value.coerceIn(80, 900) }
    fun updateCupTick(value: Int) { cupTickMl = value.coerceIn(5, 100) }
    fun updateCarbonation(value: String) { carbonation = value }
    fun updateIce(value: String) { ice = value }
    fun updateLength(value: String) { length = value }
    fun updateMaxIngredients(value: Int) { maxIngredients = value }
    fun updateSweetness(value: String) { sweetness = value }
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
            if (selectedItems.isEmpty()) {
                error = "先在酒柜里勾选至少一种材料。"
                loading = false
                return@launch
            }

            val prefs = AiPrefs(
                taste = taste.toList(),
                strength = strength,
                scene = scene,
                onlyInventory = onlyInventory,
                count = count,
                cupName = cupName,
                cupMl = cupMl,
                cupTickMl = cupTickMl,
                carbonation = carbonation,
                ice = ice,
                length = length,
                maxIngredients = maxIngredients,
                sweetness = sweetness,
            )
            val payload = selectedItems.map { Triple(it.name, it.nameEn, it.abv) }
            val outcome = client.generate(config, prefs, payload)

            if (outcome.error != null) {
                error = outcome.error
                fallback = localFallback()
                loading = false
                return@launch
            }

            val names = selectedItems.map { it.name }.toSet() + selectedItems.mapNotNull { it.nameEn }
            val parsed = AiResponseParser.parse(outcome.content.orEmpty(), names, prefs)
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

    private suspend fun localFallback(): List<Pair<RecipeEntity, Double>> {
        val stockNames = inventory.value.filter { it.inStock }.map { it.name }.toSet()
        if (stockNames.isEmpty()) return emptyList()
        val recipes = container.recipeRepository.observeRecipes().first()
        return recipes.mapNotNull { recipe ->
            val items = container.recipeRepository.itemsOf(recipe.id)
                .filter { it.role != "装饰" && !it.optional }
            if (items.isEmpty()) null
            else recipe to items.count { it.nameSnapshot in stockNames }.toDouble() / items.size
        }.sortedByDescending { it.second }.take(5)
    }

    companion object {
        fun factory(container: AppContainer): androidx.lifecycle.ViewModelProvider.Factory =
            viewModelFactory { initializer { AiViewModel(container) } }
    }
}
