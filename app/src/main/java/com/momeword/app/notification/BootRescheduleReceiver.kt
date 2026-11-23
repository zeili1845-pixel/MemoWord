package com.momeword.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.domain.model.StudyItemType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = MomeWordDatabase.getInstance(context)
                val scheduler = ReviewAlarmScheduler(context)
                scheduler.ensurePeriodicCurveCheck()

                val now = System.currentTimeMillis()
                val customStates = db.memoryStateDao().getAllCustomScheduled()
                for (st in customStates) {
                    val trigger = st.customReviewAt ?: continue
                    val type = StudyItemType.fromKey(st.itemType)
                    if (trigger > now) {
                        val (title, meaning) = when (type) {
                            StudyItemType.WORD -> db.wordDao().getById(st.itemId)?.let { it.word to it.meaningZh }
                            StudyItemType.PHRASE -> db.phraseDao().getById(st.itemId)?.let { it.phrase to it.meaningZh }
                            StudyItemType.IDIOM -> db.idiomDao().getById(st.itemId)?.let { it.idiom to it.meaningZh }
                        } ?: continue
                        scheduler.scheduleCustomReviewAlarm(type, st.itemId, trigger, title, meaning)
                    } else if (!st.pendingPostExpiryChoice) {
                        db.memoryStateDao().upsert(st.copy(pendingPostExpiryChoice = true))
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
