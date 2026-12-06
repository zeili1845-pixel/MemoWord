package com.momeword.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.TodayReviewedItemUi
import com.momeword.app.ui.components.ChromeFloatingSurface
import com.momeword.app.ui.components.LiquidGlassAmbientBackdrop
import com.momeword.app.ui.components.ScheduleEditorSheet
import com.momeword.app.ui.motion.InteractivePredictiveBackOverlay
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.PredictiveOverlayState
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.motion.underlyingRevealLayer
import com.momeword.app.ui.screens.AiAssistantConfigScreen
import com.momeword.app.ui.screens.AiTutorChatScreen
import com.momeword.app.ui.screens.DictationScreen
import com.momeword.app.ui.screens.DictionaryLookupSheet
import com.momeword.app.ui.screens.HomeScreen
import com.momeword.app.ui.screens.OnboardingScreen
import com.momeword.app.ui.screens.ScheduleScreen
import com.momeword.app.ui.screens.SessionCompletePlannerView
import com.momeword.app.ui.screens.SettingsScreen
import com.momeword.app.ui.screens.StudyScreen
import com.momeword.app.ui.screens.WordbooksScreen
import com.momeword.app.ui.theme.MomeTheme
import kotlinx.coroutines.flow.collectLatest

enum class PrimaryTab(val label: String, val icon: ImageVector) {
    HOME("学习", Icons.Outlined.Dashboard),
    AI_CHAT("AI 助手", Icons.Outlined.AutoAwesome),
    SCHEDULE("日程", Icons.Outlined.CalendarMonth),
    SETTINGS("设置", Icons.Outlined.Tune)
}

/**
 * Warm Yellowish-Light Gradient Spectrum (暖阳黄光渐变) for the 4 bottom navigation buttons.
 * Contrasts cleanly against the Dusk Horizon twilight sky to prevent visual fatigue across sessions:
 * Left-to-right sunlit progression: Morning Lemon-Gold -> Sunbeam Yellow -> Honey Candlelight -> Warm Amber-Gold.
 */
private data class WarmTabGradientStop(
    val pillStart: Color,
    val pillEnd: Color,
    val activeInk: Color,
    val dashColor: Color,
    val idleTint: Color
)

@Composable
private fun warmTabGradientStop(tab: PrimaryTab): WarmTabGradientStop {
    val isDark = MomeTheme.palette.isDark
    return if (isDark) {
        when (tab) {
            PrimaryTab.HOME -> WarmTabGradientStop(
                pillStart = Color(0x52FFF0A6),
                pillEnd = Color(0x36F7CE5B),
                activeInk = Color(0xFFFFF09E),
                dashColor = Color(0xFFFFEA80),
                idleTint = Color(0x14FFEFA0)
            )
            PrimaryTab.AI_CHAT -> WarmTabGradientStop(
                pillStart = Color(0x52FFE280),
                pillEnd = Color(0x36F4BC46),
                activeInk = Color(0xFFFFE178),
                dashColor = Color(0xFFFFDA66),
                idleTint = Color(0x14FFE07A)
            )
            PrimaryTab.SCHEDULE -> WarmTabGradientStop(
                pillStart = Color(0x52FFD264),
                pillEnd = Color(0x36EDA434),
                activeInk = Color(0xFFFFD15C),
                dashColor = Color(0xFFFFC74A),
                idleTint = Color(0x14FFCE5E)
            )
            PrimaryTab.SETTINGS -> WarmTabGradientStop(
                pillStart = Color(0x52FFC052),
                pillEnd = Color(0x36E48F29),
                activeInk = Color(0xFFFFBF4D),
                dashColor = Color(0xFFFFB43B),
                idleTint = Color(0x14FFBC4A)
            )
        }
    } else {
        when (tab) {
            PrimaryTab.HOME -> WarmTabGradientStop(
                pillStart = Color(0xE8FFF6C8),
                pillEnd = Color(0xE0FDE186),
                activeInk = Color(0xFF7A4B00),
                dashColor = Color(0xFFE09F18),
                idleTint = Color(0x45FFF3BE)
            )
            PrimaryTab.AI_CHAT -> WarmTabGradientStop(
                pillStart = Color(0xE8FFEFBA),
                pillEnd = Color(0xE0FBD46D),
                activeInk = Color(0xFF7D4700),
                dashColor = Color(0xFFDB9012),
                idleTint = Color(0x45FFEBAD)
            )
            PrimaryTab.SCHEDULE -> WarmTabGradientStop(
                pillStart = Color(0xE8FFE7AA),
                pillEnd = Color(0xE0F8C456),
                activeInk = Color(0xFF804200),
                dashColor = Color(0xFFD48110),
                idleTint = Color(0x45FFE29C)
            )
            PrimaryTab.SETTINGS -> WarmTabGradientStop(
                pillStart = Color(0xE8FFDE9B),
                pillEnd = Color(0xE0F3B445),
                activeInk = Color(0xFF823D04),
                dashColor = Color(0xFFCA720E),
                idleTint = Color(0x45FFD98D)
            )
        }
    }
}

