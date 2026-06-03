package com.lottery.analyzer.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dtf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun now(): String = dtf.format(Date())
    fun today(): String = sdf.format(Date())
    fun formatDate(ts: Long): String = sdf.format(Date(ts))
}

object NumberUtils {

    /**
     * 格式化号码为两位字符串 "01" "12"
     */
    fun format(n: Int): String = String.format(Locale.getDefault(), "%02d", n)

    /**
     * 解析逗号分隔号码字符串 → 整数列表
     */
    fun parse(str: String): List<Int> =
        str.split(",").mapNotNull { it.trim().toIntOrNull() }

    /**
     * 整数列表 → 逗号分隔字符串
     */
    fun encode(nums: List<Int>): String = nums.joinToString(",")

    /**
     * 判断是热号（出现频率高于平均值）
     */
    fun isHot(appearCount: Int, totalPeriods: Int, ballsPerPeriod: Int): Boolean {
        val avgAppear = totalPeriods.toDouble() * ballsPerPeriod / 33
        return appearCount > avgAppear
    }

    /**
     * 对奖：计算命中数
     * @return Pair(红球命中数, 蓝球命中数)
     */
    fun checkHit(
        myRed: List<Int>, myBlue: List<Int>,
        winRed: List<Int>, winBlue: List<Int>
    ): Pair<Int, Int> {
        val redHit = myRed.count { it in winRed }
        val blueHit = myBlue.count { it in winBlue }
        return redHit to blueHit
    }

    /**
     * 双色球中奖判断
     * @return 中奖级别（1-6等），0表示未中
     */
    fun ssqPrizeLevel(redHit: Int, blueHit: Int): Int {
        return when {
            redHit == 6 && blueHit == 1 -> 1
            redHit == 6 && blueHit == 0 -> 2
            redHit == 5 && blueHit == 1 -> 3
            redHit == 5 && blueHit == 0 -> 4
            redHit == 4 && blueHit == 1 -> 4
            redHit == 4 && blueHit == 0 -> 5
            redHit == 3 && blueHit == 1 -> 5
            blueHit == 1 -> 6
            else -> 0
        }
    }

    /**
     * 获取中奖级别文本
     */
    fun prizeLevelText(level: Int): String = when (level) {
        1 -> "一等奖"
        2 -> "二等奖"
        3 -> "三等奖"
        4 -> "四等奖"
        5 -> "五等奖"
        6 -> "六等奖"
        else -> "未中奖"
    }
}
