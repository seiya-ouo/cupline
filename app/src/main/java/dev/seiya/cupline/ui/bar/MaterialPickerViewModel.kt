package dev.seiya.cupline.ui.bar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.seiya.cupline.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class MaterialPickerViewModel(private val container: AppContainer) : ViewModel() {

    val items = container.barRepository.observeInventory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selected = container.materialSelection.selected

    fun toggle(id: Long) {
        val item = items.value.firstOrNull { it.id == id } ?: return
        if (!item.inStock) return
        container.materialSelection.toggle(id)
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { MaterialPickerViewModel(container) }
        }
    }
}
