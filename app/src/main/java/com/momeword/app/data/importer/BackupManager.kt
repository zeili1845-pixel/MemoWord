package com.momeword.app.data.importer

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.momeword.app.data.local.AiAssociationCacheEntity
import com.momeword.app.data.local.IdiomEntity
import com.momeword.app.data.local.MemoryStateEntity
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.PhraseEntity
import com.momeword.app.data.local.SettingsRepository
import com.momeword.app.data.local.StudyLogEntity
import com.momeword.app.data.local.WordEntity
import com.momeword.app.data.local.WordbookEntity
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.domain.model.UserMemoryProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupSettings(
    val dailyGoal: Int = 20,
    val retentionThreshold: Float = 0.75f,
    val includePhrasesInReview: Boolean = true,
    val includeIdiomsInReview: Boolean = true,
    val themePreference: String = "SYSTEM",
    val accentPreference: String = "US",
    val autoPronounce: Boolean = true,
    val dndEnabled: Boolean = true,
    val dndStartHour: Int = 23,
    val dndEndHour: Int = 7,
    val memoryProfile: UserMemoryProfile = UserMemoryProfile.DEFAULT
)

@Serializable
data class BackupWordbook(
    val id: Long,
    val name: String,
    val englishTitle: String,
    val description: String,
    val category: String,
    val sourceType: String,
    val isSelected: Boolean,
    val createdAt: Long
)

@Serializable
data class BackupWord(
    val id: Long,
    val wordbookId: Long,
    val word: String,
    val phoneticUk: String,
    val phoneticUs: String,
    val partOfSpeech: String,
    val meaningZh: String,
    val meaningEn: String,
    val sensesJson: String = "[]",
    val wordFormsJson: String = "[]",
    val exampleEn: String,
    val exampleZh: String,
    val extraExamplesJson: String,
    val rootSummary: String,
    val isStarred: Boolean,
    val createdAt: Long
)

@Serializable
data class BackupPhrase(
    val id: Long,
    val wordId: Long,
    val phrase: String,
    val meaningZh: String,
    val examplesJson: String,
    val aiGenerated: Boolean
)

@Serializable
data class BackupIdiom(
    val id: Long,
    val wordId: Long,
    val idiom: String,
    val meaningZh: String,
    val examplesJson: String,
    val originCached: String?,
    val originUpdatedAt: Long?,
    val aiGenerated: Boolean
)

@Serializable
data class BackupAiCache(
    val wordKey: String,
    val payloadJson: String,
    val modelUsed: String,
    val updatedAt: Long
)

@Serializable
data class BackupMemoryState(
    val itemType: String,
    val itemId: Long,
    val inLearningPlan: Boolean,
    val reviewMode: String,
    val stabilityDays: Double,
    val difficulty: Double,
    val lastReviewedAt: Long?,
    val reviewCount: Int,
    val lapseCount: Int,
    val streak: Int,
    val customReviewAt: Long?,
    val customLabel: String?,
    val customNotified: Boolean,
    val pendingPostExpiryChoice: Boolean
)

@Serializable
data class BackupStudyLog(
    val dateKey: String,
    val itemType: String,
    val itemId: Long,
    val rating: String,
    val mode: String,
    val retentionBefore: Double,
    val reviewedAt: Long
)

@Serializable
data class MomeWordBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val note: String = "MomeWord 本地完整备份（为保护隐私，不含 AI API Key）",
    val settings: BackupSettings,
    val wordbooks: List<BackupWordbook>,
    val words: List<BackupWord>,
    val phrases: List<BackupPhrase>,
    val idioms: List<BackupIdiom>,
    val aiCaches: List<BackupAiCache>,
    val memoryStates: List<BackupMemoryState>,
    val studyLogs: List<BackupStudyLog>
)

