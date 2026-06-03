package com.lottery.analyzer.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.repository.LotteryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val lotteryType: String = LotteryRepository.TYPE_SSQ,
    val latestResult: LotteryResult? = null,
    val recentResults: List<LotteryResult> = emptyList(),
    val syncMessage: String = "",
    val error: String? = null
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LotteryRepository.getInstance(app)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var messageClearJob: Job? = null

    init {
        loadData(LotteryRepository.TYPE_SSQ)
        // 初始化时检查是否需要自动同步
        autoSyncIfNeeded(LotteryRepository.TYPE_SSQ)
    }

    fun onLotteryTypeChanged(type: String) {
        loadData(type)
        // 切换彩票类型时也检查是否需要同步
        autoSyncIfNeeded(type)
    }

    /**
     * 智能静默自动同步：
     * - 无数据（首次安装）→ 显示加载动画 + 同步
     * - 超过 6 小时未同步 → 后台静默同步，先展示旧数据
     * - 6 小时内已同步 → 不请求网络
     */
    private fun autoSyncIfNeeded(type: String) {
        viewModelScope.launch {
            val needs = repository.needsAutoSync(type)
            if (!needs) return@launch

            val hasData = _uiState.value.latestResult != null ||
                    repository.getLatestResult(type) != null

            if (!hasData) {
                // 无数据：显示加载动画，用户感知到正在拉取
                _uiState.update { it.copy(isSyncing = true, syncMessage = "正在获取最新开奖数据…") }
            }
            // 有数据时：后台静默同步，不打扰用户，完成后 UI 自动更新（Flow）

            val result = when (type) {
                LotteryRepository.TYPE_SSQ -> repository.syncSsqResults()
                LotteryRepository.TYPE_DLT -> repository.syncDltResults()
                else -> repository.syncSsqResults()
            }

            result.onSuccess { count ->
                val msg = if (count > 0) "已更新最新开奖数据" else ""
                _uiState.update { it.copy(isSyncing = false, syncMessage = msg) }
                if (msg.isNotEmpty()) scheduleMessageClear()
            }.onFailure { e ->
                // 自动同步失败时，有数据就静默失败，无数据才提示
                val msg = if (!hasData) "获取数据失败，请检查网络后手动刷新" else ""
                _uiState.update { it.copy(isSyncing = false, syncMessage = msg) }
                if (msg.isNotEmpty()) scheduleMessageClear()
            }
        }
    }

    private fun loadData(type: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, lotteryType = type) }
            repository.getResultsByType(type)
                .map { list -> list.take(10) }
                .collect { results ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            latestResult = results.firstOrNull(),
                            recentResults = results
                        )
                    }
                }
        }
    }

    /** 手动点击刷新按钮 */
    fun syncData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncMessage = "") }
            val result = when (_uiState.value.lotteryType) {
                LotteryRepository.TYPE_SSQ -> repository.syncSsqResults()
                LotteryRepository.TYPE_DLT -> repository.syncDltResults()
                else -> repository.syncSsqResults()
            }
            result.onSuccess { count ->
                _uiState.update {
                    it.copy(isSyncing = false, syncMessage = "同步成功，共 $count 条记录")
                }
                scheduleMessageClear()
            }.onFailure { e ->
                _uiState.update {
                    it.copy(isSyncing = false, syncMessage = "同步失败：${e.message}")
                }
                scheduleMessageClear()
            }
        }
    }

    /** 同步提示消息 3 秒后自动消失 */
    private fun scheduleMessageClear() {
        messageClearJob?.cancel()
        messageClearJob = viewModelScope.launch {
            delay(3_000)
            _uiState.update { it.copy(syncMessage = "") }
        }
    }
}
