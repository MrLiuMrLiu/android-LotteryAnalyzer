package com.lottery.analyzer.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.lottery.analyzer.data.db.AppDatabase
import com.lottery.analyzer.data.db.entity.LotteryResult
import com.lottery.analyzer.data.db.entity.NumberStats
import com.lottery.analyzer.data.network.CjcpScraper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class LotteryRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val resultDao = db.lotteryResultDao()
    private val statsDao = db.numberStatsDao()
    private val predictionDao = db.predictionDao()
    private val myNumberDao = db.myNumberDao()
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lottery_sync_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "LotteryRepository"
        private const val KEY_LAST_SYNC_SSQ = "last_sync_ssq"
        private const val KEY_LAST_SYNC_DLT = "last_sync_dlt"

        /** 6 小时内不重复自动同步 */
        private const val AUTO_SYNC_INTERVAL_MS = 6 * 60 * 60 * 1000L

        @Volatile
        private var INSTANCE: LotteryRepository? = null

        fun getInstance(context: Context): LotteryRepository {
            return INSTANCE ?: synchronized(this) {
                LotteryRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        const val TYPE_SSQ = "双色球"
        const val TYPE_DLT = "大乐透"
        const val TYPE_PL3 = "排列三"
        const val TYPE_PL5 = "排列五"

        val SUPPORTED_TYPES = listOf(TYPE_SSQ, TYPE_DLT, TYPE_PL3, TYPE_PL5)

        // 解析工具
        private fun String?.parseAmount(): Double =
            this?.replace(Regex("[^0-9.]"), "")?.toDoubleOrNull() ?: 0.0

        private fun String?.parseCount(): Int =
            this?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 0

        private fun Any?.toBlueString(): String = when (this) {
            is Double -> this.toInt().toString()
            is String -> this
            else -> this?.toString() ?: ""
        }
    }

    /**
     * 检查某彩票类型是否需要自动同步
     * 条件：上次同步时间距今超过 6 小时，或从未同步过
     */
    suspend fun needsAutoSync(type: String): Boolean = withContext(Dispatchers.IO) {
        val key = when (type) {
            TYPE_SSQ -> KEY_LAST_SYNC_SSQ
            TYPE_DLT -> KEY_LAST_SYNC_DLT
            else -> return@withContext false
        }
        val lastSync = prefs.getLong(key, 0L)
        val count = resultDao.getCount(type)
        // 从未有数据，或超过间隔
        count == 0 || (System.currentTimeMillis() - lastSync > AUTO_SYNC_INTERVAL_MS)
    }

    private fun recordSyncTime(type: String) {
        val key = when (type) {
            TYPE_SSQ -> KEY_LAST_SYNC_SSQ
            TYPE_DLT -> KEY_LAST_SYNC_DLT
            else -> return
        }
        prefs.edit().putLong(key, System.currentTimeMillis()).apply()
    }

    // ==================== 历史记录 ====================

    fun getResultsByType(type: String): Flow<List<LotteryResult>> =
        resultDao.getResultsByType(type)

    suspend fun getLatestResult(type: String): LotteryResult? =
        resultDao.getLatestResult(type)

    suspend fun getLatestResults(type: String, limit: Int = 100): List<LotteryResult> =
        withContext(Dispatchers.IO) { resultDao.getLatestResults(type, limit) }

    fun searchResults(type: String, keyword: String): Flow<List<LotteryResult>> =
        resultDao.searchByNumber(type, keyword)

    // ==================== 网络同步 ====================

    /**
     * 同步双色球开奖数据（数据源：彩经网 cjcp.cn）
     */
    suspend fun syncSsqResults(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val items = CjcpScraper.fetchSsq(pages = 10)
            if (items.isEmpty()) return@withContext Result.success(0)

            // 先清空旧数据，避免历史错误数据残留
            resultDao.deleteAllByType(TYPE_SSQ)

            val entities = items.map { item ->
                LotteryResult(
                    issueNo = item.issueNo,
                    lotteryType = TYPE_SSQ,
                    redBalls = item.redBalls.joinToString(","),
                    blueBall = item.blueBalls.joinToString(","),
                    drawDate = item.drawDate,
                    prizePool = 0.0,
                    firstPrizeCount = 0,
                    firstPrizeAmount = 0.0
                )
            }
            resultDao.insertAll(entities)
            rebuildStats(TYPE_SSQ)
            recordSyncTime(TYPE_SSQ)
            Log.i(TAG, "syncSsq: cleared old + inserted ${entities.size} records, latest=${entities.firstOrNull()?.issueNo}")
            Result.success(entities.size)
        } catch (e: Exception) {
            Log.e(TAG, "syncSsq failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * 同步大乐透开奖数据（数据源：彩经网 cjcp.cn）
     */
    suspend fun syncDltResults(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val items = CjcpScraper.fetchDlt(pages = 10)
            if (items.isEmpty()) return@withContext Result.success(0)

            // 先清空旧数据，避免历史错误数据残留
            resultDao.deleteAllByType(TYPE_DLT)

            val entities = items.map { item ->
                LotteryResult(
                    issueNo = item.issueNo,
                    lotteryType = TYPE_DLT,
                    redBalls = item.redBalls.joinToString(","),
                    blueBall = item.blueBalls.joinToString(","),
                    drawDate = item.drawDate,
                    prizePool = 0.0,
                    firstPrizeCount = 0,
                    firstPrizeAmount = 0.0
                )
            }
            resultDao.insertAll(entities)
            rebuildStats(TYPE_DLT)
            recordSyncTime(TYPE_DLT)
            Log.i(TAG, "syncDlt: cleared old + inserted ${entities.size} records, latest=${entities.firstOrNull()?.issueNo}")
            Result.success(entities.size)
        } catch (e: Exception) {
            Log.e(TAG, "syncDlt failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * 自动同步所有已支持的彩票
     */
    suspend fun syncAll() {
        syncSsqResults()
        syncDltResults()
    }

    // ==================== 统计重建 ====================

    suspend fun rebuildStats(type: String) = withContext(Dispatchers.Default) {
        val history = resultDao.getLatestResults(type, 500)
        if (history.isEmpty()) return@withContext

        val redFreq = mutableMapOf<Int, Int>()
        val blueFreq = mutableMapOf<Int, Int>()
        val redMiss = mutableMapOf<Int, Int>()
        val blueMiss = mutableMapOf<Int, Int>()

        history.forEach { result ->
            result.redBalls.split(",").forEach { b ->
                val num = b.trim().toIntOrNull() ?: return@forEach
                redFreq[num] = (redFreq[num] ?: 0) + 1
            }
            result.blueBall.split(",").forEach { b ->
                val num = b.trim().toIntOrNull() ?: return@forEach
                blueFreq[num] = (blueFreq[num] ?: 0) + 1
            }
        }

        val totalPeriods = history.size
        history.forEachIndexed { index, result ->
            result.redBalls.split(",").forEach { b ->
                val num = b.trim().toIntOrNull() ?: return@forEach
                if (!redMiss.containsKey(num)) redMiss[num] = index
            }
            result.blueBall.split(",").forEach { b ->
                val num = b.trim().toIntOrNull() ?: return@forEach
                if (!blueMiss.containsKey(num)) blueMiss[num] = index
            }
        }

        val (redMax, blueMax) = when (type) {
            TYPE_SSQ -> 33 to 16
            TYPE_DLT -> 35 to 12
            TYPE_PL3, TYPE_PL5 -> 9 to 0
            else -> 33 to 16
        }

        val statsList = mutableListOf<NumberStats>()
        for (n in 1..redMax) {
            statsList.add(
                NumberStats(
                    lotteryType = type,
                    ballNumber = n,
                    ballType = "red",
                    appearCount = redFreq[n] ?: 0,
                    totalAppearCount = redFreq[n] ?: 0,
                    missCount = redMiss[n] ?: totalPeriods,
                    lastAppearIssue = history.firstOrNull { r ->
                        r.redBalls.split(",").any { it.trim().toIntOrNull() == n }
                    }?.issueNo ?: ""
                )
            )
        }

        if (blueMax > 0) {
            for (n in 1..blueMax) {
                statsList.add(
                    NumberStats(
                        lotteryType = type,
                        ballNumber = n,
                        ballType = "blue",
                        appearCount = blueFreq[n] ?: 0,
                        totalAppearCount = blueFreq[n] ?: 0,
                        missCount = blueMiss[n] ?: totalPeriods,
                        lastAppearIssue = history.firstOrNull { r ->
                            r.blueBall.split(",").any { it.trim().toIntOrNull() == n }
                        }?.issueNo ?: ""
                    )
                )
            }
        }

        withContext(Dispatchers.IO) {
            statsDao.deleteAllByType(type)
            statsDao.insertAll(statsList)
        }
        Log.i(TAG, "rebuildStats($type): ${statsList.size} records")
    }

    // ==================== DAO 暴露 ====================

    fun getNumberStatsFlow(type: String, ballType: String) =
        statsDao.getStatsByType(type, ballType)

    fun getPredictionsFlow(type: String) =
        predictionDao.getPredictions(type)

    suspend fun savePrediction(p: com.lottery.analyzer.data.db.entity.Prediction) =
        withContext(Dispatchers.IO) { predictionDao.insert(p) }

    fun getMyNumbersFlow(type: String) =
        myNumberDao.getMyNumbers(type)

    suspend fun saveMyNumber(n: com.lottery.analyzer.data.db.entity.MyNumber) =
        withContext(Dispatchers.IO) { myNumberDao.insert(n) }

    suspend fun deleteMyNumber(n: com.lottery.analyzer.data.db.entity.MyNumber) =
        withContext(Dispatchers.IO) { myNumberDao.delete(n) }

    suspend fun getMyNumbersOnce(type: String) =
        withContext(Dispatchers.IO) { myNumberDao.getMyNumbersOnce(type) }

    suspend fun getHotNumbers(type: String, ballType: String, topN: Int = 10) =
        withContext(Dispatchers.IO) { statsDao.getHotNumbers(type, ballType, topN) }

    suspend fun getColdNumbers(type: String, ballType: String, topN: Int = 10) =
        withContext(Dispatchers.IO) { statsDao.getColdNumbers(type, ballType, topN) }

    suspend fun getMostMissedNumbers(type: String, ballType: String, topN: Int = 10) =
        withContext(Dispatchers.IO) { statsDao.getMostMissedNumbers(type, ballType, topN) }
}
