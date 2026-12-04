package com.momeword.app.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.ui.theme.EditorialSansFamily
import com.momeword.app.ui.theme.MomeTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Authored motion tokens distilled from Arknights graphic-design choreography
 * paired with Apple zero-overshoot spring precision.
 */
object MotionTokens {
    val EditorialExpoOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EditorialFastOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val PageTurnSpring = CubicBezierEasing(0.19f, 1.12f, 0.24f, 1f)
    const val DURATION_MICRO = 140
    const val DURATION_STATE = 240
    const val DURATION_CEREMONY = 360
    const val DURATION_SHUTTER = 380
    const val DURATION_PAGE_TURN = 420

    fun <T> precisionSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 460f
    )
}

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Diagonal architectural edge-wipe mask (38° sweep) inspired by Arknights graphic transitions.
 * Degrades cleanly to crossfade when system Remove Animations is enabled.
 */
@Composable
fun DiagonalWipeContainer(
    revealProgress: Float,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = rememberReducedMotionEnabled(),
    content: @Composable () -> Unit
) {
    val clamped = revealProgress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.drawWithContent {
            if (clamped >= 0.999f || reducedMotion) {
                drawContent()
            } else {
                val slant = size.height * 0.42f
                val sweepX = (size.width + slant) * clamped
                val maskPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(sweepX, 0f)
                    lineTo(sweepX - slant, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                clipPath(maskPath) {
                    this@drawWithContent.drawContent()
                }
                // Razor-sharp 1.5px luminous warm champagne-gold leading edge line along the cut
                if (clamped in 0.02f..0.97f) {
                    drawLine(
                        color = Color(0xB3E2B770),
                        start = Offset(sweepX, 0f),
                        end = Offset(sweepX - slant, size.height),
                        strokeWidth = 2.2f
                    )
                }
            }
        }
    ) {
        content()
    }
}

/**
 * Symmetrical center-outward 1dp hairline divider with geometric diamond nodes.
 * Draws smoothly outward from the center axis on reveal (Clip 6 inspiration).
 */
@Composable
fun BilateralHairlineRule(
    visible: Boolean,
    modifier: Modifier = Modifier,
    lineColor: Color = MomeTheme.palette.hairlineStrong,
    nodeColor: Color = MomeTheme.palette.accent
) {
    val reduced = rememberReducedMotionEnabled()
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduced) tween(1) else tween(MotionTokens.DURATION_CEREMONY, easing = MotionTokens.EditorialExpoOut),
        label = "bilateralHairline"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val cy = size.height / 2f
        val halfSpan = (size.width / 2f - 10.dp.toPx()) * progress
        val cx = size.width / 2f

        if (halfSpan > 1f) {
            drawLine(
                color = lineColor,
                start = Offset(cx - halfSpan, cy),
                end = Offset(cx + halfSpan, cy),
                strokeWidth = 1.dp.toPx()
            )
            // Tiny crisp diamond registration marks at both tips
            val r = 2.5.dp.toPx() * progress
            listOf(cx - halfSpan, cx + halfSpan).forEach { tipX ->
                val d = Path().apply {
                    moveTo(tipX, cy - r)
                    lineTo(tipX + r, cy)
                    lineTo(tipX, cy + r)
                    lineTo(tipX - r, cy)
                    close()
                }
                drawPath(d, color = nodeColor.copy(alpha = 0.85f * progress))
            }
        }
        // Center diamond anchor
        val cr = 3.dp.toPx()
        val centerD = Path().apply {
            moveTo(cx, cy - cr)
            lineTo(cx + cr, cy)
            lineTo(cx, cy + cr)
            lineTo(cx - cr, cy)
            close()
        }
        drawPath(centerD, color = nodeColor.copy(alpha = (0.35f + 0.65f * progress)))
    }
}

/**
 * Symmetrical vertical curtain mask (center-outward parting) for archival polarity transitions
 * such as the Idiom "问起源" story viewer.
 */
