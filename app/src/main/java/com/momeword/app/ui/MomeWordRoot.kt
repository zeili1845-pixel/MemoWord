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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.momeword.app.ui.components.LiquidGlassAmbientBackdrop
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.components.ScheduleEditorSheet
import com.momeword.app.ui.motion.InteractivePredictiveBackOverlay
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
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

    // Real-time predictive-back progress per overlay layer so underlying screens stay alive!
    var wordbooksBackProgress by remember { mutableFloatStateOf(0f) }
    var dictationBackProgress by remember { mutableFloatStateOf(0f) }
    var studyBackProgress by remember { mutableFloatStateOf(0f) }
    var plannerBackProgress by remember { mutableFloatStateOf(0f) }
    var aiConfigBackProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val hasBaseOverlay = studyState.isActive || showTodayPlannerScreen || showWordbooksOverlay || showDictationOverlay || showAiConfigScreen
    val baseRevealProgress = when {
        showAiConfigScreen && !studyState.isActive && !showTodayPlannerScreen && !showWordbooksOverlay && !showDictationOverlay -> aiConfigBackProgress
        showTodayPlannerScreen -> plannerBackProgress
        studyState.isActive -> studyBackProgress
        showDictationOverlay -> dictationBackProgress
        showWordbooksOverlay -> wordbooksBackProgress
        else -> 1f
    }.coerceIn(0f, 1f)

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
        val underScale = if (!hasBaseOverlay || reduced) 1f else 0.94f + 0.06f * baseRevealProgress
        val underDimAlpha = if (!hasBaseOverlay) 0f else (1f - baseRevealProgress) * 0.36f

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = underScale
                    scaleY = underScale
                }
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
                                    animationSpec = tween(280, easing = MotionTokens.EditorialExpoOut),
                                    initialOffsetX = { (it * 0.16f).toInt() * direction }
                                ) + fadeIn(tween(240, easing = MotionTokens.EditorialExpoOut)))
                                    .togetherWith(
                                        slideOutHorizontally(
                                            animationSpec = tween(220, easing = MotionTokens.EditorialExpoOut),
                                            targetOffsetX = { -(it * 0.12f).toInt() * direction }
                                        ) + fadeOut(tween(140))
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
                                onReplayOnboarding = { replayOnboarding = true },
                                onExportBackup = onLaunchExportBackup,
                                onRestoreBackup = onLaunchRestoreBackup
                            )
                        }
                    }

                    // Floating Apple Liquid Glass Bottom Navigation Capsule
                    if (!useRail) {
                        FloatingLiquidGlassBottomBar(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            if (underDimAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = underDimAlpha))
                )
            }
        }

        // LAYER 2A: Wordbooks Manager & Online Plaza (launched from 「学习」 with Predictive Back!)
        if (showWordbooksOverlay) {
            val wbUnderScale = if (!studyState.isActive || reduced) 1f else 0.94f + 0.06f * studyBackProgress
            InteractivePredictiveBackOverlay(
                enabled = !studyState.isActive && !showAiConfigScreen,
                onProgressChanged = { wordbooksBackProgress = it },
                onDismiss = {
                    wordbooksBackProgress = 0f
                    showWordbooksOverlay = false
                },
                modifier = Modifier.graphicsLayer {
                    scaleX = wbUnderScale
                    scaleY = wbUnderScale
                }
            ) {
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
                        onBack = {
                            wordbooksBackProgress = 0f
                            showWordbooksOverlay = false
                        }
                    )
                }
            }
        }

        // LAYER 2B: Random Dictation Overlay (已学单词选词随机报听写 + Predictive Back!)
        if (showDictationOverlay) {
            InteractivePredictiveBackOverlay(
                enabled = !studyState.isActive && !showAiConfigScreen,
                onProgressChanged = { dictationBackProgress = it },
                onDismiss = {
                    dictationBackProgress = 0f
                    showDictationOverlay = false
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    DictationScreen(
                        allCards = allCards,
                        activeWordbookId = dashboard?.activeWordbook?.id,
                        defaultAccent = settings.accentPreference,
                        onSpeak = { text, accent -> viewModel.speak(text, accent) },
                        onMarkMistakesForReview = viewModel::recordDictationMistakes,
                        onScheduleWord = { globalScheduleEditCard = it },
                        onBack = {
                            dictationBackProgress = 0f
                            showDictationOverlay = false
                        }
                    )
                }
            }
        }

        // LAYER 2C: Study Cabin Overlay with Predictive Back
        if (studyState.isActive) {
            val studyUnderScale = if (!showAiConfigScreen || reduced) 1f else 0.94f + 0.06f * aiConfigBackProgress
            InteractivePredictiveBackOverlay(
                enabled = !showAiConfigScreen,
                onProgressChanged = { studyBackProgress = it },
                onDismiss = {
                    studyBackProgress = 0f
                    viewModel.exitStudySession()
                },
                modifier = Modifier.graphicsLayer {
                    scaleX = studyUnderScale
                    scaleY = studyUnderScale
                }
            ) {
                StudyScreen(
                    state = studyState,
                    settings = settings,
                    todayReviewedItems = todayReviewed,
                    onExit = {
                        studyBackProgress = 0f
                        viewModel.exitStudySession()
                    },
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

        // LAYER 2D: Today's Review Planner Overlay with Predictive Back
        if (showTodayPlannerScreen) {
            InteractivePredictiveBackOverlay(
                enabled = !showAiConfigScreen,
                onProgressChanged = { plannerBackProgress = it },
                onDismiss = {
                    plannerBackProgress = 0f
                    showTodayPlannerScreen = false
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    SessionCompletePlannerView(
                        reviewedCount = todayReviewed.size,
                        dailyGoalJustReached = (dashboard?.todayCompletedCount ?: 0) >= settings.dailyGoal,
                        todayItems = todayReviewed,
                        threshold = settings.retentionThreshold,
                        onConfigureItem = { plannerScheduleEditItem = it },
                        onDone = {
                            plannerBackProgress = 0f
                            showTodayPlannerScreen = false
                        }
                    )
                }
            }
        }

        // LAYER 3: AI Learning Assistant Config Overlay
        if (showAiConfigScreen) {
            InteractivePredictiveBackOverlay(
                enabled = true,
                onProgressChanged = { aiConfigBackProgress = it },
                onDismiss = {
                    aiConfigBackProgress = 0f
                    showAiConfigScreen = false
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassAmbientBackdrop()
                    AiAssistantConfigScreen(
                        config = settings.aiConfig,
                        isTesting = isTestingAi,
                        testStatus = aiTestStatus,
                        onBack = {
                            aiConfigBackProgress = 0f
                            showAiConfigScreen = false
                        },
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
            onDismiss = { plannerScheduleEditItem = null },
            onConfirm = { inPlan, mode, customAt, customLabel ->
                viewModel.updateItemSchedule(plannerItem.itemType, plannerItem.itemId, inPlan, mode, customAt, customLabel)
                plannerScheduleEditItem = null
            }
        )
    }
}

@Composable
private fun tabAccentColor(tab: PrimaryTab): Color {
    val palette = MomeTheme.palette
    return when (tab) {
        PrimaryTab.HOME -> palette.accent           // Pine-Jade / Celadon
        PrimaryTab.AI_CHAT -> palette.accentPlum    // Dusk Wisteria / Amethyst
        PrimaryTab.SCHEDULE -> palette.accentWarm   // Burnished Champagne Bronze / Gold
        PrimaryTab.SETTINGS -> palette.inkPrimary   // Editorial Charcoal / Moonlight Ink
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
    val activeAccent by animateColorAsState(
        targetValue = tabAccentColor(currentTab),
        animationSpec = tween(260),
        label = "bottomBarAccent"
    )

    LiquidGlassSurface(
        cornerRadius = 28.dp,
        elevation = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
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

            // Gliding Liquid Glass Active Capsule Pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (palette.isDark) {
                                listOf(
                                    activeAccent.copy(alpha = 0.24f),
                                    activeAccent.copy(alpha = 0.13f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.88f),
                                    activeAccent.copy(alpha = 0.14f)
                                )
                            }
                        )
                    )
                    .border(
                        width = 0.85.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (palette.isDark) Color(0x55FFFFFF) else Color(0xEEFFFFFF),
                                activeAccent.copy(alpha = 0.48f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                // Subtle bottom luminous rail dash riding inside the sliding pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(16.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(activeAccent.copy(alpha = 0.78f))
                )
            }

            // 4 Interactive Tab Items layered cleanly above the gliding glass capsule
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    val targetColor = if (selected) tabAccentColor(tab) else palette.inkTertiary
                    val contentColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = tween(220),
                        label = "tabColor_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 0.96f,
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
                            .clip(RoundedCornerShape(22.dp))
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
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
    val activeAccent by animateColorAsState(
        targetValue = tabAccentColor(currentTab),
        animationSpec = tween(260),
        label = "railAccent"
    )
    val indicatorOffsetY by animateDpAsState(
        targetValue = (itemHeight + itemSpacing) * selectedIndex,
        animationSpec = if (reduced) tween(1) else spring(
            dampingRatio = 0.84f,
            stiffness = 400f
        ),
        label = "railIndicatorSlideY"
    )

    LiquidGlassSurface(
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
                .padding(vertical = 18.dp, horizontal = 8.dp)
        ) {
            // Vertical sliding glass indicator pill
            Box(
                modifier = Modifier
                    .offset(y = indicatorOffsetY)
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(activeAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f))
                    .border(
                        width = 0.85.dp,
                        color = activeAccent.copy(alpha = 0.50f),
                        shape = RoundedCornerShape(18.dp)
                    )
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                tabs.forEach { tab ->
                    val selected = tab == currentTab
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) tabAccentColor(tab) else palette.inkTertiary,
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
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
