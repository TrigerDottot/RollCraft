package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.RollcraftViewModel
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabletopScreen
import com.example.ui.screens.WorkshopScreen
import com.example.ui.theme.LocalTabletopTheme
import com.example.ui.theme.RollcraftTheme

const val ROUTE_TABLETOP = "tabletop"
const val ROUTE_WORKSHOP = "workshop"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navTabs = listOf(
    NavTab(ROUTE_TABLETOP, R.string.nav_tabletop, Icons.Filled.Casino, Icons.Outlined.Casino),
    NavTab(ROUTE_WORKSHOP, R.string.nav_workshop, Icons.Filled.Palette, Icons.Outlined.Palette),
    NavTab(ROUTE_HISTORY, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    NavTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Tune, Icons.Outlined.Tune)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: RollcraftViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RollcraftTheme(tabletopTheme = uiState.settings.selectedTheme) {
                RollcraftAppShell(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}

@Composable
private fun RollcraftAppShell(
    viewModel: RollcraftViewModel,
    uiState: com.example.ui.RollcraftUiState
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val theme = LocalTabletopTheme.current

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = theme.backgroundBase,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = theme.surfaceContainer,
                        contentColor = theme.onSurfacePrimary
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = theme.primaryAccent,
                                    selectedTextColor = theme.primaryAccent,
                                    indicatorColor = theme.surfaceElevated,
                                    unselectedIconColor = theme.onSurfaceMuted,
                                    unselectedTextColor = theme.onSurfaceMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = theme.surfaceContainer,
                        contentColor = theme.onSurfacePrimary
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = theme.primaryAccent,
                                    selectedTextColor = theme.primaryAccent,
                                    indicatorColor = theme.surfaceElevated,
                                    unselectedIconColor = theme.onSurfaceMuted,
                                    unselectedTextColor = theme.onSurfaceMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TABLETOP,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_TABLETOP) {
                        TabletopScreen(uiState = uiState, viewModel = viewModel)
                    }
                    composable(ROUTE_WORKSHOP) {
                        WorkshopScreen(uiState = uiState, viewModel = viewModel)
                    }
                    composable(ROUTE_HISTORY) {
                        HistoryScreen(uiState = uiState, viewModel = viewModel)
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
            }
        }
    }
}
