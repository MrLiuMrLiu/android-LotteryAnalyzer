package com.lottery.analyzer.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lottery.analyzer.ui.navigation.AppNavGraph
import com.lottery.analyzer.ui.theme.LotteryAnalyzerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LotteryAnalyzerTheme {
                AppNavGraph()
            }
        }
    }
}
