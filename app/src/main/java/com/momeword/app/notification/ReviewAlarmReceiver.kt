package com.momeword.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.SettingsRepository
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyItemType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReviewAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val typeKey = intent.getStringExtra(ReviewNotificationHelper.EXTRA_ITEM_TYPE) ?: return
        val itemId = intent.getLongExtra(ReviewNotificationHelper.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) {
            pendingResult.finish()
            return
        }
        val titleExtra = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val meaningExtra = intent.getStringExtra(EXTRA_MEANING).orEmpty()
        val itemType = StudyItemType.fromKey(typeKey)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = MomeWordDatabase.getInstance(context)
                val settings = SettingsRepository(context).getCurrentSettings()
                val state = db.memoryStateDao().get(itemType.key, itemId)
                if (state != null && state.reviewMode == ReviewMode.CUSTOM_SCHEDULE.key) {
                    db.memoryStateDao().upsert(
                        state.copy(
                            customNotified = true,
                            pendingPostExpiryChoice = true
                        )
                    )
                    if (!ReviewNotificationHelper.isInDndWindow(
                            settings.dndEnabled,
                            settings.dndStartHour,
                            settings.dndEndHour
                        )
                    ) {
                        val title = titleExtra.ifBlank { resolveTitle(db, itemType, itemId) }
                        val meaning = meaningExtra.ifBlank { resolveMeaning(db, itemType, itemId) }
                        ReviewNotificationHelper.showCustomItemNotification(
                            context = context,
                            itemType = itemType,
                            itemId = itemId,
                            title = title,
                            meaningZh = meaning
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun resolveTitle(db: MomeWordDatabase, type: StudyItemType, id: Long): String =
        when (type) {
            StudyItemType.WORD -> db.wordDao().getById(id)?.word ?: "词汇 #$id"
            StudyItemType.PHRASE -> db.phraseDao().getById(id)?.phrase ?: "词组 #$id"
            StudyItemType.IDIOM -> db.idiomDao().getById(id)?.idiom ?: "俗语 #$id"
        }

    private suspend fun resolveMeaning(db: MomeWordDatabase, type: StudyItemType, id: Long): String =
        when (type) {
            StudyItemType.WORD -> db.wordDao().getById(id)?.meaningZh ?: ""
            StudyItemType.PHRASE -> db.phraseDao().getById(id)?.meaningZh ?: ""
            StudyItemType.IDIOM -> db.idiomDao().getById(id)?.meaningZh ?: ""
        }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MEANING = "extra_meaning"
    }
}
