package io.xcf.shell.ui

import android.app.Activity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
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

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun XcfApp(container: AppContainer) {
    val navController = rememberNavController()
    val factory = remember { XcfViewModelFactory(container) }
    val themeMode by container.settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)

    val activity = LocalContext.current as Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val useRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    XcfTheme(themeMode = themeMode) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        if (useRail) {
            // 宽屏分支没有 Scaffold 消费状态栏 insets，这里统一补齐。
            Row(Modifier.fillMaxSize().statusBarsPadding()) {
                XcfNavRail(currentDestination, navController)
                AppNavHost(
                    navController = navController,
                    factory = factory,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Scaffold(
                bottomBar = { XcfBottomBar(currentDestination, navController) },
            ) { padding ->
                AppNavHost(
                    navController = navController,
                    factory = factory,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    factory: XcfViewModelFactory,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
    ) {
        composable<HomeRoute> {
            LaunchedEffect(Unit) { JankMonitor.setScreen("home") }
            HomeScreen(
                factory = factory,
                onOpenDetail = { id, title, cover ->
                    navController.navigate(DetailRoute(id, title, cover))
                },
            )
        }

        composable<ExploreRoute> {
            LaunchedEffect(Unit) { JankMonitor.setScreen("explore") }
            ExploreScreen(
                factory = factory,
                onOpenDetail = { id, title, cover ->
                    navController.navigate(DetailRoute(id, title, cover))
                },
            )
        }

        composable<FavoritesRoute> {
            LaunchedEffect(Unit) { JankMonitor.setScreen("favorites") }
            FavoritesScreen(
                factory = factory,
                onOpenDetail = { id, title, cover ->
                    navController.navigate(DetailRoute(id, title, cover))
                },
            )
        }

        composable<MineRoute> {
            LaunchedEffect(Unit) { JankMonitor.setScreen("settings") }
            SettingsScreen(factory = factory)
        }

        // 兼容旧路由：设置页仍是子页面（保留返回）。
        composable<SettingsRoute> {
            LaunchedEffect(Unit) { JankMonitor.setScreen("settings") }
            SettingsScreen(
                factory = factory,
                onBack = { navController.popBackStack() },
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
    }
}
