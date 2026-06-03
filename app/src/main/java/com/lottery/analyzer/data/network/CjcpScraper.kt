package com.lottery.analyzer.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/**
 * 彩经网（cjcp.cn）开奖数据爬虫
 *
 * 页面结构（div 模拟表格，非 <table> 标签）：
 * ```
 * <div class="table-line line-40px">
 *     <div class="qs">双色球第2026061期开奖结果</div>
 *     <div class="date">2026-05-31(日)</div>
 *     <div class="result">
 *         <div class="num-wrap">
 *             <div class="num-ball red-ball">01</div>
 *             <div class="num-ball red-ball">04</div>
 *             ...
 *             <div class="num-ball blue-ball">07</div>
 *         </div>
 *     </div>
 *     <div class="money color-red">429,422,172</div>
 * </div>
 * ```
 *
 * 数据源 URL:
 * - 双色球：https://www.cjcp.cn/ssqkaijiang/
 * - 大乐透：https://www.cjcp.cn/dltkaijiang/
 * - 分页：https://www.cjcp.cn/ssqkaijiang/2.html
 */
object CjcpScraper {

    private const val TAG = "CjcpScraper"
    private const val BASE_URL = "https://www.cjcp.cn"

    data class DrawItem(
        val issueNo: String,
        val drawDate: String,
        val redBalls: List<String>,
        val blueBalls: List<String>
    )

    /**
     * 抓取双色球开奖数据（默认抓取前 5 页，约 150 条）
     */
    suspend fun fetchSsq(pages: Int = 5): List<DrawItem> = withContext(Dispatchers.IO) {
        val allItems = mutableListOf<DrawItem>()
        for (page in 1..pages) {
            try {
                val url = if (page == 1) "$BASE_URL/ssqkaijiang/"
                else "$BASE_URL/ssqkaijiang/$page.html"
                val doc = fetchDoc(url)
                val items = parseDrawPage(doc, "ssq")
                allItems.addAll(items)
                Log.i(TAG, "fetchSsq page $page: ${items.size} records")
                if (items.isEmpty() && page > 1) break // 空页停止
                if (page < pages) delay(500) // 页面间隔防反爬
            } catch (e: Exception) {
                Log.w(TAG, "fetchSsq page $page failed: ${e.message}")
                if (page == 1) throw e // 首页失败则整体失败
            }
        }
        Log.i(TAG, "fetchSsq total: ${allItems.size} records, latest=${allItems.firstOrNull()?.issueNo}")
        allItems
    }

    /**
     * 抓取大乐透开奖数据（默认抓取前 5 页，约 150 条）
     */
    suspend fun fetchDlt(pages: Int = 5): List<DrawItem> = withContext(Dispatchers.IO) {
        val allItems = mutableListOf<DrawItem>()
        for (page in 1..pages) {
            try {
                val url = if (page == 1) "$BASE_URL/dltkaijiang/"
                else "$BASE_URL/dltkaijiang/$page.html"
                val doc = fetchDoc(url)
                val items = parseDrawPage(doc, "dlt")
                allItems.addAll(items)
                Log.i(TAG, "fetchDlt page $page: ${items.size} records")
                if (items.isEmpty() && page > 1) break
                if (page < pages) delay(500)
            } catch (e: Exception) {
                Log.w(TAG, "fetchDlt page $page failed: ${e.message}")
                if (page == 1) throw e
            }
        }
        Log.i(TAG, "fetchDlt total: ${allItems.size} records, latest=${allItems.firstOrNull()?.issueNo}")
        allItems
    }

    /**
     * 解析开奖页面（div.table-line 结构）
     */
    private fun parseDrawPage(doc: Document, type: String): List<DrawItem> {
        val items = mutableListOf<DrawItem>()

        // 查找所有数据行
        val lines = doc.select(".table-line")
        if (lines.isEmpty()) {
            Log.w(TAG, "parseDrawPage($type): no .table-line found")
            return items
        }

        for (line in lines) {
            try {
                // 期号（.qs）
                val qsEl = line.selectFirst(".qs") ?: continue
                val issueText = qsEl.text().trim()
                val issueNo = issueText.replace(Regex("[^0-9]"), "")
                if (issueNo.length < 7) continue

                // 日期（.date）
                val dateEl = line.selectFirst(".date")
                val dateText = dateEl?.text()?.trim() ?: ""
                val drawDate = dateText.replace(Regex("\\([^)]*\\)"), "").trim()

                // 号码球（.num-ball）
                val redBalls = line.select(".num-ball.red-ball")
                    .map { it.text().trim() }
                    .filter { it.length == 2 }

                val blueBalls = line.select(".num-ball.blue-ball")
                    .map { it.text().trim() }
                    .filter { it.length == 2 }

                if (redBalls.isNotEmpty()) {
                    items.add(DrawItem(issueNo, drawDate, redBalls, blueBalls))
                }
            } catch (e: Exception) {
                Log.w(TAG, "parseDrawPage row failed: ${e.message}")
            }
        }

        return items
    }

    /**
     * 获取 HTML Document（带重试）
     */
    private suspend fun fetchDoc(url: String): Document = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        repeat(3) { attempt ->
            try {
                return@withContext Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Referer", "https://www.cjcp.cn/")
                    .timeout(15_000)
                    .get()
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "fetchDoc attempt $attempt failed: ${e.message}")
                if (attempt < 2) {
                    delay(1000L * (attempt + 1))
                }
            }
        }
        throw lastError ?: RuntimeException("Failed to fetch $url")
    }
}
