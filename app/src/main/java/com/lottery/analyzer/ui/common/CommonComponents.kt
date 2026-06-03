package com.lottery.analyzer.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lottery.analyzer.util.NumberUtils

// 彩票类型标签
object LotteryColors {
    val Red = Color(0xFFE53935)
    val Blue = Color(0xFF1E88E5)
    val Gold = Color(0xFFF9A825)
    val Green = Color(0xFF43A047)
    val DltRed = Color(0xFFD84315)
    val DltBlue = Color(0xFF1565C0)
}

/**
 * 号码球组件
 */
@Composable
fun LotteryBall(
    number: Int,
    isRed: Boolean,
    size: Dp = 40.dp,
    fontSize: Int = 14
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(
                color = if (isRed) LotteryColors.Red else LotteryColors.Blue,
                shape = CircleShape
            )
    ) {
        Text(
            text = NumberUtils.format(number),
            color = Color.White,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * 一行号码球，根据可用宽度动态自适应球号大小，无需滚动
 */
@Composable
fun BallRow(
    redBalls: List<Int>,
    blueBalls: List<Int>,
    maxBallSize: Dp = 44.dp,
    spacing: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val totalBalls = redBalls.size + blueBalls.size
        val autoSize = if (totalBalls > 0) {
            val available = maxWidth - spacing * (totalBalls - 1)
            (available / totalBalls).coerceAtMost(maxBallSize).coerceAtLeast(18.dp)
        } else {
            maxBallSize
        }
        val fontSize = ((autoSize / maxBallSize) * 14).toInt().coerceIn(8, 16)

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            redBalls.forEach { num ->
                LotteryBall(num, isRed = true, size = autoSize, fontSize = fontSize)
            }
            blueBalls.forEach { num ->
                LotteryBall(num, isRed = false, size = autoSize, fontSize = fontSize)
            }
        }
    }
}

/**
 * 彩票类型选择器
 */
@Composable
fun LotteryTypeSelector(
    types: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        types.forEach { type ->
            val isSelected = type == selected
            androidx.compose.material3.FilterChip(
                selected = isSelected,
                onClick = { onSelect(type) },
                label = { Text(type) }
            )
        }
    }
}

/**
 * 空状态提示
 */
@Composable
fun EmptyState(message: String = "暂无数据，请先同步开奖数据") {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "🎱",
                fontSize = 48.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 加载中状态
 */
@Composable
fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}
