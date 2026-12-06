package com.momeword.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.momeword.app.MomeWordApp
import com.momeword.app.data.local.WordEntity
import com.momeword.app.data.ai.AiAssistantClient
import com.momeword.app.data.online.OnlineWordbookCatalogItem
import com.momeword.app.data.repository.StudyQueueScope
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.AiAssociationResult
import com.momeword.app.domain.model.AiProviderPreset
import com.momeword.app.domain.model.AppIconStyle
import com.momeword.app.domain.model.ChatMessageUi
import com.momeword.app.domain.model.DashboardStatsUi
import com.momeword.app.domain.model.DictionaryLookupResult
import com.momeword.app.domain.model.IdiomItemUi
import com.momeword.app.domain.model.LookupSuggestionItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.StudySessionMode
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.domain.model.TodayReviewedItemUi
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.domain.model.WordbookSummaryUi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IdiomOriginModalState(
    val idiomId: Long,
    val idiomText: String,
    val meaningZh: String,
    val parentWord: String,
    val isLoading: Boolean = false,
    val originText: String? = null,
    val errorMessage: String? = null
)

data class StudyUiState(
    val isActive: Boolean = false,
    val isLoadingQueue: Boolean = false,
    val queue: List<StudyCardItem> = emptyList(),
    val currentIndex: Int = 0,
    val isRevealed: Boolean = false,
    val sessionMode: StudySessionMode = StudySessionMode.CARD_RECALL,
    val spellingInput: String = "",
    val spellingChecked: Boolean = false,
    val spellingCorrect: Boolean = false,
    val sessionReviewedCount: Int = 0,
    val sessionFinished: Boolean = false,
    val dailyGoalJustReached: Boolean = false,
    // AI "联想" state (persistent inline view so users never need a second click!)
    val isAssociationThinking: Boolean = false,
    val currentWordHasCachedAssociation: Boolean = false,
    val currentCardCachedAssociation: AiAssociationResult? = null,
    val activeAssociationSheet: AiAssociationResult? = null,
    val irisBloomTrigger: Int = 0,
    // AI "问起源" state
    val idiomOriginModal: IdiomOriginModalState? = null,
    // Auto free-dictionary hydration state (zero API Key needed!)
    val isAutoHydrating: Boolean = false,
    // AI enrichment state for deeper AI supplementation
    val isEnrichingWord: Boolean = false,
    // Post-expiry re-decision modal
    val postExpiryPromptCard: StudyCardItem? = null,
    // Unconfigured AI prompt
    val aiNotConfiguredFeature: String? = null
) {
    val currentCard: StudyCardItem?
        get() = queue.getOrNull(currentIndex)
}

class MomeWordViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as MomeWordApp).container
    private val repo = container.repository
    private val settingsRepo = container.settingsRepository
    private val appIconManager = container.appIconManager
    private val pronunciation = container.pronunciationManager

    val onlineCatalog: List<OnlineWordbookCatalogItem> = repo.onlineFetcher.catalog

    private val _downloadingBookId = MutableStateFlow<String?>(null)
    val downloadingBookId: StateFlow<String?> = _downloadingBookId.asStateFlow()

    val settings: StateFlow<UserSettingsUi> = settingsRepo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettingsUi()
    )

    // Null until DataStore delivers the persisted value -> prevents any onboarding flash on returning launch
    val onboardingCompleted: StateFlow<Boolean?> = settingsRepo.onboardingCompletedFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val dashboard: StateFlow<DashboardStatsUi?> = repo.observeDashboardStats().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val wordbooks: StateFlow<List<WordbookSummaryUi>> = repo.observeWordbookSummaries().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val allCards: StateFlow<List<StudyCardItem>> = repo.observeAllStudyCards().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val todayReviewedItems: StateFlow<List<TodayReviewedItemUi>> = repo.observeTodayReviewedItems().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private val _studyState = MutableStateFlow(StudyUiState())
    val studyState: StateFlow<StudyUiState> = _studyState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _aiTestStatus = MutableStateFlow<String?>(null)
    val aiTestStatus: StateFlow<String?> = _aiTestStatus.asStateFlow()

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    // ---- Dictionary Lookup State ("查词与生词本") ----
    private val _lookupQuery = MutableStateFlow("")
    val lookupQuery: StateFlow<String> = _lookupQuery.asStateFlow()

    private val _lookupSuggestions = MutableStateFlow<List<LookupSuggestionItem>>(emptyList())
    val lookupSuggestions: StateFlow<List<LookupSuggestionItem>> = _lookupSuggestions.asStateFlow()

    private var lookupSuggestJob: Job? = null

    private val _lookupResult = MutableStateFlow<DictionaryLookupResult?>(null)
    val lookupResult: StateFlow<DictionaryLookupResult?> = _lookupResult.asStateFlow()

    private val _isLookingUp = MutableStateFlow(false)
    val isLookingUp: StateFlow<Boolean> = _isLookingUp.asStateFlow()

    private val _lookupError = MutableStateFlow<String?>(null)
    val lookupError: StateFlow<String?> = _lookupError.asStateFlow()

    // ---- AI Tutor Chat State ("AI 助手") ----
    val chatMessages: StateFlow<List<ChatMessageUi>> = repo.observeChatMessages().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private val _includeStudyContextInChat = MutableStateFlow(true)
    val includeStudyContextInChat: StateFlow<Boolean> = _includeStudyContextInChat.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    fun refreshElapsedCustomSchedules() {
        viewModelScope.launch {
            repo.markElapsedCustomSchedules()
        }
    }

    fun startStudySession(
        scope: StudyQueueScope = StudyQueueScope.DAILY_MIX,
        focusItem: Pair<StudyItemType, Long>? = null,
        sessionMode: StudySessionMode = StudySessionMode.CARD_RECALL
    ) {
        viewModelScope.launch {
            _studyState.update {
                it.copy(
                    isActive = true,
                    isLoadingQueue = true,
                    sessionFinished = false,
                    dailyGoalJustReached = false,
                    sessionMode = sessionMode,
                    isRevealed = false,
                    spellingInput = "",
                    spellingChecked = false,
                    activeAssociationSheet = null,
                    idiomOriginModal = null,
                    postExpiryPromptCard = null
                )
            }
            val queue = repo.buildStudyQueue(scope, focusItem)
            val first = queue.firstOrNull()
            val cachedAssoc = if (first != null) {
                val wKey = if (first.itemType == StudyItemType.WORD) first.title else (first.subtitleParentWord ?: first.title)
                repo.getCachedAssociation(wKey)
            } else null

            _studyState.update {
                it.copy(
                    isLoadingQueue = false,
                    queue = queue,
                    currentIndex = 0,
                    sessionFinished = queue.isEmpty(),
                    currentWordHasCachedAssociation = cachedAssoc != null,
                    currentCardCachedAssociation = cachedAssoc
                )
            }
            if (first != null && settings.value.autoPronounce) {
                speak(first.title)
            }
            if (queue.isNotEmpty()) {
                hydrateCurrentAndPrefetch(queue, 0)
            }
        }
    }

    private fun hydrateCurrentAndPrefetch(queue: List<StudyCardItem>, index: Int) {
        val current = queue.getOrNull(index)
        if (current != null && current.itemType == StudyItemType.WORD) {
            val missingBasic = current.meaningEn.isBlank() || current.primaryExample == null || current.phrases.isEmpty() || current.wordForms.isEmpty()
            if (missingBasic) {
                viewModelScope.launch {
                    _studyState.update { it.copy(isAutoHydrating = true) }
                    val updated = repo.hydrateWordFromFreeDictionaryIfNeeded(current.itemId)
                    if (updated) {
                        val refreshed = repo.loadCardById(StudyItemType.WORD, current.itemId)
                        if (refreshed != null) {
                            _studyState.update { st ->
                                st.copy(
                                    isAutoHydrating = false,
                                    queue = st.queue.map { c ->
                                        if (c.itemType == StudyItemType.WORD && c.itemId == current.itemId) refreshed else c
                                    }
                                )
                            }
                        } else {
                            _studyState.update { it.copy(isAutoHydrating = false) }
                        }
                    } else {
                        _studyState.update { it.copy(isAutoHydrating = false) }
                    }
                }
            }
        }
        // Silently prefetch next 2 upcoming words in queue so card transitions are instantaneous!
        listOf(index + 1, index + 2).forEach { nextIdx ->
            val upcoming = queue.getOrNull(nextIdx)
            if (upcoming != null && upcoming.itemType == StudyItemType.WORD) {
                viewModelScope.launch {
                    val updated = repo.hydrateWordFromFreeDictionaryIfNeeded(upcoming.itemId)
                    if (updated) {
                        val refreshed = repo.loadCardById(StudyItemType.WORD, upcoming.itemId)
                        if (refreshed != null) {
                            _studyState.update { st ->
                                st.copy(
                                    queue = st.queue.map { c ->
                                        if (c.itemType == StudyItemType.WORD && c.itemId == upcoming.itemId) refreshed else c
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun exitStudySession() {
        _studyState.update { it.copy(isActive = false, postExpiryPromptCard = null, activeAssociationSheet = null, idiomOriginModal = null) }
    }

    fun switchStudyMode(mode: StudySessionMode) {
        _studyState.update {
            it.copy(
                sessionMode = mode,
                spellingInput = "",
                spellingChecked = false,
                spellingCorrect = false
            )
        }
    }

    fun updateSpellingInput(text: String) {
        _studyState.update { it.copy(spellingInput = text, spellingChecked = false) }
    }

    fun checkSpelling() {
        val card = _studyState.value.currentCard ?: return
        val input = _studyState.value.spellingInput.trim()
        val correct = input.equals(card.title.trim(), ignoreCase = true)
        _studyState.update {
            it.copy(
                spellingChecked = true,
                spellingCorrect = correct,
                isRevealed = true
            )
        }
        speak(card.title)
    }

    fun revealCurrentCard() {
        _studyState.update { it.copy(isRevealed = true) }
    }

    fun submitRating(rating: RecallRating) {
        val state = _studyState.value
        val card = state.currentCard ?: return
        viewModelScope.launch {
            val prevTodayCount = dashboard.value?.todayCompletedCount ?: 0
            val goal = settings.value.dailyGoal
            val wasExpiredCustom = repo.recordRecallRating(card, rating, state.sessionMode)

            // Refresh card copy with updated retention for post-expiry dialog
            val refreshedCard = repo.loadCardById(card.itemType, card.itemId) ?: card
            val reachedGoalNow = prevTodayCount < goal && (prevTodayCount + 1) >= goal

            if (wasExpiredCustom) {
                // Immediately prompt the user for the next-round plan after reviewing an expired custom item!
                _studyState.update {
                    it.copy(
                        postExpiryPromptCard = refreshedCard,
                        sessionReviewedCount = it.sessionReviewedCount + 1,
                        dailyGoalJustReached = it.dailyGoalJustReached || reachedGoalNow
                    )
                }
            } else {
                advanceToNextCard(
                    incrementReviewed = true,
                    reachedGoalNow = reachedGoalNow,
                    requeueForgotCard = if (rating == RecallRating.FORGOT) refreshedCard else null
                )
            }
        }
    }

    fun resolvePostExpirySchedule(
        card: StudyCardItem,
        inPlan: Boolean,
        reviewMode: ReviewMode,
        customAt: Long? = null,
        customLabel: String? = null
    ) {
        viewModelScope.launch {
            repo.updateItemSchedule(
                itemType = card.itemType,
                itemId = card.itemId,
                inLearningPlan = inPlan,
                reviewMode = reviewMode,
                customReviewAt = customAt,
                customLabel = customLabel
            )
            _studyState.update { it.copy(postExpiryPromptCard = null) }
            val msg = when (reviewMode) {
                ReviewMode.CUSTOM_SCHEDULE -> "已重新定时：${customLabel ?: "自定义时间"}"
                ReviewMode.SYSTEM_CURVE -> "已切回系统记忆曲线托管"
                ReviewMode.NONE -> "已移出学习计划并关闭提醒"
            }
            _toastEvents.tryEmit(msg)
            advanceToNextCard(incrementReviewed = false, reachedGoalNow = false, requeueForgotCard = null)
        }
    }

    fun dismissPostExpiryWithoutChange() {
        _studyState.update { it.copy(postExpiryPromptCard = null) }
        advanceToNextCard(incrementReviewed = false, reachedGoalNow = false, requeueForgotCard = null)
    }

    private fun advanceToNextCard(
        incrementReviewed: Boolean,
        reachedGoalNow: Boolean,
        requeueForgotCard: StudyCardItem?
    ) {
        viewModelScope.launch {
            val cur = _studyState.value
            val updatedQueue = cur.queue.toMutableList()
            if (requeueForgotCard != null && updatedQueue.size > cur.currentIndex + 1) {
                // Reinsert forgotten card 3 slots later for active recall reinforcement (like 不背单词)
                val insertPos = (cur.currentIndex + 3).coerceAtMost(updatedQueue.size)
                updatedQueue.add(insertPos, requeueForgotCard)
            }
            val nextIdx = cur.currentIndex + 1
            if (nextIdx >= updatedQueue.size) {
                _studyState.update {
                    it.copy(
                        queue = updatedQueue,
                        sessionReviewedCount = if (incrementReviewed) it.sessionReviewedCount + 1 else it.sessionReviewedCount,
                        sessionFinished = true,
                        dailyGoalJustReached = it.dailyGoalJustReached || reachedGoalNow,
                        isRevealed = false,
                        spellingInput = "",
                        spellingChecked = false
                    )
                }
            } else {
                val nextCard = updatedQueue[nextIdx]
                val wKey = if (nextCard.itemType == StudyItemType.WORD) nextCard.title else (nextCard.subtitleParentWord ?: nextCard.title)
                val cachedAssoc = repo.getCachedAssociation(wKey)
                _studyState.update {
                    it.copy(
                        queue = updatedQueue,
                        currentIndex = nextIdx,
                        sessionReviewedCount = if (incrementReviewed) it.sessionReviewedCount + 1 else it.sessionReviewedCount,
                        dailyGoalJustReached = it.dailyGoalJustReached || reachedGoalNow,
                        isRevealed = false,
                        spellingInput = "",
                        spellingChecked = false,
                        spellingCorrect = false,
                        currentWordHasCachedAssociation = cachedAssoc != null,
                        currentCardCachedAssociation = cachedAssoc,
                        isAssociationThinking = false
                    )
                }
                if (settings.value.autoPronounce) {
                    speak(nextCard.title)
                }
                hydrateCurrentAndPrefetch(updatedQueue, nextIdx)
            }
        }
    }

    fun triggerAssociation(forceRegenerate: Boolean = false) {
        if (_studyState.value.isAssociationThinking) return
        val card = _studyState.value.currentCard ?: return
        val targetWord = if (card.itemType == StudyItemType.WORD) card.title else (card.subtitleParentWord ?: card.title)
        viewModelScope.launch {
            if (!forceRegenerate) {
                val cached = repo.getCachedAssociation(targetWord)
                if (cached != null) {
                    _studyState.update {
                        it.copy(
                            isRevealed = true,
                            currentCardCachedAssociation = cached,
                            activeAssociationSheet = cached,
                            currentWordHasCachedAssociation = true,
                            irisBloomTrigger = it.irisBloomTrigger + 1
                        )
                    }
                    return@launch
                }
            }
            val latestConfig = settingsRepo.getCurrentSettings().aiConfig
            if (!latestConfig.isConfigured) {
                _studyState.update { it.copy(aiNotConfiguredFeature = "联想记忆") }
                return@launch
            }
            _studyState.update { it.copy(isAssociationThinking = true) }
            val result = repo.fetchWordAssociation(
                word = targetWord,
                meaningZh = card.meaningZh,
                rootHint = card.rootSummary,
                forceRegenerate = forceRegenerate
            )
            result.onSuccess { assoc ->
                _studyState.update {
                    it.copy(
                        isAssociationThinking = false,
                        isRevealed = true,
                        currentWordHasCachedAssociation = assoc.rawFallback.isBlank(),
                        currentCardCachedAssociation = assoc,
                        activeAssociationSheet = assoc,
                        irisBloomTrigger = it.irisBloomTrigger + 1
                    )
                }
            }.onFailure { err ->
                _studyState.update { it.copy(isAssociationThinking = false) }
                if (err.message == "API_KEY_NOT_CONFIGURED") {
                    _studyState.update { it.copy(aiNotConfiguredFeature = "联想记忆") }
                } else {
                    _toastEvents.tryEmit("联想请求失败：${err.message ?: "请检查网络与 API 配置"}")
                }
            }
        }
    }

    fun dismissAssociationSheet() {
        _studyState.update { it.copy(activeAssociationSheet = null) }
    }

    fun triggerIdiomOrigin(
        idiomId: Long,
        idiomText: String,
        meaningZh: String,
        parentWord: String,
        cachedOrigin: String?,
        forceRegenerate: Boolean = false
    ) {
        viewModelScope.launch {
            val cleanedCached = cachedOrigin?.let { AiAssistantClient.sanitizeIdiomOrigin(it) }.orEmpty()
            if (!forceRegenerate && cleanedCached.isNotBlank()) {
                _studyState.update {
                    it.copy(
                        idiomOriginModal = IdiomOriginModalState(
                            idiomId = idiomId,
                            idiomText = idiomText,
                            meaningZh = meaningZh,
                            parentWord = parentWord,
                            isLoading = false,
                            originText = cleanedCached
                        )
                    )
                }
                return@launch
            }
            if (!settings.value.aiConfig.isConfigured) {
                _studyState.update { it.copy(aiNotConfiguredFeature = "俗语问起源") }
                return@launch
            }
            _studyState.update {
                it.copy(
                    idiomOriginModal = IdiomOriginModalState(
                        idiomId = idiomId,
                        idiomText = idiomText,
                        meaningZh = meaningZh,
                        parentWord = parentWord,
                        isLoading = true,
                        originText = null
                    )
                )
            }
            val result = repo.fetchIdiomOrigin(idiomId, idiomText, meaningZh, parentWord, forceRegenerate)
            result.onSuccess { origin ->
                _studyState.update { st ->
                    // Also refresh current card cache in queue
                    val refreshedQueue = st.queue.map { c ->
                        if (c.itemType == StudyItemType.IDIOM && c.itemId == idiomId) {
                            c.copy(idiomOriginCached = origin)
                        } else if (c.itemType == StudyItemType.WORD) {
                            c.copy(idioms = c.idioms.map { idm ->
                                if (idm.id == idiomId) idm.copy(originCached = origin) else idm
                            })
                        } else c
                    }
                    st.copy(
                        queue = refreshedQueue,
                        idiomOriginModal = st.idiomOriginModal?.copy(isLoading = false, originText = origin, errorMessage = null)
                    )
                }
            }.onFailure { err ->
                if (err.message == "API_KEY_NOT_CONFIGURED") {
                    _studyState.update { it.copy(idiomOriginModal = null, aiNotConfiguredFeature = "俗语问起源") }
                } else {
                    _studyState.update { st ->
                        st.copy(
                            idiomOriginModal = st.idiomOriginModal?.copy(
                                isLoading = false,
                                errorMessage = "起源溯源失败：${err.message ?: "请检查 API 配置"}"
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissIdiomOriginModal() {
        _studyState.update { it.copy(idiomOriginModal = null) }
    }

    fun enrichCurrentWordWithAi() {
        val card = _studyState.value.currentCard ?: return
        if (card.itemType != StudyItemType.WORD) return
        if (!settings.value.aiConfig.isConfigured) {
            _studyState.update { it.copy(aiNotConfiguredFeature = "AI 补全词组与俗语") }
            return
        }
        viewModelScope.launch {
            _studyState.update { it.copy(isEnrichingWord = true) }
            val res = repo.enrichWordWithAi(card.itemId)
            res.onSuccess { msg ->
                val refreshed = repo.loadCardById(StudyItemType.WORD, card.itemId)
                _studyState.update { st ->
                    val newQueue = if (refreshed != null) {
                        st.queue.map { if (it.itemType == StudyItemType.WORD && it.itemId == card.itemId) refreshed else it }
                    } else st.queue
                    st.copy(isEnrichingWord = false, queue = newQueue)
                }
                _toastEvents.tryEmit(msg)
            }.onFailure { err ->
                _studyState.update { it.copy(isEnrichingWord = false) }
                _toastEvents.tryEmit("补全失败：${err.message ?: "网络异常"}")
            }
        }
    }

    fun dismissAiNotConfiguredDialog() {
        _studyState.update { it.copy(aiNotConfiguredFeature = null) }
    }

    fun updateItemSchedule(
        itemType: StudyItemType,
        itemId: Long,
        inPlan: Boolean,
        reviewMode: ReviewMode,
        customAt: Long?,
        customLabel: String?
    ) {
        viewModelScope.launch {
            repo.updateItemSchedule(itemType, itemId, inPlan, reviewMode, customAt, customLabel)
            // Refresh card inside active study queue if present
            val refreshed = repo.loadCardById(itemType, itemId)
            if (refreshed != null) {
                _studyState.update { st ->
                    val newQueue = st.queue.map { c ->
                        if (c.itemType == itemType && c.itemId == itemId) refreshed
                        else if (c.itemType == StudyItemType.WORD && itemType == StudyItemType.PHRASE) {
                            c.copy(phrases = c.phrases.map { p ->
                                if (p.id == itemId) p.copy(inLearningPlan = inPlan, reviewMode = reviewMode, customReviewAt = customAt) else p
                            })
                        } else if (c.itemType == StudyItemType.WORD && itemType == StudyItemType.IDIOM) {
                            c.copy(idioms = c.idioms.map { idm ->
                                if (idm.id == itemId) idm.copy(inLearningPlan = inPlan, reviewMode = reviewMode, customReviewAt = customAt) else idm
                            })
                        } else c
                    }
                    st.copy(queue = newQueue)
                }
            }
            val summary = when {
                !inPlan && reviewMode == ReviewMode.CUSTOM_SCHEDULE -> "已移出日常学习计划，并保留独立提醒（${customLabel ?: "自定义"}）"
                !inPlan && reviewMode == ReviewMode.NONE -> "已移出学习计划"
                reviewMode == ReviewMode.CUSTOM_SCHEDULE -> "已设为自由定时提醒（${customLabel ?: "自定义"}）"
                reviewMode == ReviewMode.SYSTEM_CURVE -> "已交由系统记忆曲线托管"
                else -> "已更新复习计划"
            }
            _toastEvents.tryEmit(summary)
        }
    }

    fun snoozeCustomItem(itemType: StudyItemType, itemId: Long, delayMinutes: Long, label: String) {
        viewModelScope.launch {
            repo.snoozeCustomItem(itemType, itemId, delayMinutes, label)
            _toastEvents.tryEmit("已顺延提醒：$label")
        }
    }

    fun toggleStarCurrentWord() {
        val card = _studyState.value.currentCard ?: return
        if (card.itemType != StudyItemType.WORD) return
        val next = !card.isStarred
        viewModelScope.launch {
            repo.toggleStarred(card.itemId, next)
            _studyState.update { st ->
                st.copy(queue = st.queue.map {
                    if (it.itemType == StudyItemType.WORD && it.itemId == card.itemId) it.copy(isStarred = next) else it
                })
            }
        }
    }

    fun speak(text: String, accentOverride: AccentPreference? = null) {
        val accent = accentOverride ?: settings.value.accentPreference
        pronunciation.speakWordOrPhrase(text, accent)
    }

    fun speakSentence(sentence: String) {
        pronunciation.speakSentence(sentence, settings.value.accentPreference)
    }

    // Wordbooks
    fun selectWordbook(id: Long) {
        viewModelScope.launch {
            repo.selectWordbook(id)
            _toastEvents.tryEmit("已切换当前词书")
        }
    }

    fun deleteWordbook(id: Long) {
        viewModelScope.launch {
            repo.deleteWordbook(id)
            _toastEvents.tryEmit("已删除词书")
        }
    }

    fun importWordbook(uri: Uri) {
        viewModelScope.launch {
            val res = repo.importWordbookFromUri(uri)
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit("导入失败：${it.message ?: "文件格式不受支持"}") }
        }
    }

    fun downloadOnlineCatalogBook(item: OnlineWordbookCatalogItem) {
        if (_downloadingBookId.value != null) return
        viewModelScope.launch {
            _downloadingBookId.value = item.id
            val res = repo.downloadOnlineCatalogBook(item)
            _downloadingBookId.value = null
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit("联网下载失败：${it.message ?: "请检查网络连接"}") }
        }
    }

    fun downloadCustomOnlineUrl(url: String, customName: String) {
        if (_downloadingBookId.value != null) return
        viewModelScope.launch {
            _downloadingBookId.value = "custom_url"
            val res = repo.downloadCustomOnlineWordbook(url, customName)
            _downloadingBookId.value = null
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit("链接导入失败：${it.message ?: "请检查链接与格式"}") }
        }
    }

    fun applyAppIcon(style: AppIconStyle) {
        viewModelScope.launch {
            appIconManager.applyIcon(style)
            settingsRepo.updateAppIconStyle(style)
            _toastEvents.tryEmit("已切换桌面图标为「${style.labelZh}」（系统桌面通常 1–3 秒刷新）")
        }
    }

    fun importCustomAppIcon(uri: Uri) {
        viewModelScope.launch {
            val res = appIconManager.importCustomIconFromUri(uri)
            res.onSuccess { savedPath ->
                settingsRepo.updateCustomIcon(savedPath, System.currentTimeMillis())
                _toastEvents.tryEmit("图片已导入并居中裁切，点击「添加到手机桌面」即可生成自定义图标")
            }.onFailure { err ->
                _toastEvents.tryEmit("导入图片失败：${err.message ?: "请换一张 JPG/PNG 图片重试"}")
            }
        }
    }

    fun updateCustomAppIconLabel(label: String) {
        viewModelScope.launch {
            settingsRepo.updateCustomIconLabel(label)
        }
    }

    fun pinCustomAppIconToHome(label: String, preventCrop: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateCustomIconLabel(label)
            val res = appIconManager.pinCustomImageShortcut(label, preventCrop)
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit(it.message ?: "创建桌面自定义图标失败") }
        }
    }

    fun clearCustomAppIcon() {
        viewModelScope.launch {
            appIconManager.clearCustomIcon()
            settingsRepo.clearCustomIcon()
            _toastEvents.tryEmit("已清除导入的自定义图标图片")
        }
    }

    // ---- Dictionary Lookup & Vocabulary Notebook ----

    fun updateLookupQuery(q: String) {
        _lookupQuery.value = q
        _lookupError.value = null
        // Clear previous lookup card as soon as user edits into a different word so live suggestions appear!
        val currentResultWord = _lookupResult.value?.word
        if (currentResultWord != null && !currentResultWord.equals(q.trim(), ignoreCase = true)) {
            _lookupResult.value = null
        }
        lookupSuggestJob?.cancel()
        val trimmed = q.trim()
        if (trimmed.isBlank()) {
            _lookupResult.value = null
            _lookupSuggestions.value = emptyList()
            return
        }
        lookupSuggestJob = viewModelScope.launch {
            val localHits = repo.searchLocalSuggestions(trimmed)
            _lookupSuggestions.value = localHits
            delay(180)
            val onlineHits = repo.searchOnlineSuggestions(trimmed)
            // Merge cleanly: exact match first, then local + online deduplicated by lowercase word
            val merged = LinkedHashMap<String, LookupSuggestionItem>()
            localHits.forEach { merged.putIfAbsent(it.word.lowercase(), it) }
            onlineHits.forEach { merged.putIfAbsent(it.word.lowercase(), it) }
            val ordered = merged.values.sortedByDescending { it.word.equals(trimmed, ignoreCase = true) }
            if (_lookupQuery.value.trim().equals(trimmed, ignoreCase = true)) {
                _lookupSuggestions.value = ordered.take(10)
            }
        }
    }

    fun performLookup(q: String = _lookupQuery.value) {
        val clean = q.trim()
        if (clean.isBlank()) return
        _lookupQuery.value = clean
        viewModelScope.launch {
            _isLookingUp.value = true
            _lookupError.value = null
            val res = repo.lookupWord(clean)
            _isLookingUp.value = false
            res.onSuccess { _lookupResult.value = it }
                .onFailure { _lookupError.value = it.message ?: "未查到结果" }
        }
    }

    fun performAiDeepLookup(q: String = _lookupQuery.value) {
        val clean = q.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val latestConfig = settingsRepo.getCurrentSettings().aiConfig
            if (!latestConfig.isConfigured) {
                _lookupError.value = "尚未配置 AI 学习助手，请先在「设置 -> 配置学习助手」填入 API Key。"
                return@launch
            }
            _isLookingUp.value = true
            _lookupError.value = null
            val res = repo.lookupWordWithAi(clean)
            _isLookingUp.value = false
            res.onSuccess { _lookupResult.value = it }
                .onFailure { _lookupError.value = "AI 深度查词失败：${it.message ?: "请检查网络"}" }
        }
    }

    fun addLookupResultToNotebook(item: DictionaryLookupResult) {
        viewModelScope.launch {
            val res = repo.addLookupResultToNotebook(item)
            res.onSuccess { msg ->
                _lookupResult.value = item.copy(alreadyInNotebook = true)
                _toastEvents.tryEmit(msg)
            }.onFailure { err ->
                _toastEvents.tryEmit("加入生词本失败：${err.message ?: "未知错误"}")
            }
        }
    }

    fun clearLookupState() {
        _lookupQuery.value = ""
        _lookupSuggestions.value = emptyList()
        _lookupResult.value = null
        _lookupError.value = null
    }

    // ---- AI Tutor Chat ----

    fun toggleChatStudyContext(enabled: Boolean) {
        _includeStudyContextInChat.value = enabled
    }

    fun sendChatMessage(text: String) {
        if (_isChatSending.value || text.isBlank()) return
        viewModelScope.launch {
            _isChatSending.value = true
            val res = repo.sendAiChatMessage(text, _includeStudyContextInChat.value)
            _isChatSending.value = false
            res.onFailure { err ->
                _toastEvents.tryEmit("发送失败：${err.message ?: "请检查 AI 配置与网络"}")
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repo.clearChatHistory()
            _toastEvents.tryEmit("已清空 AI 对话记录")
        }
    }

    // ---- Random Dictation Mistakes Sync ----

    fun recordDictationMistakes(mistakes: List<StudyCardItem>) {
        if (mistakes.isEmpty()) return
        viewModelScope.launch {
            mistakes.forEach { card ->
                repo.recordRecallRating(card, RecallRating.FORGOT, StudySessionMode.SPELLING)
            }
            _toastEvents.tryEmit("已将 ${mistakes.size} 个听写错词同步至记忆曲线优先复习")
        }
    }

    // Settings
    fun updateDailyGoal(goal: Int) = viewModelScope.launch { settingsRepo.updateDailyGoal(goal) }
    fun updateRetentionThreshold(th: Float) = viewModelScope.launch { settingsRepo.updateRetentionThreshold(th) }
    fun updateIncludePhrases(include: Boolean) = viewModelScope.launch { settingsRepo.updateIncludePhrases(include) }
    fun updateIncludeIdioms(include: Boolean) = viewModelScope.launch { settingsRepo.updateIncludeIdioms(include) }
    fun updateTheme(theme: ThemePreference) = viewModelScope.launch { settingsRepo.updateTheme(theme) }
    fun updateAccent(accent: AccentPreference) = viewModelScope.launch { settingsRepo.updateAccent(accent) }
    fun updateAutoPronounce(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateAutoPronounce(enabled) }
    fun updateDnd(enabled: Boolean, startHour: Int, endHour: Int) = viewModelScope.launch {
        settingsRepo.updateDnd(enabled, startHour, endHour)
    }

    fun completeOnboarding() = viewModelScope.launch {
        settingsRepo.setOnboardingCompleted(true)
    }

    fun resetMemoryProfile() = viewModelScope.launch {
        settingsRepo.resetMemoryProfile()
        _toastEvents.tryEmit("个人动态记忆曲线已重置为基准参数")
    }

    fun saveAiConfig(preset: AiProviderPreset, baseUrl: String, modelName: String, apiKey: String) {
        viewModelScope.launch {
            settingsRepo.updateAiConfig(preset, baseUrl, modelName, apiKey)
            _aiTestStatus.value = null
            _toastEvents.tryEmit(if (apiKey.isBlank()) "已清空学习助手密钥" else "学习助手配置已加密保存")
        }
    }

    fun testAiConnection(baseUrl: String, modelName: String, apiKey: String) {
        viewModelScope.launch {
            _isTestingAi.value = true
            _aiTestStatus.value = "正在测试模型连通性…"
            val res = repo.aiClient.testConnection(baseUrl, modelName, apiKey)
            _isTestingAi.value = false
            _aiTestStatus.value = res.fold(
                onSuccess = { it },
                onFailure = { "连接失败：${it.message ?: "请核对 Base URL、Model 与 API Key"}" }
            )
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = repo.exportBackup(uri)
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit("备份失败：${it.message ?: "写入出错"}") }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val res = repo.restoreBackup(uri)
            res.onSuccess { _toastEvents.tryEmit(it) }
                .onFailure { _toastEvents.tryEmit("恢复失败：${it.message ?: "备份文件损坏"}") }
        }
    }

    fun canScheduleExactAlarms(): Boolean = repo.alarmScheduler.canScheduleExactAlarms()

    override fun onCleared() {
        super.onCleared()
        pronunciation.release()
    }
}
