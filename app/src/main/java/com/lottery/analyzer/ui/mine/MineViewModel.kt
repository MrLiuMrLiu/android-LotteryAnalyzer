package com.lottery.analyzer.ui.mine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.db.entity.MyNumber
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.util.DateUtils
import com.lottery.analyzer.util.NumberUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MineUiState(
    val lotteryType: String = LotteryRepository.TYPE_SSQ,
    val myNumbers: List<MyNumber> = emptyList(),
    val message: String = "",
    val inputRed: String = "",
    val inputBlue: String = ""
)

class MineViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = LotteryRepository.getInstance(app)
    private val _uiState = MutableStateFlow(MineUiState())
    val uiState: StateFlow<MineUiState> = _uiState.asStateFlow()

    init {
        loadMyNumbers(LotteryRepository.TYPE_SSQ)
    }

    private fun loadMyNumbers(type: String) {
        viewModelScope.launch {
            repository.getMyNumbersFlow(type).collect { list ->
                _uiState.update { it.copy(myNumbers = list) }
            }
        }
    }

    fun onLotteryTypeChanged(type: String) {
        _uiState.update { it.copy(lotteryType = type) }
        loadMyNumbers(type)
    }

    fun onInputRedChanged(s: String) = _uiState.update { it.copy(inputRed = s) }
    fun onInputBlueChanged(s: String) = _uiState.update { it.copy(inputBlue = s) }

    fun saveMyNumber() {
        val state = _uiState.value
        val redNums = state.inputRed.split(",", " ", "，")
            .mapNotNull { it.trim().toIntOrNull() }
        val blueNums = state.inputBlue.split(",", " ", "，")
            .mapNotNull { it.trim().toIntOrNull() }

        if (redNums.isEmpty() || blueNums.isEmpty()) {
            _uiState.update { it.copy(message = "号码格式错误，请输入正确号码") }
            return
        }

        viewModelScope.launch {
            repository.saveMyNumber(
                MyNumber(
                    lotteryType = state.lotteryType,
                    redBalls = NumberUtils.encode(redNums.sorted()),
                    blueBall = NumberUtils.encode(blueNums.sorted()),
                    createdAt = DateUtils.now()
                )
            )
            _uiState.update {
                it.copy(inputRed = "", inputBlue = "", message = "号码已保存")
            }
        }
    }

    fun deleteMyNumber(number: MyNumber) {
        viewModelScope.launch {
            repository.deleteMyNumber(number)
        }
    }

    /**
     * 对奖：将自选号码与最新开奖结果比对
     */
    fun checkAllWinning() {
        val type = _uiState.value.lotteryType
        viewModelScope.launch {
            val latest: LotteryResult = repository.getLatestResult(type) ?: run {
                _uiState.update { it.copy(message = "暂无开奖数据") }
                return@launch
            }
            val winRed = NumberUtils.parse(latest.redBalls)
            val winBlue = NumberUtils.parse(latest.blueBall)

            val myNumbers = repository.getMyNumbersOnce(type)
            myNumbers.forEach { myNum ->
                val myRed = NumberUtils.parse(myNum.redBalls)
                val myBlue = NumberUtils.parse(myNum.blueBall)
                val (redHit, blueHit) = NumberUtils.checkHit(myRed, myBlue, winRed, winBlue)
                val updated = myNum.copy(
                    checkedIssueNo = latest.issueNo,
                    hitCount = redHit + blueHit
                )
                repository.saveMyNumber(updated)
            }
            _uiState.update { it.copy(message = "对奖完成，基于第 ${latest.issueNo} 期结果") }
        }
    }
}
