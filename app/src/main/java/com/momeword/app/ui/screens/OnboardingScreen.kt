package com.momeword.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.data.online.OnlineWordbookCatalogItem
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.AiProviderPreset
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.UserMemoryProfile
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.domain.model.WordbookSummaryUi
import com.momeword.app.notification.ReviewNotificationHelper
import com.momeword.app.ui.components.AdaptiveCurveVisualizerCanvas
import com.momeword.app.ui.components.DoubleBezelCard
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassAmbientBackdrop
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.components.NestedIslandCtaButton
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.motion.FourPointStarVector
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * First-launch "Ink on Paper" opening sequence & 4-step guided onboarding flow
 * faithful to init-animation_001.html, harmonized with Dusk Horizon twilight surfaces:
 * - Opening: Deep ink ground -> soft radial ink-gold bloom -> rising 4-point star ->
 *   kinetic letter-by-letter staggered Source Serif "MomeWord" -> smooth crossfade into Step 0.
 * - Step navigation: ONE consistent 3D "Page Turn" directional transition (forward/backward).
 * - Exit ceremony: Dark ink veil with "MomeWord · ENTERING STUDY CABIN..." before entering Home.
 */
@Composable
fun OnboardingScreen(
    settings: UserSettingsUi,
    wordbooks: List<WordbookSummaryUi>,
    onlineCatalog: List<OnlineWordbookCatalogItem>,
    downloadingBookId: String?,
    isTestingAi: Boolean,
    aiTestStatus: String?,
    isReplayMode: Boolean,
    onUpdateDailyGoal: (Int) -> Unit,
    onUpdateAccent: (AccentPreference) -> Unit,
    onUpdateThreshold: (Float) -> Unit,
    onUpdateIncludePhrases: (Boolean) -> Unit,
    onUpdateIncludeIdioms: (Boolean) -> Unit,
    onSpeakSampleSentence: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDownloadOnlineBook: (OnlineWordbookCatalogItem) -> Unit,
    onTestAiConnection: (String, String, String) -> Unit,
    onSaveAiConfig: (AiProviderPreset, String, String, String) -> Unit,
    onComplete: () -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(0) }
    var lastStep by remember { mutableIntStateOf(0) }
    var showOpeningOverlay by remember { mutableStateOf(true) }
    var stageReady by remember { mutableStateOf(reduced) }

    // Exit ceremony veil ("Ink on Paper")
    var isExiting by remember { mutableStateOf(false) }
    val exitVeilAlpha = remember { Animatable(0f) }

    fun navigateToStep(next: Int) {
        if (next == currentStep) return
        lastStep = currentStep
        currentStep = next.coerceIn(0, 4)
    }

    fun finishWithCeremony() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            if (!reduced) {
                exitVeilAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(320, easing = MotionTokens.EditorialFastOut)
                )
                delay(180)
            }
            onComplete()
        }
    }

    BackHandler(enabled = currentStep > 0 || isReplayMode) {
        if (currentStep > 0) {
            navigateToStep(currentStep - 1)
        } else if (isReplayMode) {
            finishWithCeremony()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassAmbientBackdrop()

        // Oversized editorial ghosted watermark glyph matching init-animation_001.html
        Text(
            text = when (currentStep) {
                0 -> "M"
                1 -> "R"
                2 -> "03"
                3 -> "04"
                else -> "AI"
            },
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 210.sp,
            lineHeight = 190.sp,
            color = palette.watermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 28.dp, end = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Rail: rounded back button + 5 horizontal step pill bars + "跳过引导"
            OnboardingTopStepRail(
                currentStep = currentStep,
                totalSteps = 5,
                onBackStep = if (currentStep > 0) ({ navigateToStep(currentStep - 1) }) else null,
                onSkip = { finishWithCeremony() }
            )

            // Stage with ONE consistent directional 3D Page-Turn transition
            val isForward = currentStep >= lastStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (reduced) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                        } else {
                            fadeIn(tween(140)) togetherWith fadeOut(tween(130))
                        }
                    },
                    label = "onboardingPageTurnStage"
                ) { step ->
                    PageTurnStepContainer(
                        stepKey = step,
                        isForward = isForward,
                        reduced = reduced
                    ) {
                        when (step) {
                            0 -> OnboardingActWelcome(
                                stageReady = stageReady,
                                onStartSetup = { navigateToStep(1) },
                                onSkip = { finishWithCeremony() }
                            )

                            1 -> OnboardingActAdaptiveCurve(
                                threshold = settings.retentionThreshold,
                                onNext = { navigateToStep(2) }
                            )

                            2 -> OnboardingActPreferences(
                                settings = settings,
                                onUpdateDailyGoal = onUpdateDailyGoal,
                                onUpdateAccent = onUpdateAccent,
                                onUpdateThreshold = onUpdateThreshold,
                                onUpdateIncludePhrases = onUpdateIncludePhrases,
                                onUpdateIncludeIdioms = onUpdateIncludeIdioms,
                                onSpeakSampleSentence = onSpeakSampleSentence,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onNext = { navigateToStep(3) }
                            )

                            3 -> OnboardingActWordbookPicker(
                                wordbooks = wordbooks,
                                onlineCatalog = onlineCatalog,
                                downloadingBookId = downloadingBookId,
                                onDownloadOnlineBook = onDownloadOnlineBook,
                                onNext = { navigateToStep(4) }
                            )

                            else -> OnboardingActAiSetup(
                                settings = settings,
                                isTestingAi = isTestingAi,
                                aiTestStatus = aiTestStatus,
                                onTestAiConnection = onTestAiConnection,
                                onSaveAiConfig = onSaveAiConfig,
                                onFinish = { finishWithCeremony() }
                            )
                        }
                    }
                }
            }
        }

        // Opening Overlay — "Ink on Paper" kinetic wordmark + radial ink bloom
        if (showOpeningOverlay) {
            InkOnPaperOpeningOverlay(
                reduced = reduced,
                onStageReveal = { stageReady = true },
                onFinished = {
                    stageReady = true
                    showOpeningOverlay = false
                }
            )
        }

        // Exit Ceremony Veil
        if (isExiting && !reduced) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = exitVeilAlpha.value }
                    .background(Color(0xFF0B0D0E)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MomeWord",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFFF2EFE4)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ENTERING STUDY CABIN...",
                        fontFamily = TabularMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        color = Color(0xFFE8C174)
                    )
                }
            }
        }
    }
}

