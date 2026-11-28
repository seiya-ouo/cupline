package dev.seiya.cupline.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.seiya.cupline.data.local.RecipeEntity
import dev.seiya.cupline.data.local.RecipeWithCount
import dev.seiya.cupline.data.repo.RecipeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecipeListViewModel(private val repo: RecipeRepository) : ViewModel() {

    val recipes = repo.observeRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recipesWithCount = repo.observeRecipesWithCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFavorite(recipe: RecipeEntity) {
        viewModelScope.launch { repo.toggleFavorite(recipe) }
    }

    companion object {
        fun factory(repo: RecipeRepository) = viewModelFactory {
            initializer { RecipeListViewModel(repo) }
        }
    }
}