class BackupManager(
    private val context: Context,
    private val db: MomeWordDatabase,
    private val settingsRepo: SettingsRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val s = settingsRepo.getCurrentSettings()
            val payload = MomeWordBackupPayload(
                settings = BackupSettings(
                    dailyGoal = s.dailyGoal,
                    retentionThreshold = s.retentionThreshold,
                    includePhrasesInReview = s.includePhrasesInReview,
                    includeIdiomsInReview = s.includeIdiomsInReview,
                    themePreference = s.themePreference.key,
                    accentPreference = s.accentPreference.key,
                    autoPronounce = s.autoPronounce,
                    dndEnabled = s.dndEnabled,
                    dndStartHour = s.dndStartHour,
                    dndEndHour = s.dndEndHour,
                    memoryProfile = s.memoryProfile
                ),
                wordbooks = db.wordbookDao().getAll().map {
                    BackupWordbook(it.id, it.name, it.englishTitle, it.description, it.category, it.sourceType, it.isSelected, it.createdAt)
                },
                words = db.wordDao().getAll().map {
                    BackupWord(
                        it.id, it.wordbookId, it.word, it.phoneticUk, it.phoneticUs, it.partOfSpeech,
                        it.meaningZh, it.meaningEn, it.sensesJson, it.wordFormsJson, it.exampleEn, it.exampleZh, it.extraExamplesJson,
                        it.rootSummary, it.isStarred, it.createdAt
                    )
                },
                phrases = db.phraseDao().getAll().map {
                    BackupPhrase(it.id, it.wordId, it.phrase, it.meaningZh, it.examplesJson, it.aiGenerated)
                },
                idioms = db.idiomDao().getAll().map {
                    BackupIdiom(it.id, it.wordId, it.idiom, it.meaningZh, it.examplesJson, it.originCached, it.originUpdatedAt, it.aiGenerated)
                },
                aiCaches = db.aiCacheDao().getAll().map {
                    BackupAiCache(it.wordKey, it.payloadJson, it.modelUsed, it.updatedAt)
                },
                memoryStates = db.memoryStateDao().getAll().map {
                    BackupMemoryState(
                        it.itemType, it.itemId, it.inLearningPlan, it.reviewMode, it.stabilityDays,
                        it.difficulty, it.lastReviewedAt, it.reviewCount, it.lapseCount, it.streak,
                        it.customReviewAt, it.customLabel, it.customNotified, it.pendingPostExpiryChoice
                    )
                },
                studyLogs = db.studyLogDao().getAll().map {
                    BackupStudyLog(it.dateKey, it.itemType, it.itemId, it.rating, it.mode, it.retentionBefore, it.reviewedAt)
                }
            )
            val serialized = json.encodeToString(payload)
            val os = context.contentResolver.openOutputStream(uri) ?: throw IllegalStateException("无法写入目标备份文件")
            os.use { it.write(serialized.toByteArray(Charsets.UTF_8)) }
            "已导出 ${payload.wordbooks.size} 本词书、${payload.words.size} 个词条与 ${payload.memoryStates.size} 条记忆记录（未含 API Key）"
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: throw IllegalStateException("无法读取备份文件")

            val payload = json.decodeFromString<MomeWordBackupPayload>(raw)
            db.withTransaction {
                db.studyLogDao().deleteAll()
                db.memoryStateDao().deleteAll()
                db.aiCacheDao().deleteAll()
                db.wordbookDao().deleteAll()

                payload.wordbooks.forEach {
                    db.wordbookDao().insert(
                        WordbookEntity(it.id, it.name, it.englishTitle, it.description, it.category, it.sourceType, it.isSelected, it.createdAt)
                    )
                }
                db.wordDao().insertAll(
                    payload.words.map {
                        WordEntity(
                            it.id, it.wordbookId, it.word, it.phoneticUk, it.phoneticUs, it.partOfSpeech,
                            it.meaningZh, it.meaningEn, it.sensesJson, it.wordFormsJson, it.exampleEn, it.exampleZh, it.extraExamplesJson,
                            it.rootSummary, it.isStarred, it.createdAt
                        )
                    }
                )
                db.phraseDao().insertAll(
                    payload.phrases.map {
                        PhraseEntity(it.id, it.wordId, it.phrase, it.meaningZh, it.examplesJson, it.aiGenerated)
                    }
                )
                db.idiomDao().insertAll(
                    payload.idioms.map {
                        IdiomEntity(it.id, it.wordId, it.idiom, it.meaningZh, it.examplesJson, it.originCached, it.originUpdatedAt, it.aiGenerated)
                    }
                )
                payload.aiCaches.forEach {
                    db.aiCacheDao().upsert(AiAssociationCacheEntity(it.wordKey, it.payloadJson, it.modelUsed, it.updatedAt))
                }
                db.memoryStateDao().upsertAll(
                    payload.memoryStates.map {
                        MemoryStateEntity(
                            it.itemType, it.itemId, it.inLearningPlan, it.reviewMode, it.stabilityDays,
                            it.difficulty, it.lastReviewedAt, it.reviewCount, it.lapseCount, it.streak,
                            it.customReviewAt, it.customLabel, it.customNotified, it.pendingPostExpiryChoice
                        )
                    }
                )
                db.studyLogDao().insertAll(
                    payload.studyLogs.map {
                        StudyLogEntity(0, it.dateKey, it.itemType, it.itemId, it.rating, it.mode, it.retentionBefore, it.reviewedAt)
                    }
                )
            }

            settingsRepo.updateDailyGoal(payload.settings.dailyGoal)
            settingsRepo.updateRetentionThreshold(payload.settings.retentionThreshold)
            settingsRepo.updateIncludePhrases(payload.settings.includePhrasesInReview)
            settingsRepo.updateIncludeIdioms(payload.settings.includeIdiomsInReview)
            settingsRepo.updateTheme(ThemePreference.fromKey(payload.settings.themePreference))
            settingsRepo.updateAccent(AccentPreference.fromKey(payload.settings.accentPreference))
            settingsRepo.updateAutoPronounce(payload.settings.autoPronounce)
            settingsRepo.updateDnd(payload.settings.dndEnabled, payload.settings.dndStartHour, payload.settings.dndEndHour)
            settingsRepo.updateMemoryProfile(payload.settings.memoryProfile)

            "已恢复 ${payload.wordbooks.size} 本词书、${payload.words.size} 个词条与全部学习记忆"
        }
    }
}
