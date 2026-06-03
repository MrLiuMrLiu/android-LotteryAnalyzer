package com.lottery.analyzer.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.repository.LotteryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = false,
    val lotteryType: String = LotteryRepository.TYPE_SSQ,
    val results: List<LotteryResult> = emptyList(),
    val searchQuery: String = ""
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LotteryRepository.getInstance(app)

    private val _lotteryType = MutableStateFlow(LotteryRepository.TYPE_SSQ)
    private val _searchQuery = MutableStateFlow("")

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        observeResults()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeResults() {
        viewModelScope.launch {
            combine(_lotteryType, _searchQuery) { type, query -> type to query }
                .flatMapLatest { (type, query) ->
                    if (query.isBlank()) {
                        repository.getResultsByType(type)
                    } else {
                        repository.searchResults(type, query)
                    }
                }
                .collect { results ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            results = results,
                            lotteryType = _lotteryType.value,
                            searchQuery = _searchQuery.value
                        )
                    }
                }
        }
    }

    fun onLotteryTypeChanged(type: String) {
        _lotteryType.value = type
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }
}
