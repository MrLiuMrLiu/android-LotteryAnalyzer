package com.lottery.analyzer.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.ui.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("彩票分析", fontWeight = FontWeight.Bold) },
                actions = {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp).padding(end = 16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = viewModel::syncData) {
                            Icon(Icons.Filled.Refresh, contentDescription = "同步数据")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // 彩票类型切换
            LotteryTypeSelector(
                types = listOf(LotteryRepository.TYPE_SSQ, LotteryRepository.TYPE_DLT),
                selected = state.lotteryType,
                onSelect = viewModel::onLotteryTypeChanged
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 同步提示横幅（3 秒后自动消失）
            if (state.syncMessage.isNotEmpty()) {
                val isError = state.syncMessage.startsWith("获取数据失败") || state.syncMessage.startsWith("同步失败")
                Surface(
                    color = if (isError)
                        MaterialTheme.colorScheme.errorContainer
                    else
                        MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = state.syncMessage,
                            color = if (isError)
                                MaterialTheme.colorScheme.onErrorContainer
                            else
                                MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (state.isLoading) {
                LoadingState()
            } else if (state.latestResult == null && state.isSyncing) {
                // 首次无数据且正在同步时，显示专用加载页
                AutoSyncLoadingState()
            } else if (state.latestResult == null) {
                EmptyState("暂无数据，点击右上角同步")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        // 最新一期大卡片
                        state.latestResult?.let { result ->
                            LatestResultCard(result)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "近期开奖",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(state.recentResults.drop(1)) { result ->
                        ResultRow(result)
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
fun LatestResultCard(result: LotteryResult) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "第 ${result.issueNo} 期",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = result.drawDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            BallRow(
                redBalls = result.redBalls.split(",").mapNotNull { it.trim().toIntOrNull() },
                blueBalls = result.blueBall.split(",").mapNotNull { it.trim().toIntOrNull() },
                maxBallSize = 44.dp,
                spacing = 8.dp,
                modifier = Modifier.fillMaxWidth()
            )
            if (result.prizePool > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InfoChip(label = "奖池", value = formatAmount(result.prizePool))
                    if (result.firstPrizeCount > 0) {
                        InfoChip(label = "一等奖", value = "${result.firstPrizeCount} 注")
                    }
                }
            }
        }
    }
}

@Composable
fun ResultRow(result: LotteryResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "第 ${result.issueNo} 期",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = result.drawDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            BallRow(
                redBalls = result.redBalls.split(",").mapNotNull { it.trim().toIntOrNull() },
                blueBalls = result.blueBall.split(",").mapNotNull { it.trim().toIntOrNull() },
                maxBallSize = 30.dp,
                spacing = 4.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun InfoChip(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

private fun formatAmount(amount: Double): String {
    return when {
        amount >= 1_0000_0000 -> "%.2f亿".format(amount / 1_0000_0000)
        amount >= 1_0000 -> "%.0f万".format(amount / 1_0000)
        else -> "%.0f元".format(amount)
    }
}

/**
 * 首次安装无数据时的加载占位页
 */
@Composable
fun AutoSyncLoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "正在获取最新开奖数据…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "首次使用需要拉取历史记录，请稍候",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}
