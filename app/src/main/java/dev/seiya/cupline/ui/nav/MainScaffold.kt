package dev.seiya.cupline.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.seiya.cupline.AppContainer
import dev.seiya.cupline.ui.ai.AiScreen
import dev.seiya.cupline.ui.ai.AiSettingsScreen
import dev.seiya.cupline.ui.bar.BarScreen
import dev.seiya.cupline.ui.calc.CalculatorScreen
import dev.seiya.cupline.ui.me.MeScreen
import dev.seiya.cupline.ui.me.ThemeSettingsScreen
import dev.seiya.cupline.ui.recipes.RecipeDetailScreen
import dev.seiya.cupline.ui.recipes.RecipeEditScreen
import dev.seiya.cupline.ui.recipes.RecipesScreen
import kotlinx.coroutines.delay

object Routes {
    const val AI = "ai"
    const val AI_SETTINGS = "ai-settings"
    const val BAR = "bar"
    const val RECIPES = "recipes"
    const val ME = "me"
    const val THEME = "theme-settings"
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
    Tab(Routes.AI, "AI", Icons.Filled.AutoAwesome),
    Tab(Routes.BAR, "酒柜", Icons.Filled.LocalBar),
    Tab(Routes.RECIPES, "配方", Icons.Filled.MenuBook),
    Tab(Routes.ME, "我的", Icons.Filled.Person),
)

@Composable
fun MainScaffold(container: AppContainer) {
    val nav = rememberNavController()
    val hazeState = remember { HazeState() }
    var hazeEnabled by remember { mutableStateOf(true) }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    LaunchedEffect(currentRoute) {
        hazeEnabled = false
        delay(220)
        hazeEnabled = true
    }
    val showDock = tabs.any { it.route == currentRoute }

    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            NavHost(
                navController = nav,
                startDestination = Routes.AI,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .fillMaxSize()
                    .hazeSource(hazeState),
                enterTransition = { fadeIn(tween(110)) },
                exitTransition = { fadeOut(tween(80)) },
                popEnterTransition = { fadeIn(tween(110)) },
                popExitTransition = { fadeOut(tween(80)) },
            ) {
                composable(
                    route = Routes.AI,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                ) {
                    AiScreen(
                        container = container,
                        onOpenSettings = { nav.navigate(Routes.AI_SETTINGS) },
                        onOpenRecipe = { id -> nav.navigate(Routes.detail(id)) },
                    )
                }
                composable(Routes.AI_SETTINGS) {
                    AiSettingsScreen(container = container, onBack = { nav.popBackStack() })
                }
                composable(
                    route = Routes.BAR,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                ) { BarScreen(container, nav) }
                composable(
                    route = Routes.RECIPES,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                ) {
                    RecipesScreen(
                        container = container,
                        onOpenRecipe = { id -> nav.navigate(Routes.detail(id)) },
                        onCreate = { nav.navigate(Routes.RECIPE_NEW) },
                    )
                }
                composable(
                    route = Routes.ME,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                ) {
                    MeScreen(
                        container = container,
                        onOpenTheme = { nav.navigate(Routes.THEME) },
                    )
                }
                composable(Routes.THEME) {
                    ThemeSettingsScreen(container = container, onBack = { nav.popBackStack() })
                }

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
        if (showDock) {
            CuplineDock(
                hazeState = hazeState,
                hazeEnabled = hazeEnabled,
                currentRoute = currentRoute,
                onSelect = { route ->
                    nav.navigate(route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CuplineDock(
    hazeState: HazeState,
    hazeEnabled: Boolean,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hazeStyle = HazeStyle(
        backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        tint = HazeTint(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)),
        blurRadius = 16.dp,
        noiseFactor = 0f,
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 30.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hazeEnabled) {
                        Modifier.hazeEffect(state = hazeState, style = hazeStyle) {
                            inputScale = HazeInputScale.Fixed(0.5f)
                        }
                    } else {
                        Modifier
                    },
                ),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (hazeEnabled) 0.68f else 0.9f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            ),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val dockBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(220),
                        label = "dockBg",
                    )
                    val dockTint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(220),
                        label = "dockTint",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(dockBg)
                            .clickable { onSelect(tab.route) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = dockTint,
                        )
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = dockTint,
                        )
                    }
                }
            }
        }
    }
}