@Composable
fun SymmetricalCurtainReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    accentEdgeColor: Color = Color(0xFFE6C88B),
    content: @Composable () -> Unit
) {
    val reduced = rememberReducedMotionEnabled()
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduced) tween(80) else tween(MotionTokens.DURATION_SHUTTER, easing = MotionTokens.EditorialExpoOut),
        label = "symmetricalCurtain"
    )
    Box(
        modifier = modifier.drawWithContent {
            if (progress >= 0.999f || reduced) {
                drawContent()
            } else {
                val halfOpen = (size.width / 2f) * progress
                val cx = size.width / 2f
                val path = Path().apply {
                    moveTo(cx - halfOpen, 0f)
                    lineTo(cx + halfOpen, 0f)
                    lineTo(cx + halfOpen, size.height)
                    lineTo(cx - halfOpen, size.height)
                    close()
                }
                clipPath(path) {
                    this@drawWithContent.drawContent()
                }
                if (progress in 0.04f..0.96f) {
                    val alpha = (1f - progress) * 0.9f
                    drawLine(accentEdgeColor.copy(alpha = alpha), Offset(cx - halfOpen, 0f), Offset(cx - halfOpen, size.height), 1.5f)
                    drawLine(accentEdgeColor.copy(alpha = alpha), Offset(cx + halfOpen, 0f), Offset(cx + halfOpen, size.height), 1.5f)
                }
            }
        }
    ) {
        content()
    }
}

/**
 * Signature focal control: Bottom "联想" (Association) button.
 *
 * Resting: serene dark-ink architectural capsule with hairline frame & crisp 4-point star emblem.
 * Thinking: fluid, high-framerate iridescent reciprocating animation (炫彩往复流光动画)
 * sweeping back and forth smoothly across both the illuminated rim and inner aurora band.
 */
