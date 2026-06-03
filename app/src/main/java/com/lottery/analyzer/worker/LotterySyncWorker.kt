package com.lottery.analyzer.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lottery.analyzer.data.repository.LotteryRepository
import com.lottery.analyzer.util.NotificationHelper

class LotterySyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.i(TAG, "LotterySyncWorker started")
        return try {
            val repo = LotteryRepository.getInstance(applicationContext)
            val ssqResult = repo.syncSsqResults()
            val dltResult = repo.syncDltResults()

            if (ssqResult.isSuccess || dltResult.isSuccess) {
                // 同步成功后发送通知
                val latest = repo.getLatestResult(LotteryRepository.TYPE_SSQ)
                if (latest != null) {
                    NotificationHelper.sendDrawNotification(
                        context = applicationContext,
                        issueNo = latest.issueNo,
                        redBalls = latest.redBalls,
                        blueBall = latest.blueBall
                    )
                }
                Log.i(TAG, "Sync success: ssq=${ssqResult.getOrDefault(0)} dlt=${dltResult.getOrDefault(0)}")
                Result.success()
            } else {
                Log.w(TAG, "Sync failed, retrying")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "doWork exception: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "LotterySyncWorker"
    }
}
