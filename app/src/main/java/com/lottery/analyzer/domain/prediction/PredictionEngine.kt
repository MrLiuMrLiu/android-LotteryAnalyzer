package com.lottery.analyzer.domain.prediction

import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.db.entity.NumberStats
import com.lottery.analyzer.data.repository.LotteryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * 预测结果数据类
 */
data class PredictionResult(
    val lotteryType: String,
    val redBalls: List<Int>,
    val blueBalls: List<Int>,     // 双色球1个，大乐透2个
    val algorithm: String,
    val confidence: Float,        // 0-100
    val hotNumbers: List<Int>,    // 本次热号
    val coldNumbers: List<Int>    // 本次冷号
)

/**
 * 核心预测引擎
 * 融合三种策略：频率权重 / 遗漏期数 / 冷热混合
 */
class PredictionEngine(private val repository: LotteryRepository) {

    companion object {
        // 策略权重
        private const val W_FREQ = 0.4f      // 频率权重
        private const val W_MISS = 0.35f     // 遗漏权重
        private const val W_RECENT = 0.25f   // 近期趋势权重

        private const val ANALYSIS_PERIODS = 100   // 分析最近100期
        private const val RECENT_PERIODS = 10      // 近期趋势参考10期
    }

    /**
     * 生成预测（返回多套方案）
     */
    suspend fun predict(
        lotteryType: String,
        setsCount: Int = 5
    ): List<PredictionResult> = withContext(Dispatchers.Default) {

        val history = repository.getLatestResults(lotteryType, ANALYSIS_PERIODS)
        if (history.isEmpty()) return@withContext emptyList()

        val (redMax, blueMax, redCount, blueCount) = getLotteryConfig(lotteryType)

        val redScores = calculateScores(history, redMax, isRed = true)
        val blueScores = calculateScores(history, blueMax, isRed = false)

        val hotRed = redScores.entries.sortedByDescending { it.value }.take(10).map { it.key }
        val coldRed = redScores.entries.sortedBy { it.value }.take(10).map { it.key }

        val results = mutableListOf<PredictionResult>()

        // 策略1：纯高分推荐
        results.add(buildPrediction(lotteryType, redScores, blueScores, redCount, blueCount,
            "综合权重法", hotRed, coldRed))

        // 策略2：热号优先（多选热号）
        if (setsCount >= 2) {
            val hotBiasScores = redScores.mapValues { (k, v) ->
                if (k in hotRed) v * 1.5f else v * 0.7f
            }
            results.add(buildPrediction(lotteryType, hotBiasScores, blueScores, redCount, blueCount,
                "热号优先法", hotRed, coldRed))
        }

        // 策略3：冷号追号（遗漏期数大的号码可能即将出现）
        if (setsCount >= 3) {
            val missScores = calculateMissScores(history, redMax)
            val blendScores = redScores.mapValues { (k, v) ->
                v * 0.5f + (missScores[k] ?: 0f) * 0.5f
            }
            results.add(buildPrediction(lotteryType, blendScores, blueScores, redCount, blueCount,
                "遗漏追号法", hotRed, coldRed))
        }

        // 策略4：奇偶平衡（确保奇偶各半）
        if (setsCount >= 4) {
            results.add(buildBalancedPrediction(lotteryType, redScores, blueScores,
                redCount, blueCount, hotRed, coldRed))
        }

        // 策略5：随机加权（引入随机性，避免过拟合）
        if (setsCount >= 5) {
            val randomWeightedScores = redScores.mapValues { (_, v) ->
                v * (0.7f + Math.random().toFloat() * 0.6f)
            }
            results.add(buildPrediction(lotteryType, randomWeightedScores, blueScores,
                redCount, blueCount, "随机加权法", hotRed, coldRed))
        }

        results
    }

