package com.lottery.analyzer.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object History : Screen("history")
    object HistoryDetail : Screen("history_detail/{issueNo}") {
        fun createRoute(issueNo: String) = "history_detail/$issueNo"
    }
    object Analysis : Screen("analysis")
    object Prediction : Screen("prediction")
    object Mine : Screen("mine")
}
