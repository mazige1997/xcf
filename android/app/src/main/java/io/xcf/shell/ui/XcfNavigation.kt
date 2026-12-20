@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package io.xcf.shell.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import kotlinx.serialization.Serializable

/** 主流 App 的四个顶级目的地：首页 / 探索 / 收藏 / 我的。 */
enum class TopLevel(val label: String) {
    HOME("首页"),
    EXPLORE("发现"),
    FAVORITES("收藏"),
    MINE("我的"),
}

@Serializable
data object MineRoute

/** 当前返回栈是否处于某个顶级目的地（详情页压栈时仍高亮来源 tab）。 */
private fun NavDestination?.isTopLevel(destination: TopLevel): Boolean {
    if (this == null) return false
    return when (destination) {
        TopLevel.HOME -> hasRoute<HomeRoute>()
        TopLevel.EXPLORE -> hasRoute<ExploreRoute>()
        TopLevel.FAVORITES -> hasRoute<FavoritesRoute>()
        TopLevel.MINE -> hasRoute<MineRoute>() || hasRoute<SettingsRoute>()
    }
}

private fun navigateTopLevel(navController: NavHostController, destination: TopLevel) {
    val route = when (destination) {
        TopLevel.HOME -> HomeRoute
        TopLevel.EXPLORE -> ExploreRoute
        TopLevel.FAVORITES -> FavoritesRoute
        TopLevel.MINE -> MineRoute
    }
    navController.navigate(route) {
        // 切换顶级页时清掉其上所有页面，保留一个主页实例（主流 App 的多栈行为）。
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun topLevelItems(): List<Pair<TopLevel, androidx.compose.ui.graphics.vector.ImageVector>> = listOf(
    TopLevel.HOME to Icons.Filled.Home,
    TopLevel.EXPLORE to Icons.Filled.Explore,
    TopLevel.FAVORITES to Icons.Filled.Favorite,
    TopLevel.MINE to Icons.Filled.Person,
)

/** 手机底部导航栏（Material3 NavigationBar，参考 Reply 案例）。 */
@Composable
fun XcfBottomBar(
    currentDestination: NavDestination?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        topLevelItems().forEach { (destination, icon) ->
            NavigationBarItem(
                selected = currentDestination.isTopLevel(destination),
                onClick = { navigateTopLevel(navController, destination) },
                icon = { Icon(imageVector = icon, contentDescription = destination.label) },
                label = { Text(destination.label) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

/** 宽屏侧边导航（Material3 NavigationRail）。 */
@Composable
fun XcfNavRail(
    currentDestination: NavDestination?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavigationRail(modifier = modifier) {
        topLevelItems().forEach { (destination, icon) ->
            NavigationRailItem(
                selected = currentDestination.isTopLevel(destination),
                onClick = { navigateTopLevel(navController, destination) },
                icon = { Icon(imageVector = icon, contentDescription = destination.label) },
                label = { Text(destination.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
