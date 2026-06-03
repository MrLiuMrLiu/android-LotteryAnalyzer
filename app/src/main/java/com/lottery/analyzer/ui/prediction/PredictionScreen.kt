package com.lottery.analyzer.ui.prediction

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.domain.prediction.PredictionResult
import com.lottery.analyzer.ui.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictionScreen(
    navController: NavController,
    viewModel: PredictionViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("下期预测", fontWeight = FontWeight.Bold) })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::generatePredictions,
                icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                text = { Text("生成推荐号码") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            LotteryTypeSelector(
                types = listOf(LotteryRepository.TYPE_SSQ, LotteryRepository.TYPE_DLT),
                selected = state.lotteryType,
                onSelect = viewModel::onLotteryTypeChanged
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 生成套数滑块
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("生成套数：${state.setsCount}套", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = state.setsCount.toFloat(),
                    onValueChange = { viewModel.onSetsCountChanged(it.toInt()) },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.weight(1f).padding(start = 12.dp)
                )
            }

            // 提示信息
            if (state.message.isNotEmpty()) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.message.contains("成功") || state.message.contains("已生成"))
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.isGenerating) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text("分析历史数据中...", modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.predictions.isEmpty()) {
                        item {
                            // 说明卡片
                            AlgorithmInfoCard()
                        }
                    } else {
                        items(state.predictions) { prediction ->
                            PredictionCard(prediction)
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun PredictionCard(prediction: PredictionResult) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prediction.algorithm,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                // 置信度标签
                Surface(
                    color = when {
                        prediction.confidence >= 70 -> Color(0xFF43A047).copy(alpha = 0.15f)
                        prediction.confidence >= 50 -> Color(0xFFF57F17).copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "置信度 ${prediction.confidence.toInt()}%",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        color = when {
                            prediction.confidence >= 70 -> Color(0xFF2E7D32)
                            prediction.confidence >= 50 -> Color(0xFFE65100)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 号码球
            BallRow(
                redBalls = prediction.redBalls,
                blueBalls = prediction.blueBalls,
                maxBallSize = 42.dp,
                spacing = 8.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 置信度进度条
            LinearProgressIndicator(
                progress = { prediction.confidence / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = when {
                    prediction.confidence >= 70 -> Color(0xFF43A047)
                    prediction.confidence >= 50 -> Color(0xFFF57F17)
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
fun AlgorithmInfoCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("预测算法说明", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            val algorithms = listOf(
                "综合权重法" to "融合频率 40% + 遗漏 35% + 近期趋势 25%",
                "热号优先法" to "优先选取历史高频出现号码",
                "遗漏追号法" to "优先选取长期未出现、理论上应出的号码",
                "奇偶平衡法" to "确保红球中奇偶各半（3奇3偶）",
                "随机加权法" to "在权重基础上引入随机扰动，增加多样性"
            )
            algorithms.forEach { (name, desc) ->
                Spacer(modifier = Modifier.height(6.dp))
                Text("• $name", fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium)
                Text(desc, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "⚠ 预测仅供娱乐参考，彩票开奖为随机事件，请理性购彩。",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}
