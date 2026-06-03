package com.lottery.analyzer.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 号码统计实体（冷热频率、遗漏期数）
 */
@Entity(
    tableName = "number_stats",
    indices = [Index(value = ["lotteryType", "ballNumber", "ballType"], unique = true)]
)
data class NumberStats(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lotteryType: String,      // 彩票类型
    val ballNumber: Int,          // 号码值
    val ballType: String,         // "red" / "blue"
    val appearCount: Int = 0,     // 近 N 期出现次数（热号判断）
    val totalAppearCount: Int = 0,// 历史总出现次数
    val missCount: Int = 0,       // 当前遗漏期数（距上次出现多少期）
    val maxMissCount: Int = 0,    // 历史最大遗漏
    val lastAppearIssue: String = "" // 最近一次出现期号
)