/**
 * Opening sequence faithful to init-animation_001.html:
 * Deep obsidian ground (#0B0D0E), warm radial ink bloom spreading behind the wordmark,
 * 4-point star glyph rise, letter-by-letter kinetic stagger for "MomeWord", and archival subtitle.
 */
@Composable
private fun InkOnPaperOpeningOverlay(
    reduced: Boolean,
    onStageReveal: () -> Unit,
    onFinished: () -> Unit
) {
    val letters = remember { "MomeWord".toList() }
    val bloomScale = remember { Animatable(if (reduced) 1f else 0.12f) }
    val bloomAlpha = remember { Animatable(if (reduced) 0.6f else 0f) }
    val glyphAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val letterAnims = remember { List(letters.size) { Animatable(if (reduced) 1f else 0f) } }
    val subAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(reduced) {
        if (reduced) {
            delay(160)
            onStageReveal()
            overlayAlpha.animateTo(0f, tween(180))
            onFinished()
            return@LaunchedEffect
        }

        // Soft ink bloom spreads behind the lockup
        launch {
            bloomScale.animateTo(1f, tween(1050, easing = MotionTokens.EditorialFastOut))
        }
        launch {
            bloomAlpha.animateTo(0.92f, tween(560, easing = MotionTokens.EditorialFastOut))
            bloomAlpha.animateTo(0.62f, tween(490, easing = MotionTokens.EditorialFastOut))
        }

        // 4-point star emblem rises at 80ms
        launch {
            delay(80)
            glyphAlpha.animateTo(1f, tween(480, easing = MotionTokens.EditorialFastOut))
        }

        // Kinetic letter-by-letter staggered rise (160ms + 35ms * index)
        letters.indices.forEach { idx ->
            launch {
                delay(160L + idx * 35L)
                letterAnims[idx].animateTo(1f, tween(440, easing = MotionTokens.EditorialFastOut))
            }
        }

        // Archival monospace subtitle fades in at 620ms
        launch {
            delay(620)
            subAlpha.animateTo(1f, tween(480, easing = MotionTokens.EditorialFastOut))
        }

        delay(1220)
        onStageReveal()
        overlayAlpha.animateTo(0f, tween(420, easing = MotionTokens.EditorialFastOut))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF0B0D0E)),
        contentAlignment = Alignment.Center
    ) {
        // Radial warm-gold & twilight ink bloom
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = bloomScale.value
                    scaleX = s
                    scaleY = s
                    alpha = bloomAlpha.value
                }
        ) {
            val radius = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(1f)
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x42E8C174),
                        0.45f to Color(0x285E68C4),
                        0.76f to Color(0x16145F56),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        // Center editorial lockup
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = glyphAlpha.value
                    translationY = (1f - glyphAlpha.value) * 8.dp.toPx()
                }
            ) {
                FourPointStarVector(size = 24.dp, color = Color(0xFFE8C174))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                letters.forEachIndexed { idx, ch ->
                    val anim = letterAnims[idx]
                    Text(
                        text = ch.toString(),
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 34.sp,
                        letterSpacing = 1.sp,
                        color = Color(0xFFF3F0E6),
                        modifier = Modifier.graphicsLayer {
                            val v = anim.value
                            alpha = v
                            translationY = (1f - v) * 14.dp.toPx()
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "ARCHIVAL LEXICON · 词境与记忆",
                fontFamily = TabularMonoFamily,
                fontSize = 10.5.sp,
                letterSpacing = 2.4.sp,
                color = Color(0xFFE2A75B),
                modifier = Modifier.graphicsLayer { alpha = subAlpha.value }
            )
        }
    }
}

