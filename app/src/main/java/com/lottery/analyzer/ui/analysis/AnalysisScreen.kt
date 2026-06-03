package com.lottery.analyzer.ui.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lottery.analyzer.data.db.entity.NumberStats
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.ui.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    navController: NavController,
    viewModel: AnalysisViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("号码分析", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = viewModel::refreshStats) { Text("重算") }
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
            LotteryTypeSelector(
                types = listOf(LotteryRepository.TYPE_SSQ, LotteryRepository.TYPE_DLT),
                selected = state.lotteryType,
                onSelect = viewModel::onLotteryTypeChanged
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tab 切换
            TabRow(selectedTabIndex = state.activeTab.ordinal) {
                listOf("出现频率", "遗漏期数", "奇偶分布").forEachIndexed { index, title ->
                    Tab(
                        selected = state.activeTab.ordinal == index,
                        onClick = { viewModel.onTabChanged(AnalysisTab.entries[index]) },
                        text = { Text(title) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (state.isLoading) {
                LoadingState()
            } else if (state.redStats.isEmpty()) {
                EmptyState("暂无统计数据，请先同步并点击重算")
            } else {
                when (state.activeTab) {
                    AnalysisTab.FREQUENCY -> FrequencyTab(state.redStats, state.blueStats)
                    AnalysisTab.MISS -> MissTab(state.redStats, state.blueStats)
                    AnalysisTab.DISTRIBUTION -> DistributionTab(state.redStats, state.lotteryType)
                }
            }
        }
    }
}

@Composable
fun FrequencyTab(redStats: List<NumberStats>, blueStats: List<NumberStats>) {
    val maxRedFreq = redStats.maxOfOrNull { it.appearCount } ?: 1
    val maxBlueFreq = blueStats.maxOfOrNull { it.appearCount } ?: 1

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("红球出现频率", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(redStats.sortedByDescending { it.appearCount }) { stat ->
            FrequencyBar(stat, maxRedFreq, isRed = true)
        }
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text("蓝球出现频率", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(blueStats.sortedByDescending { it.appearCount }) { stat ->
            FrequencyBar(stat, maxBlueFreq, isRed = false)
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun FrequencyBar(stat: NumberStats, maxFreq: Int, isRed: Boolean) {
    val barColor = if (isRed) Color(0xFFE53935) else Color(0xFF1E88E5)
    val ratio = if (maxFreq > 0) stat.appearCount.toFloat() / maxFreq else 0f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 号码标签
        Box(
            modifier = Modifier.width(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "%02d".format(stat.ballNumber),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = barColor
            )
        }

        // 进度条
        Box(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barColor.copy(alpha = 0.1f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = ratio)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor.copy(alpha = 0.7f))
            )
        }

        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${stat.appearCount}次",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp)
        )
    }
}

@Composable
fun MissTab(redStats: List<NumberStats>, blueStats: List<NumberStats>) {
    val sorted = redStats.sortedByDescending { it.missCount }
    val maxMiss = sorted.firstOrNull()?.missCount ?: 1

    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("红球遗漏期数（数值越大 = 越久未出现）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(sorted) { stat ->
            MissBar(stat, maxMiss, isRed = true)
        }
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text("蓝球遗漏期数", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }
        items(blueStats.sortedByDescending { it.missCount }) { stat ->
            MissBar(stat, blueStats.maxOfOrNull { it.missCount } ?: 1, isRed = false)
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun MissBar(stat: NumberStats, maxMiss: Int, isRed: Boolean) {
    val barColor = if (isRed) Color(0xFFF57F17) else Color(0xFF6A1B9A)
    val ratio = if (maxMiss > 0) stat.missCount.toFloat() / maxMiss else 0f

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "%02d".format(stat.ballNumber),
                fontWeight = FontWeight.Bold, fontSize = 13.sp, color = barColor
            )
        }
        Box(
            modifier = Modifier
                .weight(1f).height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barColor.copy(alpha = 0.1f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight().fillMaxWidth(fraction = ratio)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor.copy(alpha = 0.7f))
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${stat.missCount}期",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp)
        )
    }
}

/**
 * 奇偶大小号分布分析
 * @param redStats 红球统计数据
 * @param lotteryType 彩票类型，用于确定大小号分界和球号范围
 */
@Composable
fun DistributionTab(redStats: List<NumberStats>, lotteryType: String) {
    // 根据彩种确定红球最大值和大小号分界
    // 双色球：01-33，中位 17，≤17 为小号，18-33 为大号
    // 大乐透：01-35，中位 17.5，≤17 为小号，18-35 为大号
    val (redMaxNum, divider) = when (lotteryType) {
        LotteryRepository.TYPE_DLT -> Pair(35, 17)
        else -> Pair(33, 17)  // TYPE_SSQ 及其他
    }

    // 奇偶：累计出现次数（每期每个号码出现 1 次计入 appearCount）
    val totalAppear = redStats.sumOf { it.appearCount }.takeIf { it > 0 } ?: 1
    val oddAppear = redStats.filter { it.ballNumber % 2 != 0 }.sumOf { it.appearCount }
    val evenAppear = redStats.filter { it.ballNumber % 2 == 0 }.sumOf { it.appearCount }

    // 大小号：以 divider 为分界
    val smallAppear = redStats.filter { it.ballNumber in 1..divider }.sumOf { it.appearCount }
    val bigAppear = redStats.filter { it.ballNumber > divider }.sumOf { it.appearCount }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 奇偶分布
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("奇偶号出现比例", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DistributionItem(
                        label = "奇数号",
                        value = oddAppear,
                        total = totalAppear,
                        color = Color(0xFFE53935)
                    )
                    DistributionItem(
                        label = "偶数号",
                        value = evenAppear,
                        total = totalAppear,
                        color = Color(0xFF1E88E5)
                    )
                }
            }
        }

        // 大小号分布
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "大小号出现比例（≤${"${divider}".padStart(2, '0')} 为小号）",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DistributionItem(
                        "小号(01-${"%02d".format(divider)})",
                        smallAppear, totalAppear, Color(0xFF43A047)
                    )
                    DistributionItem(
                        "大号(${"%02d".format(divider + 1)}-${"%02d".format(redMaxNum)})",
                        bigAppear, totalAppear, Color(0xFFF57F17)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun DistributionItem(label: String, value: Int, total: Int, color: Color) {
    val pct = if (total > 0) value.toFloat() / total * 100 else 0f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%.1f%%".format(pct), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${value}次", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
    }
}
