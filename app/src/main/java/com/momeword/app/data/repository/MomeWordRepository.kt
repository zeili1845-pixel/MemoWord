package com.momeword.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.momeword.app.data.ai.AiAssistantClient
import com.momeword.app.data.importer.BackupManager
import com.momeword.app.data.importer.ImportWordbookSpec
import com.momeword.app.data.importer.WordbookImporter
import com.momeword.app.data.local.AiAssociationCacheEntity
import com.momeword.app.data.local.ChatMessageEntity
import com.momeword.app.data.local.IdiomEntity
import com.momeword.app.data.local.MemoryStateEntity
import com.momeword.app.data.local.MomeWordDatabase
import com.momeword.app.data.local.PhraseEntity
import com.momeword.app.data.local.SettingsRepository
import com.momeword.app.data.local.StudyLogEntity
import com.momeword.app.data.local.WordEntity
import com.momeword.app.data.local.WordbookEntity
import com.momeword.app.data.online.DictionaryLookupService
import com.momeword.app.data.online.OnlineWordbookCatalogItem
import com.momeword.app.data.online.OnlineWordbookFetcher
import com.momeword.app.domain.model.AiAssociationResult
import com.momeword.app.domain.model.ChatMessageUi
import com.momeword.app.domain.model.DashboardStatsUi
import com.momeword.app.domain.model.DictionaryLookupResult
import com.momeword.app.domain.model.IdiomItemUi
import com.momeword.app.domain.model.LookupSuggestionItem
import com.momeword.app.domain.model.PhraseItemUi
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.SentencePair
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.StudySessionMode
import com.momeword.app.domain.model.TodayReviewedItemUi
import com.momeword.app.domain.model.UserMemoryProfile
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.domain.model.WordFormItem
import com.momeword.app.domain.model.WordSenseItem
import com.momeword.app.domain.model.WordbookSummaryUi
import com.momeword.app.notification.ReviewAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class StudyQueueScope {
    DAILY_MIX,
    DUE_ONLY,
    PHRASES_AND_IDIOMS
}

