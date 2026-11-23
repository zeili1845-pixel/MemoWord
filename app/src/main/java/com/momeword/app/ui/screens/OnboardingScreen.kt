package com.momeword.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.domain.model.WordbookSummaryUi
import com.momeword.app.notification.ReviewNotificationHelper
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.GeometricDiamond
import com.momeword.app.ui.components.LiquidGlassAmbientBackdrop
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.motion.DiagonalWipeContainer
import com.momeword.app.ui.motion.FourPointStarVector
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.SymmetricalCurtainReveal
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * First-launch cinematic introduction & guided setup flow.
 * Choreographed directly from the Arknights graphic-design reference video:
 * - Opening: Abyssal obsidian canvas -> iridescent cyan-periwinkle-gold halo & bilateral hairline telemetry
 *   -> symmetrical paper-curtain polarity peel revealing editorial Liquid Glass stage.
 * - Step transitions: 38° diagonal edge wipe (Clip 2->3), concentric circular iris aperture (Clip 2),
 *   symmetrical architectural shutter parting (Clip 4 & 8), all zero-overshoot Expo-Out.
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
    var showOpeningCurtain by remember { mutableStateOf(!reduced) }
    val openingProgress = remember { Animatable(if (reduced) 1f else 0f) }
    val curtainPeelProgress = remember { Animatable(if (reduced) 1f else 0f) }

    // Exit veil animation when finishing onboarding
    var isExiting by remember { mutableStateOf(false) }
    val exitVeilProgress = remember { Animatable(0f) }

    fun finishWithCeremony() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            if (!reduced) {
                exitVeilProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(320, easing = MotionTokens.EditorialExpoOut)
                )
            }
            onComplete()
        }
    }

    LaunchedEffect(Unit) {
        if (!reduced) {
            // Phase 1: Iridescent halo + bilateral hairlines bloom on abyssal ink canvas (Clip 6)
            openingProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(560, easing = MotionTokens.EditorialExpoOut)
            )
            delay(180)
            // Phase 2: Symmetrical architectural curtains part outward revealing the live stage (Clip 4 & 8)
            curtainPeelProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(520, easing = MotionTokens.EditorialExpoOut)
            )
            showOpeningCurtain = false
        }
    }

    BackHandler(enabled = currentStep > 0 || isReplayMode) {
        if (currentStep > 0) {
            currentStep -= 1
        } else if (isReplayMode) {
            finishWithCeremony()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassAmbientBackdrop()

        // Architectural ghosted watermark glyphs (Clip 1 drafting canvas DNA)
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = when (currentStep) {
                    0 -> "M"
                    1 -> "02"
                    2 -> "03"
                    else -> "AI"
                },
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 240.sp,
                color = palette.watermark,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Minimal Architectural Telemetry Step Rail (Clip 6 & 8 DNA)
            OnboardingTopStepRail(
                currentStep = currentStep,
                totalSteps = 4,
                onBackStep = if (currentStep > 0) ({ currentStep -= 1 }) else null,
                onSkip = { finishWithCeremony() }
            )

            // Main Interactive Stage with Authored Video-Inspired Mask Transitions per step!
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (reduced) {
                            fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                        } else {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "onboardingStepStage"
                ) { step ->
                    OnboardingStepMaskContainer(
                        step = step,
                        reduced = reduced
                    ) {
                        when (step) {
                            0 -> OnboardingActWelcome(
                                stageReady = !showOpeningCurtain || curtainPeelProgress.value > 0.45f,
                                onStartSetup = { currentStep = 1 },
                                onSkip = { finishWithCeremony() }
                            )

                            1 -> OnboardingActPreferences(
                                settings = settings,
                                onUpdateDailyGoal = onUpdateDailyGoal,
                                onUpdateAccent = onUpdateAccent,
                                onUpdateThreshold = onUpdateThreshold,
                                onUpdateIncludePhrases = onUpdateIncludePhrases,
                                onUpdateIncludeIdioms = onUpdateIncludeIdioms,
                                onSpeakSampleSentence = onSpeakSampleSentence,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onNext = { currentStep = 2 }
                            )

                            2 -> OnboardingActWordbookPicker(
                                wordbooks = wordbooks,
                                onlineCatalog = onlineCatalog,
                                downloadingBookId = downloadingBookId,
                                onDownloadOnlineBook = onDownloadOnlineBook,
                                onNext = { currentStep = 3 }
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

        // Opening Theatrical Curtain Sequence (Arknights Clip 1 + Clip 6 + Clip 8 Polarity Peel!)
        if (showOpeningCurtain) {
            ArknightsOpeningCurtainOverlay(
                bloomProgress = openingProgress.value,
                peelProgress = curtainPeelProgress.value
            )
        }

        // Exit Luminous Veil (Clip 1 luminous flash transition into Home)
        if (isExiting && !reduced) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = exitVeilProgress.value * 0.92f))
            )
        }
    }
}

