package io.xcf.shell.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.xcf.shell.data.AppContainer
import io.xcf.shell.data.ThemeMode
import io.xcf.shell.ui.detail.DetailScreen
import io.xcf.shell.ui.explore.ExploreScreen
import io.xcf.shell.ui.favorites.FavoritesScreen
import io.xcf.shell.ui.home.HomeScreen
import io.xcf.shell.ui.settings.SettingsScreen
import io.xcf.shell.ui.theme.XcfTheme
import io.xcf.shell.util.JankMonitor

@Composable
fun XcfApp(container: AppContainer) {
    val navController = rememberNavController()
    val factory = remember { XcfViewModelFactory(container) }
    val themeMode by container.settings.themeMode.collectAsState(initial = ThemeMode.SYSTEM)

    XcfTheme(themeMode = themeMode) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
        ) {
            composable<HomeRoute> {
                LaunchedEffect(Unit) { JankMonitor.setScreen("home") }
                HomeScreen(
                    factory = factory,
                    onOpenDetail = { id, title, cover ->
                        navController.navigate(DetailRoute(id, title, cover))
                    },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenFavorites = { navController.navigate(FavoritesRoute) },
                    onOpenExplore = { navController.navigate(ExploreRoute) },
                )
            }

            composable<DetailRoute> { entry ->
                val route = entry.toRoute<DetailRoute>()
                LaunchedEffect(route.id) { JankMonitor.setScreen("detail") }
                DetailScreen(
                    factory = factory,
                    id = route.id,
                    title = route.title,
                    cover = route.cover,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<SettingsRoute> {
                LaunchedEffect(Unit) { JankMonitor.setScreen("settings") }
                SettingsScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<FavoritesRoute> {
                LaunchedEffect(Unit) { JankMonitor.setScreen("favorites") }
                FavoritesScreen(
                    factory = factory,
                    onOpenDetail = { id, title, cover ->
                        navController.navigate(DetailRoute(id, title, cover))
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable<ExploreRoute> {
                LaunchedEffect(Unit) { JankMonitor.setScreen("explore") }
                ExploreScreen(
                    factory = factory,
                    onOpenDetail = { id, title, cover ->
                        navController.navigate(DetailRoute(id, title, cover))
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
