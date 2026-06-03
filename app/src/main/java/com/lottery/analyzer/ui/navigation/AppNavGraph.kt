package com.lottery.analyzer.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.lottery.analyzer.ui.analysis.AnalysisScreen
import com.lottery.analyzer.ui.history.HistoryScreen
import com.lottery.analyzer.ui.home.HomeScreen
import com.lottery.analyzer.ui.mine.MineScreen
import com.lottery.analyzer.ui.prediction.PredictionScreen

data class BottomTab(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomTabs = listOf(
    BottomTab(Screen.Home, "首页", Icons.Filled.Home),
    BottomTab(Screen.History, "历史", Icons.Filled.History),
    BottomTab(Screen.Analysis, "分析", Icons.Filled.BarChart),
    BottomTab(Screen.Prediction, "预测", Icons.Filled.AutoAwesome),
    BottomTab(Screen.Mine, "我的", Icons.Filled.Person)
)

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomTabs.forEach { tab ->
                    NavigationBarItem(
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == tab.screen.route } == true,
                        onClick = {
                            navController.navigate(tab.screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) { HomeScreen(navController) }
            composable(Screen.History.route) { HistoryScreen(navController) }
            composable(Screen.Analysis.route) { AnalysisScreen(navController) }
            composable(Screen.Prediction.route) { PredictionScreen(navController) }
            composable(Screen.Mine.route) { MineScreen(navController) }
        }
    }
}