/**
 * Theatrical opening curtain straight from Arknights reference clips 1, 6, and 8:
 * - Abyssal dark ink field (#070D11) with giant ghosted "M" / "W" serif watermarks
 * - Bilateral center-outward 1dp hairlines + 4x2 micro-dot matrices (Clip 6 18:00)
 * - Concentric iridescent cyan -> periwinkle -> warm-gold halo bloom around a 4-point star (Clip 6 18:50)
 * - Symmetrical paper-curtain outward peel with razor-sharp luminous edges (Clip 4 12:50 & Clip 8 26:27)
 */
@Composable
private fun ArknightsOpeningCurtainOverlay(
    bloomProgress: Float,
    peelProgress: Float
) {
    val contentFade = (1f - (peelProgress * 1.8f)).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val halfW = w / 2f
            val offset = halfW * peelProgress

            // Left & Right Symmetrical Obsidian Architectural Curtains peeling outward
            val leftEdge = (halfW - offset).coerceAtLeast(0f)
            val rightStart = (halfW + offset).coerceAtMost(w)

            if (leftEdge > 0.5f) {
                drawRect(
                    color = Color(0xFF070D11),
                    topLeft = Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(leftEdge, h)
                )
                // Luminous cyan-gold razor leading edge along left curtain
                if (peelProgress in 0.01f..0.98f) {
                    drawLine(
                        color = Color(0xCC38BDF8),
                        start = Offset(leftEdge, 0f),
                        end = Offset(leftEdge, h),
                        strokeWidth = 2.4f
                    )
                }
            }
            if (rightStart < w - 0.5f) {
                drawRect(
                    color = Color(0xFF070D11),
                    topLeft = Offset(rightStart, 0f),
                    size = androidx.compose.ui.geometry.Size(w - rightStart, h)
                )
                if (peelProgress in 0.01f..0.98f) {
                    drawLine(
                        color = Color(0xCCE6C88B),
                        start = Offset(rightStart, 0f),
                        end = Offset(rightStart, h),
                        strokeWidth = 2.4f
                    )
                }
            }

            if (contentFade > 0.02f) {
                // Concentric iridescent cyan-periwinkle-gold halo ring (Clip 6 18:50)
                val maxR = minOf(w, h) * 0.34f
                val haloR = maxR * (0.28f + 0.72f * bloomProgress)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x3D38BDF8).copy(alpha = 0.28f * contentFade),
                            Color(0x28818CF8).copy(alpha = 0.18f * contentFade),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = haloR * 1.45f
                    ),
                    radius = haloR * 1.45f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.85f * contentFade),
                            Color(0xFFA78BFA).copy(alpha = 0.75f * contentFade),
                            Color(0xFFE6C88B).copy(alpha = 0.85f * contentFade),
                            Color(0xFF38BDF8).copy(alpha = 0.85f * contentFade)
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = haloR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Inner geometric dashed/thin guide circle
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f * contentFade),
                    radius = haloR * 0.72f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.8.dp.toPx())
                )

                // Symmetrical bilateral horizontal hairlines shooting outward (Clip 6 18:00)
                val lineSpan = (w * 0.43f) * bloomProgress
                drawLine(
                    color = Color.White.copy(alpha = 0.42f * contentFade),
                    start = Offset(cx - lineSpan, cy),
                    end = Offset(cx + lineSpan, cy),
                    strokeWidth = 1.dp.toPx()
                )
                // Tiny diamond registration nodes at tips
                val dr = 3.5.dp.toPx() * bloomProgress
                listOf(cx - lineSpan, cx + lineSpan).forEach { tipX ->
                    val p = Path().apply {
                        moveTo(tipX, cy - dr)
                        lineTo(tipX + dr, cy)
                        lineTo(tipX, cy + dr)
                        lineTo(tipX - dr, cy)
                        close()
                    }
                    drawPath(p, color = Color(0xFFE6C88B).copy(alpha = 0.9f * contentFade))
                }

                // 4x2 micro-dot telemetry matrices flanking upper/lower right & left (Clip 6 signature)
                val dotStep = 6.dp.toPx()
                val dotR = 1.1.dp.toPx()
                val baseLeftX = cx - lineSpan + 8.dp.toPx()
                val baseRightX = cx + lineSpan - 28.dp.toPx()
                for (r in 0..1) {
                    for (c in 0..3) {
                        drawCircle(
                            color = Color(0xFF38BDF8).copy(alpha = 0.55f * bloomProgress * contentFade),
                            radius = dotR,
                            center = Offset(baseLeftX + c * dotStep, cy - 16.dp.toPx() + r * dotStep)
                        )
                        drawCircle(
                            color = Color(0xFFE6C88B).copy(alpha = 0.55f * bloomProgress * contentFade),
                            radius = dotR,
                            center = Offset(baseRightX + c * dotStep, cy + 12.dp.toPx() + r * dotStep)
                        )
                    }
                }
            }
        }

        // Center Editorial Lockup crystallizing on obsidian ground before peel
        if (contentFade > 0.02f) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        alpha = bloomProgress * contentFade
                        val s = 0.92f + 0.08f * bloomProgress
                        scaleX = s
                        scaleY = s
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FourPointStarVector(size = 24.dp, color = Color(0xFF38BDF8))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "MomeWord",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 36.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFFF3F7FA)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ARCHIVAL LEXICON · 词境与记忆",
                    fontFamily = TabularMonoFamily,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = Color(0xFFE6C88B)
                )
            }
        }
    }
}

