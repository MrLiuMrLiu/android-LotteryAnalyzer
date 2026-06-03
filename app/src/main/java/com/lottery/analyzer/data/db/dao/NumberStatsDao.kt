package com.lottery.analyzer.data.db.dao

import androidx.room.*
import com.lottery.analyzer.data.db.entity.NumberStats
import kotlinx.coroutines.flow.Flow

@Dao
interface NumberStatsDao {

    @Query("""
        SELECT * FROM number_stats 
        WHERE lotteryType = :type AND ballType = :ballType 
        ORDER BY ballNumber ASC
    """)
    fun getStatsByType(type: String, ballType: String): Flow<List<NumberStats>>

    @Query("""
        SELECT * FROM number_stats 
        WHERE lotteryType = :type AND ballType = :ballType 
        ORDER BY appearCount DESC 
        LIMIT :topN
    """)
    suspend fun getHotNumbers(type: String, ballType: String, topN: Int = 10): List<NumberStats>

    @Query("""
        SELECT * FROM number_stats 
        WHERE lotteryType = :type AND ballType = :ballType 
        ORDER BY appearCount ASC 
        LIMIT :topN
    """)
    suspend fun getColdNumbers(type: String, ballType: String, topN: Int = 10): List<NumberStats>

    @Query("""
        SELECT * FROM number_stats 
        WHERE lotteryType = :type AND ballType = :ballType 
        ORDER BY missCount DESC 
        LIMIT :topN
    """)
    suspend fun getMostMissedNumbers(type: String, ballType: String, topN: Int = 10): List<NumberStats>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stats: List<NumberStats>)

    @Update
    suspend fun update(stats: NumberStats)

    @Query("DELETE FROM number_stats WHERE lotteryType = :type")
    suspend fun deleteAllByType(type: String)
}
