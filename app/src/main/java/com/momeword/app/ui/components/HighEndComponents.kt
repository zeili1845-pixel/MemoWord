package com.momeword.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.UserMemoryProfile
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Custom machined fluid curve (`cubic-bezier(0.32, 0.72, 0, 1)`) for Awwwards-tier tactile inertia.
 */
val MachinedFluidEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * High-craft "Double-Bezel" (Doppelrand) nested machined enclosure harmonized with
 * MomeWord's Dusk Horizon x Paper & Chrome visual world.
 *
 * - Outer Shell: recessed translucent tray with hairline ring (`outerRadius`)
 * - Inner Core: concentric paper/obsidian surface (`outerRadius - bezelPadding`) with
 *   subtle top specular highlight and whisper ambient shadow.
 * - Zero layout animations; press compression runs strictly on GPU `graphicsLayer`.
 */
@Composable
fun DoubleBezelCard(
    modifier: Modifier = Modifier,
    outerRadius: Dp = 26.dp,
    bezelPadding: Dp = 5.dp,
    accentBorder: Color? = null,
    innerTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val innerRadius = (outerRadius - bezelPadding).coerceAtLeast(10.dp)
    val outerShape = remember(outerRadius) { RoundedCornerShape(outerRadius) }
    val innerShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reduced) 0.985f else 1f,
        animationSpec = MotionTokens.precisionSpring(),
        label = "doubleBezelPress"
    )

    val outerShellBg = when {
        accentBorder != null -> accentBorder.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
        palette.isDark -> Color(0x16FFFFFF)
        else -> Color(0x0D171C2E)
    }
    val outerShellRing = when {
        accentBorder != null -> accentBorder.copy(alpha = if (palette.isDark) 0.36f else 0.30f)
        palette.isDark -> Color(0x1EFFFFFF)
        else -> Color(0x1A171C2E)
    }

    val coreFill = innerTint ?: if (palette.isDark) {
        Color(0xEA151A2E) // Starlit obsidian core
    } else {
        Color(0xF6FFFEFA) // Warm porcelain archival core
    }
    val coreRim = when {
        accentBorder != null -> accentBorder.copy(alpha = if (palette.isDark) 0.42f else 0.34f)
        palette.isDark -> Color(0x1CFFFFFF)
        else -> Color(0xCCFFFFFF)
    }
    val topSpecular = if (palette.isDark) Color(0x12FFFFFF) else Color(0xD6FFFFFF)
    val ambientShadow = if (palette.isDark) Color(0x4A040610) else Color(0x14171C2E)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(outerShape)
            .background(outerShellBg)
            .border(width = 0.75.dp, color = outerShellRing, shape = outerShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(bezelPadding)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 4.dp,
                    shape = innerShape,
                    ambientColor = ambientShadow,
                    spotColor = ambientShadow,
                    clip = false
                )
                .clip(innerShape)
                .background(coreFill)
                .drawBehind {
                    val r = innerRadius.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topSpecular, Color.Transparent),
                            startY = 0f,
                            endY = (size.height * 0.26f).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(r)
                    )
                }
                .border(width = 0.75.dp, color = coreRim, shape = innerShape),
            content = content
        )
    }
}

/**
 * Signature "Button-in-Button" Trailing Icon Pill CTA.
 * Fully rounded island pill with a dedicated circular icon well flush on the trailing edge
 * that responds with kinetic counter-motion on press.
 */
