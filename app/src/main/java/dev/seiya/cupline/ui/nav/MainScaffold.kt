package dev.seiya.cupline.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.ui.ai.AiScreen
import dev.seiya.cupline.ui.ai.AiSettingsScreen
import dev.seiya.cupline.ui.bar.BarScreen
import dev.seiya.cupline.ui.calc.CalculatorScreen
import dev.seiya.cupline.ui.me.MeScreen
import dev.seiya.cupline.ui.recipes.RecipeDetailScreen
import dev.seiya.cupline.ui.recipes.RecipeEditScreen
import dev.seiya.cupline.ui.recipes.RecipesScreen

object Routes {
    const val BAR = "bar"
    const val RECIPES = "recipes"
    const val AI = "ai"
    const val AI_SETTINGS = "ai-settings"
    const val ME = "me"
    const val RECIPE_DETAIL = "recipe/{id}"
    const val RECIPE_EDIT = "recipe/{id}/edit"
    const val CALC = "recipe/{id}/calc"
    const val RECIPE_NEW = "recipe-new"

    fun detail(id: Long) = "recipe/$id"
    fun edit(id: Long) = "recipe/$id/edit"
    fun calc(id: Long) = "recipe/$id/calc"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.BAR, "酒柜", Icons.Filled.LocalBar),
    Tab(Routes.RECIPES, "配方", Icons.Filled.MenuBook),
    Tab(Routes.AI, "AI", Icons.Filled.AutoAwesome),
    Tab(Routes.ME, "我的", Icons.Filled.Person),
)

@Composable
fun MainScaffold(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { inner ->
        Box(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentAlignment = androidx.compose.ui.Alignment.TopCenter,
        ) {
        NavHost(
            navController = nav,
            startDestination = Routes.BAR,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight(),
        ) {
            composable(Routes.BAR) { BarScreen(container, nav) }
            composable(Routes.RECIPES) {
                RecipesScreen(
                    container = container,
                    onOpenRecipe = { id -> nav.navigate(Routes.detail(id)) },
                    onCreate = { nav.navigate(Routes.RECIPE_NEW) },
                )
            }
            composable(Routes.AI) {
                AiScreen(
                    container = container,
                    onOpenSettings = { nav.navigate(Routes.AI_SETTINGS) },
                    onOpenRecipe = { id -> nav.navigate(Routes.detail(id)) },
                )
            }
            composable(Routes.AI_SETTINGS) {
                AiSettingsScreen(container = container, onBack = { nav.popBackStack() })
            }
            composable(Routes.ME) { MeScreen(container) }

            composable(
                route = Routes.RECIPE_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                RecipeDetailScreen(
                    container = container,
                    recipeId = id,
                    onBack = { nav.popBackStack() },
                    onCalc = { nav.navigate(Routes.calc(id)) },
                    onEdit = { nav.navigate(Routes.edit(id)) },
                )
            }
            composable(
                route = Routes.CALC,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                CalculatorScreen(container = container, recipeId = id, onBack = { nav.popBackStack() })
            }
            composable(
                route = Routes.RECIPE_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                RecipeEditScreen(
                    container = container,
                    recipeId = id,
                    onDone = { nav.popBackStack() },
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Routes.RECIPE_NEW) {
                RecipeEditScreen(
                    container = container,
                    recipeId = 0L,
                    onDone = { nav.popBackStack() },
                    onBack = { nav.popBackStack() },
                )
            }
        }
        }
    }
}
