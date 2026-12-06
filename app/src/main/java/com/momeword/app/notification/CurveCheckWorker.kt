package com.momeword.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.SettingsRepository
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyItemType
import kotlin.math.roundToInt

class CurveCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).getCurrentSettings()
        if (ReviewNotificationHelper.isInDndWindow(
                settings.dndEnabled,
                settings.dndStartHour,
                settings.dndEndHour
            )
        ) {
            return Result.success()
        }

        val db = MomeWordDatabase.getInstance(applicationContext)
        val now = System.currentTimeMillis()
        val states = db.memoryStateDao().getAll()
        val threshold = settings.retentionThreshold.toDouble()

        val dueTitles = mutableListOf<String>()
        var dueCount = 0

        for (st in states) {
            val type = StudyItemType.fromKey(st.itemType)
            if (type == StudyItemType.PHRASE && !settings.includePhrasesInReview) continue
            if (type == StudyItemType.IDIOM && !settings.includeIdiomsInReview) continue

            if (st.reviewMode == ReviewMode.SYSTEM_CURVE.key && st.lastReviewedAt != null) {
                val r = RetentionEngine.calculateRetention(
                    st.stabilityDays,
                    st.lastReviewedAt,
                    now,
                    settings.memoryProfile
                )
                if (r < threshold) {
                    dueCount++
                    if (dueTitles.size < 4) {
                        val title = when (type) {
                            StudyItemType.WORD -> db.wordDao().getById(st.itemId)?.word
                            StudyItemType.PHRASE -> db.phraseDao().getById(st.itemId)?.phrase
                            StudyItemType.IDIOM -> db.idiomDao().getById(st.itemId)?.idiom
                        }
                        if (!title.isNullOrBlank()) dueTitles += title
                    }
                }
            } else if (st.reviewMode == ReviewMode.CUSTOM_SCHEDULE.key &&
                st.customReviewAt != null &&
                st.customReviewAt <= now &&
                !st.customNotified
            ) {
                db.memoryStateDao().upsert(st.copy(customNotified = true, pendingPostExpiryChoice = true))
                val (title, meaning) = when (type) {
                    StudyItemType.WORD -> db.wordDao().getById(st.itemId)?.let { it.word to it.meaningZh }
                    StudyItemType.PHRASE -> db.phraseDao().getById(st.itemId)?.let { it.phrase to it.meaningZh }
                    StudyItemType.IDIOM -> db.idiomDao().getById(st.itemId)?.let { it.idiom to it.meaningZh }
                } ?: continue
                ReviewNotificationHelper.showCustomItemNotification(
                    applicationContext, type, st.itemId, title, meaning
                )
            }
        }

        if (dueCount > 0) {
            ReviewNotificationHelper.showCurveDigestNotification(
                context = applicationContext,
                dueCount = dueCount,
                thresholdPercent = (threshold * 100).roundToInt(),
                sampleTitles = dueTitles
            )
        }

        return Result.success()
    }
}