@Composable
fun MomeWordRoot(
    viewModel: MomeWordViewModel,
    onLaunchImportPicker: () -> Unit,
    onLaunchExportBackup: () -> Unit,
    onLaunchRestoreBackup: () -> Unit,
    onLaunchPickCustomIcon: () -> Unit,
    onOpenAppSystemSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
    val dashboard by viewModel.dashboard.collectAsState()
    val wordbooks by viewModel.wordbooks.collectAsState()
    val downloadingBookId by viewModel.downloadingBookId.collectAsState()
    val allCards by viewModel.allCards.collectAsState()
    val todayReviewed by viewModel.todayReviewedItems.collectAsState()
    val studyState by viewModel.studyState.collectAsState()
    val isTestingAi by viewModel.isTestingAi.collectAsState()
    val aiTestStatus by viewModel.aiTestStatus.collectAsState()

    val chatMessages by viewModel.chatMessages.collectAsState()
    val includeStudyContextInChat by viewModel.includeStudyContextInChat.collectAsState()
    val isChatSending by viewModel.isChatSending.collectAsState()

    val lookupQuery by viewModel.lookupQuery.collectAsState()
    val lookupSuggestions by viewModel.lookupSuggestions.collectAsState()
    val lookupResult by viewModel.lookupResult.collectAsState()
    val isLookingUp by viewModel.isLookingUp.collectAsState()
    val lookupError by viewModel.lookupError.collectAsState()

    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(PrimaryTab.HOME) }
    var showWordbooksOverlay by remember { mutableStateOf(false) }
    var showDictationOverlay by remember { mutableStateOf(false) }
    var showDictionarySheet by remember { mutableStateOf(false) }
    var showAiConfigScreen by remember { mutableStateOf(false) }
    var showTodayPlannerScreen by remember { mutableStateOf(false) }
    var replayOnboarding by remember { mutableStateOf(false) }
    var globalScheduleEditCard by remember { mutableStateOf<StudyCardItem?>(null) }
    var plannerScheduleEditItem by remember { mutableStateOf<TodayReviewedItemUi?>(null) }

    // Fresh zero-recomposition PredictiveOverlayState created per overlay presentation
    val wordbooksOverlayState = remember(showWordbooksOverlay) { PredictiveOverlayState() }
    val dictationOverlayState = remember(showDictationOverlay) { PredictiveOverlayState() }
    val studyOverlayState = remember(studyState.isActive) { PredictiveOverlayState() }
    val plannerOverlayState = remember(showTodayPlannerScreen) { PredictiveOverlayState() }
    val aiConfigOverlayState = remember(showAiConfigScreen) { PredictiveOverlayState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val hasBaseOverlay = studyState.isActive || showTodayPlannerScreen || showWordbooksOverlay || showDictationOverlay || showAiConfigScreen
    val baseOverlayState: PredictiveOverlayState? = when {
        showAiConfigScreen && !studyState.isActive && !showTodayPlannerScreen && !showWordbooksOverlay && !showDictationOverlay -> aiConfigOverlayState
        showTodayPlannerScreen -> plannerOverlayState
        studyState.isActive -> studyOverlayState
        showDictationOverlay -> dictationOverlayState
        showWordbooksOverlay -> wordbooksOverlayState
        else -> null
    }

    // Zero-flash startup gate: wait ~10ms for DataStore to emit onboardingCompleted before rendering main shell
    if (onboardingCompleted == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassAmbientBackdrop()
        }
        return
    }

    if (onboardingCompleted == false || replayOnboarding) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
                settings = settings,
                wordbooks = wordbooks,
                onlineCatalog = viewModel.onlineCatalog,
                downloadingBookId = downloadingBookId,
                isTestingAi = isTestingAi,
                aiTestStatus = aiTestStatus,
                isReplayMode = replayOnboarding,
                onUpdateDailyGoal = viewModel::updateDailyGoal,
                onUpdateAccent = viewModel::updateAccent,
                onUpdateThreshold = viewModel::updateRetentionThreshold,
                onUpdateIncludePhrases = viewModel::updateIncludePhrases,
                onUpdateIncludeIdioms = viewModel::updateIncludeIdioms,
                onSpeakSampleSentence = viewModel::speakSentence,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onDownloadOnlineBook = viewModel::downloadOnlineCatalogBook,
                onTestAiConnection = viewModel::testAiConnection,
                onSaveAiConfig = viewModel::saveAiConfig,
                onComplete = {
                    replayOnboarding = false
                    viewModel.completeOnboarding()
                }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            ) {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = palette.ctaFill,
                        contentColor = palette.ctaInk,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassAmbientBackdrop()

        // LAYER 1: Live Primary Tabs Shell (学习 · AI 助手 · 日程 · 设置)
        // Synchronized on GPU with active overlay via underlyingRevealLayer (ZERO recompositions!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .underlyingRevealLayer(
                    hasOverlay = hasBaseOverlay,
                    revealProvider = { baseOverlayState?.underlyingRevealFactor() ?: 1f },
                    reduced = reduced
                )
        ) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    LiquidGlassNavigationRail(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(60)) togetherWith fadeOut(tween(60))
                            } else {
                                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = tween(260, easing = MotionTokens.EditorialFastOut),
                                    initialOffsetX = { (it * 0.14f).toInt() * direction }
                                ) + fadeIn(tween(220, easing = MotionTokens.EditorialFastOut)))
                                    .togetherWith(
                                        slideOutHorizontally(
                                            animationSpec = tween(200, easing = MotionTokens.EditorialFastOut),
                                            targetOffsetX = { -(it * 0.10f).toInt() * direction }
                                        ) + fadeOut(tween(130))
                                    )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "primaryTabContent"
                    ) { tab ->
                        when (tab) {
                            PrimaryTab.HOME -> HomeScreen(
                                dashboard = dashboard,
                                settings = settings,
                                onStartStudy = { scope, mode ->
                                    viewModel.startStudySession(scope = scope, sessionMode = mode)
                                },
                                onOpenDictation = { showDictationOverlay = true },
                                onOpenDictionarySearch = { showDictionarySheet = true },
                                onReviewExpiredItem = { type, id ->
                                    viewModel.startStudySession(focusItem = type to id)
                                },
                                onSnoozeExpiredItem = viewModel::snoozeCustomItem,
                                onOpenTodayPlanner = { showTodayPlannerScreen = true },
                                onOpenWordbooks = { showWordbooksOverlay = true },
                                onOpenSchedule = { currentTab = PrimaryTab.SCHEDULE },
                                onOpenAiSettings = { showAiConfigScreen = true }
                            )

                            PrimaryTab.AI_CHAT -> AiTutorChatScreen(
                                messages = chatMessages,
                                settings = settings,
                                dashboard = dashboard,
                                includeStudyContext = includeStudyContextInChat,
                                isSending = isChatSending,
                                onToggleStudyContext = viewModel::toggleChatStudyContext,
                                onSendMessage = viewModel::sendChatMessage,
                                onClearHistory = viewModel::clearChatHistory,
                                onOpenAiConfig = { showAiConfigScreen = true }
                            )

                            PrimaryTab.SCHEDULE -> ScheduleScreen(
                                allCards = allCards,
                                settings = settings,
                                todayReviewedCount = todayReviewed.size,
                                onOpenTodayPlanner = { showTodayPlannerScreen = true },
                                onEditSchedule = { globalScheduleEditCard = it },
                                onFocusStudyItem = { type, id ->
                                    viewModel.startStudySession(focusItem = type to id)
                                }
                            )

                            PrimaryTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                canScheduleExactAlarms = viewModel.canScheduleExactAlarms(),
                                onOpenAiConfig = { showAiConfigScreen = true },
                                onUpdateDailyGoal = viewModel::updateDailyGoal,
                                onUpdateThreshold = viewModel::updateRetentionThreshold,
                                onUpdateIncludePhrases = viewModel::updateIncludePhrases,
                                onUpdateIncludeIdioms = viewModel::updateIncludeIdioms,
                                onUpdateTheme = viewModel::updateTheme,
                                onUpdateAppIcon = viewModel::applyAppIcon,
                                onPickCustomIcon = onLaunchPickCustomIcon,
                                onPinCustomIcon = viewModel::pinCustomAppIconToHome,
                                onClearCustomIcon = viewModel::clearCustomAppIcon,
                                onOpenAppSystemSettings = onOpenAppSystemSettings,
                                onUpdateAccent = viewModel::updateAccent,
                                onUpdateAutoPronounce = viewModel::updateAutoPronounce,
                                onUpdateDnd = viewModel::updateDnd,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onResetMemoryProfile = viewModel::resetMemoryProfile,
                                onReplayOnboarding = { replayOnboarding = true },
                                onExportBackup = onLaunchExportBackup,
                                onRestoreBackup = onLaunchRestoreBackup
                            )
                        }
                    }

                    // Floating Chrome Bottom Navigation Capsule with Warm Sunlit Yellow-Light Gradient
                    if (!useRail) {
                        FloatingLiquidGlassBottomBar(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // LAYER 2A: Wordbooks Manager & Online Plaza (silky GPU Predictive Back!)
        if (showWordbooksOverlay) {
            InteractivePredictiveBackOverlay(
                state = wordbooksOverlayState,
                enabled = !studyState.isActive && !showAiConfigScreen,
                onDismiss = { showWordbooksOverlay = false },
                modifier = Modifier.underlyingRevealLayer(
                    hasOverlay = studyState.isActive,
                    revealProvider = { studyOverlayState.underlyingRevealFactor() },
                    reduced = reduced
                )
            ) { requestDismiss ->
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    WordbooksScreen(
                        wordbooks = wordbooks,
                        onlineCatalog = viewModel.onlineCatalog,
                        downloadingBookId = downloadingBookId,
                        allCards = allCards,
                        onSelectWordbook = viewModel::selectWordbook,
                        onDeleteWordbook = viewModel::deleteWordbook,
                        onImportClick = onLaunchImportPicker,
                        onDownloadOnlineBook = viewModel::downloadOnlineCatalogBook,
                        onDownloadCustomUrl = viewModel::downloadCustomOnlineUrl,
                        onFocusStudyItem = { type, id ->
                            viewModel.startStudySession(focusItem = type to id)
                        },
                        onEditItemSchedule = { globalScheduleEditCard = it },
                        onBack = requestDismiss
                    )
                }
            }
        }

        // LAYER 2B: Random Dictation Overlay (silky GPU Predictive Back!)
        if (showDictationOverlay) {
            InteractivePredictiveBackOverlay(
                state = dictationOverlayState,
                enabled = !studyState.isActive && !showAiConfigScreen,
                onDismiss = { showDictationOverlay = false }
            ) { requestDismiss ->
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    DictationScreen(
                        allCards = allCards,
                        activeWordbookId = dashboard?.activeWordbook?.id,
                        defaultAccent = settings.accentPreference,
                        onSpeak = { text, accent -> viewModel.speak(text, accent) },
                        onMarkMistakesForReview = viewModel::recordDictationMistakes,
                        onScheduleWord = { globalScheduleEditCard = it },
                        onBack = requestDismiss
                    )
                }
            }
        }

        // LAYER 2C: Study Cabin Overlay (silky GPU Predictive Back!)
        if (studyState.isActive) {
            InteractivePredictiveBackOverlay(
                state = studyOverlayState,
                enabled = !showAiConfigScreen,
                onDismiss = { viewModel.exitStudySession() },
                modifier = Modifier.underlyingRevealLayer(
                    hasOverlay = showAiConfigScreen,
                    revealProvider = { aiConfigOverlayState.underlyingRevealFactor() },
                    reduced = reduced
                )
            ) { requestDismiss ->
                StudyScreen(
                    state = studyState,
                    settings = settings,
                    todayReviewedItems = todayReviewed,
                    onExit = requestDismiss,
                    onSwitchMode = viewModel::switchStudyMode,
                    onSpellingChange = viewModel::updateSpellingInput,
                    onCheckSpelling = viewModel::checkSpelling,
                    onReveal = viewModel::revealCurrentCard,
                    onRate = viewModel::submitRating,
                    onSpeak = viewModel::speak,
                    onSpeakSentence = viewModel::speakSentence,
                    onToggleStar = viewModel::toggleStarCurrentWord,
                    onTriggerAssociation = viewModel::triggerAssociation,
                    onDismissAssociation = viewModel::dismissAssociationSheet,
                    onTriggerIdiomOrigin = viewModel::triggerIdiomOrigin,
                    onDismissIdiomOrigin = viewModel::dismissIdiomOriginModal,
                    onEnrichWord = viewModel::enrichCurrentWordWithAi,
                    onUpdateSchedule = viewModel::updateItemSchedule,
                    onResolvePostExpiry = viewModel::resolvePostExpirySchedule,
                    onDismissPostExpiry = viewModel::dismissPostExpiryWithoutChange,
                    onNavigateToAiConfig = { showAiConfigScreen = true },
                    onDismissAiNotConfigured = viewModel::dismissAiNotConfiguredDialog
                )
            }
        }

        // LAYER 2D: Today's Review Planner Overlay (silky GPU Predictive Back!)
        if (showTodayPlannerScreen) {
            InteractivePredictiveBackOverlay(
                state = plannerOverlayState,
                enabled = !showAiConfigScreen,
                onDismiss = { showTodayPlannerScreen = false }
            ) { requestDismiss ->
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    SessionCompletePlannerView(
                        reviewedCount = todayReviewed.size,
                        dailyGoalJustReached = (dashboard?.todayCompletedCount ?: 0) >= settings.dailyGoal,
                        todayItems = todayReviewed,
                        threshold = settings.retentionThreshold,
                        onConfigureItem = { plannerScheduleEditItem = it },
                        onDone = requestDismiss
                    )
                }
            }
        }

        // LAYER 3: AI Learning Assistant Config Overlay (silky GPU Predictive Back!)
        if (showAiConfigScreen) {
            InteractivePredictiveBackOverlay(
                state = aiConfigOverlayState,
                enabled = true,
                onDismiss = { showAiConfigScreen = false }
            ) { requestDismiss ->
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    AiAssistantConfigScreen(
                        config = settings.aiConfig,
                        isTesting = isTestingAi,
                        testStatus = aiTestStatus,
                        onBack = requestDismiss,
                        onTestConnection = viewModel::testAiConnection,
                        onSave = viewModel::saveAiConfig
                    )
                }
            }
        }

        // Top-Area Floating Snackbar Host
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.ctaFill,
                    contentColor = palette.ctaInk,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }

    // Dictionary Lookup Bottom Sheet ("查词并加入生词本")
    if (showDictionarySheet) {
        DictionaryLookupSheet(
            query = lookupQuery,
            suggestions = lookupSuggestions,
            result = lookupResult,
            isLoading = isLookingUp,
            errorMessage = lookupError,
            onQueryChange = viewModel::updateLookupQuery,
            onSearch = viewModel::performLookup,
            onAiDeepLookup = viewModel::performAiDeepLookup,
            onSpeak = viewModel::speak,
            onAddToNotebook = viewModel::addLookupResultToNotebook,
            onDismiss = {
                showDictionarySheet = false
                viewModel.clearLookupState()
            }
        )
    }

    // Schedule editor opened from Wordbooks, Dictation, or Schedule tabs
    val editCard = globalScheduleEditCard
    if (editCard != null) {
        ScheduleEditorSheet(
            title = editCard.title,
            itemType = editCard.itemType,
            initialInPlan = editCard.inLearningPlan,
            initialReviewMode = editCard.reviewMode,
            initialCustomAt = editCard.customReviewAt,
            initialCustomLabel = editCard.customLabel,
            stabilityDays = editCard.stabilityDays,
            currentRetention = editCard.retention,
            lastReviewedAt = editCard.lastReviewedAt,
            threshold = settings.retentionThreshold,
            memoryProfile = settings.memoryProfile,
            onDismiss = { globalScheduleEditCard = null },
            onConfirm = { inPlan, mode, customAt, customLabel ->
                viewModel.updateItemSchedule(editCard.itemType, editCard.itemId, inPlan, mode, customAt, customLabel)
                globalScheduleEditCard = null
            }
        )
    }

    // Schedule editor opened from Today's Review Planner
    val plannerItem = plannerScheduleEditItem
    if (plannerItem != null) {
        ScheduleEditorSheet(
            title = plannerItem.title,
            itemType = plannerItem.itemType,
            initialInPlan = plannerItem.inLearningPlan,
            initialReviewMode = plannerItem.reviewMode,
            initialCustomAt = plannerItem.customReviewAt,
            initialCustomLabel = plannerItem.customLabel,
            stabilityDays = plannerItem.stabilityDays,
            currentRetention = plannerItem.retention,
            lastReviewedAt = System.currentTimeMillis(),
            threshold = settings.retentionThreshold,
            memoryProfile = settings.memoryProfile,
            onDismiss = { plannerScheduleEditItem = null },
            onConfirm = { inPlan, mode, customAt, customLabel ->
                viewModel.updateItemSchedule(plannerItem.itemType, plannerItem.itemId, inPlan, mode, customAt, customLabel)
                plannerScheduleEditItem = null
            }
        )
    }
}