/**
 * Distinct authored geometric mask transition for each onboarding stage:
 * - Step 0: Symmetrical vertical curtain reveal (Clip 4 & 8)
 * - Step 1: 38° diagonal edge wipe with luminous razor line (Clip 2 -> 3)
 * - Step 2: Concentric circular iris aperture reveal with cyan-periwinkle ring (Clip 2)
 * - Step 3: Symmetrical horizontal shutter parting with warm gold edge (Clip 4)
 */
@Composable
private fun OnboardingStepMaskContainer(
    step: Int,
    reduced: Boolean,
    content: @Composable () -> Unit
) {
    val progress = remember(step) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(step, reduced) {
        if (!reduced) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(420, easing = MotionTokens.EditorialExpoOut)
            )
        } else {
            progress.snapTo(1f)
        }
    }

    when (step) {
        1 -> DiagonalWipeContainer(
            revealProgress = progress.value,
            reducedMotion = reduced,
            modifier = Modifier.fillMaxSize(),
            content = content
        )

        2 -> CircularIrisRevealContainer(
            revealProgress = progress.value,
            reducedMotion = reduced,
            modifier = Modifier.fillMaxSize(),
            content = content
        )

        3 -> SymmetricalCurtainReveal(
            visible = progress.value > 0.05f,
            accentEdgeColor = Color(0xFFE6C88B),
            modifier = Modifier.fillMaxSize(),
            content = content
        )

        else -> Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    alpha = p
                    translationY = (1f - p) * 14f
                }
        ) {
            content()
        }
    }
}

/**
 * Concentric circular iris / aperture mask reveal directly adapted from Arknights Clip 2 (06:00-06:27).
 */
