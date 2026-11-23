package com.momeword.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.momeword.app.MainActivity
import com.momeword.app.R
import com.momeword.app.domain.model.StudyItemType
import java.util.Calendar

object ReviewNotificationHelper {

    const val CHANNEL_CUSTOM_EXACT = "momeword_custom_exact"
    const val CHANNEL_CURVE_DIGEST = "momeword_curve_digest"

    const val EXTRA_DEEP_LINK_ACTION = "extra_deep_link_action"
    const val EXTRA_ITEM_TYPE = "extra_item_type"
    const val EXTRA_ITEM_ID = "extra_item_id"

    const val ACTION_OPEN_CUSTOM_ITEM = "open_custom_item"
    const val ACTION_OPEN_CURVE_REVIEW = "open_curve_review"

    private const val CURVE_DIGEST_NOTIFICATION_ID = 90001

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val customChannel = NotificationChannel(
            CHANNEL_CUSTOM_EXACT,
            "自定义复习定向提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "在你为特定单词、词组或俗语设定的自由复习时间准时送达"
            enableVibration(true)
        }

        val curveChannel = NotificationChannel(
            CHANNEL_CURVE_DIGEST,
            "记忆曲线低阈值汇总提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "当词条记忆留存率低于设定阈值时，智能汇总推送以避免打扰"
        }

        manager.createNotificationChannel(customChannel)
        manager.createNotificationChannel(curveChannel)
    }

    fun isInDndWindow(enabled: Boolean, startHour: Int, endHour: Int): Boolean {
        if (!enabled) return false
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (startHour <= endHour) {
            hour in startHour until endHour
        } else {
            hour >= startHour || hour < endHour
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showCustomItemNotification(
        context: Context,
        itemType: StudyItemType,
        itemId: Long,
        title: String,
        meaningZh: String
    ) {
        if (!canPostNotifications(context)) return
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_ACTION, ACTION_OPEN_CUSTOM_ITEM)
            putExtra(EXTRA_ITEM_TYPE, itemType.key)
            putExtra(EXTRA_ITEM_ID, itemId)
        }

        val reqCode = notificationIdFor(itemType, itemId)
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CUSTOM_EXACT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("自由复习已到期 · $title")
            .setContentText("【${itemType.labelZh}】$meaningZh — 点击立即回忆并决定下一轮复习计划")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("【${itemType.labelZh}】$title · $meaningZh\n设定的自由复习时间已到，点击直达卡片完成回忆后可重新规划复习节奏。")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(reqCode, notification)
        }
    }

    fun showCurveDigestNotification(
        context: Context,
        dueCount: Int,
        thresholdPercent: Int,
        sampleTitles: List<String>
    ) {
        if (dueCount <= 0 || !canPostNotifications(context)) return
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_ACTION, ACTION_OPEN_CURVE_REVIEW)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            CURVE_DIGEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val preview = sampleTitles.take(3).joinToString(" · ")
        val body = if (preview.isNotBlank()) {
            "$preview 等 $dueCount 个词条记忆留存已低于 ${thresholdPercent}%，趁遗忘前快速巩固。"
        } else {
            "共有 $dueCount 个词条记忆留存低于 ${thresholdPercent}%，点击开始高效复习。"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CURVE_DIGEST)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("记忆曲线提醒 · $dueCount 项待复习")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(CURVE_DIGEST_NOTIFICATION_ID, notification)
        }
    }

    fun notificationIdFor(itemType: StudyItemType, itemId: Long): Int {
        val typeOffset = when (itemType) {
            StudyItemType.WORD -> 10_000
            StudyItemType.PHRASE -> 40_000
            StudyItemType.IDIOM -> 70_000
        }
        return typeOffset + (itemId.toInt() and 0x7FFF)
    }
}