    private fun calculateScores(
        history: List<LotteryResult>,
        maxNum: Int,
        isRed: Boolean
    ): Map<Int, Float> {
        val totalPeriods = history.size
        val recentHistory = history.take(RECENT_PERIODS)

        val freq = mutableMapOf<Int, Int>()
        val recentFreq = mutableMapOf<Int, Int>()
        val miss = mutableMapOf<Int, Int>()

        // 全期频率
        history.forEach { result ->
            val balls = if (isRed) result.redBalls else result.blueBall
            balls.split(",").forEach { b ->
                val n = b.trim().toIntOrNull() ?: return@forEach
                freq[n] = (freq[n] ?: 0) + 1
            }
        }

        // 近期频率
        recentHistory.forEach { result ->
            val balls = if (isRed) result.redBalls else result.blueBall
            balls.split(",").forEach { b ->
                val n = b.trim().toIntOrNull() ?: return@forEach
                recentFreq[n] = (recentFreq[n] ?: 0) + 1
            }
        }

        // 遗漏期数
        history.forEachIndexed { index, result ->
            val balls = if (isRed) result.redBalls else result.blueBall
            balls.split(",").forEach { b ->
                val n = b.trim().toIntOrNull() ?: return@forEach
                if (!miss.containsKey(n)) miss[n] = index
            }
        }

        return (1..maxNum).associateWith { n ->
            val freqScore = (freq[n] ?: 0).toFloat() / totalPeriods
            val recentScore = (recentFreq[n] ?: 0).toFloat() / RECENT_PERIODS
            val missScore = min((miss[n] ?: totalPeriods).toFloat() / 20f, 1f)
            freqScore * W_FREQ + missScore * W_MISS + recentScore * W_RECENT
        }
    }

    private fun calculateMissScores(history: List<LotteryResult>, maxNum: Int): Map<Int, Float> {
        val miss = mutableMapOf<Int, Int>()
        history.forEachIndexed { index, result ->
            result.redBalls.split(",").forEach { b ->
                val n = b.trim().toIntOrNull() ?: return@forEach
                if (!miss.containsKey(n)) miss[n] = index
            }
        }
        val maxMiss = miss.values.maxOrNull()?.toFloat() ?: 1f
        return (1..maxNum).associateWith { n ->
            (miss[n] ?: history.size).toFloat() / maxMiss
        }
    }

    private fun buildPrediction(
        type: String,
        redScores: Map<Int, Float>,
        blueScores: Map<Int, Float>,
        redCount: Int,
        blueCount: Int,
        algorithm: String,
        hotRed: List<Int>,
        coldRed: List<Int>
    ): PredictionResult {
        val reds = redScores.entries
            .sortedByDescending { it.value }
            .take(redCount)
            .map { it.key }
            .sorted()

        val blues = blueScores.entries
            .sortedByDescending { it.value }
            .take(blueCount)
            .map { it.key }
            .sorted()

        val avgConf = reds.map { redScores[it] ?: 0f }.average().toFloat()
        val confidence = (avgConf * 300f).coerceIn(10f, 95f)

        return PredictionResult(type, reds, blues, algorithm, confidence, hotRed, coldRed)
    }

    // 奇偶平衡策略：确保红球奇偶数量均衡（各3个）
    private fun buildBalancedPrediction(
        type: String,
        redScores: Map<Int, Float>,
        blueScores: Map<Int, Float>,
        redCount: Int,
        blueCount: Int,
        hotRed: List<Int>,
        coldRed: List<Int>
    ): PredictionResult {
        val oddNums = redScores.entries.filter { it.key % 2 != 0 }.sortedByDescending { it.value }
        val evenNums = redScores.entries.filter { it.key % 2 == 0 }.sortedByDescending { it.value }

        val oddCount = redCount / 2
        val evenCount = redCount - oddCount

        val reds = (oddNums.take(oddCount).map { it.key } +
                evenNums.take(evenCount).map { it.key }).sorted()

        val blues = blueScores.entries
            .sortedByDescending { it.value }
            .take(blueCount)
            .map { it.key }
            .sorted()

        val avgConf = reds.map { redScores[it] ?: 0f }.average().toFloat()
        return PredictionResult(type, reds, blues, "奇偶平衡法",
            (avgConf * 300f).coerceIn(10f, 95f), hotRed, coldRed)
    }

    private data class LotteryConfig(
        val redMax: Int,
        val blueMax: Int,
        val redCount: Int,
        val blueCount: Int
    )

    private fun getLotteryConfig(type: String) = when (type) {
        LotteryRepository.TYPE_SSQ -> LotteryConfig(33, 16, 6, 1)
        LotteryRepository.TYPE_DLT -> LotteryConfig(35, 12, 5, 2)
        else -> LotteryConfig(33, 16, 6, 1)
    }
}
