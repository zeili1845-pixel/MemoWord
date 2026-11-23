package com.momeword.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.momeword.app.data.importer.ImportWordbookSpec
import com.momeword.app.data.local.IdiomEntity
import com.momeword.app.data.local.MemoryStateEntity
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.PhraseEntity
import com.momeword.app.data.local.WordEntity
import com.momeword.app.data.local.WordbookEntity
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SeedDataLoader(
    private val context: Context,
    private val db: MomeWordDatabase
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    /**
     * Ensures the dedicated personal Vocabulary Notebook ("生词本") exists.
     * Sparse built-in demo wordbooks are intentionally omitted so learners pick full-size
     * books from the Online Wordbook Plaza or import their own files.
     */
    suspend fun ensureNotebookExists() = withContext(Dispatchers.IO) {
        val existingNotebook = db.wordbookDao().getNotebook()
        if (existingNotebook == null) {
            val hasSelected = db.wordbookDao().getSelected() != null
            db.wordbookDao().insert(
                WordbookEntity(
                    name = "我的生词本",
                    englishTitle = "Vocabulary Notebook",
                    description = "随时查词收藏与重点难词专属词本，支持曲线复习与随机听写",
                    category = "生词本",
                    sourceType = "NOTEBOOK",
                    isSelected = !hasSelected
                )
            )
        }
    }

    /**
     * High-throughput chunked insertion supporting 10,000+ word online/local books in < 1 second.
     */
    suspend fun insertWordsForBook(bookId: Long, spec: ImportWordbookSpec) {
        val chunkSize = 400
        spec.words.chunked(chunkSize).forEach { chunk ->
            val wordEntities = chunk.map { w ->
                WordEntity(
                    wordbookId = bookId,
                    word = w.word.trim(),
                    phoneticUk = w.phoneticUk.trim(),
                    phoneticUs = w.phoneticUs.trim(),
                    partOfSpeech = w.partOfSpeech.trim(),
                    meaningZh = w.meaningZh.trim(),
                    meaningEn = w.meaningEn.trim(),
                    exampleEn = w.exampleEn.trim(),
                    exampleZh = w.exampleZh.trim(),
                    extraExamplesJson = if (w.extraExamples.isEmpty()) "[]" else json.encodeToString(w.extraExamples),
                    rootSummary = w.rootSummary.trim()
                )
            }
            val insertedWordIds = db.wordDao().insertAll(wordEntities)
            val statesToInsert = ArrayList<MemoryStateEntity>(insertedWordIds.size * 2)
            val phrasesToInsert = mutableListOf<PhraseEntity>()
            val idiomsToInsert = mutableListOf<IdiomEntity>()

            chunk.forEachIndexed { i, w ->
                val wordId = insertedWordIds[i]
                statesToInsert += MemoryStateEntity(
                    itemType = StudyItemType.WORD.key,
                    itemId = wordId,
                    inLearningPlan = true,
                    reviewMode = ReviewMode.SYSTEM_CURVE.key
                )
                w.phrases.forEach { p ->
                    phrasesToInsert += PhraseEntity(
                        wordId = wordId,
                        phrase = p.phrase.trim(),
                        meaningZh = p.meaningZh.trim(),
                        examplesJson = if (p.examples.isEmpty()) "[]" else json.encodeToString(p.examples),
                        aiGenerated = false
                    )
                }
                w.idioms.forEach { idm ->
                    idiomsToInsert += IdiomEntity(
                        wordId = wordId,
                        idiom = idm.idiom.trim(),
                        meaningZh = idm.meaningZh.trim(),
                        examplesJson = if (idm.examples.isEmpty()) "[]" else json.encodeToString(idm.examples),
                        originCached = idm.origin?.takeIf { it.isNotBlank() },
                        originUpdatedAt = if (!idm.origin.isNullOrBlank()) System.currentTimeMillis() else null,
                        aiGenerated = false
                    )
                }
            }

            if (phrasesToInsert.isNotEmpty()) {
                val pIds = db.phraseDao().insertAll(phrasesToInsert)
                pIds.forEach { pid ->
                    statesToInsert += MemoryStateEntity(
                        itemType = StudyItemType.PHRASE.key,
                        itemId = pid,
                        inLearningPlan = true,
                        reviewMode = ReviewMode.SYSTEM_CURVE.key
                    )
                }
            }

            if (idiomsToInsert.isNotEmpty()) {
                val iIds = db.idiomDao().insertAll(idiomsToInsert)
                iIds.forEach { iid ->
                    statesToInsert += MemoryStateEntity(
                        itemType = StudyItemType.IDIOM.key,
                        itemId = iid,
                        inLearningPlan = true,
                        reviewMode = ReviewMode.SYSTEM_CURVE.key
                    )
                }
            }

            if (statesToInsert.isNotEmpty()) {
                db.memoryStateDao().upsertAll(statesToInsert)
            }
        }
    }
}