/**
 * Single consistent "Page Turn" directional step transition from init-animation_001.html:
 * Arrives from navigation direction with a gentle 3D Y-tilt that settles flat with zero jank.
 */
@Composable
private fun PageTurnStepContainer(
    stepKey: Int,
    isForward: Boolean,
    reduced: Boolean,
    content: @Composable () -> Unit
) {
    val progress = remember(stepKey) { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(stepKey, reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = MotionTokens.DURATION_PAGE_TURN,
                    easing = MotionTokens.PageTurnSpring
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress.value
                val inv = 1f - p
                val dir = if (isForward) 1f else -1f
                alpha = p.coerceIn(0f, 1f)
                translationX = inv * dir * 28.dp.toPx()
                rotationY = inv * (-8f * dir)
                val s = 0.98f + 0.02f * p.coerceIn(0f, 1f)
                scaleX = s
                scaleY = s
                cameraDistance = 14f * density
            }
    ) {
        content()
    }
}

@Composable
private fun OnboardingTopStepRail(
    currentStep: Int,
    totalSteps: Int,
    onBackStep: (() -> Unit)?,
    onSkip: () -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 32dp rounded paper back button (hidden on step 0 without shifting step bars)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer { alpha = if (onBackStep != null) 1f else 0f }
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface.copy(alpha = 0.92f))
                    .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                    .clickable(enabled = onBackStep != null) { onBackStep?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "上一步",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 4 horizontal step pill bars (active expands 18dp -> 32dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (idx in 0 until totalSteps) {
                    val active = idx == currentStep
                    val done = idx < currentStep
                    val barWidth by animateDpAsState(
                        targetValue = if (active) 32.dp else 18.dp,
                        animationSpec = if (reduced) tween(1) else tween(320, easing = MotionTokens.EditorialFastOut),
                        label = "stepBarW_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(3.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                when {
                                    active -> palette.accent
                                    done -> palette.accent.copy(alpha = 0.5f)
                                    else -> palette.hairlineStrong
                                }
                            )
                    )
                }
            }
        }

        Text(
            text = "跳过引导",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSkip)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OnboardingActWelcome(
    stageReady: Boolean,
    onStartSetup: () -> Unit,
    onSkip: () -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()

    val p0 = remember { Animatable(if (reduced) 1f else 0f) }
    val p1 = remember { Animatable(if (reduced) 1f else 0f) }
    val p2 = remember { Animatable(if (reduced) 1f else 0f) }
    val p3 = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(stageReady, reduced) {
        if (reduced) {
            p0.snapTo(1f); p1.snapTo(1f); p2.snapTo(1f); p3.snapTo(1f)
        } else if (stageReady) {
            launch { p0.animateTo(1f, tween(360, easing = MotionTokens.EditorialFastOut)) }
            delay(85)
            launch { p1.animateTo(1f, tween(400, easing = MotionTokens.EditorialFastOut)) }
            delay(70)
            launch { p2.animateTo(1f, tween(400, easing = MotionTokens.EditorialFastOut)) }
            delay(70)
            launch { p3.animateTo(1f, tween(400, easing = MotionTokens.EditorialFastOut)) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.graphicsLayer {
                    val v = p0.value
                    alpha = v
                    translationY = (1f - v) * 16.dp.toPx()
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        FourPointStarVector(size = 16.dp, color = palette.accent)
                    }
                    Text(
                        text = "WELCOME TO MOMEWORD",
                        fontFamily = TabularMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = palette.accent
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "MomeWord",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = (-0.5).sp,
                    color = palette.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "把每个单词放回真实的语境、词根与记忆曲线里。",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.inkSecondary,
                    lineHeight = 23.sp
                )
            }

            Spacer(Modifier.height(16.dp))
            BilateralHairlineRule(visible = stageReady)
            Spacer(Modifier.height(16.dp))

            val pillars = listOf(
                Triple("01", "免密钥开箱双语词典", "不配 API Key 也能自动直显英文释义、常考/生义、词性变形、自然例句朗读与常用词组，并永久本地离线缓存。"),
                Triple("02", "动态自适应个人记忆曲线", "拒绝「千人一面」的静态遗忘曲线：你每一次点击「认识 / 模糊 / 遗忘」都会在线校准你的专属衰减斜率 α 与稳定度倍率 κ，并支持自由定时。"),
                Triple("03", "BYOK AI 词根联想与英语私教", "可自带 DeepSeek / OpenAI / Gemini 等密钥，解锁词根辨析、趣味巧记、俗语「问起源」与学习状态感知对话。")
            )
            val anims = listOf(p1, p2, p3)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pillars.forEachIndexed { idx, (indexCode, title, desc) ->
                    val anim = anims[idx]
                    LiquidGlassSurface(
                        cornerRadius = 18.dp,
                        elevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val v = anim.value
                                alpha = v
                                translationY = (1f - v) * 16.dp.toPx()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = indexCode,
                                fontFamily = TabularMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = palette.accent,
                                modifier = Modifier.padding(top = 2.dp, end = 12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.inkPrimary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(top = 18.dp, bottom = 12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.ctaFill)
                    .clickable(onClick = onStartSetup),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "了解动态曲线并开始配置（4 步）",
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ctaInk
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = palette.ctaInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSkip),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "使用默认配置，直接进入主界面",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun OnboardingActAdaptiveCurve(
    threshold: Float,
    onNext: () -> Unit
) {
    val palette = MomeTheme.palette
    var demoProfile by remember { mutableStateOf(UserMemoryProfile.DEFAULT) }
    val demoPortrait = remember(demoProfile) { RetentionEngine.summarizePortrait(demoProfile) }
    val demoNow = remember { System.currentTimeMillis() }

    fun simulateFeedback(rating: RecallRating) {
        // Simulate a realistic elapsed interval (~2.4 days on 2.0d stability) through the real engine
        val simulatedLastReview = demoNow - (2.4 * 86_400_000.0).toLong()
        demoProfile = RetentionEngine.calibrateProfile(
            currentProfile = demoProfile,
            currentStabilityDays = 2.0,
            currentDifficulty = 5.0,
            currentLapses = if (rating == RecallRating.FORGOT) 1 else 0,
            lastReviewedAt = simulatedLastReview,
            rating = rating,
            nowMillis = demoNow
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentSoft)
                        .border(0.75.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "ADAPTIVE MEMORY CURVE",
                        fontFamily = TabularMonoFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "因人而异的动态记忆曲线",
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = palette.inkPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "单一的固定遗忘曲线只能反映群体均值，无法刻画你的真实记忆画像。MomeWord 会持续采纳你每次背词时的「认识 / 模糊 / 遗忘」反馈，在线修正属于你的专属衰减曲线。",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = palette.inkSecondary,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(14.dp))

            // Interactive Live Curve Simulator powered by the real RetentionEngine!
            DoubleBezelCard(
                outerRadius = 24.dp,
                bezelPadding = 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = demoPortrait.archetypeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary
                            )
                            EditorialTag(
                                text = demoPortrait.badgeTag,
                                containerColor = palette.accentSoft,
                                contentColor = palette.accent
                            )
                        }
                        if (demoProfile.isCalibrated) {
                            Text(
                                text = "重置演示",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkTertiary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { demoProfile = UserMemoryProfile.DEFAULT }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "α=${String.format(Locale.US, "%.2f", demoProfile.decayExponent)}  ·  κ=${String.format(Locale.US, "%.2f", demoProfile.stabilityScale)}×  ·  λ=${String.format(Locale.US, "%.2f", demoProfile.lapseRecoveryFactor)}  ·  演示 ${demoProfile.totalObservations} 次",
                        fontFamily = TabularMonoFamily,
                        fontSize = 11.sp,
                        color = palette.inkSecondary
                    )

                    Spacer(Modifier.height(12.dp))
                    AdaptiveCurveVisualizerCanvas(
                        profile = demoProfile,
                        threshold = threshold,
                        referenceStabilityDays = 2.0,
                        height = 116.dp
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "点按下方按钮，实时体验算法如何重塑你的曲线：",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkTertiary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoRatingChip(
                            label = "遗忘",
                            sub = "收紧提醒",
                            tint = palette.dangerCrimson,
                            softBg = palette.dangerCrimsonSoft,
                            onClick = { simulateFeedback(RecallRating.FORGOT) },
                            modifier = Modifier.weight(1f)
                        )
                        DemoRatingChip(
                            label = "模糊",
                            sub = "温和巩固",
                            tint = palette.warningAmber,
                            softBg = palette.warningAmberSoft,
                            onClick = { simulateFeedback(RecallRating.VAGUE) },
                            modifier = Modifier.weight(1f)
                        )
                        DemoRatingChip(
                            label = "认识",
                            sub = "放缓衰减",
                            tint = palette.safeGreen,
                            softBg = palette.safeGreenSoft,
                            onClick = { simulateFeedback(RecallRating.KNOWN) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 3-State Calibration Mechanics Explanation Card
            DoubleBezelCard(
                outerRadius = 22.dp,
                bezelPadding = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "三态自评如何持续刻画你的记忆画像",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkPrimary
                    )
                    CalibrationMechanismRow(
                        badge = "认识",
                        badgeColor = palette.safeGreen,
                        badgeSoft = palette.safeGreenSoft,
                        detail = "长间隔后准确回忆会降低衰减指数 α 并提高稳定度倍率 κ，自动拉长复习间距，减少重复刷词。"
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    CalibrationMechanismRow(
                        badge = "模糊",
                        badgeColor = palette.warningAmber,
                        badgeSoft = palette.warningAmberSoft,
                        detail = "以半留存残差 (y=0.52) 识别「似曾相识」临界点，温和收紧曲线与恢复系数 λ，趁未彻底遗忘前精准补强。"
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    CalibrationMechanismRow(
                        badge = "遗忘",
                        badgeColor = palette.dangerCrimson,
                        badgeSoft = palette.dangerCrimsonSoft,
                        detail = "即时捕获高估区间，提高衰减斜率 α 并缩短失误回访间隔，让后续提醒迅速贴合你的真实节奏。"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "全部校准均在本地实时计算、零数据上传；进入主界面后可随时在首页「日程」与「设置」查看或重置画像。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkTertiary,
                lineHeight = 18.sp
            )
        }

        NestedIslandCtaButton(
            text = "下一步：设定学习节律与发音",
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 12.dp)
        )
    }
}

@Composable
private fun DemoRatingChip(
    label: String,
    sub: String,
    tint: Color,
    softBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(softBg)
            .border(0.9.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = tint.copy(alpha = 0.80f)
        )
    }
}

@Composable
private fun CalibrationMechanismRow(
    badge: String,
    badgeColor: Color,
    badgeSoft: Color,
    detail: String
) {
    val palette = MomeTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeSoft)
                .border(0.75.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor
            )
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkSecondary,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OnboardingActPreferences(
    settings: UserSettingsUi,
    onUpdateDailyGoal: (Int) -> Unit,
    onUpdateAccent: (AccentPreference) -> Unit,
    onUpdateThreshold: (Float) -> Unit,
    onUpdateIncludePhrases: (Boolean) -> Unit,
    onUpdateIncludeIdioms: (Boolean) -> Unit,
    onSpeakSampleSentence: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNext: () -> Unit
) {
    val palette = MomeTheme.palette
    val context = LocalContext.current
    val notifEnabled = ReviewNotificationHelper.canPostNotifications(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "学习节律与发音",
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = palette.inkPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "设定每日目标与遗忘预警阈值，所有参数稍后均可在「设置」中随时调整。",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = palette.inkSecondary,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(16.dp))

            // Daily Goal
            LiquidGlassSurface(cornerRadius = 18.dp, elevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "每日新学 / 复习目标",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary
                        )
                        Text(
                            "${settings.dailyGoal} 词/天",
                            fontFamily = TabularMonoFamily,
                            fontSize = 12.sp,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 20, 35, 50).forEach { goal ->
                            val selected = settings.dailyGoal == goal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                                    .border(
                                        1.dp,
                                        if (selected) palette.accent else palette.hairlineStrong,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateDailyGoal(goal) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$goal 词",
                                    fontFamily = TabularMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = if (selected) palette.accent else palette.inkPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Accent + Live Sample Sentence Preview
            LiquidGlassSurface(cornerRadius = 18.dp, elevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "默认发音口音",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary
                        )
                        Text(
                            if (settings.accentPreference == AccentPreference.UK) "英音 UK" else "美音 US",
                            fontFamily = TabularMonoFamily,
                            fontSize = 12.sp,
                            color = palette.accentWarm,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentPreference.entries.forEach { acc ->
                            val selected = settings.accentPreference == acc
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                                    .border(
                                        1.dp,
                                        if (selected) palette.accent else palette.hairlineStrong,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateAccent(acc) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (acc == AccentPreference.US) "美音 (US)" else "英音 (UK)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 13.sp,
                                    color = if (selected) palette.accent else palette.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceSubtle.copy(alpha = 0.8f))
                            .clickable { onSpeakSampleSentence("Clear context makes every word unforgettable.") }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Clear context makes every word unforgettable.",
                                fontFamily = EditorialSerifFamily,
                                fontSize = 13.sp,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "点此试听自然英/美例句朗读",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "试听例句",
                            tint = palette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Retention Threshold + Phrase/Idiom Switch + Notification Permission
            LiquidGlassSurface(cornerRadius = 18.dp, elevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "记忆曲线预警阈值",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary
                        )
                        Text(
                            "${(settings.retentionThreshold * 100).roundToInt()}%",
                            fontFamily = TabularMonoFamily,
                            fontSize = 12.sp,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.70f to "70% 宽松", 0.75f to "75% 推荐", 0.85f to "85% 严格").forEach { (th, label) ->
                            val selected = (settings.retentionThreshold * 100).roundToInt() == (th * 100).roundToInt()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                                    .border(1.dp, if (selected) palette.accent else palette.hairlineStrong, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateThreshold(th) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.accent else palette.inkPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("词组与俗语纳入复习流", style = MaterialTheme.typography.titleSmall, color = palette.inkPrimary)
                            Text("搭配词组与地道俗语独立建档参与曲线复习", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                        Switch(
                            checked = settings.includePhrasesInReview && settings.includeIdiomsInReview,
                            onCheckedChange = {
                                onUpdateIncludePhrases(it)
                                onUpdateIncludeIdioms(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                                uncheckedTrackColor = palette.hairlineStrong
                            )
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRequestNotificationPermission)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (notifEnabled) palette.safeGreen else palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("复习提醒推送权限", style = MaterialTheme.typography.titleSmall, color = palette.inkPrimary)
                                Text("用于自由定时到期与低阈值曲线提醒", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            }
                        }
                        EditorialTag(
                            text = if (notifEnabled) "已开启" else "点击授权",
                            containerColor = if (notifEnabled) palette.safeGreenSoft else palette.accentSoft,
                            contentColor = if (notifEnabled) palette.safeGreen else palette.accent
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 12.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.ctaFill)
                .clickable(onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("下一步：选择词书", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.ctaInk)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.ctaInk, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun OnboardingActWordbookPicker(
    wordbooks: List<WordbookSummaryUi>,
    onlineCatalog: List<OnlineWordbookCatalogItem>,
    downloadingBookId: String?,
    onDownloadOnlineBook: (OnlineWordbookCatalogItem) -> Unit,
    onNext: () -> Unit
) {
    val palette = MomeTheme.palette
    val featuredBooks = remember(onlineCatalog) { onlineCatalog.take(8) }
    val downloadedNames = remember(wordbooks) { wordbooks.map { it.name }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 8.dp)
    ) {
        Text(
            text = "选择初始词书",
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = palette.inkPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "点击任意词书即刻高速下载并永久离线保存；进入后也可在联网广场拉取 14 套全量词书或导入本地词书。",
            style = MaterialTheme.typography.bodySmall,
            fontSize = 13.sp,
            color = palette.inkSecondary,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            featuredBooks.forEach { item ->
                val isDownloading = downloadingBookId == item.id
                val alreadyDownloaded = item.name in downloadedNames
                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    tintColor = if (alreadyDownloaded) palette.accentSoft else null,
                    borderAccent = if (alreadyDownloaded) palette.accent else null,
                    elevation = 4.dp,
                    onClick = {
                        if (!alreadyDownloaded && downloadingBookId == null) {
                            onDownloadOnlineBook(item)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${item.estimatedCount} · ${item.description}",
                                fontFamily = TabularMonoFamily,
                                fontSize = 11.sp,
                                color = palette.inkSecondary
                            )
                        }
                        when {
                            isDownloading -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                            alreadyDownloaded -> EditorialTag(
                                text = "已下载",
                                containerColor = palette.accentWarmSoft,
                                contentColor = palette.accentWarm
                            )
                            else -> Icon(
                                Icons.Outlined.CloudDownload,
                                contentDescription = "下载词书",
                                tint = palette.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(12.dp))
        val hasDownloaded = wordbooks.any { it.sourceType != "NOTEBOOK" }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.ctaFill)
                .clickable(onClick = onNext),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hasDownloaded) "下一步：AI 联想配置" else "稍后再选：AI 联想配置",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ctaInk
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.ctaInk, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingActAiSetup(
    settings: UserSettingsUi,
    isTestingAi: Boolean,
    aiTestStatus: String?,
    onTestAiConnection: (String, String, String) -> Unit,
    onSaveAiConfig: (AiProviderPreset, String, String, String) -> Unit,
    onFinish: () -> Unit
) {
    val palette = MomeTheme.palette
    var selectedPreset by remember(settings.aiConfig.preset) { mutableStateOf(settings.aiConfig.preset) }
    var baseUrl by remember(settings.aiConfig.baseUrl) { mutableStateOf(settings.aiConfig.baseUrl) }
    var modelName by remember(settings.aiConfig.modelName) { mutableStateOf(settings.aiConfig.modelName) }
    var apiKey by remember(settings.aiConfig.apiKey) { mutableStateOf(settings.aiConfig.apiKey) }
    var showKey by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "AI 学习助手 (BYOK)",
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = palette.inkPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "自带密钥直连 OpenAI 兼容接口，Key 仅经硬件 AES-256 加密存储于本地设备；不配置也能完整使用双语词典与记忆曲线。",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = palette.inkSecondary,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(16.dp))

            LiquidGlassSurface(
                cornerRadius = 18.dp,
                borderAccent = palette.accentPlum,
                elevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "模型预设",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentPlum
                        )
                        Text(
                            "OpenAI-Compatible",
                            fontFamily = TabularMonoFamily,
                            fontSize = 11.sp,
                            color = palette.inkTertiary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiProviderPreset.entries.forEach { preset ->
                            val selected = preset == selectedPreset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                                    .border(1.dp, if (selected) palette.accent else palette.hairlineStrong, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedPreset = preset
                                        if (preset != AiProviderPreset.CUSTOM) {
                                            baseUrl = preset.defaultBaseUrl
                                            modelName = preset.defaultModel
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else palette.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key（可稍后在设置填写）") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "显示或隐藏密钥"
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPlum,
                            unfocusedBorderColor = palette.hairlineStrong
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("模型名称（Model）") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPlum,
                            unfocusedBorderColor = palette.hairlineStrong
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedPreset == AiProviderPreset.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("Base URL（OpenAI 兼容地址）") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentPlum,
                                unfocusedBorderColor = palette.hairlineStrong
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!aiTestStatus.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = aiTestStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (aiTestStatus.startsWith("连接失败")) palette.dangerCrimson else palette.safeGreen
                        )
                    }

                    if (apiKey.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentPlumSoft)
                                .border(1.dp, palette.accentPlum.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable(enabled = !isTestingAi) {
                                    onTestAiConnection(baseUrl, modelName, apiKey)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTestingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentPlum)
                            } else {
                                Text("测试 API 连通性", style = MaterialTheme.typography.labelLarge, color = palette.accentPlum, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(top = 18.dp, bottom = 12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.ctaFill)
                    .clickable {
                        if (apiKey.isNotBlank()) {
                            onSaveAiConfig(selectedPreset, baseUrl, modelName, apiKey)
                        }
                        onFinish()
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FourPointStarVector(size = 15.dp, color = palette.ctaInk)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (apiKey.isNotBlank()) "完成配置，开启 MomeWord" else "完成并开启 MomeWord",
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ctaInk
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onFinish),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂不配置，直接进入",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkSecondary
                )
            }
        }
    }
}