@Composable
private fun FloatingLiquidGlassBottomBar(
    currentTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val tabs = PrimaryTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val activeStop = warmTabGradientStop(currentTab)

    val pillStart by animateColorAsState(
        targetValue = activeStop.pillStart,
        animationSpec = tween(260),
        label = "warmPillStart"
    )
    val pillEnd by animateColorAsState(
        targetValue = activeStop.pillEnd,
        animationSpec = tween(260),
        label = "warmPillEnd"
    )
    val dashColor by animateColorAsState(
        targetValue = activeStop.dashColor,
        animationSpec = tween(260),
        label = "warmDashColor"
    )

    val barWarmTint = if (palette.isDark) Color(0xE0151828) else Color(0xE6FFFDF6)
    val barRimBrush = if (palette.isDark) {
        Brush.horizontalGradient(
            listOf(Color(0x55FFF0A6), Color(0x45FFDA66), Color(0x40FFC44A), Color(0x48F5A631))
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xFFFDF5D2), Color(0xFFFCE59A), Color(0xFFF8D272), Color(0xFFF2BE58))
        )
    }

    ChromeFloatingSurface(
        cornerRadius = 26.dp,
        tintColor = barWarmTint,
        borderBrush = barRimBrush,
        elevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = if (palette.isDark) {
                            listOf(
                                Color(0x16FFF0A6),
                                Color(0x14FFE074),
                                Color(0x14FFCC52),
                                Color(0x16FFB83E)
                            )
                        } else {
                            listOf(
                                Color(0x3DFFF8D6),
                                Color(0x3DFFF0B8),
                                Color(0x3DFFE59A),
                                Color(0x3DFFDA82)
                            )
                        }
                    )
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val indicatorOffsetX by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = if (reduced) tween(1) else spring(
                    dampingRatio = 0.84f,
                    stiffness = 400f
                ),
                label = "bottomNavIndicatorSlide"
            )

            // Subtle 4-button progressive warm sunlit resting glow strip
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { tab ->
                    val stop = warmTabGradientStop(tab)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(stop.idleTint)
                    )
                }
            }

            // Gliding Warm Yellow-Light Gradient Active Capsule Pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(pillStart, pillEnd))
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0x88FFF0A6), dashColor.copy(alpha = 0.55f))
                            } else {
                                listOf(Color(0xF5FFFFFF), dashColor.copy(alpha = 0.55f))
                            }
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                // Warm sunlit bottom indicator dash riding inside the gliding capsule
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(dashColor)
                )
            }

            // 4 Interactive Tab Buttons layered cleanly above the warm yellow gradient capsule
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val inactiveWarmInk = if (palette.isDark) Color(0xFFCBBBA0) else Color(0xFF8A6F43)
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    val stop = warmTabGradientStop(tab)
                    val targetColor = if (selected) stop.activeInk else inactiveWarmInk
                    val contentColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = tween(220),
                        label = "tabColor_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.07f else 0.96f,
                        animationSpec = if (reduced) tween(1) else spring(
                            dampingRatio = 0.80f,
                            stiffness = 460f
                        ),
                        label = "tabScale_${tab.name}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassNavigationRail(
    currentTab: PrimaryTab,
    onSelectTab: (PrimaryTab) -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val tabs = PrimaryTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val itemHeight = 58.dp
    val itemSpacing = 12.dp
    val activeStop = warmTabGradientStop(currentTab)

    val pillStart by animateColorAsState(
        targetValue = activeStop.pillStart,
        animationSpec = tween(260),
        label = "railWarmStart"
    )
    val pillEnd by animateColorAsState(
        targetValue = activeStop.pillEnd,
        animationSpec = tween(260),
        label = "railWarmEnd"
    )
    val dashColor by animateColorAsState(
        targetValue = activeStop.dashColor,
        animationSpec = tween(260),
        label = "railWarmDash"
    )
    val indicatorOffsetY by animateDpAsState(
        targetValue = (itemHeight + itemSpacing) * selectedIndex,
        animationSpec = if (reduced) tween(1) else spring(
            dampingRatio = 0.84f,
            stiffness = 400f
        ),
        label = "railIndicatorSlideY"
    )

    ChromeFloatingSurface(
        cornerRadius = 26.dp,
        elevation = 10.dp,
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(82.dp)
            .fillMaxHeight()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (palette.isDark) {
                            listOf(Color(0x14FFF0A6), Color(0x12FFCC52), Color(0x14FFB83E))
                        } else {
                            listOf(Color(0x33FFF8D6), Color(0x33FFE8A3), Color(0x33FFDA82))
                        }
                    )
                )
                .padding(vertical = 18.dp, horizontal = 8.dp)
        ) {
            // Vertical sliding warm yellow-light gradient pill
            Box(
                modifier = Modifier
                    .offset(y = indicatorOffsetY)
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(pillStart, pillEnd)))
                    .border(
                        width = 0.9.dp,
                        color = dashColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp)
                    )
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val inactiveWarmInk = if (palette.isDark) Color(0xFFCBBBA0) else Color(0xFF8A6F43)
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    val stop = warmTabGradientStop(tab)
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) stop.activeInk else inactiveWarmInk,
                        animationSpec = tween(220),
                        label = "railColor_${tab.name}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
