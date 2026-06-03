package com.lottery.analyzer.ui.analysis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.analyzer.data.db.entity.NumberStats
import com.lottery.analyzer.data.repository.LotteryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AnalysisTab { FREQUENCY, MISS, DISTRIBUTION }

data class AnalysisUiState(
    val isLoading: Boolean = false,
    val lotteryType: String = LotteryRepository.TYPE_SSQ,
    val activeTab: AnalysisTab = AnalysisTab.FREQUENCY,
    val redStats: List<NumberStats> = emptyList(),
    val blueStats: List<NumberStats> = emptyList()
)

class AnalysisViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LotteryRepository.getInstance(app)
    private val _lotteryType = MutableStateFlow(LotteryRepository.TYPE_SSQ)

    private val _uiState = MutableStateFlow(AnalysisUiState())
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    init {
        observeStats()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeStats() {
        viewModelScope.launch {
            _lotteryType.flatMapLatest { type ->
                combine(
                    repository.getNumberStatsFlow(type, "red"),
                    repository.getNumberStatsFlow(type, "blue")
                ) { red, blue -> Triple(type, red, blue) }
            }.collect { (type, red, blue) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        lotteryType = type,
                        redStats = red,
                        blueStats = blue
                    )
                }
            }
        }
    }

    fun onLotteryTypeChanged(type: String) {
        _lotteryType.value = type
    }

    fun onTabChanged(tab: AnalysisTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun refreshStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.rebuildStats(_lotteryType.value)
        }
    }
}