@Composable
fun IridescentAssociationButton(
    isThinking: Boolean,
    hasCachedResult: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = MotionTokens.precisionSpring(),
        label = "assocPress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "iridescentReciprocating")
    // Smooth reciprocating phase: 0 -> 1 -> 0 (往复流畅动画)
    val reciprocate by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reciprocatePhase"
    )
    // Secondary harmonic rotation for iridescent border shimmer
    val shimmerOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerOrbit"
    )

    val thinkingMix by animateFloatAsState(
        targetValue = if (isThinking) 1f else 0f,
        animationSpec = tween(260, easing = MotionTokens.EditorialExpoOut),
        label = "thinkingMix"
    )

    val iridescenceColors = remember {
        listOf(
            Color(0xFF22D3EE), // Luminous Cyan
            Color(0xFF6366F1), // Periwinkle Indigo
            Color(0xFFE879F9), // Prism Orchid
            Color(0xFFFDE68A), // Pearl Champagne Gold
            Color(0xFF34D399), // Aurora Mint
            Color(0xFF38BDF8)  // Sky Cyan
        )
    }

    val coreFill = if (palette.isDark) Color(0xFF0E1820) else Color(0xFF101720)
    val contentInk = Color(0xFFF3F7FB)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind {
                val radius = 18.dp.toPx()
                val w = size.width
                val h = size.height

                // Outer soft prismatic halo when thinking (restrained, high-craft)
                if (thinkingMix > 0.01f && !reduced) {
                    val waveX = w * (0.12f + 0.76f * reciprocate)
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.28f * thinkingMix),
                            Color(0xFFA855F7).copy(alpha = 0.16f * thinkingMix),
                            Color.Transparent
                        ),
                        center = Offset(waveX, h / 2f),
                        radius = w * 0.58f
                    )
                    drawRoundRect(
                        brush = haloBrush,
                        topLeft = Offset(-6.dp.toPx(), -5.dp.toPx()),
                        size = Size(w + 12.dp.toPx(), h + 10.dp.toPx()),
                        cornerRadius = CornerRadius(radius + 4.dp.toPx())
                    )
                }

                // Core deep matte obsidian surface
                drawRoundRect(
                    color = coreFill,
                    cornerRadius = CornerRadius(radius)
                )

                // Internal reciprocating iridescent aurora wave (back-and-forth sweep)
                if (thinkingMix > 0.01f) {
                    val shift = if (reduced) 0.5f else reciprocate
                    val bandStart = -w * 0.45f + (w * 1.15f) * shift
                    val bandEnd = bandStart + w * 0.85f
                    val internalBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF22D3EE).copy(alpha = 0.30f * thinkingMix),
                            Color(0xFF818CF8).copy(alpha = 0.34f * thinkingMix),
                            Color(0xFFE879F9).copy(alpha = 0.28f * thinkingMix),
                            Color(0xFFFDE68A).copy(alpha = 0.22f * thinkingMix),
                            Color.Transparent
                        ),
                        start = Offset(bandStart, 0f),
                        end = Offset(bandEnd, h)
                    )
                    drawRoundRect(
                        brush = internalBrush,
                        cornerRadius = CornerRadius(radius)
                    )

                    // Counter-flowing delicate specular highlight ribbon for lush depth
                    if (!reduced) {
                        val counterShift = 1f - reciprocate
                        val ribbonX = w * (0.15f + 0.70f * counterShift)
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x99FFFFFF).copy(alpha = 0.45f * thinkingMix),
                                    Color.Transparent
                                ),
                                startX = ribbonX - w * 0.28f,
                                endX = ribbonX + w * 0.28f
                            ),
                            start = Offset(radius, 1.dp.toPx()),
                            end = Offset(w - radius, 1.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Precision hairline border: subtle cyan-pearl at rest, vivid reciprocating prism while thinking
                val borderStart = if (reduced) 0f else -w * 0.4f + w * 1.1f * shimmerOrbit
                val borderBrush = if (thinkingMix > 0.05f) {
                    Brush.linearGradient(
                        colors = iridescenceColors,
                        start = Offset(borderStart, 0f),
                        end = Offset(borderStart + w * 0.95f, h)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0x6638BDF8),
                            Color(0x44818CF8),
                            Color(0x33FFFFFF),
                            Color(0x5538BDF8)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                }
                drawRoundRect(
                    brush = borderBrush,
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(width = (1.1f + 1.1f * thinkingMix).dp.toPx())
                )
            }
            .clipToBounds()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            // Custom vector 4-point star emblem (subtle breathing rotation while thinking)
            FourPointStarVector(
                size = 16.dp,
                color = if (isThinking) Color(0xFF7DD3FC) else Color(0xFF38BDF8),
                rotationDeg = if (isThinking && !reduced) (reciprocate * 180f) else 0f
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = when {
                    isThinking -> "联想推演中"
                    hasCachedResult -> "查看联想记忆"
                    else -> "联想"
                },
                fontFamily = EditorialSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = 0.8.sp,
                color = contentInk
            )
            if (isThinking) {
                Spacer(Modifier.width(10.dp))
                ReciprocatingDotWave(phase = if (reduced) 0.5f else reciprocate)
            } else if (hasCachedResult) {
                Spacer(Modifier.width(8.dp))
                Canvas(modifier = Modifier.size(6.dp)) {
                    drawCircle(color = Color(0xFF34D399))
                }
            }
        }
    }
}

@Composable
fun FourPointStarVector(
    size: Dp,
    color: Color,
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDeg }
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outer = this.size.minDimension / 2f
        val inner = outer * 0.28f
        val path = Path().apply {
            moveTo(cx, cy - outer)
            quadraticTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + outer, cy)
            quadraticTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + outer)
            quadraticTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - outer, cy)
            quadraticTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - outer)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun ReciprocatingDotWave(phase: Float) {
    Canvas(modifier = Modifier.width(24.dp).height(10.dp)) {
        val colors = listOf(Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFFFDE68A))
        val cy = size.height / 2f
        val spacing = size.width / 3f
        colors.forEachIndexed { idx, col ->
            val offsetPhase = ((phase * PI * 2.0) + idx * 0.85).toFloat()
            val scale = 0.55f + 0.45f * ((sin(offsetPhase) + 1f) / 2f)
            val x = spacing * idx + spacing * 0.5f
            drawCircle(
                color = col.copy(alpha = 0.45f + 0.55f * scale),
                radius = 2.4.dp.toPx() * scale,
                center = Offset(x, cy)
            )
        }
    }
}

