package com.lottery.analyzer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// 主色：彩票红
private val LotteryRed = Color(0xFFE53935)
private val LotteryBlue = Color(0xFF1E88E5)
private val LotteryGold = Color(0xFFF9A825)

private val LightColorScheme = lightColorScheme(
    primary = LotteryRed,
    secondary = LotteryBlue,
    tertiary = LotteryGold,
    surface = Color(0xFFFAFAFA),
    background = Color(0xFFF5F5F5)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFEF9A9A),
    secondary = Color(0xFF90CAF9),
    tertiary = LotteryGold,
    surface = Color(0xFF1C1C1C),
    background = Color(0xFF121212)
)

@Composable
fun LotteryAnalyzerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
