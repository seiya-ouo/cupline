package dev.seiya.cupline.data.prefs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** AI 页与酒柜多选页共享的「已选材料」状态。 */
class MaterialSelectionStore {
    private val _selected = MutableStateFlow<Set<Long>>(emptySet())
    val selected: StateFlow<Set<Long>> = _selected.asStateFlow()

    fun toggle(id: Long) {
        _selected.update { current ->
            if (id in current) current - id else current + id
        }
    }

    /** 酒柜下架/删除后，清掉失效的选择。 */
    fun retain(available: Set<Long>) {
        _selected.update { it.intersect(available) }
    }

    fun clear() {
        _selected.value = emptySet()
    }
}
