package com.momeword.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.AiAssociationResult
import com.momeword.app.domain.model.IdiomItemUi
import com.momeword.app.domain.model.PhraseItemUi
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.SenseTag
import com.momeword.app.domain.model.SentencePair
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.StudySessionMode
import com.momeword.app.domain.model.TodayReviewedItemUi
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.ui.StudyUiState
import com.momeword.app.ui.components.AiNotConfiguredDialog
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.AssociationResultSheet
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.GeometricDiamond
import com.momeword.app.ui.components.IdiomOriginDialog
import com.momeword.app.ui.components.InlineMarkdownText
import com.momeword.app.ui.components.LiquidGlassAmbientBackdrop
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.components.MarkdownContent
import com.momeword.app.ui.components.PostExpiryDecisionDialog
import com.momeword.app.ui.components.ScheduleEditorSheet
import com.momeword.app.ui.components.formatScheduleDateTime
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.motion.DiagonalWipeContainer
import com.momeword.app.ui.motion.FourPointStarVector
import com.momeword.app.ui.motion.IridescentAssociationButton
import com.momeword.app.ui.motion.IrisBloomPulse
import com.momeword.app.ui.motion.LiquidGlassProgressiveEnrichButton
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlin.math.roundToInt

private data class ScheduleSheetTarget(
    val itemType: StudyItemType,
    val itemId: Long,
    val title: String,
    val inPlan: Boolean,
    val reviewMode: ReviewMode,
    val customAt: Long?,
    val customLabel: String?,
    val stabilityDays: Double,
    val retention: Double,
    val lastReviewedAt: Long?
)

