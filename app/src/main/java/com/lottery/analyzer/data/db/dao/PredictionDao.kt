package com.lottery.analyzer.data.db.dao

import androidx.room.*
import com.lottery.analyzer.data.db.entity.Prediction
import kotlinx.coroutines.flow.Flow

@Dao
interface PredictionDao {

    @Query("SELECT * FROM prediction WHERE lotteryType = :type ORDER BY id DESC")
    fun getPredictions(type: String): Flow<List<Prediction>>

    @Query("SELECT * FROM prediction WHERE lotteryType = :type ORDER BY id DESC LIMIT 1")
    suspend fun getLatestPrediction(type: String): Prediction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(prediction: Prediction): Long

    @Update
    suspend fun update(prediction: Prediction)

    @Delete
    suspend fun delete(prediction: Prediction)

    @Query("SELECT AVG(CASE WHEN hitCount >= 0 THEN hitCount ELSE NULL END) FROM prediction WHERE lotteryType = :type")
    suspend fun getAverageHitCount(type: String): Float?
}