@Composable
private fun CircularIrisRevealContainer(
    revealProgress: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val clamped = revealProgress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.drawWithContent {
            if (clamped >= 0.999f || reducedMotion) {
                drawContent()
            } else {
                val cx = size.width / 2f
                val cy = size.height * 0.42f
                val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat() * 0.72f
                val r = maxRadius * clamped
                val mask = Path().apply {
                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                }
                clipPath(mask) {
                    this@drawWithContent.drawContent()
                }
                if (clamped in 0.03f..0.96f) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color(0xCC38BDF8), Color(0xCCA78BFA), Color(0xCC34D399), Color(0xCC38BDF8)),
                            center = Offset(cx, cy)
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (onBackStep != null) {
            IconButton(onClick = onBackStep, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "上一步",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 4.dp)
            ) {
                FourPointStarVector(size = 14.dp, color = palette.accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "01 / 04",
                    fontFamily = TabularMonoFamily,
                    fontSize = 12.sp,
                    color = palette.inkSecondary
                )
            }
        }

        // Architectural 4-diamond progression strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (idx in 0 until totalSteps) {
                val active = idx == currentStep
                val passed = idx < currentStep
                GeometricDiamond(
                    size = if (active) 8.dp else 5.dp,
                    color = when {
                        active -> palette.accent
                        passed -> palette.accent.copy(alpha = 0.55f)
                        else -> palette.hairlineStrong
                    }
                )
                if (idx < totalSteps - 1) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(1.dp)
                            .background(if (passed) palette.accent.copy(alpha = 0.55f) else palette.hairlineStrong)
                    )
                }
            }
        }

        Text(
            text = "跳过",
            style = MaterialTheme.typography.labelLarge,
            color = palette.inkSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onSkip)
                .padding(horizontal = 10.dp, vertical = 6.dp)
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

    // 3-tier staggered plaque animation (45ms cascade like reference video!)
    val p0 = remember { Animatable(if (reduced) 1f else 0f) }
    val p1 = remember { Animatable(if (reduced) 1f else 0f) }
    val p2 = remember { Animatable(if (reduced) 1f else 0f) }
    val p3 = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(stageReady, reduced) {
        if (stageReady && !reduced) {
            launch { p0.animateTo(1f, tween(340, easing = MotionTokens.EditorialExpoOut)) }
            delay(55)
            launch { p1.animateTo(1f, tween(340, easing = MotionTokens.EditorialExpoOut)) }
            delay(55)
            launch { p2.animateTo(1f, tween(340, easing = MotionTokens.EditorialExpoOut)) }
            delay(55)
            launch { p3.animateTo(1f, tween(340, easing = MotionTokens.EditorialExpoOut)) }
        } else if (reduced) {
            p0.snapTo(1f); p1.snapTo(1f); p2.snapTo(1f); p3.snapTo(1f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "welcomeStarBreath")
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "welcomeHalo"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(10.dp))
            // Hero Editorial Header Lockup
            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = p0.value
                    translationY = (1f - p0.value) * 20f
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft)
                            .border(0.75.dp, palette.accent.copy(alpha = haloAlpha), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        FourPointStarVector(size = 16.dp, color = palette.accent)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "WELCOME TO MOMEWORD",
                        fontFamily = TabularMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        color = palette.accent
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "MomeWord",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    color = palette.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "把每个单词放回真实的语境、词根与记忆曲线里。",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.inkSecondary,
                    lineHeight = 25.sp
                )
            }

            Spacer(Modifier.height(18.dp))
            BilateralHairlineRule(visible = stageReady)
            Spacer(Modifier.height(20.dp))

            // 3 Core Pillars (staggered editorial plaques)
            val pillars = listOf(
                Triple("01", "免密钥开箱双语词典", "不配 API Key 也能自动直显英文释义、常考/生义、词性变形、自然例句朗读与常用词组，并永久本地离线缓存。"),
                Triple("02", "连续记忆留存曲线与自由定时", "采用 FSRS 幂律遗忘模型实时量化留存率，支持为任意单词、词组与俗语单独设定系统托管或精准自由定时。"),
                Triple("03", "BYOK AI 词根联想与英语私教", "可自带 DeepSeek / OpenAI / Gemini 等密钥，解锁词根辨析、趣味巧记、俗语「问起源」与学习状态感知对话。")
            )
            val anims = listOf(p1, p2, p3)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pillars.forEachIndexed { idx, (indexCode, title, desc) ->
                    val anim = anims[idx].value
                    LiquidGlassSurface(
                        cornerRadius = 20.dp,
                        elevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = anim
                                translationY = (1f - anim) * 26f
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
                                fontSize = 14.sp,
                                color = palette.accent,
                                modifier = Modifier.padding(top = 2.dp, end = 12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.ctaFill)
                    .clickable(onClick = onStartSetup),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "开始快速配置（3 步 · 约 30 秒）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ctaInk
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = palette.ctaInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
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
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
                text = "设定学习节奏与发音",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "以下偏好随时可以在「设置」中微调。",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary
            )
            Spacer(Modifier.height(16.dp))

            // Daily Goal
            LiquidGlassSurface(cornerRadius = 20.dp, elevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("每日学习目标", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.inkPrimary)
                        Text("${settings.dailyGoal} 词 / 日", fontFamily = TabularMonoFamily, fontSize = 13.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 20, 30, 50).forEach { goal ->
                            val selected = settings.dailyGoal == goal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.ctaFill else palette.surfaceSubtle)
                                    .border(
                                        0.75.dp,
                                        if (selected) palette.ctaFill else palette.hairlineStrong,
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
                                    color = if (selected) palette.ctaInk else palette.inkPrimary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Accent + Live Sample Sentence Audio Preview!
            LiquidGlassSurface(cornerRadius = 20.dp, elevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("优先朗读口音（单词与例句通用）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.inkPrimary)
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
                                    .height(44.dp)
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
                                    text = if (acc == AccentPreference.US) "美式发音 · US" else "英式发音 · UK",
                                    style = MaterialTheme.typography.labelLarge,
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Clear context makes every word unforgettable.",
                                style = MaterialTheme.typography.bodySmall,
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Retention Curve Threshold + Phrase/Idiom Switch + Notification Permission
            LiquidGlassSurface(cornerRadius = 20.dp, elevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("记忆曲线提醒阈值", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.inkPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("当单词留存率跌破该阈值时，系统自动推送复习提醒。", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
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
                                    .height(42.dp)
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
                            .clip(RoundedCornerShape(12.dp))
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
                Text("下一步 · 选择第一本词书", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.ctaInk)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.ctaInk, modifier = Modifier.size(18.dp))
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
    val featuredBooks = remember(onlineCatalog) {
        onlineCatalog.take(8)
    }
    val downloadedNames = remember(wordbooks) { wordbooks.map { it.name }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 8.dp)
    ) {
        Text(
            text = "挑选你的第一本词书",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "点击任意词书即刻高速下载并永久离线保存（全部 14 套全量词书及本地导入随时可在「学习 -> 词书」查看）。",
            style = MaterialTheme.typography.bodySmall,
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
                    borderAccent = if (alreadyDownloaded) palette.safeGreen else null,
                    elevation = 5.dp,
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
                            .padding(horizontal = 15.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                EditorialTag(item.estimatedCount, palette.accentSoft, palette.accent)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                        when {
                            isDownloading -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                            alreadyDownloaded -> Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "已下载",
                                tint = palette.safeGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            else -> Icon(
                                Icons.Outlined.CloudDownload,
                                contentDescription = "下载词书",
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp)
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
                    text = if (hasDownloaded) "已选好词书 · 下一步" else "稍后再选 · 下一步",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ctaInk
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.ctaInk, modifier = Modifier.size(18.dp))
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "配置 AI 学习助手（可选）",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "完全可选：不配置 API Key 也能完整使用双语词典、例句朗读与记忆曲线。填入自己的密钥（本机硬件 AES-256 加密存储）后即可解锁词根联想、俗语「问起源」与 AI 英语私教。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(14.dp))

            LiquidGlassSurface(cornerRadius = 20.dp, elevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("选择模型服务商", style = MaterialTheme.typography.labelLarge, color = palette.inkSecondary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiProviderPreset.entries.forEach { preset ->
                            val selected = preset == selectedPreset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle)
                                    .border(1.dp, if (selected) palette.accent else palette.hairlineStrong, RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedPreset = preset
                                        if (preset != AiProviderPreset.CUSTOM) {
                                            baseUrl = preset.defaultBaseUrl
                                            modelName = preset.defaultModel
                                        }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else palette.inkPrimary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key（留空可直接跳过）") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "显示或隐藏密钥"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("模型名称（Model）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedPreset == AiProviderPreset.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("Base URL（OpenAI 兼容地址）") },
                            singleLine = true,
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
                                .background(palette.accentSoft)
                                .border(0.75.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable(enabled = !isTestingAi) {
                                    onTestAiConnection(baseUrl, modelName, apiKey)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTestingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                            } else {
                                Text("测试 API 连通性", style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.SemiBold)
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
                    .height(54.dp)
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
                        text = if (apiKey.isNotBlank()) "保存密钥并开启 MomeWord" else "完成并开启 MomeWord",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ctaInk
                    )
                }
            }
        }
    }
}
