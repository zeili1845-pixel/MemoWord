package com.momeword.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.momeword.app.domain.model.StudyItemType
import java.util.concurrent.TimeUnit

class ReviewAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleCustomReviewAlarm(
        itemType: StudyItemType,
        itemId: Long,
        triggerAtMillis: Long,
        title: String,
        meaningZh: String
    ) {
        val intent = Intent(context, ReviewAlarmReceiver::class.java).apply {
            putExtra(ReviewNotificationHelper.EXTRA_ITEM_TYPE, itemType.key)
            putExtra(ReviewNotificationHelper.EXTRA_ITEM_ID, itemId)
            putExtra(ReviewAlarmReceiver.EXTRA_TITLE, title)
            putExtra(ReviewAlarmReceiver.EXTRA_MEANING, meaningZh)
        }

        val reqCode = ReviewNotificationHelper.notificationIdFor(itemType, itemId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)

        runCatching {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            }
        }
    }

    fun cancelCustomReviewAlarm(itemType: StudyItemType, itemId: Long) {
        val intent = Intent(context, ReviewAlarmReceiver::class.java)
        val reqCode = ReviewNotificationHelper.notificationIdFor(itemType, itemId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun ensurePeriodicCurveCheck() {
        val request = PeriodicWorkRequestBuilder<CurveCheckWorker>(2, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_CURVE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        private const val UNIQUE_CURVE_WORK = "momeword_retention_curve_check"
    }
}
