package com.lottery.analyzer.data.db.dao

import androidx.room.*
import com.lottery.analyzer.data.db.entity.LotteryResult
import kotlinx.coroutines.flow.Flow

@Dao
interface LotteryResultDao {

    @Query("SELECT * FROM lottery_result WHERE lotteryType = :type ORDER BY issueNo DESC")
    fun getResultsByType(type: String): Flow<List<LotteryResult>>

    @Query("SELECT * FROM lottery_result WHERE lotteryType = :type ORDER BY issueNo DESC LIMIT :limit")
    suspend fun getLatestResults(type: String, limit: Int): List<LotteryResult>

    @Query("SELECT * FROM lottery_result WHERE lotteryType = :type ORDER BY issueNo DESC LIMIT 1")
    suspend fun getLatestResult(type: String): LotteryResult?

    @Query("""
        SELECT * FROM lottery_result 
        WHERE lotteryType = :type 
          AND (redBalls LIKE '%' || :keyword || '%' OR blueBall = :keyword)
        ORDER BY issueNo DESC
    """)
    fun searchByNumber(type: String, keyword: String): Flow<List<LotteryResult>>

    @Query("""
        SELECT * FROM lottery_result 
        WHERE lotteryType = :type 
          AND drawDate BETWEEN :startDate AND :endDate
        ORDER BY issueNo DESC
    """)
    fun getResultsByDateRange(type: String, startDate: String, endDate: String): Flow<List<LotteryResult>>

    @Query("SELECT COUNT(*) FROM lottery_result WHERE lotteryType = :type")
    suspend fun getCount(type: String): Int

    @Query("SELECT issueNo FROM lottery_result WHERE lotteryType = :type ORDER BY issueNo DESC LIMIT 1")
    suspend fun getLatestIssueNo(type: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(results: List<LotteryResult>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: LotteryResult)

    @Delete
    suspend fun delete(result: LotteryResult)

    @Query("DELETE FROM lottery_result WHERE lotteryType = :type")
    suspend fun deleteAllByType(type: String)
}
