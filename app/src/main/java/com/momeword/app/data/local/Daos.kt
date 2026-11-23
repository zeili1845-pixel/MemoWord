package com.momeword.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordbookDao {
    @Query("SELECT * FROM wordbooks ORDER BY isSelected DESC, id ASC")
    fun observeAll(): Flow<List<WordbookEntity>>

    @Query("SELECT * FROM wordbooks ORDER BY isSelected DESC, id ASC")
    suspend fun getAll(): List<WordbookEntity>

    @Query("SELECT * FROM wordbooks WHERE sourceType = 'NOTEBOOK' LIMIT 1")
    suspend fun getNotebook(): WordbookEntity?

    @Query("SELECT * FROM wordbooks WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelected(): WordbookEntity?

    @Query("SELECT COUNT(*) FROM wordbooks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wordbook: WordbookEntity): Long

    @Query("UPDATE wordbooks SET isSelected = CASE WHEN id = :wordbookId THEN 1 ELSE 0 END")
    suspend fun selectWordbook(wordbookId: Long)

    @Query("DELETE FROM wordbooks WHERE id = :wordbookId")
    suspend fun deleteById(wordbookId: Long)

    @Query("DELETE FROM wordbooks")
    suspend fun deleteAll()
}

@Dao
interface WordDao {
    @Query("SELECT * FROM words WHERE wordbookId = :wordbookId ORDER BY id ASC")
    fun observeByWordbook(wordbookId: Long): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE wordbookId = :wordbookId ORDER BY id ASC")
    suspend fun getByWordbook(wordbookId: Long): List<WordEntity>

    @Query("SELECT * FROM words ORDER BY id ASC")
    suspend fun getAll(): List<WordEntity>

    @Query("SELECT * FROM words ORDER BY id ASC")
    fun observeAll(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(word: WordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(words: List<WordEntity>): List<Long>

    @Query("UPDATE words SET isStarred = :starred WHERE id = :wordId")
    suspend fun setStarred(wordId: Long, starred: Boolean)

    @Query("SELECT * FROM words WHERE LOWER(word) = LOWER(:query) LIMIT 1")
    suspend fun findExactWord(query: String): WordEntity?

    @Query("SELECT * FROM words WHERE wordbookId = :wordbookId AND LOWER(word) = LOWER(:query) LIMIT 1")
    suspend fun findExactInBook(wordbookId: Long, query: String): WordEntity?

    @Query("SELECT * FROM words WHERE LOWER(word) LIKE LOWER(:prefix || '%') ORDER BY LENGTH(word) ASC LIMIT 20")
    suspend fun searchByPrefix(prefix: String): List<WordEntity>

    @Query("UPDATE words SET phoneticUk = :phoneticUk, phoneticUs = :phoneticUs, meaningEn = :meaningEn, sensesJson = :sensesJson, wordFormsJson = :wordFormsJson, exampleEn = :exampleEn, exampleZh = :exampleZh, extraExamplesJson = :extraExamplesJson, rootSummary = :rootSummary WHERE id = :wordId")
    suspend fun updateFullHydratedDetails(
        wordId: Long,
        phoneticUk: String,
        phoneticUs: String,
        meaningEn: String,
        sensesJson: String,
        wordFormsJson: String,
        exampleEn: String,
        exampleZh: String,
        extraExamplesJson: String,
        rootSummary: String
    )

    @Query("UPDATE words SET meaningEn = :meaningEn, sensesJson = :sensesJson, wordFormsJson = :wordFormsJson, exampleEn = :exampleEn, exampleZh = :exampleZh, extraExamplesJson = :extraExamplesJson WHERE id = :wordId")
    suspend fun updateRichDetails(
        wordId: Long,
        meaningEn: String,
        sensesJson: String,
        wordFormsJson: String,
        exampleEn: String,
        exampleZh: String,
        extraExamplesJson: String
    )

    @Query("UPDATE words SET exampleEn = :exampleEn, exampleZh = :exampleZh, extraExamplesJson = :extraExamplesJson WHERE id = :wordId")
    suspend fun updateExamples(wordId: Long, exampleEn: String, exampleZh: String, extraExamplesJson: String)
}

@Dao
interface PhraseDao {
    @Query("SELECT * FROM phrases WHERE wordId = :wordId ORDER BY id ASC")
    suspend fun getByWordId(wordId: Long): List<PhraseEntity>

    @Query("SELECT * FROM phrases ORDER BY id ASC")
    suspend fun getAll(): List<PhraseEntity>

    @Query("SELECT * FROM phrases ORDER BY id ASC")
    fun observeAll(): Flow<List<PhraseEntity>>

    @Query("SELECT * FROM phrases WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PhraseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(phrase: PhraseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(phrases: List<PhraseEntity>): List<Long>
}

@Dao
interface IdiomDao {
    @Query("SELECT * FROM idioms WHERE wordId = :wordId ORDER BY id ASC")
    suspend fun getByWordId(wordId: Long): List<IdiomEntity>

    @Query("SELECT * FROM idioms ORDER BY id ASC")
    suspend fun getAll(): List<IdiomEntity>

    @Query("SELECT * FROM idioms ORDER BY id ASC")
    fun observeAll(): Flow<List<IdiomEntity>>

    @Query("SELECT * FROM idioms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): IdiomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(idiom: IdiomEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(idioms: List<IdiomEntity>): List<Long>

    @Query("UPDATE idioms SET originCached = :origin, originUpdatedAt = :updatedAt WHERE id = :idiomId")
    suspend fun updateOriginCache(idiomId: Long, origin: String, updatedAt: Long)
}

@Dao
interface AiCacheDao {
    @Query("SELECT * FROM ai_association_cache WHERE wordKey = :wordKey LIMIT 1")
    suspend fun getByWord(wordKey: String): AiAssociationCacheEntity?

    @Query("SELECT * FROM ai_association_cache")
    suspend fun getAll(): List<AiAssociationCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AiAssociationCacheEntity)

    @Query("DELETE FROM ai_association_cache WHERE wordKey = :wordKey")
    suspend fun deleteByWord(wordKey: String)

    @Query("DELETE FROM ai_association_cache")
    suspend fun deleteAll()
}

@Dao
interface MemoryStateDao {
    @Query("SELECT * FROM memory_states")
    fun observeAll(): Flow<List<MemoryStateEntity>>

    @Query("SELECT * FROM memory_states")
    suspend fun getAll(): List<MemoryStateEntity>

    @Query("SELECT * FROM memory_states WHERE itemType = :itemType AND itemId = :itemId LIMIT 1")
    suspend fun get(itemType: String, itemId: Long): MemoryStateEntity?

    @Query("SELECT * FROM memory_states WHERE reviewMode = 'CUSTOM_SCHEDULE' AND customReviewAt IS NOT NULL")
    suspend fun getAllCustomScheduled(): List<MemoryStateEntity>

    @Query("SELECT * FROM memory_states WHERE reviewMode = 'CUSTOM_SCHEDULE' AND customReviewAt IS NOT NULL AND customReviewAt <= :nowMillis")
    suspend fun getExpiredCustomSchedules(nowMillis: Long): List<MemoryStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: MemoryStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(states: List<MemoryStateEntity>)

    @Update
    suspend fun update(state: MemoryStateEntity)

    @Query("DELETE FROM memory_states")
    suspend fun deleteAll()
}

@Dao
interface StudyLogDao {
    @Query("SELECT * FROM study_logs ORDER BY reviewedAt DESC")
    fun observeAll(): Flow<List<StudyLogEntity>>

    @Query("SELECT * FROM study_logs ORDER BY reviewedAt DESC")
    suspend fun getAll(): List<StudyLogEntity>

    @Query("SELECT * FROM study_logs WHERE dateKey = :dateKey ORDER BY reviewedAt DESC")
    suspend fun getByDate(dateKey: String): List<StudyLogEntity>

    @Query("SELECT * FROM study_logs WHERE dateKey = :dateKey ORDER BY reviewedAt DESC")
    fun observeByDate(dateKey: String): Flow<List<StudyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: StudyLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<StudyLogEntity>)

    @Query("DELETE FROM study_logs")
    suspend fun deleteAll()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 20): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}
