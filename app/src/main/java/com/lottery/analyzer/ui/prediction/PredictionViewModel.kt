package com.lottery.analyzer.ui.prediction

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.analyzer.data.db.entity.Prediction
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.domain.prediction.PredictionEngine
import com.lottery.analyzer.domain.prediction.PredictionResult
import com.lottery.analyzer.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PredictionUiState(
    val isGenerating: Boolean = false,
    val lotteryType: String = LotteryRepository.TYPE_SSQ,
    val predictions: List<PredictionResult> = emptyList(),
    val historyPredictions: List<Prediction> = emptyList(),
    val setsCount: Int = 5,
    val message: String = ""
)

class PredictionViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LotteryRepository.getInstance(app)
    private val engine = PredictionEngine(repository)

    private val _uiState = MutableStateFlow(PredictionUiState())
    val uiState: StateFlow<PredictionUiState> = _uiState.asStateFlow()

    init {
        loadHistoryPredictions(LotteryRepository.TYPE_SSQ)
    }

    private fun loadHistoryPredictions(type: String) {
        viewModelScope.launch {
            repository.getPredictionsFlow(type).collect { list ->
                _uiState.update { it.copy(historyPredictions = list) }
            }
        }
    }

    fun onLotteryTypeChanged(type: String) {
        _uiState.update { it.copy(lotteryType = type, predictions = emptyList()) }
        loadHistoryPredictions(type)
    }

    fun onSetsCountChanged(count: Int) {
        _uiState.update { it.copy(setsCount = count) }
    }

    fun generatePredictions() {
        val type = _uiState.value.lotteryType
        val setsCount = _uiState.value.setsCount

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, message = "") }

            val results = engine.predict(type, setsCount)

            if (results.isEmpty()) {
                _uiState.update {
                    it.copy(isGenerating = false, message = "数据不足，请先同步历史开奖数据")
                }
                return@launch
            }

            // 保存预测记录
            results.forEachIndexed { index, result ->
                val entity = Prediction(
                    lotteryType = type,
                    targetIssueNo = "下一期",
                    predictedRedBalls = result.redBalls.joinToString(","),
                    predictedBlueBall = result.blueBalls.joinToString(","),
                    algorithm = result.algorithm,
                    confidence = result.confidence,
                    createdAt = DateUtils.now()
                )
                repository.savePrediction(entity)
            }

            _uiState.update {
                it.copy(
                    isGenerating = false,
                    predictions = results,
                    message = "已生成 ${results.size} 套推荐号码"
                )
            }
        }
    }
}
