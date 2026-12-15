package io.github.stableboy1.cookbook

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.stableboy1.cookbook.ui.detail.DetailScreen
import io.github.stableboy1.cookbook.ui.detail.DetailViewModel
import io.github.stableboy1.cookbook.ui.edit.EditScreen
import io.github.stableboy1.cookbook.ui.edit.EditViewModel
import io.github.stableboy1.cookbook.ui.home.HomeScreen
import io.github.stableboy1.cookbook.ui.home.HomeViewModel
import io.github.stableboy1.cookbook.ui.theme.CookbookTheme
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class DetailRoute(val id: Long)

/** [id] 0 = new recipe. */
@Serializable
data class EditRoute(val id: Long = 0L)

@Composable
fun App(container: AppContainer) {
    CookbookTheme {
        val nav = rememberNavController()
        NavHost(navController = nav, startDestination = HomeRoute) {
            composable<HomeRoute> { entry ->
                HomeScreen(
                    viewModel = viewModel { HomeViewModel(container.repository) },
                    backup = container.backup,
                    onAddRecipe = { if (entry.isActive()) nav.navigate(EditRoute()) },
                    onOpenRecipe = { id -> if (entry.isActive()) nav.navigate(DetailRoute(id)) },
                )
            }
            composable<DetailRoute> { entry ->
                val id = entry.toRoute<DetailRoute>().id
                DetailScreen(
                    viewModel = viewModel { DetailViewModel(container.repository, id) },
                    onBack = { nav.popIfActive(entry) },
                    onEdit = { if (entry.isActive()) nav.navigate(EditRoute(id)) },
                )
            }
            composable<EditRoute> { entry ->
                val id = entry.toRoute<EditRoute>().id
                EditScreen(
                    viewModel = viewModel { EditViewModel(container.repository, id) },
                    onClose = { nav.popIfActive(entry) },
                    onSaved = { savedId ->
                        if (entry.isActive()) {
                            if (id == 0L) {
                                // New recipe: show it, with Home underneath.
                                nav.navigate(DetailRoute(savedId)) {
                                    popUpTo<HomeRoute> { inclusive = false }
                                }
                            } else {
                                nav.popBackStack()
                            }
                        }
                    },
                )
            }
        }
    }
}

/** Ignores taps on a screen that is already leaving (prevents double navigation). */
private fun NavBackStackEntry.isActive(): Boolean =
    lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

private fun NavHostController.popIfActive(entry: NavBackStackEntry) {
    if (entry.isActive()) popBackStack()
}
