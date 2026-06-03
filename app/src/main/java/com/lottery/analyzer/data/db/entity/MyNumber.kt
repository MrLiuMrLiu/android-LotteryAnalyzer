package com.lottery.analyzer.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 我的自选号码
 */
@Entity(tableName = "my_number")
data class MyNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lotteryType: String,       // 彩票类型
    val redBalls: String,          // 自选红球，逗号分隔
    val blueBall: String,          // 自选蓝球
    val remark: String = "",       // 备注名称
    val createdAt: String,         // 创建时间
    val checkedIssueNo: String = "", // 最后对奖期号
    val hitCount: Int = -1         // 命中数 -1 表示未对奖
)