class MomeWordRepository(
    context: Context,
    private val db: MomeWordDatabase,
    val settingsRepo: SettingsRepository,
    val aiClient: AiAssistantClient,
    private val importer: WordbookImporter,
    val onlineFetcher: OnlineWordbookFetcher,
    private val dictionaryService: DictionaryLookupService,
    private val backupManager: BackupManager,
    val alarmScheduler: ReviewAlarmScheduler
) {
    private val seedLoader = SeedDataLoader(context, db)
    private val freeHydratedAttemptIds = ConcurrentHashMap.newKeySet<Long>()
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun initialize() {
        seedLoader.ensureNotebookExists()
        markElapsedCustomSchedules()
        alarmScheduler.ensurePeriodicCurveCheck()
    }

    suspend fun markElapsedCustomSchedules() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val expired = db.memoryStateDao().getExpiredCustomSchedules(now)
        expired.filter { !it.pendingPostExpiryChoice }.forEach { st ->
            db.memoryStateDao().upsert(st.copy(pendingPostExpiryChoice = true))
        }
    }

    fun observeWordbookSummaries(): Flow<List<WordbookSummaryUi>> {
        return combine(
            db.wordbookDao().observeAll(),
            db.wordDao().observeAll(),
            db.phraseDao().observeAll(),
            db.idiomDao().observeAll(),
            db.memoryStateDao().observeAll()
        ) { books, words, phrases, idioms, states ->
            val wordStateMap = states
                .filter { it.itemType == StudyItemType.WORD.key }
                .associateBy { it.itemId }
            val wordsByBook = words.groupBy { it.wordbookId }
            val phrasesByWord = phrases.groupBy { it.wordId }
            val idiomsByWord = idioms.groupBy { it.wordId }

            books.map { book ->
                val bookWords = wordsByBook[book.id].orEmpty()
                val learned = bookWords.count { w -> (wordStateMap[w.id]?.reviewCount ?: 0) > 0 }
                val excluded = bookWords.count { w -> wordStateMap[w.id]?.inLearningPlan == false }
                val phraseCnt = bookWords.sumOf { phrasesByWord[it.id]?.size ?: 0 }
                val idiomCnt = bookWords.sumOf { idiomsByWord[it.id]?.size ?: 0 }
                WordbookSummaryUi(
                    id = book.id,
                    name = book.name,
                    englishTitle = book.englishTitle,
                    description = book.description,
                    category = book.category,
                    sourceType = book.sourceType,
                    isSelected = book.isSelected,
                    totalWords = bookWords.size,
                    learnedWords = learned,
                    excludedWords = excluded,
                    phraseCount = phraseCnt,
                    idiomCount = idiomCnt
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    fun observeDashboardStats(): Flow<DashboardStatsUi> {
        return combine(
            observeWordbookSummaries(),
            observeAllStudyCards(),
            db.studyLogDao().observeAll(),
            settingsRepo.settingsFlow
        ) { summaries, allCards, logs, settings ->
            val now = System.currentTimeMillis()
            val todayKey = todayDateKey()
            val activeBook = summaries.firstOrNull { it.isSelected } ?: summaries.firstOrNull()

            val todayUniqueItems = logs
                .filter { it.dateKey == todayKey }
                .map { "${it.itemType}:${it.itemId}" }
                .toSet()

            val threshold = settings.retentionThreshold.toDouble()
            val eligibleCards = allCards.filter { card ->
                when (card.itemType) {
                    StudyItemType.WORD -> true
                    StudyItemType.PHRASE -> settings.includePhrasesInReview || card.reviewMode == ReviewMode.CUSTOM_SCHEDULE
                    StudyItemType.IDIOM -> settings.includeIdiomsInReview || card.reviewMode == ReviewMode.CUSTOM_SCHEDULE
                }
            }

            val expiredCustom = eligibleCards.filter {
                it.reviewMode == ReviewMode.CUSTOM_SCHEDULE &&
                    ((it.customReviewAt != null && it.customReviewAt <= now) || it.pendingPostExpiryChoice)
            }.sortedBy { it.customReviewAt ?: 0L }

            val dueCurveCount = eligibleCards.count {
                it.reviewMode == ReviewMode.SYSTEM_CURVE &&
                    !it.isNew &&
                    it.retention < threshold
            }

            val learnedCards = allCards.filter { !it.isNew && it.reviewMode != ReviewMode.NONE }
            val avgRetention = if (learnedCards.isEmpty()) {
                1.0
            } else {
                learnedCards.map { it.retention }.average()
            }

            val streakDays = computeStreakDays(logs)
            val recent7 = computeRecent7Days(logs)

            DashboardStatsUi(
                activeWordbook = activeBook,
                todayCompletedCount = todayUniqueItems.size,
                dailyGoal = settings.dailyGoal,
                dueCurveCount = dueCurveCount,
                dueCustomCount = expiredCustom.size,
                expiredCustomItems = expiredCustom,
                streakDays = streakDays,
                averageRetention = avgRetention,
                totalLearnedCount = allCards.count { !it.isNew },
                recentDailyCounts = recent7
            )
        }.flowOn(Dispatchers.Default)
    }

    fun observeAllStudyCards(): Flow<List<StudyCardItem>> {
        return combine(
            db.wordDao().observeAll(),
            db.phraseDao().observeAll(),
            db.idiomDao().observeAll(),
            db.memoryStateDao().observeAll(),
            settingsRepo.memoryProfileFlow
        ) { words, phrases, idioms, states, profile ->
            buildAllCardsSnapshot(words, phrases, idioms, states, profile)
        }.flowOn(Dispatchers.Default)
    }

    fun observeTodayReviewedItems(): Flow<List<TodayReviewedItemUi>> {
        return combine(
            db.studyLogDao().observeByDate(todayDateKey()),
            observeAllStudyCards()
        ) { todayLogs, allCards ->
            val cardMap = allCards.associateBy { "${it.itemType.key}:${it.itemId}" }
            val seen = LinkedHashSet<String>()
            val result = mutableListOf<TodayReviewedItemUi>()
            for (log in todayLogs) {
                val key = "${log.itemType}:${log.itemId}"
                if (!seen.add(key)) continue
                val card = cardMap[key] ?: continue
                val rating = runCatching { RecallRating.valueOf(log.rating) }.getOrDefault(RecallRating.KNOWN)
                result += TodayReviewedItemUi(
                    itemType = card.itemType,
                    itemId = card.itemId,
                    title = card.title,
                    meaningZh = card.meaningZh,
                    lastRating = rating,
                    inLearningPlan = card.inLearningPlan,
                    reviewMode = card.reviewMode,
                    retention = card.retention,
                    stabilityDays = card.stabilityDays,
                    customReviewAt = card.customReviewAt,
                    customLabel = card.customLabel,
                    pendingPostExpiryChoice = card.pendingPostExpiryChoice
                )
            }
            result
        }
    }

    suspend fun loadCardById(itemType: StudyItemType, itemId: Long): StudyCardItem? = withContext(Dispatchers.IO) {
        val profile = settingsRepo.getCurrentSettings().memoryProfile
        val words = db.wordDao().getAll()
        val phrases = db.phraseDao().getAll()
        val idioms = db.idiomDao().getAll()
        val states = db.memoryStateDao().getAll()
        buildAllCardsSnapshot(words, phrases, idioms, states, profile)
            .firstOrNull { it.itemType == itemType && it.itemId == itemId }
    }

    suspend fun buildStudyQueue(
        scope: StudyQueueScope,
        focusItem: Pair<StudyItemType, Long>? = null
    ): List<StudyCardItem> = withContext(Dispatchers.IO) {
        markElapsedCustomSchedules()
        val settings = settingsRepo.getCurrentSettings()
        val words = db.wordDao().getAll()
        val phrases = db.phraseDao().getAll()
        val idioms = db.idiomDao().getAll()
        val states = db.memoryStateDao().getAll()
        val activeBookId = db.wordbookDao().getSelected()?.id ?: db.wordbookDao().getAll().firstOrNull()?.id
        val allCards = buildAllCardsSnapshot(words, phrases, idioms, states, settings.memoryProfile)
        val now = System.currentTimeMillis()
        val threshold = settings.retentionThreshold.toDouble()

        if (focusItem != null) {
            val single = allCards.firstOrNull { it.itemType == focusItem.first && it.itemId == focusItem.second }
            if (single != null) return@withContext listOf(single)
        }

        val expiredCustom = allCards.filter {
            it.reviewMode == ReviewMode.CUSTOM_SCHEDULE &&
                ((it.customReviewAt != null && it.customReviewAt <= now) || it.pendingPostExpiryChoice)
        }.sortedBy { it.customReviewAt ?: 0L }

        val dueCurve = allCards.filter { card ->
            val typeEnabled = when (card.itemType) {
                StudyItemType.WORD -> true
                StudyItemType.PHRASE -> settings.includePhrasesInReview
                StudyItemType.IDIOM -> settings.includeIdiomsInReview
            }
            typeEnabled &&
                card.reviewMode == ReviewMode.SYSTEM_CURVE &&
                !card.isNew &&
                card.retention < threshold
        }.sortedBy { it.retention }

        when (scope) {
            StudyQueueScope.DUE_ONLY -> {
                (expiredCustom + dueCurve).distinctBy { it.itemType to it.itemId }
            }
            StudyQueueScope.PHRASES_AND_IDIOMS -> {
                val piCards = allCards.filter { card ->
                    (card.itemType == StudyItemType.PHRASE && settings.includePhrasesInReview) ||
                        (card.itemType == StudyItemType.IDIOM && settings.includeIdiomsInReview)
                }.filter { it.inLearningPlan || it.reviewMode == ReviewMode.CUSTOM_SCHEDULE }
                    .sortedWith(
                        compareByDescending<StudyCardItem> { it.pendingPostExpiryChoice }
                            .thenBy { if (it.isNew) 1.0 else it.retention }
                    )
                piCards.take(settings.dailyGoal.coerceAtLeast(15))
            }
            StudyQueueScope.DAILY_MIX -> {
                val newWords = allCards.filter {
                    it.itemType == StudyItemType.WORD &&
                        (activeBookId == null || it.wordbookId == activeBookId) &&
                        it.inLearningPlan &&
                        it.isNew
                }.take(settings.dailyGoal)

                val newPhrasesIdioms = allCards.filter { card ->
                    val enabled = (card.itemType == StudyItemType.PHRASE && settings.includePhrasesInReview) ||
                        (card.itemType == StudyItemType.IDIOM && settings.includeIdiomsInReview)
                    enabled &&
                        (activeBookId == null || card.wordbookId == activeBookId) &&
                        card.inLearningPlan &&
                        card.isNew
                }.take((settings.dailyGoal / 3).coerceIn(3, 8))

                // If active book is completely learned, gracefully surface lowest-retention items in plan
                val base = (expiredCustom + dueCurve + newWords + newPhrasesIdioms)
                    .distinctBy { it.itemType to it.itemId }
                if (base.isNotEmpty()) {
                    base
                } else {
                    allCards.filter {
                        it.inLearningPlan &&
                            (activeBookId == null || it.wordbookId == activeBookId) &&
                            (it.itemType == StudyItemType.WORD ||
                                (it.itemType == StudyItemType.PHRASE && settings.includePhrasesInReview) ||
                                (it.itemType == StudyItemType.IDIOM && settings.includeIdiomsInReview))
                    }.sortedBy { it.retention }.take(settings.dailyGoal)
                }
            }
        }
    }

    /**
     * Records user recall rating, updates continuous retention curve, and returns whether
     * this item was an expired custom schedule (triggering the post-expiry re-choice modal).
     */
    suspend fun recordRecallRating(
        card: StudyCardItem,
        rating: RecallRating,
        mode: StudySessionMode
    ): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val currentProfile = settingsRepo.getCurrentSettings().memoryProfile
        val existing = db.memoryStateDao().get(card.itemType.key, card.itemId) ?: MemoryStateEntity(
            itemType = card.itemType.key,
            itemId = card.itemId
        )
        val retentionBefore = if (existing.lastReviewedAt == null) {
            0.0
        } else {
            RetentionEngine.calculateRetention(existing.stabilityDays, existing.lastReviewedAt, now, currentProfile)
        }

        val wasExpiredCustom = existing.reviewMode == ReviewMode.CUSTOM_SCHEDULE.key &&
            ((existing.customReviewAt != null && existing.customReviewAt <= now) || existing.pendingPostExpiryChoice)

        val updatedCurve = RetentionEngine.updateAfterReview(
            currentStabilityDays = existing.stabilityDays,
            currentDifficulty = existing.difficulty,
            currentStreak = existing.streak,
            currentLapses = existing.lapseCount,
            lastReviewedAt = existing.lastReviewedAt,
            rating = rating,
            nowMillis = now,
            profile = currentProfile
        )

        db.withTransaction {
            db.memoryStateDao().upsert(
                existing.copy(
                    stabilityDays = updatedCurve.newStabilityDays,
                    difficulty = updatedCurve.newDifficulty,
                    lastReviewedAt = now,
                    reviewCount = existing.reviewCount + 1,
                    lapseCount = updatedCurve.newLapseCount,
                    streak = updatedCurve.newStreak,
                    pendingPostExpiryChoice = wasExpiredCustom
                )
            )
            db.studyLogDao().insert(
                StudyLogEntity(
                    dateKey = todayDateKey(now),
                    itemType = card.itemType.key,
                    itemId = card.itemId,
                    rating = rating.key,
                    mode = mode.name,
                    retentionBefore = retentionBefore,
                    reviewedAt = now
                )
            )
        }
        settingsRepo.updateMemoryProfile(updatedCurve.updatedProfile)
        wasExpiredCustom
    }

    /**
     * Orthogonal schedule controller:
     * - [inLearningPlan]: whether item participates in routine daily study plans.
     * - [reviewMode]: SYSTEM_CURVE, CUSTOM_SCHEDULE, or NONE.
     * Note: An item with inLearningPlan = false can STILL carry reviewMode = CUSTOM_SCHEDULE!
     */
    suspend fun updateItemSchedule(
        itemType: StudyItemType,
        itemId: Long,
        inLearningPlan: Boolean,
        reviewMode: ReviewMode,
        customReviewAt: Long? = null,
        customLabel: String? = null
    ) = withContext(Dispatchers.IO) {
        val existing = db.memoryStateDao().get(itemType.key, itemId) ?: MemoryStateEntity(
            itemType = itemType.key,
            itemId = itemId
        )
        val updated = existing.copy(
            inLearningPlan = inLearningPlan,
            reviewMode = reviewMode.key,
            customReviewAt = if (reviewMode == ReviewMode.CUSTOM_SCHEDULE) customReviewAt else null,
            customLabel = if (reviewMode == ReviewMode.CUSTOM_SCHEDULE) customLabel else null,
            customNotified = false,
            pendingPostExpiryChoice = false
        )
        db.memoryStateDao().upsert(updated)

        if (reviewMode == ReviewMode.CUSTOM_SCHEDULE && customReviewAt != null) {
            val (title, meaning) = resolveItemTitleMeaning(itemType, itemId)
            alarmScheduler.scheduleCustomReviewAlarm(itemType, itemId, customReviewAt, title, meaning)
        } else {
            alarmScheduler.cancelCustomReviewAlarm(itemType, itemId)
        }
    }

    suspend fun snoozeCustomItem(
        itemType: StudyItemType,
        itemId: Long,
        delayMinutes: Long,
        label: String
    ) {
        val existing = db.memoryStateDao().get(itemType.key, itemId)
        val targetTime = System.currentTimeMillis() + delayMinutes * 60_000L
        updateItemSchedule(
            itemType = itemType,
            itemId = itemId,
            inLearningPlan = existing?.inLearningPlan ?: true,
            reviewMode = ReviewMode.CUSTOM_SCHEDULE,
            customReviewAt = targetTime,
            customLabel = label
        )
    }

    suspend fun toggleStarred(wordId: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        db.wordDao().setStarred(wordId, starred)
    }

    suspend fun selectWordbook(wordbookId: Long) = withContext(Dispatchers.IO) {
        db.wordbookDao().selectWordbook(wordbookId)
    }

    suspend fun deleteWordbook(wordbookId: Long) = withContext(Dispatchers.IO) {
        val books = db.wordbookDao().getAll()
        if (books.size <= 1) return@withContext
        val wasSelected = books.firstOrNull { it.id == wordbookId }?.isSelected == true
        db.wordbookDao().deleteById(wordbookId)
        if (wasSelected) {
            db.wordbookDao().getAll().firstOrNull()?.let { db.wordbookDao().selectWordbook(it.id) }
        }
    }

    suspend fun importWordbookFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val parsed = importer.parseFromUri(uri).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val bookId = db.withTransaction {
                val id = db.wordbookDao().insert(
                    WordbookEntity(
                        name = parsed.name,
                        englishTitle = parsed.englishTitle,
                        description = parsed.description,
                        category = parsed.category,
                        sourceType = parsed.sourceType,
                        isSelected = false
                    )
                )
                seedLoader.insertWordsForBook(
                    id,
                    ImportWordbookSpec(
                        name = parsed.name,
                        englishTitle = parsed.englishTitle,
                        description = parsed.description,
                        category = parsed.category,
                        words = parsed.words
                    )
                )
                db.wordbookDao().selectWordbook(id)
                id
            }
            "成功导入「${parsed.name}」（共 ${parsed.words.size} 词，已设为当前词书 #$bookId）"
        }
    }

    suspend fun downloadOnlineCatalogBook(item: OnlineWordbookCatalogItem): Result<String> = withContext(Dispatchers.IO) {
        val existing = db.wordbookDao().getAll().firstOrNull { it.name == item.name }
        if (existing != null) {
            db.wordbookDao().selectWordbook(existing.id)
            return@withContext Result.success("词书「${item.name}」已在本地，已为你直接切换为当前在学词书")
        }
        val fetched = onlineFetcher.downloadCatalogBook(item).getOrElse { return@withContext Result.failure(it) }
        persistImportedWordbook(fetched)
    }

    suspend fun downloadCustomOnlineWordbook(url: String, customName: String): Result<String> = withContext(Dispatchers.IO) {
        val fetched = onlineFetcher.downloadCustomUrl(url, customName).getOrElse { return@withContext Result.failure(it) }
        persistImportedWordbook(fetched)
    }

    private suspend fun persistImportedWordbook(parsed: com.momeword.app.data.importer.ImportedWordbookResult): Result<String> {
        return runCatching {
            db.withTransaction {
                val id = db.wordbookDao().insert(
                    WordbookEntity(
                        name = parsed.name,
                        englishTitle = parsed.englishTitle,
                        description = parsed.description,
                        category = parsed.category,
                        sourceType = parsed.sourceType,
                        isSelected = false
                    )
                )
                seedLoader.insertWordsForBook(
                    id,
                    ImportWordbookSpec(
                        name = parsed.name,
                        englishTitle = parsed.englishTitle,
                        description = parsed.description,
                        category = parsed.category,
                        words = parsed.words
                    )
                )
                db.wordbookDao().selectWordbook(id)
            }
            "已下载并本地保存「${parsed.name}」（共 ${parsed.words.size} 词），离线随时可学"
        }
    }

    suspend fun getCachedAssociation(word: String): AiAssociationResult? = withContext(Dispatchers.IO) {
        val key = word.trim().lowercase()
        val cached = db.aiCacheDao().getByWord(key) ?: return@withContext null
        runCatching { json.decodeFromString<AiAssociationResult>(cached.payloadJson) }
            .getOrNull()
            ?.takeIf { it.rawFallback.isBlank() && it.mnemonicBody.isNotBlank() }
    }

    suspend fun fetchWordAssociation(
        word: String,
        meaningZh: String,
        rootHint: String,
        forceRegenerate: Boolean = false
    ): Result<AiAssociationResult> = withContext(Dispatchers.IO) {
        val key = word.trim().lowercase()
        if (!forceRegenerate) {
            val cached = getCachedAssociation(key)
            if (cached != null) return@withContext Result.success(cached)
        }
        val config = settingsRepo.getCurrentSettings().aiConfig
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("API_KEY_NOT_CONFIGURED"))
        }
        val fetched = aiClient.fetchWordAssociation(config, word, meaningZh, rootHint)
        fetched.onSuccess { result ->
            // Only cache genuinely structured, non-empty results so bad responses never poison cache
            if (result.rawFallback.isBlank() && result.mnemonicBody.isNotBlank()) {
                db.aiCacheDao().upsert(
                    AiAssociationCacheEntity(
                        wordKey = key,
                        payloadJson = json.encodeToString(result),
                        modelUsed = result.modelUsed,
                        updatedAt = result.updatedAt
                    )
                )
            }
        }
        fetched
    }

    suspend fun fetchIdiomOrigin(
        idiomId: Long,
        idiomText: String,
        meaningZh: String,
        parentWord: String,
        forceRegenerate: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val entity = db.idiomDao().getById(idiomId)
        val rawCached = entity?.originCached
        if (!forceRegenerate && !rawCached.isNullOrBlank()) {
            val sanitizedCached = AiAssistantClient.sanitizeIdiomOrigin(rawCached)
            if (sanitizedCached.isNotBlank()) {
                if (sanitizedCached != rawCached) {
                    db.idiomDao().updateOriginCache(idiomId, sanitizedCached, System.currentTimeMillis())
                }
                return@withContext Result.success(sanitizedCached)
            }
        }
        val config = settingsRepo.getCurrentSettings().aiConfig
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("API_KEY_NOT_CONFIGURED"))
        }
        val fetched = aiClient.fetchIdiomOrigin(config, idiomText, meaningZh, parentWord)
        fetched.onSuccess { origin ->
            db.idiomDao().updateOriginCache(idiomId, origin, System.currentTimeMillis())
        }
        fetched
    }

    suspend fun enrichWordWithAi(wordId: Long): Result<String> = withContext(Dispatchers.IO) {
        val wordEntity = db.wordDao().getById(wordId) ?: return@withContext Result.failure(IllegalArgumentException("未找到该词条"))
        val config = settingsRepo.getCurrentSettings().aiConfig
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("API_KEY_NOT_CONFIGURED"))
        }
        val payload = aiClient.enrichWordDetails(config, wordEntity.word, wordEntity.meaningZh)
            .getOrElse { return@withContext Result.failure(it) }

        db.withTransaction {
            val newStates = mutableListOf<MemoryStateEntity>()
            val existingExtras = parseSentences(wordEntity.extraExamplesJson)
            val mergedPrimaryEn = wordEntity.exampleEn.ifBlank { payload.examples.firstOrNull()?.en.orEmpty() }
            val mergedPrimaryZh = wordEntity.exampleZh.ifBlank { payload.examples.firstOrNull()?.zh.orEmpty() }
            val newExtras = if (wordEntity.exampleEn.isBlank()) payload.examples.drop(1) else payload.examples
            val mergedExtrasJson = json.encodeToString((existingExtras + newExtras).distinctBy { it.en })

            val existingSenses = parseSenses(wordEntity.sensesJson)
            val mergedSenses = if (payload.senses.isNotEmpty()) payload.senses else existingSenses
            val existingForms = parseWordForms(wordEntity.wordFormsJson)
            val mergedForms = if (payload.wordForms.isNotEmpty()) payload.wordForms else existingForms
            val mergedMeaningEn = payload.meaningEn.ifBlank {
                wordEntity.meaningEn.ifBlank { mergedSenses.firstOrNull()?.meaningEn.orEmpty() }
            }

            db.wordDao().updateRichDetails(
                wordId = wordId,
                meaningEn = mergedMeaningEn,
                sensesJson = json.encodeToString(mergedSenses),
                wordFormsJson = json.encodeToString(mergedForms),
                exampleEn = mergedPrimaryEn,
                exampleZh = mergedPrimaryZh,
                extraExamplesJson = mergedExtrasJson
            )
            val existingPhrases = db.phraseDao().getByWordId(wordId).map { it.phrase.lowercase() }.toSet()
            payload.phrases.filter { it.phrase.isNotBlank() && it.phrase.lowercase() !in existingPhrases }.forEach { p ->
                val pid = db.phraseDao().insert(
                    PhraseEntity(
                        wordId = wordId,
                        phrase = p.phrase.trim(),
                        meaningZh = p.meaningZh.trim(),
                        examplesJson = json.encodeToString(p.examples),
                        aiGenerated = true
                    )
                )
                newStates += MemoryStateEntity(
                    itemType = StudyItemType.PHRASE.key,
                    itemId = pid,
                    inLearningPlan = true,
                    reviewMode = ReviewMode.SYSTEM_CURVE.key
                )
            }
            val existingIdioms = db.idiomDao().getByWordId(wordId).map { it.idiom.lowercase() }.toSet()
            payload.idioms.filter { it.idiom.isNotBlank() && it.idiom.lowercase() !in existingIdioms }.forEach { idm ->
                val iid = db.idiomDao().insert(
                    IdiomEntity(
                        wordId = wordId,
                        idiom = idm.idiom.trim(),
                        meaningZh = idm.meaningZh.trim(),
                        examplesJson = json.encodeToString(idm.examples),
                        aiGenerated = true
                    )
                )
                newStates += MemoryStateEntity(
                    itemType = StudyItemType.IDIOM.key,
                    itemId = iid,
                    inLearningPlan = true,
                    reviewMode = ReviewMode.SYSTEM_CURVE.key
                )
            }
            if (newStates.isNotEmpty()) {
                db.memoryStateDao().upsertAll(newStates)
            }
        }
        Result.success("已为 ${wordEntity.word} 永久补全英释、${payload.senses.size} 条常考/生义、${payload.wordForms.size} 条词性变形与词组俗语")
    }

    /**
     * Zero-API-Key automatic bilingual dictionary hydration (like BuBeiDanCi):
     * Whenever a word from an online/imported wordbook lacks English definitions, exam-tagged senses,
     * word forms, collocation phrases, idioms, or bilingual examples, automatically fetch them from
     * the free Youdao / FreeDictionary endpoints and permanently cache them in Room for offline use.
     */
    suspend fun hydrateWordFromFreeDictionaryIfNeeded(wordId: Long): Boolean = withContext(Dispatchers.IO) {
        val wordEntity = db.wordDao().getById(wordId) ?: return@withContext false
        val existingPhrases = db.phraseDao().getByWordId(wordId)
        val existingIdioms = db.idiomDao().getByWordId(wordId)
        val existingSenses = parseSenses(wordEntity.sensesJson)
        val existingForms = parseWordForms(wordEntity.wordFormsJson)

        val needsHydration = wordEntity.meaningEn.isBlank() ||
            wordEntity.exampleEn.isBlank() ||
            existingSenses.isEmpty() ||
            existingForms.isEmpty() ||
            existingPhrases.isEmpty()

        if (!needsHydration) return@withContext false
        if (!freeHydratedAttemptIds.add(wordId)) return@withContext false

        val rich = dictionaryService.fetchFreeRichDetails(wordEntity.word)
        if (rich == null) {
            // Allow retry later when network returns
            freeHydratedAttemptIds.remove(wordId)
            return@withContext false
        }

        var didChange = false
        db.withTransaction {
            val newStates = mutableListOf<MemoryStateEntity>()
            val mergedUk = wordEntity.phoneticUk.ifBlank { rich.phoneticUk }
            val mergedUs = wordEntity.phoneticUs.ifBlank { rich.phoneticUs }
            val mergedMeaningEn = wordEntity.meaningEn.ifBlank {
                rich.meaningEn.ifBlank { rich.senses.firstOrNull()?.meaningEn.orEmpty() }
            }
            val mergedSenses = when {
                existingSenses.any { it.meaningEn.isNotBlank() } -> existingSenses
                rich.senses.isNotEmpty() -> rich.senses
                else -> existingSenses
            }
            val mergedForms = if (existingForms.isNotEmpty()) existingForms else rich.wordForms
            val existingExtras = parseSentences(wordEntity.extraExamplesJson)
            val mergedPrimaryEn = wordEntity.exampleEn.ifBlank { rich.examples.firstOrNull()?.en.orEmpty() }
            val mergedPrimaryZh = wordEntity.exampleZh.ifBlank { rich.examples.firstOrNull()?.zh.orEmpty() }
            val newExtras = if (wordEntity.exampleEn.isBlank()) rich.examples.drop(1) else rich.examples
            val mergedExtras = (existingExtras + newExtras)
                .filter { it.en.isNotBlank() && !it.en.equals(mergedPrimaryEn, ignoreCase = true) }
                .distinctBy { it.en.trim().lowercase() }
                .take(8)
            val mergedRootSummary = wordEntity.rootSummary.ifBlank { rich.rootSummary }

            val sensesJson = json.encodeToString(mergedSenses)
            val formsJson = json.encodeToString(mergedForms)
            val extrasJson = json.encodeToString(mergedExtras)

            if (mergedUk != wordEntity.phoneticUk ||
                mergedUs != wordEntity.phoneticUs ||
                mergedMeaningEn != wordEntity.meaningEn ||
                sensesJson != wordEntity.sensesJson ||
                formsJson != wordEntity.wordFormsJson ||
                mergedPrimaryEn != wordEntity.exampleEn ||
                mergedPrimaryZh != wordEntity.exampleZh ||
                extrasJson != wordEntity.extraExamplesJson ||
                mergedRootSummary != wordEntity.rootSummary
            ) {
                db.wordDao().updateFullHydratedDetails(
                    wordId = wordId,
                    phoneticUk = mergedUk,
                    phoneticUs = mergedUs,
                    meaningEn = mergedMeaningEn,
                    sensesJson = sensesJson,
                    wordFormsJson = formsJson,
                    exampleEn = mergedPrimaryEn,
                    exampleZh = mergedPrimaryZh,
                    extraExamplesJson = extrasJson,
                    rootSummary = mergedRootSummary
                )
                didChange = true
            }

            val existingPhraseKeys = existingPhrases.map { it.phrase.trim().lowercase() }.toSet()
            rich.phrases
                .filter { it.phrase.isNotBlank() && it.phrase.trim().lowercase() !in existingPhraseKeys }
                .take(6)
                .forEach { p ->
                    val pid = db.phraseDao().insert(
                        PhraseEntity(
                            wordId = wordId,
                            phrase = p.phrase.trim(),
                            meaningZh = p.meaningZh.trim(),
                            examplesJson = json.encodeToString(p.examples),
                            aiGenerated = false
                        )
                    )
                    newStates += MemoryStateEntity(
                        itemType = StudyItemType.PHRASE.key,
                        itemId = pid,
                        inLearningPlan = true,
                        reviewMode = ReviewMode.SYSTEM_CURVE.key
                    )
                    didChange = true
                }

            val existingIdiomKeys = existingIdioms.map { it.idiom.trim().lowercase() }.toSet()
            rich.idioms
                .filter { it.idiom.isNotBlank() && it.idiom.trim().lowercase() !in existingIdiomKeys }
                .take(3)
                .forEach { idm ->
                    val iid = db.idiomDao().insert(
                        IdiomEntity(
                            wordId = wordId,
                            idiom = idm.idiom.trim(),
                            meaningZh = idm.meaningZh.trim(),
                            examplesJson = json.encodeToString(idm.examples),
                            aiGenerated = false
                        )
                    )
                    newStates += MemoryStateEntity(
                        itemType = StudyItemType.IDIOM.key,
                        itemId = iid,
                        inLearningPlan = true,
                        reviewMode = ReviewMode.SYSTEM_CURVE.key
                    )
                    didChange = true
                }

            if (newStates.isNotEmpty()) {
                db.memoryStateDao().upsertAll(newStates)
            }
        }
        didChange
    }

    // ---- Dictionary Lookup & Vocabulary Notebook ("查词加入生词本") ----

    suspend fun searchLocalSuggestions(prefix: String): List<LookupSuggestionItem> = withContext(Dispatchers.IO) {
        val clean = prefix.trim()
        if (clean.isBlank()) emptyList()
        else db.wordDao().searchByPrefix(clean).map {
            LookupSuggestionItem(word = it.word, meaningPreview = it.meaningZh, isLocal = true)
        }
    }

    suspend fun searchOnlineSuggestions(prefix: String): List<LookupSuggestionItem> =
        dictionaryService.fetchOnlineSuggestions(prefix)

    suspend fun lookupWord(query: String): Result<DictionaryLookupResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入要查询的英文单词"))

        val notebook = db.wordbookDao().getNotebook()
        val inNotebook = notebook?.let { db.wordDao().findExactInBook(it.id, clean) != null } ?: false
        val localExact = db.wordDao().findExactWord(clean)
        val online = dictionaryService.lookupOnline(clean).getOrNull()

        if (localExact != null) {
            val localSenses = parseSenses(localExact.sensesJson).ifEmpty {
                inferFallbackSenses(localExact.partOfSpeech, localExact.meaningZh, localExact.meaningEn)
            }
            val localForms = parseWordForms(localExact.wordFormsJson)
            val localExamples = buildList {
                if (localExact.exampleEn.isNotBlank()) add(SentencePair(localExact.exampleEn, localExact.exampleZh))
                addAll(parseSentences(localExact.extraExamplesJson))
            }
            return@withContext Result.success(
                DictionaryLookupResult(
                    word = localExact.word,
                    phoneticUk = localExact.phoneticUk.ifBlank { online?.phoneticUk.orEmpty() },
                    phoneticUs = localExact.phoneticUs.ifBlank { online?.phoneticUs.orEmpty() },
                    partOfSpeech = localExact.partOfSpeech.ifBlank { online?.partOfSpeech.orEmpty() },
                    meaningZh = localExact.meaningZh,
                    meaningEn = localExact.meaningEn.ifBlank { online?.meaningEn.orEmpty() },
                    senses = if (localSenses.any { it.meaningEn.isNotBlank() }) localSenses else (online?.senses?.takeIf { it.isNotEmpty() } ?: localSenses),
                    wordForms = localForms.ifEmpty { online?.wordForms.orEmpty() },
                    examples = if (localExamples.isNotEmpty()) localExamples else online?.examples.orEmpty(),
                    rootSummary = localExact.rootSummary.ifBlank { online?.rootSummary.orEmpty() },
                    alreadyInNotebook = inNotebook || localExact.isStarred,
                    localWordId = localExact.id,
                    sourceLabel = if (online != null) "本地词库 + 在线双语" else "本地词库"
                )
            )
        }

        if (online != null) {
            return@withContext Result.success(online.copy(alreadyInNotebook = inNotebook))
        }
        Result.failure(IllegalStateException("暂未查到「$clean」，可检查拼写或点击下方 AI 深度查词"))
    }

    suspend fun lookupWordWithAi(query: String): Result<DictionaryLookupResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入英文单词"))
        val config = settingsRepo.getCurrentSettings().aiConfig
        if (!config.isConfigured) return@withContext Result.failure(IllegalStateException("API_KEY_NOT_CONFIGURED"))

        val payload = aiClient.enrichWordDetails(config, clean, "").getOrElse { return@withContext Result.failure(it) }
        val notebook = db.wordbookDao().getNotebook()
        val inNotebook = notebook?.let { db.wordDao().findExactInBook(it.id, clean) != null } ?: false
        val zhSummary = payload.senses.take(3).joinToString("；") { s ->
            val p = if (s.partOfSpeech.isNotBlank()) "${s.partOfSpeech} " else ""
            "$p${s.meaningZh}"
        }.ifBlank { payload.meaningEn }

        Result.success(
            DictionaryLookupResult(
                word = clean,
                phoneticUk = payload.phoneticUk,
                phoneticUs = payload.phoneticUs,
                partOfSpeech = payload.senses.firstOrNull()?.partOfSpeech.orEmpty(),
                meaningZh = zhSummary,
                meaningEn = payload.meaningEn,
                senses = payload.senses,
                wordForms = payload.wordForms,
                examples = payload.examples,
                alreadyInNotebook = inNotebook,
                sourceLabel = "AI 深度词典（含常考/生义与变形）"
            )
        )
    }

    suspend fun addLookupResultToNotebook(item: DictionaryLookupResult): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            seedLoader.ensureNotebookExists()
            val notebook = db.wordbookDao().getNotebook() ?: throw IllegalStateException("生词本初始化失败")
            val existing = db.wordDao().findExactInBook(notebook.id, item.word)
            if (existing != null) {
                db.wordDao().setStarred(existing.id, true)
                return@runCatching "「${item.word}」已在你的生词本中"
            }
            val primaryEx = item.examples.firstOrNull()
            val extras = item.examples.drop(1)
            var insertedWordId = -1L
            db.withTransaction {
                val wordId = db.wordDao().insert(
                    WordEntity(
                        wordbookId = notebook.id,
                        word = item.word.trim(),
                        phoneticUk = item.phoneticUk.trim(),
                        phoneticUs = item.phoneticUs.trim(),
                        partOfSpeech = item.partOfSpeech.trim(),
                        meaningZh = item.meaningZh.trim().ifBlank { item.meaningEn },
                        meaningEn = item.meaningEn.trim(),
                        sensesJson = json.encodeToString(item.senses),
                        wordFormsJson = json.encodeToString(item.wordForms),
                        exampleEn = primaryEx?.en.orEmpty(),
                        exampleZh = primaryEx?.zh.orEmpty(),
                        extraExamplesJson = json.encodeToString(extras),
                        rootSummary = item.rootSummary,
                        isStarred = true
                    )
                )
                insertedWordId = wordId
                db.memoryStateDao().upsert(
                    MemoryStateEntity(
                        itemType = StudyItemType.WORD.key,
                        itemId = wordId,
                        inLearningPlan = true,
                        reviewMode = ReviewMode.SYSTEM_CURVE.key
                    )
                )
            }
            if (insertedWordId > 0L) {
                runCatching { hydrateWordFromFreeDictionaryIfNeeded(insertedWordId) }
            }
            "已将「${item.word}」加入我的生词本"
        }
    }

    // ---- Context-Aware AI Tutor Chat ("AI 助手") ----

    fun observeChatMessages(): Flow<List<ChatMessageUi>> =
        db.chatMessageDao().observeAll().map { list ->
            list.map { ChatMessageUi(it.id, it.role == "user", it.content, it.createdAt) }
        }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        db.chatMessageDao().deleteAll()
    }

    suspend fun buildLearnerContextSummary(): String = withContext(Dispatchers.IO) {
        val settings = settingsRepo.getCurrentSettings()
        val books = db.wordbookDao().getAll()
        val activeBook = books.firstOrNull { it.isSelected } ?: books.firstOrNull()
        val words = db.wordDao().getAll()
        val states = db.memoryStateDao().getAll().associateBy { "${it.itemType}:${it.itemId}" }
        val todayLogs = db.studyLogDao().getByDate(todayDateKey())
        val now = System.currentTimeMillis()

        val profile = settings.memoryProfile
        val portrait = RetentionEngine.summarizePortrait(profile)
        val wordMap = words.associateBy { it.id }
        val learnedWords = words.mapNotNull { w ->
            val st = states["${StudyItemType.WORD.key}:${w.id}"]
            if (st != null && st.reviewCount > 0) {
                val r = RetentionEngine.calculateRetention(st.stabilityDays, st.lastReviewedAt, now, profile)
                Triple(w, st, r)
            } else null
        }

        val todayWords = todayLogs
            .filter { it.itemType == StudyItemType.WORD.key }
            .distinctBy { it.itemId }
            .take(25)
            .mapNotNull { log ->
                val w = wordMap[log.itemId] ?: return@mapNotNull null
                "${w.word}(${w.meaningZh.take(14)}·${log.rating})"
            }

        val weakWords = learnedWords
            .filter { (_, st, r) -> st.reviewMode != ReviewMode.NONE.key && r < settings.retentionThreshold }
            .sortedBy { it.third }
            .take(18)
            .map { (w, _, r) -> "${w.word}(留存${(r * 100).roundToInt()}%)" }

        val customScheduled = learnedWords
            .filter { (_, st, _) -> st.reviewMode == ReviewMode.CUSTOM_SCHEDULE.key }
            .take(12)
            .map { (w, st, _) -> "${w.word}(${st.customLabel ?: "自由定时"})" }

        val recentLearned = learnedWords
            .sortedByDescending { it.second.lastReviewedAt ?: 0L }
            .take(20)
            .map { (w, _, r) -> "${w.word}[${(r * 100).roundToInt()}%]" }

        val notebookId = books.firstOrNull { it.sourceType == "NOTEBOOK" }?.id
        val notebookWords = if (notebookId != null) {
            words.filter { it.wordbookId == notebookId }.take(15).map { it.word }
        } else emptyList()

        buildString {
            append("- 当前词书：${activeBook?.name ?: "尚未选择"}（总词数 ${words.count { it.wordbookId == activeBook?.id }}）\n")
            append("- 学习计划：每日目标 ${settings.dailyGoal} 词，今日已完成 ${todayWords.size} 词，提醒留存阈值 ${(settings.retentionThreshold * 100).roundToInt()}%\n")
            append("- 个人动态记忆曲线画像：${portrait.archetypeLabel}（衰减指数 α=${String.format(Locale.US, "%.2f", profile.decayExponent)}，记忆倍率 κ=${String.format(Locale.US, "%.2f", profile.stabilityScale)}×，累计采集 ${profile.totalObservations} 次反馈：认识 ${profile.knownCount} / 模糊 ${profile.vagueCount} / 遗忘 ${profile.forgotCount}）\n")
            append("- 词组/俗语复习：词组=${if (settings.includePhrasesInReview) "开" else "关"}，俗语=${if (settings.includeIdiomsInReview) "开" else "关"}\n")
            append("- 累计已学词条：${learnedWords.size} 词\n")
            if (todayWords.isNotEmpty()) append("- 今日已学单词：${todayWords.joinToString("、")}\n")
            if (weakWords.isNotEmpty()) append("- 低于阈值的薄弱词：${weakWords.joinToString("、")}\n")
            if (customScheduled.isNotEmpty()) append("- 用户自由定时的重点词：${customScheduled.joinToString("、")}\n")
            if (recentLearned.isNotEmpty()) append("- 最近学过的词：${recentLearned.joinToString("、")}\n")
            if (notebookWords.isNotEmpty()) append("- 生词本词条：${notebookWords.joinToString("、")}\n")
        }.trim()
    }

    suspend fun sendAiChatMessage(
        userText: String,
        includeStudyContext: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = userText.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入内容"))
        val config = settingsRepo.getCurrentSettings().aiConfig
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalStateException("API_KEY_NOT_CONFIGURED"))
        }

        val recentHistory = db.chatMessageDao().getRecent(14).reversed().map { it.role to it.content }
        db.chatMessageDao().insert(ChatMessageEntity(role = "user", content = clean))

        val contextSummary = if (includeStudyContext) buildLearnerContextSummary() else null
        val replyRes = aiClient.chatWithTutor(config, recentHistory, clean, contextSummary)
        replyRes.onSuccess { reply ->
            db.chatMessageDao().insert(ChatMessageEntity(role = "assistant", content = reply))
        }
        replyRes
    }

    suspend fun exportBackup(uri: Uri): Result<String> = backupManager.exportToUri(uri)

    suspend fun restoreBackup(uri: Uri): Result<String> {
        val res = backupManager.restoreFromUri(uri)
        if (res.isSuccess) {
            markElapsedCustomSchedules()
            // Re-arm custom alarms from restored DB
            val now = System.currentTimeMillis()
            db.memoryStateDao().getAllCustomScheduled().forEach { st ->
                val trigger = st.customReviewAt ?: return@forEach
                if (trigger > now) {
                    val type = StudyItemType.fromKey(st.itemType)
                    val (title, meaning) = resolveItemTitleMeaning(type, st.itemId)
                    alarmScheduler.scheduleCustomReviewAlarm(type, st.itemId, trigger, title, meaning)
                }
            }
        }
        return res
    }

    private suspend fun resolveItemTitleMeaning(type: StudyItemType, id: Long): Pair<String, String> =
        when (type) {
            StudyItemType.WORD -> db.wordDao().getById(id)?.let { it.word to it.meaningZh } ?: ("单词 #$id" to "")
            StudyItemType.PHRASE -> db.phraseDao().getById(id)?.let { it.phrase to it.meaningZh } ?: ("词组 #$id" to "")
            StudyItemType.IDIOM -> db.idiomDao().getById(id)?.let { it.idiom to it.meaningZh } ?: ("俗语 #$id" to "")
        }

    private fun buildAllCardsSnapshot(
        words: List<WordEntity>,
        phrases: List<PhraseEntity>,
        idioms: List<IdiomEntity>,
        states: List<MemoryStateEntity>,
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): List<StudyCardItem> {
        val now = System.currentTimeMillis()
        val stateMap = states.associateBy { "${it.itemType}:${it.itemId}" }
        val wordMap = words.associateBy { it.id }
        val phrasesByWord = phrases.groupBy { it.wordId }
        val idiomsByWord = idioms.groupBy { it.wordId }

        val cards = mutableListOf<StudyCardItem>()

        for (w in words) {
            val st = stateMap["${StudyItemType.WORD.key}:${w.id}"]
            val retention = if (st?.lastReviewedAt == null) 1.0 else RetentionEngine.calculateRetention(st.stabilityDays, st.lastReviewedAt, now, profile)
            val wordPhrases = phrasesByWord[w.id].orEmpty().map { p ->
                val pst = stateMap["${StudyItemType.PHRASE.key}:${p.id}"]
                val pRet = if (pst?.lastReviewedAt == null) 1.0 else RetentionEngine.calculateRetention(pst.stabilityDays, pst.lastReviewedAt, now, profile)
                PhraseItemUi(
                    id = p.id,
                    wordId = p.wordId,
                    phrase = p.phrase,
                    meaningZh = p.meaningZh,
                    examples = parseSentences(p.examplesJson),
                    inLearningPlan = pst?.inLearningPlan ?: true,
                    reviewMode = ReviewMode.fromKey(pst?.reviewMode ?: ReviewMode.SYSTEM_CURVE.key),
                    retention = pRet,
                    customReviewAt = pst?.customReviewAt,
                    aiGenerated = p.aiGenerated
                )
            }
            val wordIdioms = idiomsByWord[w.id].orEmpty().map { idm ->
                val ist = stateMap["${StudyItemType.IDIOM.key}:${idm.id}"]
                val iRet = if (ist?.lastReviewedAt == null) 1.0 else RetentionEngine.calculateRetention(ist.stabilityDays, ist.lastReviewedAt, now, profile)
                IdiomItemUi(
                    id = idm.id,
                    wordId = idm.wordId,
                    idiom = idm.idiom,
                    meaningZh = idm.meaningZh,
                    examples = parseSentences(idm.examplesJson),
                    originCached = idm.originCached,
                    inLearningPlan = ist?.inLearningPlan ?: true,
                    reviewMode = ReviewMode.fromKey(ist?.reviewMode ?: ReviewMode.SYSTEM_CURVE.key),
                    retention = iRet,
                    customReviewAt = ist?.customReviewAt,
                    aiGenerated = idm.aiGenerated
                )
            }
            val primaryEx = if (w.exampleEn.isNotBlank()) SentencePair(w.exampleEn, w.exampleZh) else null
            val parsedSenses = parseSenses(w.sensesJson).ifEmpty {
                inferFallbackSenses(w.partOfSpeech, w.meaningZh, w.meaningEn)
            }
            val parsedForms = parseWordForms(w.wordFormsJson)
            cards += StudyCardItem(
                itemType = StudyItemType.WORD,
                itemId = w.id,
                wordbookId = w.wordbookId,
                title = w.word,
                phoneticUk = w.phoneticUk,
                phoneticUs = w.phoneticUs,
                partOfSpeech = w.partOfSpeech,
                meaningZh = w.meaningZh,
                meaningEn = w.meaningEn,
                senses = parsedSenses,
                wordForms = parsedForms,
                primaryExample = primaryEx,
                extraExamples = parseSentences(w.extraExamplesJson),
                rootSummary = w.rootSummary,
                phrases = wordPhrases,
                idioms = wordIdioms,
                inLearningPlan = st?.inLearningPlan ?: true,
                reviewMode = ReviewMode.fromKey(st?.reviewMode ?: ReviewMode.SYSTEM_CURVE.key),
                retention = retention,
                stabilityDays = st?.stabilityDays ?: 0.0,
                reviewCount = st?.reviewCount ?: 0,
                lastReviewedAt = st?.lastReviewedAt,
                customReviewAt = st?.customReviewAt,
                customLabel = st?.customLabel,
                pendingPostExpiryChoice = st?.pendingPostExpiryChoice ?: false,
                isStarred = w.isStarred,
                isNew = (st?.reviewCount ?: 0) == 0
            )
        }

        for (p in phrases) {
            val parent = wordMap[p.wordId] ?: continue
            val st = stateMap["${StudyItemType.PHRASE.key}:${p.id}"]
            val retention = if (st?.lastReviewedAt == null) 1.0 else RetentionEngine.calculateRetention(st.stabilityDays, st.lastReviewedAt, now, profile)
            val examples = parseSentences(p.examplesJson)
            cards += StudyCardItem(
                itemType = StudyItemType.PHRASE,
                itemId = p.id,
                wordbookId = parent.wordbookId,
                title = p.phrase,
                subtitleParentWord = parent.word,
                partOfSpeech = "phrase",
                meaningZh = p.meaningZh,
                primaryExample = examples.firstOrNull(),
                extraExamples = examples.drop(1),
                inLearningPlan = st?.inLearningPlan ?: true,
                reviewMode = ReviewMode.fromKey(st?.reviewMode ?: ReviewMode.SYSTEM_CURVE.key),
                retention = retention,
                stabilityDays = st?.stabilityDays ?: 0.0,
                reviewCount = st?.reviewCount ?: 0,
                lastReviewedAt = st?.lastReviewedAt,
                customReviewAt = st?.customReviewAt,
                customLabel = st?.customLabel,
                pendingPostExpiryChoice = st?.pendingPostExpiryChoice ?: false,
                isNew = (st?.reviewCount ?: 0) == 0
            )
        }

        for (idm in idioms) {
            val parent = wordMap[idm.wordId] ?: continue
            val st = stateMap["${StudyItemType.IDIOM.key}:${idm.id}"]
            val retention = if (st?.lastReviewedAt == null) 1.0 else RetentionEngine.calculateRetention(st.stabilityDays, st.lastReviewedAt, now, profile)
            val examples = parseSentences(idm.examplesJson)
            cards += StudyCardItem(
                itemType = StudyItemType.IDIOM,
                itemId = idm.id,
                wordbookId = parent.wordbookId,
                title = idm.idiom,
                subtitleParentWord = parent.word,
                partOfSpeech = "idiom",
                meaningZh = idm.meaningZh,
                primaryExample = examples.firstOrNull(),
                extraExamples = examples.drop(1),
                idiomOriginCached = idm.originCached,
                inLearningPlan = st?.inLearningPlan ?: true,
                reviewMode = ReviewMode.fromKey(st?.reviewMode ?: ReviewMode.SYSTEM_CURVE.key),
                retention = retention,
                stabilityDays = st?.stabilityDays ?: 0.0,
                reviewCount = st?.reviewCount ?: 0,
                lastReviewedAt = st?.lastReviewedAt,
                customReviewAt = st?.customReviewAt,
                customLabel = st?.customLabel,
                pendingPostExpiryChoice = st?.pendingPostExpiryChoice ?: false,
                isNew = (st?.reviewCount ?: 0) == 0
            )
        }

        return cards
    }

    private fun parseSentences(raw: String): List<SentencePair> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<SentencePair>>(raw) }.getOrDefault(emptyList())
    }

    private fun parseSenses(raw: String): List<WordSenseItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<WordSenseItem>>(raw) }.getOrDefault(emptyList())
    }

    private fun parseWordForms(raw: String): List<WordFormItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<WordFormItem>>(raw) }.getOrDefault(emptyList())
    }

    /**
     * Automatically structures raw semicolon-separated Chinese glosses from online wordbooks
     * into multi-sense cards with first-pass COMMON / RARE tags even before AI deep enrichment.
     */
    private fun inferFallbackSenses(pos: String, meaningZh: String, meaningEn: String): List<WordSenseItem> {
        val parts = meaningZh.split('；', ';').map { it.trim() }.filter { it.isNotBlank() }
        if (parts.size <= 1) return emptyList()
        return parts.take(5).mapIndexed { idx, segment ->
            val m = Regex("^([a-zA-Z]{1,5}\\.(?:/[a-zA-Z]{1,5}\\.)?)\\s*(.+)$").find(segment)
            val segPos = m?.groupValues?.getOrNull(1) ?: if (idx == 0) pos else ""
            val segMeaning = m?.groupValues?.getOrNull(2)?.trim() ?: segment
            WordSenseItem(
                partOfSpeech = segPos,
                meaningZh = segMeaning,
                meaningEn = if (idx == 0) meaningEn else "",
                tag = when {
                    idx == 0 -> "COMMON"
                    idx >= 2 -> "RARE"
                    else -> "NORMAL"
                }
            )
        }
    }

    private fun todayDateKey(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    private fun computeStreakDays(logs: List<StudyLogEntity>): Int {
        if (logs.isEmpty()) return 0
        val activeDates = logs.map { it.dateKey }.toSet()
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var streak = 0
        // If user hasn't studied today yet, count streak ending yesterday
        if (sdf.format(cal.time) !in activeDates) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (sdf.format(cal.time) in activeDates) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun computeRecent7Days(logs: List<StudyLogEntity>): List<Pair<String, Int>> {
        val byDate = logs.groupBy { it.dateKey }
            .mapValues { (_, items) -> items.map { "${it.itemType}:${it.itemId}" }.toSet().size }
        val cal = Calendar.getInstance()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("MM/dd", Locale.US)
        val list = mutableListOf<Pair<String, Int>>()
        for (offset in 6 downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = keyFmt.format(c.time)
            list += labelFmt.format(c.time) to (byDate[key] ?: 0)
        }
        return list
    }
}