@Composable
fun NestedIslandCtaButton(
    text: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.AutoMirrored.Outlined.ArrowForward,
    containerColor: Color = MomeTheme.palette.ctaFill,
    contentColor: Color = MomeTheme.palette.ctaInk,
    height: Dp = 58.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pillScale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.98f else 1f,
        animationSpec = MotionTokens.precisionSpring(),
        label = "islandPillScale"
    )
    val badgeShift by animateFloatAsState(
        targetValue = if (pressed && !reduced) 1f else 0f,
        animationSpec = tween(220, easing = MachinedFluidEase),
        label = "islandBadgeShift"
    )

    val pillShape = RoundedCornerShape(999.dp)
    val rimColor = contentColor.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .clip(pillShape)
            .background(containerColor)
            .border(width = 0.75.dp, color = rimColor, shape = pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(start = 22.dp, end = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = contentColor.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size((height - 16.dp).coerceIn(36.dp, 44.dp))
                    .graphicsLayer {
                        val s = 1f + 0.05f * badgeShift
                        scaleX = s
                        scaleY = s
                        translationX = 2.dp.toPx() * badgeShift
                        translationY = (-1).dp.toPx() * badgeShift
                    }
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f))
                    .border(0.75.dp, contentColor.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Refined Editorial Section Header using a micro pill eyebrow instead of rotated square diamonds.
 */
@Composable
fun EditorialSectionEyebrow(
    eyebrow: String,
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentSoft)
                        .border(0.6.dp, palette.accent.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = eyebrow,
                        fontFamily = TabularMonoFamily,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkPrimary
                )
            }
            if (!trailing.isNullOrBlank()) {
                Text(
                    text = trailing,
                    fontFamily = TabularMonoFamily,
                    fontSize = 11.sp,
                    color = palette.inkTertiary
                )
            }
        }
    }
}

/**
 * Animated dual-curve visualizer comparing the static generic FSRS-5 curve (dashed)
 * against the learner's dynamically calibrated curve (solid luminous gradient) with
 * animated threshold crossing shift beacon.
 */
