package com.example.repobrowser.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.repobrowser.ui.detail.DetailScreen
import com.example.repobrowser.ui.home.HomeScreen
import kotlinx.serialization.Serializable

/**
 * Destinations are @Serializable objects/classes, so arguments are typed and
 * checked at compile time instead of being string keys in a bundle.
 *
 * Swift comparison: `NavigationStack(path:)` with typed `navigationDestination`
 * values. Here the controller owns the back stack and `popBackStack()` is the
 * equivalent of the system back action (or dismissing a pushed view).
 */
@Serializable
object HomeRoute

@Serializable
data class RepoDetailRoute(
    val owner: String,
    val name: String,
)

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            HomeScreen(
                onRepoClick = { repo ->
                    navController.navigate(RepoDetailRoute(owner = repo.owner.login, name = repo.name))
                },
            )
        }

        composable<RepoDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RepoDetailRoute>()
            DetailScreen(
                owner = route.owner,
                name = route.name,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
