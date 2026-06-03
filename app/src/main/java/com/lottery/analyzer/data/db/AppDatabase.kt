package com.lottery.analyzer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.lottery.analyzer.data.db.dao.*
import com.lottery.analyzer.data.db.entity.*

@Database(
    entities = [
        LotteryResult::class,
        NumberStats::class,
        Prediction::class,
        MyNumber::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun lotteryResultDao(): LotteryResultDao
    abstract fun numberStatsDao(): NumberStatsDao
    abstract fun predictionDao(): PredictionDao
    abstract fun myNumberDao(): MyNumberDao

    companion object {
        private const val DB_NAME = "lottery_analyzer.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