/**
 * Circular iris aperture halo pulse when an AI association answer resolves.
 */
@Composable
fun IrisBloomPulse(
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val reduced = rememberReducedMotionEnabled()
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (reduced) tween(1) else tween(420, easing = MotionTokens.EditorialExpoOut),
        label = "irisBloom"
    )
    if (progress in 0.01f..0.98f && !reduced) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val maxR = hypot(size.width, size.height) * 0.55f
            val r = maxR * progress
            val alpha = (1f - progress) * 0.45f
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFF22D3EE).copy(alpha = alpha),
                        Color(0xFF818CF8).copy(alpha = alpha),
                        Color(0xFFE879F9).copy(alpha = alpha),
                        Color(0xFF22D3EE).copy(alpha = alpha)
                    )
                ),
                radius = r,
                center = Offset(size.width / 2f, size.height * 0.78f),
                style = Stroke(width = (3.5f * (1f - progress) + 1f).dp.toPx())
            )
        }
    }
}

/**
 * Apple Liquid Glass progressive AI enrichment button:
 * - Resting: serene Apple frosted glass capsule with specular sheen & refractive border.
 * - Thinking: progressively fills left-to-right with a soft translucent iridescent wave +
 *   stage-by-stage thinking captions ("解析英文释义与常考/生义…" -> "梳理词性变形…" -> "整理俗语与例句…").
 */
