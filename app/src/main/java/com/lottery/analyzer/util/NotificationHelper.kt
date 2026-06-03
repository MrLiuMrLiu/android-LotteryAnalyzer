package com.lottery.analyzer.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.lottery.analyzer.LotteryApp
import com.lottery.analyzer.ui.MainActivity

object NotificationHelper {

    fun sendDrawNotification(
        context: Context,
        issueNo: String,
        redBalls: String,
        blueBall: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, LotteryApp.CHANNEL_DRAW_RESULT)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("双色球第 $issueNo 期开奖")
            .setContentText("红球：$redBalls  蓝球：$blueBall")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("红球：$redBalls\n蓝球：$blueBall\n点击查看详情和预测")
            )
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(LotteryApp.NOTIFICATION_ID_DRAW, notification)
    }
}
