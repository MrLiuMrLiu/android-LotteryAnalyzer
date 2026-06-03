package com.lottery.analyzer.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 预测记录实体
 */
@Entity(tableName = "prediction")
data class Prediction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lotteryType: String,            // 彩票类型
    val targetIssueNo: String,          // 目标期号（预测哪期）
    val predictedRedBalls: String,      // 预测红球 JSON 数组
    val predictedBlueBall: String,      // 预测蓝球
    val algorithm: String,              // 所用算法名
    val confidence: Float = 0f,        // 置信度 0-100
    val createdAt: String,              // 生成时间
    val actualRedBalls: String = "",    // 实际开奖红球（开奖后回填）
    val actualBlueBall: String = "",    // 实际开奖蓝球
    val hitCount: Int = -1              // 命中号码数 -1 表示未开奖
)
