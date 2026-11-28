package dev.seiya.cupline.ui.bar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.seiya.cupline.data.local.IngredientDictEntity
import dev.seiya.cupline.data.local.InventoryItemEntity
import dev.seiya.cupline.data.repo.BarRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BarViewModel(private val repo: BarRepository) : ViewModel() {

    val items = repo.observeInventory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dict = repo.observeDict()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleStock(item: InventoryItemEntity, inStock: Boolean) {
        viewModelScope.launch { repo.setInStock(item.id, inStock) }
    }

    fun update(item: InventoryItemEntity, name: String, category: String, abv: Double?, note: String?) {
        viewModelScope.launch {
            repo.updateItem(
                item.copy(
                    name = name.trim(),
                    category = category,
                    abv = abv,
                    note = note?.trim()?.ifBlank { null },
                ),
            )
        }
    }

    fun delete(item: InventoryItemEntity) {
        viewModelScope.launch { repo.delete(item) }
    }

    fun add(dict: IngredientDictEntity) {
        viewModelScope.launch { repo.addFromDict(dict) }
    }

    fun addCustom(name: String, category: String, abv: Double?) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.addCustom(name, category, abv) }
    }

    companion object {
        fun factory(repo: BarRepository) = viewModelFactory {
            initializer { BarViewModel(repo) }
        }
    }
}
