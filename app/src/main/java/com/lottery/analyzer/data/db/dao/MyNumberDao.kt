package com.lottery.analyzer.data.db.dao

import androidx.room.*
import com.lottery.analyzer.data.db.entity.MyNumber
import kotlinx.coroutines.flow.Flow

@Dao
interface MyNumberDao {

    @Query("SELECT * FROM my_number WHERE lotteryType = :type ORDER BY id DESC")
    fun getMyNumbers(type: String): Flow<List<MyNumber>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(number: MyNumber): Long

    @Update
    suspend fun update(number: MyNumber)

    @Delete
    suspend fun delete(number: MyNumber)

    @Query("SELECT * FROM my_number WHERE lotteryType = :type")
    suspend fun getMyNumbersOnce(type: String): List<MyNumber>
}