@Composable
fun StudyScreen(
    state: StudyUiState,
    settings: UserSettingsUi,
    todayReviewedItems: List<TodayReviewedItemUi>,
    onExit: () -> Unit,
    onSwitchMode: (StudySessionMode) -> Unit,
    onSpellingChange: (String) -> Unit,
    onCheckSpelling: () -> Unit,
    onReveal: () -> Unit,
    onRate: (RecallRating) -> Unit,
    onSpeak: (String, AccentPreference?) -> Unit,
    onSpeakSentence: (String) -> Unit,
    onToggleStar: () -> Unit,
    onTriggerAssociation: (Boolean) -> Unit,
    onDismissAssociation: () -> Unit,
    onTriggerIdiomOrigin: (Long, String, String, String, String?, Boolean) -> Unit,
    onDismissIdiomOrigin: () -> Unit,
    onEnrichWord: () -> Unit,
    onUpdateSchedule: (StudyItemType, Long, Boolean, ReviewMode, Long?, String?) -> Unit,
    onResolvePostExpiry: (StudyCardItem, Boolean, ReviewMode, Long?, String?) -> Unit,
    onDismissPostExpiry: () -> Unit,
    onNavigateToAiConfig: () -> Unit,
    onDismissAiNotConfigured: () -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    var wipeEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { wipeEntered = true }

    val wipeProgress by animateFloatAsState(
        targetValue = if (wipeEntered) 1f else 0f,
        animationSpec = if (reduced) tween(1) else tween(MotionTokens.DURATION_CEREMONY, easing = MotionTokens.EditorialExpoOut),
        label = "studyDiagonalWipe"
    )

    var scheduleTarget by remember { mutableStateOf<ScheduleSheetTarget?>(null) }

    DiagonalWipeContainer(
        revealProgress = wipeProgress,
        modifier = Modifier
            .fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassAmbientBackdrop()
            if (state.sessionFinished || state.currentCard == null) {
                SessionCompletePlannerView(
                    reviewedCount = state.sessionReviewedCount,
                    dailyGoalJustReached = state.dailyGoalJustReached,
                    todayItems = todayReviewedItems,
                    threshold = settings.retentionThreshold,
                    onConfigureItem = { item ->
                        scheduleTarget = ScheduleSheetTarget(
                            itemType = item.itemType,
                            itemId = item.itemId,
                            title = item.title,
                            inPlan = item.inLearningPlan,
                            reviewMode = item.reviewMode,
                            customAt = item.customReviewAt,
                            customLabel = item.customLabel,
                            stabilityDays = item.stabilityDays,
                            retention = item.retention,
                            lastReviewedAt = System.currentTimeMillis()
                        )
                    },
                    onDone = onExit
                )
            } else {
                val card = state.currentCard!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    // Top minimal navigation & telemetry bar
                    StudyTopBar(
                        currentIndex = state.currentIndex + 1,
                        totalCount = state.queue.size,
                        card = card,
                        sessionMode = state.sessionMode,
                        onBack = onExit,
                        onToggleMode = {
                            val next = if (state.sessionMode == StudySessionMode.CARD_RECALL) {
                                StudySessionMode.SPELLING
                            } else StudySessionMode.CARD_RECALL
                            onSwitchMode(next)
                        },
                        onToggleStar = onToggleStar,
                        onOpenSchedule = {
                            scheduleTarget = ScheduleSheetTarget(
                                itemType = card.itemType,
                                itemId = card.itemId,
                                title = card.title,
                                inPlan = card.inLearningPlan,
                                reviewMode = card.reviewMode,
                                customAt = card.customReviewAt,
                                customLabel = card.customLabel,
                                stabilityDays = card.stabilityDays,
                                retention = card.retention,
                                lastReviewedAt = card.lastReviewedAt
                            )
                        }
                    )

                    // Thin continuous progress thread
                    val progress = ((state.currentIndex + 1).toFloat() / state.queue.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(palette.hairline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(1.5.dp)
                                .background(palette.accent)
                        )
                    }

                    // Main Scrollable Editorial Study Canvas
                    AnimatedContent(
                        targetState = "${card.itemType.key}:${card.itemId}:${state.currentIndex}",
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                            } else {
                                (fadeIn(tween(240, easing = MotionTokens.EditorialExpoOut)) +
                                    slideInVertically(tween(260, easing = MotionTokens.EditorialExpoOut)) { 26 })
                                    .togetherWith(fadeOut(tween(140)))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = "cardRackFocus"
                    ) { _ ->
                        StudyCardBody(
                            card = card,
                            isRevealed = state.isRevealed,
                            sessionMode = state.sessionMode,
                            spellingInput = state.spellingInput,
                            spellingChecked = state.spellingChecked,
                            spellingCorrect = state.spellingCorrect,
                            isAutoHydrating = state.isAutoHydrating,
                            isEnrichingWord = state.isEnrichingWord,
                            cachedAssociation = state.currentCardCachedAssociation,
                            isAssociationThinking = state.isAssociationThinking,
                            retentionThreshold = settings.retentionThreshold,
                            onSpellingChange = onSpellingChange,
                            onCheckSpelling = onCheckSpelling,
                            onReveal = onReveal,
                            onSpeak = onSpeak,
                            onSpeakSentence = onSpeakSentence,
                            onRegenerateAssociation = { onTriggerAssociation(true) },
                            onAskIdiomOrigin = { idmId, idmText, idmMeaning, parentWord, cached ->
                                onTriggerIdiomOrigin(idmId, idmText, idmMeaning, parentWord, cached, false)
                            },
                            onSchedulePhrase = { p ->
                                scheduleTarget = ScheduleSheetTarget(
                                    itemType = StudyItemType.PHRASE,
                                    itemId = p.id,
                                    title = p.phrase,
                                    inPlan = p.inLearningPlan,
                                    reviewMode = p.reviewMode,
                                    customAt = p.customReviewAt,
                                    customLabel = null,
                                    stabilityDays = 1.0,
                                    retention = p.retention,
                                    lastReviewedAt = null
                                )
                            },
                            onScheduleIdiom = { idm ->
                                scheduleTarget = ScheduleSheetTarget(
                                    itemType = StudyItemType.IDIOM,
                                    itemId = idm.id,
                                    title = idm.idiom,
                                    inPlan = idm.inLearningPlan,
                                    reviewMode = idm.reviewMode,
                                    customAt = idm.customReviewAt,
                                    customLabel = null,
                                    stabilityDays = 1.0,
                                    retention = idm.retention,
                                    lastReviewedAt = null
                                )
                            },
                            onEnrichWord = onEnrichWord
                        )
                    }

                    // Floating Apple Liquid Glass Bottom Action Dock
                    LiquidGlassSurface(
                        cornerRadius = 26.dp,
                        elevation = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        if (!state.isRevealed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RecallButton(
                                    label = "忘记",
                                    tint = palette.dangerCrimson,
                                    softBg = palette.dangerCrimsonSoft,
                                    onClick = { onReveal() },
                                    modifier = Modifier.weight(1f)
                                )
                                RecallButton(
                                    label = "模糊",
                                    tint = palette.warningAmber,
                                    softBg = palette.warningAmberSoft,
                                    onClick = { onReveal() },
                                    modifier = Modifier.weight(1f)
                                )
                                RecallButton(
                                    label = "认识",
                                    tint = palette.safeGreen,
                                    softBg = palette.safeGreenSoft,
                                    onClick = { onReveal() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RecallButton(
                                    label = "忘记 · 重排",
                                    tint = palette.dangerCrimson,
                                    softBg = palette.dangerCrimsonSoft,
                                    onClick = { onRate(RecallRating.FORGOT) },
                                    modifier = Modifier.weight(1f)
                                )
                                RecallButton(
                                    label = "模糊 · 巩固",
                                    tint = palette.warningAmber,
                                    softBg = palette.warningAmberSoft,
                                    onClick = { onRate(RecallRating.VAGUE) },
                                    modifier = Modifier.weight(1f)
                                )
                                RecallButton(
                                    label = "认识 · 下一个",
                                    tint = palette.safeGreen,
                                    softBg = palette.safeGreenSoft,
                                    onClick = { onRate(RecallRating.KNOWN) },
                                    modifier = Modifier.weight(1.15f)
                                )
                            }
                        }

                        // Signature Bottom "联想" Button with iridescent reciprocating wave while AI thinks
                        IridescentAssociationButton(
                            isThinking = state.isAssociationThinking,
                            hasCachedResult = state.currentWordHasCachedAssociation,
                            onClick = { onTriggerAssociation(false) }
                        )
                        }
                    }
                }
            }

            // Subtle radial iris halo when AI Association opens
            IrisBloomPulse(active = state.irisBloomTrigger > 0 && state.activeAssociationSheet != null)
        }
    }

    // Active Association Result Sheet
    val assocResult = state.activeAssociationSheet
    if (assocResult != null) {
        AssociationResultSheet(
            word = assocResult.word,
            result = assocResult,
            isRegenerating = state.isAssociationThinking,
            onRegenerate = { onTriggerAssociation(true) },
            onSpeakWord = { w -> onSpeak(w, null) },
            onDismiss = onDismissAssociation
        )
    }

    // Active Idiom Origin Archival Dialog ("问起源")
    val originState = state.idiomOriginModal
    if (originState != null) {
        IdiomOriginDialog(
            idiom = originState.idiomText,
            meaningZh = originState.meaningZh,
            originText = originState.originText,
            isLoading = originState.isLoading,
            errorMessage = originState.errorMessage,
            onSpeakIdiom = { onSpeakSentence(originState.idiomText) },
            onRegenerate = {
                onTriggerIdiomOrigin(
                    originState.idiomId,
                    originState.idiomText,
                    originState.meaningZh,
                    originState.parentWord,
                    null,
                    true
                )
            },
            onDismiss = onDismissIdiomOrigin
        )
    }

    // Post-Expiry Custom Review Decision Modal
    val expiryCard = state.postExpiryPromptCard
    if (expiryCard != null) {
        PostExpiryDecisionDialog(
            card = expiryCard,
            onChooseSystemCurve = {
                onResolvePostExpiry(expiryCard, true, ReviewMode.SYSTEM_CURVE, null, null)
            },
            onChooseCustomTime = { inPlan, millis, label ->
                onResolvePostExpiry(expiryCard, inPlan, ReviewMode.CUSTOM_SCHEDULE, millis, label)
            },
            onChooseExcludeNone = {
                onResolvePostExpiry(expiryCard, false, ReviewMode.NONE, null, null)
            },
            onDismiss = onDismissPostExpiry
        )
    }

    // Inline Schedule Editor Sheet (word / phrase / idiom)
    val target = scheduleTarget
    if (target != null) {
        ScheduleEditorSheet(
            title = target.title,
            itemType = target.itemType,
            initialInPlan = target.inPlan,
            initialReviewMode = target.reviewMode,
            initialCustomAt = target.customAt,
            initialCustomLabel = target.customLabel,
            stabilityDays = target.stabilityDays,
            currentRetention = target.retention,
            lastReviewedAt = target.lastReviewedAt,
            threshold = settings.retentionThreshold,
            onDismiss = { scheduleTarget = null },
            onConfirm = { inPlan, mode, customAt, customLabel ->
                onUpdateSchedule(target.itemType, target.itemId, inPlan, mode, customAt, customLabel)
                scheduleTarget = null
            }
        )
    }

    // Unconfigured AI Confirmation Dialog
    val missingFeature = state.aiNotConfiguredFeature
    if (missingFeature != null) {
        AiNotConfiguredDialog(
            featureName = missingFeature,
            onConfirmNavigate = {
                onDismissAiNotConfigured()
                onNavigateToAiConfig()
            },
            onDecline = onDismissAiNotConfigured
        )
    }
}