@Composable
fun AdaptiveCurveVisualizerCanvas(
    profile: UserMemoryProfile,
    threshold: Float = 0.75f,
    referenceStabilityDays: Double = 2.0,
    height: Dp = 118.dp,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()

    val animAlpha by animateFloatAsState(
        targetValue = profile.decayExponent.toFloat(),
        animationSpec = if (reduced) tween(1) else tween(520, easing = MachinedFluidEase),
        label = "curveAnimAlpha"
    )
    val animKappa by animateFloatAsState(
        targetValue = profile.stabilityScale.toFloat(),
        animationSpec = if (reduced) tween(1) else tween(520, easing = MachinedFluidEase),
        label = "curveAnimKappa"
    )

    val animatedProfile = remember(animAlpha, animKappa, profile.totalObservations) {
        profile.copy(
            decayExponent = animAlpha.toDouble(),
            stabilityScale = animKappa.toDouble()
        )
    }

    val spanDays = remember(referenceStabilityDays) { max(8.0, referenceStabilityDays * 5.0) }
    val baselinePoints = remember(referenceStabilityDays, spanDays) {
        RetentionEngine.sampleBaselineCurvePoints(referenceStabilityDays, spanDays, steps = 48)
    }
    val personalPoints = remember(referenceStabilityDays, spanDays, animAlpha, animKappa) {
        RetentionEngine.sampleCurvePoints(referenceStabilityDays, spanDays, steps = 48, profile = animatedProfile)
    }

    // Compute exact normalized threshold crossing x for both baseline and personal curves
    val clampedTh = threshold.toDouble().coerceIn(0.15, 0.96)
    val baseCrossDays = (referenceStabilityDays / RetentionEngine.decayFactor(RetentionEngine.DEFAULT_DECAY_EXPONENT)) *
        (clampedTh.pow(-1.0 / RetentionEngine.DEFAULT_DECAY_EXPONENT) - 1.0)
    val personalEffS = RetentionEngine.effectiveStabilityDays(referenceStabilityDays, animatedProfile)
    val safeAlpha = animAlpha.toDouble().coerceIn(RetentionEngine.MIN_DECAY_EXPONENT, RetentionEngine.MAX_DECAY_EXPONENT)
    val personalCrossDays = (personalEffS / RetentionEngine.decayFactor(safeAlpha)) *
        (clampedTh.pow(-1.0 / safeAlpha) - 1.0)

    val baseCrossX = (baseCrossDays / spanDays).toFloat().coerceIn(0.02f, 0.98f)
    val personalCrossX = (personalCrossDays / spanDays).toFloat().coerceIn(0.02f, 0.98f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val leftPad = 6.dp.toPx()
            val rightPad = 6.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Whisper horizontal reference lines (100%, 50%, 0%)
            listOf(0f, 0.5f, 1f).forEach { lvl ->
                val y = topPad + plotH * (1f - lvl)
                drawLine(
                    color = palette.hairline,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotW, y),
                    strokeWidth = 0.7.dp.toPx()
                )
            }

            // Threshold alert line
            val thY = topPad + plotH * (1f - clampedTh.toFloat())
            drawLine(
                color = palette.warningAmber.copy(alpha = 0.65f),
                start = Offset(leftPad, thY),
                end = Offset(leftPad + plotW, thY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
            )

            // Static generic baseline curve (dashed)
            val basePath = Path()
            baselinePoints.forEachIndexed { idx, (xn, yn) ->
                val px = leftPad + xn * plotW
                val py = topPad + plotH * (1f - yn)
                if (idx == 0) basePath.moveTo(px, py) else basePath.lineTo(px, py)
            }
            drawPath(
                path = basePath,
                color = palette.inkTertiary.copy(alpha = 0.48f),
                style = Stroke(
                    width = 1.35.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            )

            // Personalized curve + soft luminous gradient wash
            val personalPath = Path()
            val fillPath = Path()
            personalPoints.forEachIndexed { idx, (xn, yn) ->
                val px = leftPad + xn * plotW
                val py = topPad + plotH * (1f - yn)
                if (idx == 0) {
                    personalPath.moveTo(px, py)
                    fillPath.moveTo(px, topPad + plotH)
                    fillPath.lineTo(px, py)
                } else {
                    personalPath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
            }
            fillPath.lineTo(leftPad + plotW, topPad + plotH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.20f),
                        palette.accentWarm.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = topPad,
                    endY = topPad + plotH
                )
            )
            drawPath(
                path = personalPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.accent, palette.accentWarm, palette.accentPlum)
                ),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Baseline threshold crossing dot
            val bx = leftPad + baseCrossX * plotW
            drawCircle(
                color = palette.inkTertiary.copy(alpha = 0.55f),
                radius = 2.8.dp.toPx(),
                center = Offset(bx, thY)
            )

            // Personalized threshold crossing luminous beacon + drop hairline
            val px = leftPad + personalCrossX * plotW
            drawLine(
                color = palette.accent.copy(alpha = 0.35f),
                start = Offset(px, thY),
                end = Offset(px, topPad + plotH),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = palette.accent.copy(alpha = 0.26f),
                radius = 8.dp.toPx(),
                center = Offset(px, thY)
            )
            drawCircle(
                color = palette.accent,
                radius = 3.8.dp.toPx(),
                center = Offset(px, thY)
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.accent)
                    )
                    Text("个人曲线", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(1.5.dp)
                            .background(palette.inkTertiary.copy(alpha = 0.55f))
                    )
                    Text("通用基准", style = MaterialTheme.typography.labelSmall, color = palette.inkTertiary)
                }
            }
            val shiftPct = (((personalCrossDays / baseCrossDays) - 1.0) * 100.0).roundToInt()
            val shiftLabel = when {
                !profile.isCalibrated -> "阈值 ${(threshold * 100).roundToInt()}% · 基准"
                shiftPct > 1 -> "间隔 +${shiftPct}%"
                shiftPct < -1 -> "提前 ${-shiftPct}% 提醒"
                else -> "贴合基准"
            }
            Text(
                text = shiftLabel,
                fontFamily = TabularMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent
            )
        }
    }
}