@Composable
fun LiquidGlassProgressiveEnrichButton(
    isThinking: Boolean,
    idleLabel: String = "AI 补全深度词典（英释 · 常考/生义 · 变形 · 词组俗语）",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = MotionTokens.precisionSpring(),
        label = "enrichPress"
    )

    val thinkingMix by animateFloatAsState(
        targetValue = if (isThinking) 1f else 0f,
        animationSpec = tween(320, easing = MotionTokens.EditorialExpoOut),
        label = "enrichThinkingMix"
    )

    val progressAnim = remember { Animatable(0f) }
    var stageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(isThinking) {
        if (isThinking) {
            stageIndex = 0
            progressAnim.snapTo(0.06f)
            progressAnim.animateTo(0.38f, tween(1800, easing = MotionTokens.EditorialExpoOut))
            stageIndex = 1
            progressAnim.animateTo(0.70f, tween(2600, easing = FastOutSlowInEasing))
            stageIndex = 2
            progressAnim.animateTo(0.92f, tween(4500, easing = FastOutSlowInEasing))
        } else {
            if (progressAnim.value > 0.05f) {
                progressAnim.animateTo(1f, tween(180, easing = MotionTokens.EditorialExpoOut))
                delay(120)
            }
            progressAnim.snapTo(0f)
            stageIndex = 0
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "enrichWave")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "enrichShimmer"
    )

    val stageLabels = remember {
        listOf(
            "正在解析英文释义与常考 / 生义…",
            "正在梳理词性变形与高频词组…",
            "正在整理地道俗语与双语例句…"
        )
    }

    val shape = RoundedCornerShape(18.dp)
    val glassBase = if (palette.isDark) Color(0xB813212C) else Color(0xD8FFFFFF)
    val specularTop = if (palette.isDark) Color(0x28FFFFFF) else Color(0xDDFFFFFF)
    val shadowColor = if (palette.isDark) Color(0x55000000) else Color(0x200F1F38)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(elevation = 6.dp, shape = shape, ambientColor = shadowColor, spotColor = shadowColor, clip = false)
            .clip(shape)
            .drawBehind {
                val r = 18.dp.toPx()
                val w = size.width
                val h = size.height

                // 1. Calm Apple Liquid Glass base fill
                drawRoundRect(color = glassBase, cornerRadius = CornerRadius(r))

                // 2. Top-left diagonal specular liquid glaze
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(specularTop, Color.Transparent),
                        start = Offset(0f, 0f),
                        end = Offset(w * 0.7f, h)
                    ),
                    cornerRadius = CornerRadius(r)
                )

                // 3. Progressive iridescent liquid fill while thinking (渐进式体现思考过程)
                val prog = progressAnim.value.coerceIn(0f, 1f)
                if (thinkingMix > 0.01f && prog > 0.01f) {
                    val fillW = w * prog
                    val fillColors = if (palette.isDark) {
                        listOf(
                            Color(0xFF0EA5E9).copy(alpha = 0.28f * thinkingMix),
                            Color(0xFF6366F1).copy(alpha = 0.32f * thinkingMix),
                            Color(0xFFA855F7).copy(alpha = 0.28f * thinkingMix),
                            Color(0xFF38BDF8).copy(alpha = 0.36f * thinkingMix)
                        )
                    } else {
                        listOf(
                            Color(0xFF0EA5E9).copy(alpha = 0.16f * thinkingMix),
                            Color(0xFF6366F1).copy(alpha = 0.18f * thinkingMix),
                            Color(0xFFA855F7).copy(alpha = 0.16f * thinkingMix),
                            Color(0xFF38BDF8).copy(alpha = 0.24f * thinkingMix)
                        )
                    }
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = fillColors,
                            startX = 0f,
                            endX = fillW.coerceAtLeast(1f)
                        ),
                        size = Size(fillW, h),
                        cornerRadius = CornerRadius(r)
                    )

                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFE879F9)),
                            startX = 0f,
                            endX = fillW.coerceAtLeast(1f)
                        ),
                        start = Offset(r * 0.5f, h - 1.5.dp.toPx()),
                        end = Offset((fillW - r * 0.3f).coerceAtLeast(r * 0.5f), h - 1.5.dp.toPx()),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 4. Refractive glass border: serene pearl at rest, softly luminous prism while thinking
                val borderBrush = if (thinkingMix > 0.05f) {
                    val shift = if (reduced) 0f else -w * 0.3f + w * 0.9f * shimmer
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.85f * thinkingMix + 0.15f),
                            Color(0xFF818CF8).copy(alpha = 0.85f * thinkingMix + 0.15f),
                            Color(0xFFE879F9).copy(alpha = 0.80f * thinkingMix + 0.15f),
                            Color(0xFF38BDF8).copy(alpha = 0.85f * thinkingMix + 0.15f)
                        ),
                        start = Offset(shift, 0f),
                        end = Offset(shift + w * 0.85f, h)
                    )
                } else if (palette.isDark) {
                    Brush.linearGradient(
                        colors = listOf(Color(0x48FFFFFF), Color(0x16FFFFFF), Color(0x3238BDF8))
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(Color(0xEEFFFFFF), Color(0x78DCE6F2), Color(0x66B2C6DE))
                    )
                }
                drawRoundRect(
                    brush = borderBrush,
                    cornerRadius = CornerRadius(r),
                    style = Stroke(width = (1.0f + 0.5f * thinkingMix).dp.toPx())
                )
            }
            .clickable(
                enabled = !isThinking,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            FourPointStarVector(
                size = 15.dp,
                color = palette.accent,
                rotationDeg = if (isThinking && !reduced) shimmer * 180f else 0f
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = if (isThinking) stageLabels[stageIndex.coerceIn(0, stageLabels.lastIndex)] else idleLabel,
                fontFamily = EditorialSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = palette.inkPrimary
            )
            if (isThinking) {
                Spacer(Modifier.width(8.dp))
                ReciprocatingDotWave(phase = if (reduced) 0.5f else shimmer)
            }
        }
    }
}
