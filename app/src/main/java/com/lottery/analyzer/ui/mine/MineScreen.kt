package com.lottery.analyzer.ui.mine

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lottery.analyzer.data.db.entity.MyNumber
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.ui.common.*
import com.lottery.analyzer.util.NumberUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineScreen(
    navController: NavController,
    viewModel: MineViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的号码", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = viewModel::checkAllWinning) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("对奖")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "添加号码")
            }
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

            if (state.message.isNotEmpty()) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            if (state.myNumbers.isEmpty()) {
                EmptyState("还没有自选号码，点击 + 添加")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.myNumbers) { myNum ->
                        MyNumberCard(myNum, onDelete = { viewModel.deleteMyNumber(myNum) })
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    // 添加号码弹窗
    if (showAddDialog) {
        AddNumberDialog(
            lotteryType = state.lotteryType,
            inputRed = state.inputRed,
            inputBlue = state.inputBlue,
            onRedChange = viewModel::onInputRedChanged,
            onBlueChange = viewModel::onInputBlueChanged,
            onConfirm = {
                viewModel.saveMyNumber()
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
fun MyNumberCard(myNum: MyNumber, onDelete: () -> Unit) {
    val redBalls = NumberUtils.parse(myNum.redBalls)
    val blueBalls = NumberUtils.parse(myNum.blueBall)

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BallRow(redBalls, blueBalls, maxBallSize = 34.dp, spacing = 5.dp, modifier = Modifier.fillMaxWidth())
                if (myNum.checkedIssueNo.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val hitText = if (myNum.hitCount > 0)
                        "第 ${myNum.checkedIssueNo} 期命中 ${myNum.hitCount} 个号码"
                    else "第 ${myNum.checkedIssueNo} 期未中奖"
                    Text(
                        text = hitText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (myNum.hitCount >= 4) Color(0xFF43A047)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = myNum.createdAt.take(16),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun AddNumberDialog(
    lotteryType: String,
    inputRed: String,
    inputBlue: String,
    onRedChange: (String) -> Unit,
    onBlueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val hint = if (lotteryType == LotteryRepository.TYPE_SSQ)
        "红球: 6个，蓝球: 1个（1-16）"
    else "前区: 5个（1-35），后区: 2个（1-12）"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加自选号码") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(hint, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = inputRed,
                    onValueChange = onRedChange,
                    label = { Text(if (lotteryType == LotteryRepository.TYPE_SSQ) "红球（逗号分隔）" else "前区号码") },
                    placeholder = { Text("01,07,12,19,25,33") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = inputBlue,
                    onValueChange = onBlueChange,
                    label = { Text(if (lotteryType == LotteryRepository.TYPE_SSQ) "蓝球" else "后区号码") },
                    placeholder = { Text(if (lotteryType == LotteryRepository.TYPE_SSQ) "16" else "03,09") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
