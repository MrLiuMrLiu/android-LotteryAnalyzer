package com.lottery.analyzer.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 开奖历史记录实体
 * 支持双色球、大乐透、排列三/五等多彩种
 */
@Entity(
    tableName = "lottery_result",
    indices = [Index(value = ["issueNo", "lotteryType"], unique = true)]
)
data class LotteryResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issueNo: String,          // 期号 e.g. "2024001"
    val lotteryType: String,      // 彩票类型 e.g. "双色球"
    val redBalls: String,         // 红球/前区号码，逗号分隔 e.g. "01,07,12,19,25,33"
    val blueBall: String,         // 蓝球/后区号码 e.g. "16" 或 "03,09"（大乐透）
    val drawDate: String,         // 开奖日期 "2024-01-01"
    val prizePool: Double = 0.0,  // 奖池金额（元）
    val salesAmount: Double = 0.0,// 销售总额
    val firstPrizeCount: Int = 0, // 一等奖注数
    val firstPrizeAmount: Double = 0.0 // 一等奖单注金额
)