@Composable
private fun StudyTopBar(
    currentIndex: Int,
    totalCount: Int,
    card: StudyCardItem,
    sessionMode: StudySessionMode,
    onBack: () -> Unit,
    onToggleMode: () -> Unit,
    onToggleStar: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val palette = MomeTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = palette.inkPrimary)
            }
            Text(
                text = String.format("%02d / %02d", currentIndex, totalCount),
                fontFamily = TabularMonoFamily,
                fontSize = 13.sp,
                color = palette.inkSecondary
            )
            Spacer(Modifier.width(8.dp))
            EditorialTag(
                text = card.itemType.labelZh,
                containerColor = palette.surfaceSubtle,
                contentColor = palette.inkSecondary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.surfaceSubtle)
                    .border(0.75.dp, palette.hairline, RoundedCornerShape(5.dp))
                    .clickable(onClick = onToggleMode)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sessionMode.labelZh,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkPrimary
                )
            }
            if (card.itemType == StudyItemType.WORD) {
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (card.isStarred) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                        contentDescription = "收藏",
                        tint = if (card.isStarred) palette.warningAmber else palette.inkSecondary
                    )
                }
            }
            IconButton(onClick = onOpenSchedule) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "配置该词复习计划",
                    tint = if (card.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent else palette.inkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyCardBody(
    card: StudyCardItem,
    isRevealed: Boolean,
    sessionMode: StudySessionMode,
    spellingInput: String,
    spellingChecked: Boolean,
    spellingCorrect: Boolean,
    isAutoHydrating: Boolean,
    isEnrichingWord: Boolean,
    cachedAssociation: AiAssociationResult?,
    isAssociationThinking: Boolean,
    retentionThreshold: Float,
    onSpellingChange: (String) -> Unit,
    onCheckSpelling: () -> Unit,
    onReveal: () -> Unit,
    onSpeak: (String, AccentPreference?) -> Unit,
    onSpeakSentence: (String) -> Unit,
    onRegenerateAssociation: () -> Unit,
    onAskIdiomOrigin: (Long, String, String, String, String?) -> Unit,
    onSchedulePhrase: (PhraseItemUi) -> Unit,
    onScheduleIdiom: (IdiomItemUi) -> Unit,
    onEnrichWord: () -> Unit
) {
    val palette = MomeTheme.palette
    val expandedPhrases = remember(card.itemType, card.itemId) { mutableStateMapOf<Long, Boolean>() }
    val expandedIdioms = remember(card.itemType, card.itemId) { mutableStateMapOf<Long, Boolean>() }
    var showExtraExamples by remember(card.itemType, card.itemId) { mutableStateOf(false) }

    val watermarkLetter = card.title.firstOrNull()?.uppercaseChar()?.toString() ?: "W"

    Box(modifier = Modifier.fillMaxSize()) {
        // Architectural oversized watermark behind the headword (Video Clip 1 grammar)
        Text(
            text = watermarkLetter,
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 210.sp,
            color = palette.watermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 10.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 20.dp, bottom = 28.dp)
        ) {
            // Memory status line (retention % + schedule badge)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!card.isNew) {
                    val pct = (card.retention * 100).roundToInt()
                    val color = if (card.retention < retentionThreshold) palette.dangerCrimson else palette.safeGreen
                    EditorialTag(
                        text = "留存 $pct%",
                        containerColor = color.copy(alpha = 0.12f),
                        contentColor = color
                    )
                } else {
                    EditorialTag(
                        text = "新学词条",
                        containerColor = palette.accentSoft,
                        contentColor = palette.accent
                    )
                }
                if (card.reviewMode == ReviewMode.CUSTOM_SCHEDULE) {
                    EditorialTag(
                        text = if (card.pendingPostExpiryChoice) "定时已到期" else "自由定时",
                        containerColor = palette.warningAmberSoft,
                        contentColor = palette.warningAmber
                    )
                }
                if (!card.inLearningPlan) {
                    EditorialTag(
                        text = "已移出学习计划",
                        containerColor = palette.surfaceSubtle,
                        contentColor = palette.inkTertiary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Headword or Spelling Prompt
            if (sessionMode == StudySessionMode.SPELLING && !isRevealed) {
                Text(
                    text = card.meaningZh,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.inkPrimary
                )
                if (card.partOfSpeech.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = card.partOfSpeech,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkTertiary,
                        fontStyle = FontStyle.Italic
                    )
                }
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = spellingInput,
                    onValueChange = onSpellingChange,
                    placeholder = { Text("输入对应英文拼写…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCheckSpelling() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairlineStrong
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.ctaFill)
                            .clickable(onClick = onCheckSpelling),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("核对拼写", style = MaterialTheme.typography.labelLarge, color = palette.ctaInk)
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(6.dp))
                            .clickable { onSpeak(card.title, null) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "听音提示", tint = palette.inkPrimary)
                    }
                }
            } else {
                // Editorial Headword Display
                Text(
                    text = card.title,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (card.title.length > 16) 28.sp else 40.sp,
                    lineHeight = if (card.title.length > 16) 35.sp else 46.sp,
                    letterSpacing = (-0.6).sp,
                    color = palette.inkPrimary
                )

                if (spellingChecked) {
                    Spacer(Modifier.height(6.dp))
                    EditorialTag(
                        text = if (spellingCorrect) "拼写完全正确" else "你的拼写：$spellingInput",
                        containerColor = if (spellingCorrect) palette.safeGreenSoft else palette.dangerCrimsonSoft,
                        contentColor = if (spellingCorrect) palette.safeGreen else palette.dangerCrimson
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Phonetics & Dual UK / US Audio Triggers
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (card.phoneticUs.isNotBlank() || card.itemType != StudyItemType.WORD) {
                        PronounceChip(
                            label = if (card.phoneticUs.isNotBlank()) "美 ${card.phoneticUs}" else "美音朗读",
                            onClick = { onSpeak(card.title, AccentPreference.US) }
                        )
                    }
                    if (card.phoneticUk.isNotBlank()) {
                        PronounceChip(
                            label = "英 ${card.phoneticUk}",
                            onClick = { onSpeak(card.title, AccentPreference.UK) }
                        )
                    }
                }
            }

            // Contextual Cue Sentence before revealing (inspired by 不背单词!)
            if (!isRevealed && card.primaryExample != null) {
                Spacer(Modifier.height(26.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surface)
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(8.dp))
                        .clickable { onSpeakSentence(card.primaryExample.en) }
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "语境提示",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkTertiary
                        )
                        Icon(
                            Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "朗读例句",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.primaryExample.en,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 24.sp,
                        color = palette.inkPrimary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(6.dp))
                        .clickable(onClick = onReveal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "展开完整释义、词组搭配与俗语",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkSecondary
                    )
                }
            }

            // Revealed Editorial Content (Meaning + Examples + Phrases + Idioms with "问起源")
            AnimatedVisibility(
                visible = isRevealed,
                enter = fadeIn(tween(240, easing = MotionTokens.EditorialExpoOut)) +
                    expandVertically(tween(280, easing = MotionTokens.EditorialExpoOut)),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(18.dp))
                    BilateralHairlineRule(visible = isRevealed)
                    Spacer(Modifier.height(18.dp))

                    // Core Definition
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (card.partOfSpeech.isNotBlank()) {
                                EditorialTag(
                                    text = card.partOfSpeech,
                                    containerColor = palette.ctaFill,
                                    contentColor = palette.ctaInk
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = card.meaningZh,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.inkPrimary
                            )
                        }

                        // If this card ITSELF is a standalone Idiom review card, show "问起源" right next to its meaning!
                        if (card.itemType == StudyItemType.IDIOM) {
                            Spacer(Modifier.width(10.dp))
                            AskOriginPillButton(
                                hasCache = !card.idiomOriginCached.isNullOrBlank(),
                                onClick = {
                                    onAskIdiomOrigin(
                                        card.itemId,
                                        card.title,
                                        card.meaningZh,
                                        card.subtitleParentWord.orEmpty(),
                                        card.idiomOriginCached
                                    )
                                }
                            )
                        }
                    }

                    if (isAutoHydrating && card.meaningEn.isBlank() && card.primaryExample == null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "正在自动加载双语词典详解（英释 · 常考/生义 · 词性变形 · 例句与词组）…",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }

                    if (card.meaningEn.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        LiquidGlassSurface(
                            cornerRadius = 14.dp,
                            elevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                                Text(
                                    text = "英文释义",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = card.meaningEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkPrimary,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }
                    }

                    // Multi-sense breakdown with explicit 常考 (Common) and 生义 (Rare/Exam trap) badges!
                    if (card.senses.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        ArchitecturalSectionHeader(
                            title = "一词多义 · 常考与生义",
                            trailing = "${card.senses.size} 义"
                        )
                        Spacer(Modifier.height(8.dp))
                        LiquidGlassSurface(
                            cornerRadius = 18.dp,
                            elevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                card.senses.forEachIndexed { sIdx, sense ->
                                    val tag = SenseTag.fromKey(sense.tag)
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            when (tag) {
                                                SenseTag.COMMON -> EditorialTag("常考", palette.safeGreenSoft, palette.safeGreen)
                                                SenseTag.RARE -> EditorialTag("生义", palette.warningAmberSoft, palette.warningAmber)
                                                SenseTag.NORMAL -> Unit
                                            }
                                            if (sense.partOfSpeech.isNotBlank()) {
                                                Text(
                                                    text = sense.partOfSpeech,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.inkTertiary
                                                )
                                            }
                                            if (sense.meaningZh.isNotBlank()) {
                                                Text(
                                                    text = sense.meaningZh,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (tag == SenseTag.COMMON) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = palette.inkPrimary
                                                )
                                            }
                                        }
                                        if (sense.meaningEn.isNotBlank()) {
                                            Text(
                                                text = sense.meaningEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontStyle = FontStyle.Italic,
                                                color = palette.inkSecondary,
                                                modifier = Modifier.padding(top = 3.dp)
                                            )
                                        }
                                    }
                                    if (sIdx < card.senses.lastIndex) {
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                    }
                                }
                            }
                        }
                    }

                    // Morphological Word Forms Family (Verb <-> Noun <-> Adjective <-> Adverb)
                    if (card.itemType == StudyItemType.WORD && card.wordForms.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        ArchitecturalSectionHeader(
                            title = "词性变形家族",
                            trailing = "${card.wordForms.size} 变形"
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            card.wordForms.forEach { form ->
                                LiquidGlassSurface(
                                    cornerRadius = 14.dp,
                                    elevation = 3.dp,
                                    onClick = { onSpeak(form.word, null) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (form.partOfSpeech.isNotBlank()) {
                                            EditorialTag(form.partOfSpeech, palette.accentSoft, palette.accent)
                                            Spacer(Modifier.width(7.dp))
                                        }
                                        Column {
                                            Text(
                                                text = form.word,
                                                fontFamily = EditorialSerifFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 16.sp,
                                                color = palette.inkPrimary
                                            )
                                            if (form.meaningZh.isNotBlank()) {
                                                Text(
                                                    text = form.meaningZh,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.inkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Persistent Inline AI Association Card (always visible once generated — zero second click!)
                    if (cachedAssociation != null) {
                        Spacer(Modifier.height(18.dp))
                        ArchitecturalSectionHeader(
                            title = "AI 联想记忆（已保存）",
                            trailing = cachedAssociation.rootAnalysis?.root?.ifBlank { "随时可读" } ?: "随时可读"
                        )
                        Spacer(Modifier.height(10.dp))
                        LiquidGlassSurface(
                            cornerRadius = 20.dp,
                            borderAccent = palette.accentPlum,
                            elevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FourPointStarVector(size = 14.dp, color = palette.accentPlum)
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = cachedAssociation.mnemonicTitle.ifBlank { "词根辨析与趣味巧记" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.inkPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = onRegenerateAssociation,
                                        enabled = !isAssociationThinking,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Refresh,
                                            contentDescription = "重新生成联想",
                                            tint = palette.inkTertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                val rb = cachedAssociation.rootAnalysis
                                if (cachedAssociation.hasRootAnalysis && rb != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        EditorialTag(rb.root, palette.ctaFill, palette.ctaInk)
                                        Spacer(Modifier.width(8.dp))
                                        Text(rb.rootMeaning, style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                                    }
                                    if (rb.breakdown.isNotBlank()) {
                                        Spacer(Modifier.height(5.dp))
                                        InlineMarkdownText(
                                            text = rb.breakdown,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkSecondary
                                        )
                                    }
                                    if (rb.cognates.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                        rb.cognates.forEach { cog ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSpeak(cog.word, null) }
                                                    .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${cog.word}  ${cog.breakdown}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (cog.word.equals(card.title, ignoreCase = true)) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (cog.word.equals(card.title, ignoreCase = true)) palette.accent else palette.inkPrimary
                                                    )
                                                    Text(cog.meaning, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                                                }
                                                Icon(
                                                    Icons.AutoMirrored.Outlined.VolumeUp,
                                                    contentDescription = "朗读 ${cog.word}",
                                                    tint = palette.inkTertiary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                }

                                Spacer(Modifier.height(8.dp))
                                MarkdownContent(
                                    markdown = cachedAssociation.mnemonicBody.ifBlank { cachedAssociation.rawFallback },
                                    textColor = palette.inkPrimary,
                                    secondaryColor = palette.inkSecondary,
                                    accentColor = palette.accent,
                                    bodyStyle = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp
                                )
                                if (cachedAssociation.memoryTip.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GeometricDiamond(size = 5.dp, color = palette.accent)
                                        Spacer(Modifier.width(7.dp))
                                        InlineMarkdownText(
                                            text = cachedAssociation.memoryTip,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (card.rootSummary.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.surfaceSubtle)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            GeometricDiamond(
                                size = 6.dp,
                                color = palette.accent,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = card.rootSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    // Contextual Example Sentences
                    val allExamples = buildList {
                        card.primaryExample?.let { add(it) }
                        addAll(card.extraExamples)
                    }
                    if (allExamples.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        ArchitecturalSectionHeader(
                            title = "语境例句",
                            trailing = "${allExamples.size} 条"
                        )
                        Spacer(Modifier.height(10.dp))
                        val visibleExamples = if (showExtraExamples) allExamples else allExamples.take(1)
                        visibleExamples.forEachIndexed { idx, ex ->
                            SentenceRow(
                                pair = ex,
                                onSpeak = { onSpeakSentence(ex.en) }
                            )
                            if (idx < visibleExamples.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        }
                        if (allExamples.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showExtraExamples = !showExtraExamples }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showExtraExamples) "收起更多例句" else "展开其余 ${allExamples.size - 1} 条例句",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent
                                )
                                Icon(
                                    if (showExtraExamples) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Collocation Phrases Section (with user-selectable expandable examples & individual scheduling)
                    if (card.itemType == StudyItemType.WORD && card.phrases.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        ArchitecturalSectionHeader(
                            title = "常用词组搭配",
                            trailing = "${card.phrases.size} 项"
                        )
                        Spacer(Modifier.height(8.dp))
                        card.phrases.forEachIndexed { idx, phrase ->
                            val isExpanded = expandedPhrases[phrase.id] == true
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = phrase.phrase,
                                            fontFamily = EditorialSerifFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 18.sp,
                                            color = palette.inkPrimary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = phrase.meaningZh,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkSecondary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onSpeak(phrase.phrase, null) }) {
                                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "朗读词组", tint = palette.inkTertiary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onSchedulePhrase(phrase) }) {
                                            Icon(
                                                Icons.Outlined.Schedule,
                                                contentDescription = "调整词组复习计划",
                                                tint = if (phrase.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent else palette.inkTertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (phrase.examples.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (isExpanded) "收起词组例句" else "查看 ${phrase.examples.size} 条例句",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        modifier = Modifier
                                            .clickable { expandedPhrases[phrase.id] = !isExpanded }
                                            .padding(vertical = 4.dp)
                                    )
                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.surfaceSubtle)
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            phrase.examples.forEachIndexed { exIdx, ex ->
                                                SentenceRow(pair = ex, onSpeak = { onSpeakSentence(ex.en) })
                                                if (exIdx < phrase.examples.lastIndex) {
                                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < card.phrases.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        }
                    }

                    // Idioms & Slang Section — WITH "问起源" BUTTON TO THE RIGHT OF THE MEANING!
                    if (card.itemType == StudyItemType.WORD && card.idioms.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        ArchitecturalSectionHeader(
                            title = "地道俗语与习语",
                            trailing = "${card.idioms.size} 项"
                        )
                        Spacer(Modifier.height(8.dp))
                        card.idioms.forEachIndexed { idx, idiom ->
                            val isExpanded = expandedIdioms[idiom.id] == true
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = idiom.idiom,
                                        fontFamily = EditorialSerifFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onSpeakSentence(idiom.idiom) }) {
                                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "朗读俗语", tint = palette.inkTertiary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onScheduleIdiom(idiom) }) {
                                            Icon(
                                                Icons.Outlined.Schedule,
                                                contentDescription = "调整俗语复习计划",
                                                tint = if (idiom.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent else palette.inkTertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                // Idiom meaning + "问起源" button positioned cleanly to the RIGHT of the meaning
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = idiom.meaningZh,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.inkSecondary,
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    )
                                    AskOriginPillButton(
                                        hasCache = !idiom.originCached.isNullOrBlank(),
                                        onClick = {
                                            onAskIdiomOrigin(
                                                idiom.id,
                                                idiom.idiom,
                                                idiom.meaningZh,
                                                card.title,
                                                idiom.originCached
                                            )
                                        }
                                    )
                                }
                                if (idiom.examples.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (isExpanded) "收起俗语例句" else "查看 ${idiom.examples.size} 条例句",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        modifier = Modifier
                                            .clickable { expandedIdioms[idiom.id] = !isExpanded }
                                            .padding(vertical = 4.dp)
                                    )
                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.surfaceSubtle)
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            idiom.examples.forEachIndexed { exIdx, ex ->
                                                SentenceRow(pair = ex, onSpeak = { onSpeakSentence(ex.en) })
                                                if (exIdx < idiom.examples.lastIndex) {
                                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < card.idioms.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        }
                    }

                    // Apple Liquid Glass resting button -> progressive iridescent thinking wave for optional AI supplementation
                    if (card.itemType == StudyItemType.WORD &&
                        (card.meaningEn.isBlank() || card.wordForms.isEmpty() || card.phrases.isEmpty() || card.idioms.isEmpty())
                    ) {
                        Spacer(Modifier.height(18.dp))
                        val hasBasicDict = card.meaningEn.isNotBlank() && card.primaryExample != null
                        LiquidGlassProgressiveEnrichButton(
                            isThinking = isEnrichingWord,
                            idleLabel = if (hasBasicDict) {
                                "AI 深度补充缺失项（地道俗语 · 熟词僻义与更多例句）"
                            } else {
                                "AI 补全深度词典（英释 · 常考/生义 · 变形 · 词组俗语）"
                            },
                            onClick = onEnrichWord
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AskOriginPillButton(
    hasCache: Boolean,
    onClick: () -> Unit
) {
    val palette = MomeTheme.palette
    Row(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.archivalGround)
            .border(0.85.dp, palette.archivalGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.HistoryEdu,
            contentDescription = null,
            tint = palette.archivalGold,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (hasCache) "看起源" else "问起源",
            style = MaterialTheme.typography.labelSmall,
            color = palette.archivalInk,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PronounceChip(
    label: String,
    onClick: () -> Unit
) {
    val palette = MomeTheme.palette
    LiquidGlassSurface(
        cornerRadius = 14.dp,
        elevation = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = label,
                tint = palette.accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary
            )
        }
    }
}

@Composable
private fun SentenceRow(
    pair: SentencePair,
    onSpeak: () -> Unit
) {
    val palette = MomeTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSpeak)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = pair.en,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkPrimary,
                lineHeight = 22.sp
            )
            if (pair.zh.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = pair.zh,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Outlined.VolumeUp,
            contentDescription = "朗读例句",
            tint = palette.inkTertiary,
            modifier = Modifier.size(16.dp).padding(top = 3.dp)
        )
    }
}

@Composable
private fun RecallButton(
    label: String,
    tint: Color,
    softBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(softBg)
            .border(0.85.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Post-Session & Daily Goal Review Planner Screen:
 * Lets users inspect every item learned today and choose for any specific word/phrase/idiom:
 * System Curve vs Custom Time vs Exclude from learning plan (still allowing independent review!).
 */
@Composable
fun SessionCompletePlannerView(
    reviewedCount: Int,
    dailyGoalJustReached: Boolean,
    todayItems: List<TodayReviewedItemUi>,
    threshold: Float,
    onConfigureItem: (TodayReviewedItemUi) -> Unit,
    onDone: () -> Unit
) {
    val palette = MomeTheme.palette
    var showRule by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { showRule = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = palette.inkPrimary)
            }
            Text(
                text = "今日已完成 ${todayItems.size} 项",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = palette.safeGreen, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (dailyGoalJustReached) "今日学习目标达成" else "本轮学习复盘与计划分配",
                style = MaterialTheme.typography.headlineLarge,
                color = palette.inkPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "你可以为今日学过的任意单词、词组或俗语单独设定「遵循系统曲线」、「自由定时推送」或「移出学习计划（可留独立提醒）」。",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkSecondary
        )

        Spacer(Modifier.height(16.dp))
        BilateralHairlineRule(visible = showRule)
        Spacer(Modifier.height(16.dp))

        if (todayItems.isEmpty()) {
            Text(
                text = if (reviewedCount == 0) "当前词书暂无待学习条目，可前往词库切换或导入新词书。" else "本轮复盘记录已保存。",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            todayItems.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onConfigureItem(item) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.title,
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 19.sp,
                                color = palette.inkPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            EditorialTag(
                                text = item.itemType.labelZh,
                                containerColor = palette.surfaceSubtle,
                                contentColor = palette.inkTertiary
                            )
                            Spacer(Modifier.width(6.dp))
                            EditorialTag(
                                text = item.lastRating.labelZh,
                                containerColor = when (item.lastRating) {
                                    RecallRating.KNOWN -> palette.safeGreenSoft
                                    RecallRating.VAGUE -> palette.warningAmberSoft
                                    RecallRating.FORGOT -> palette.dangerCrimsonSoft
                                },
                                contentColor = when (item.lastRating) {
                                    RecallRating.KNOWN -> palette.safeGreen
                                    RecallRating.VAGUE -> palette.warningAmber
                                    RecallRating.FORGOT -> palette.dangerCrimson
                                }
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.meaningZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Right-side schedule pill
                    Column(horizontalAlignment = Alignment.End) {
                        val badgeText = when {
                            item.reviewMode == ReviewMode.CUSTOM_SCHEDULE && item.customReviewAt != null ->
                                "自由 · ${item.customLabel ?: formatScheduleDateTime(item.customReviewAt)}"
                            !item.inLearningPlan && item.reviewMode == ReviewMode.NONE -> "已移出"
                            else -> "系统曲线"
                        }
                        EditorialTag(
                            text = badgeText,
                            containerColor = if (item.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accentSoft else palette.surfaceSubtle,
                            contentColor = if (item.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent else palette.inkSecondary,
                            borderColor = if (item.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent.copy(alpha = 0.4f) else Color.Transparent
                        )
                        if (!item.inLearningPlan && item.reviewMode != ReviewMode.NONE) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "已移出计划·独立提醒",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.warningAmber
                            )
                        }
                    }
                }
                if (idx < todayItems.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.ctaFill)
                .clickable(onClick = onDone),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "完成并返回主页",
                style = MaterialTheme.typography.labelLarge,
                color = palette.ctaInk
            )
        }
    }
}
