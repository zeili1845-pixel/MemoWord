package com.momeword.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wordbooks")
data class WordbookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val englishTitle: String,
    val description: String,
    val category: String,
    val sourceType: String,
    val isSelected: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "words",
    foreignKeys = [
        ForeignKey(
            entity = WordbookEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordbookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("wordbookId"), Index("word")]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordbookId: Long,
    val word: String,
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val partOfSpeech: String = "",
    val meaningZh: String,
    val meaningEn: String = "",
    val sensesJson: String = "[]",
    val wordFormsJson: String = "[]",
    val exampleEn: String = "",
    val exampleZh: String = "",
    val extraExamplesJson: String = "[]",
    val rootSummary: String = "",
    val isStarred: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "phrases",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("wordId")]
)
data class PhraseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val phrase: String,
    val meaningZh: String,
    val examplesJson: String = "[]",
    val aiGenerated: Boolean = false
)

@Entity(
    tableName = "idioms",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("wordId")]
)
data class IdiomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val idiom: String,
    val meaningZh: String,
    val examplesJson: String = "[]",
    val originCached: String? = null,
    val originUpdatedAt: Long? = null,
    val aiGenerated: Boolean = false
)

@Entity(tableName = "ai_association_cache")
data class AiAssociationCacheEntity(
    @PrimaryKey val wordKey: String,
    val payloadJson: String,
    val modelUsed: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memory_states",
    primaryKeys = ["itemType", "itemId"],
    indices = [Index("reviewMode"), Index("customReviewAt"), Index("inLearningPlan")]
)
data class MemoryStateEntity(
    val itemType: String,
    val itemId: Long,
    val inLearningPlan: Boolean = true,
    val reviewMode: String = "SYSTEM_CURVE",
    val stabilityDays: Double = 0.0,
    val difficulty: Double = 5.0,
    val lastReviewedAt: Long? = null,
    val reviewCount: Int = 0,
    val lapseCount: Int = 0,
    val streak: Int = 0,
    val customReviewAt: Long? = null,
    val customLabel: String? = null,
    val customNotified: Boolean = false,
    val pendingPostExpiryChoice: Boolean = false
)

@Entity(
    tableName = "study_logs",
    indices = [Index("dateKey"), Index("reviewedAt")]
)
data class StudyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val itemType: String,
    val itemId: Long,
    val rating: String,
    val mode: String,
    val retentionBefore: Double,
    val reviewedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index("createdAt")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" | "assistant"
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)
