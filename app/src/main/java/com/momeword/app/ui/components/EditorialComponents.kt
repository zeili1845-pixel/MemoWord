package com.momeword.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.momeword.app.domain.model.AiAssociationResult
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.UserMemoryProfile
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.motion.FourPointStarVector
import com.momeword.app.ui.motion.SymmetricalCurtainReveal
import com.momeword.app.ui.theme.EditorialSansFamily
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun GeometricDiamond(
    size: Dp = 6.dp,
    color: Color = MomeTheme.palette.accent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun ArchitecturalSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GeometricDiamond(size = 6.dp, color = palette.accent)
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkPrimary
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.75.dp)
                .background(palette.hairline)
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkTertiary
            )
        }
    }
}

@Composable
fun EditorialTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(0.75.dp, borderColor, RoundedCornerShape(4.dp))
                } else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun RetentionCurveCanvas(
    stabilityDays: Double,
    currentRetention: Double,
    threshold: Float,
    lastReviewedAt: Long?,
    memoryProfile: UserMemoryProfile = UserMemoryProfile.DEFAULT,
    showBaselineComparison: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val safeStability = if (stabilityDays <= 0.0) 1.0 else stabilityDays
    val effectiveStability = RetentionEngine.effectiveStabilityDays(safeStability, memoryProfile)
    val spanDays = max(3.0, max(safeStability, effectiveStability) * 4.5)
    val points = remember(safeStability, spanDays, memoryProfile.decayExponent, memoryProfile.stabilityScale) {
        RetentionEngine.sampleCurvePoints(safeStability, spanDays, steps = 40, profile = memoryProfile)
    }
    val baselinePoints = remember(safeStability, spanDays) {
        RetentionEngine.sampleBaselineCurvePoints(safeStability, spanDays, steps = 40)
    }
    val elapsedDays = if (lastReviewedAt != null) {
        max(0.0, (System.currentTimeMillis() - lastReviewedAt) / 86_400_000.0)
    } else 0.0
    val nowXNorm = (elapsedDays / spanDays).toFloat().coerceIn(0f, 1f)
    val retentionColor = when {
        currentRetention < threshold -> palette.dangerCrimson
        currentRetention < (threshold + 0.12f) -> palette.warningAmber
        else -> palette.safeGreen
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "当前记忆留存 ${(currentRetention * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = retentionColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "阈值 ${(threshold * 100).roundToInt()}% · 等效稳定 ${String.format(Locale.US, "%.1f", effectiveStability)}d",
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkTertiary
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        ) {
            val leftPad = 6.dp.toPx()
            val rightPad = 6.dp.toPx()
            val topPad = 8.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val plotW = size.width - leftPad - rightPad
            val plotH = size.height - topPad - bottomPad

            // Subtle horizontal grid lines (100%, 50%, 0%)
            listOf(0f, 0.5f, 1f).forEach { level ->
                val y = topPad + plotH * (1f - level)
                drawLine(
                    color = palette.hairline,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotW, y),
                    strokeWidth = 0.75.dp.toPx()
                )
            }

            // Threshold dashed line
            val thY = topPad + plotH * (1f - threshold.coerceIn(0.1f, 0.98f))
            drawLine(
                color = palette.warningAmber.copy(alpha = 0.75f),
                start = Offset(leftPad, thY),
                end = Offset(leftPad + plotW, thY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            // Generic static baseline ghost curve when user profile has calibrated away from baseline
            if (showBaselineComparison && memoryProfile.isCalibrated) {
                val basePath = Path()
                baselinePoints.forEachIndexed { idx, (xn, yn) ->
                    val px = leftPad + xn * plotW
                    val py = topPad + plotH * (1f - yn)
                    if (idx == 0) basePath.moveTo(px, py) else basePath.lineTo(px, py)
                }
                drawPath(
                    path = basePath,
                    color = palette.inkTertiary.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 1.25.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                )
            }

            // Personalized curve stroke & area wash
            val curvePath = Path()
            val fillPath = Path()
            points.forEachIndexed { idx, (xn, yn) ->
                val px = leftPad + xn * plotW
                val py = topPad + plotH * (1f - yn)
                if (idx == 0) {
                    curvePath.moveTo(px, py)
                    fillPath.moveTo(px, topPad + plotH)
                    fillPath.lineTo(px, py)
                } else {
                    curvePath.lineTo(px, py)
                    fillPath.lineTo(px, py)
                }
            }
            fillPath.lineTo(leftPad + plotW, topPad + plotH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.22f), Color.Transparent),
                    startY = topPad,
                    endY = topPad + plotH
                )
            )
            drawPath(
                path = curvePath,
                color = palette.accent,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Current point marker
            val curX = leftPad + nowXNorm * plotW
            val curY = topPad + plotH * (1f - currentRetention.toFloat().coerceIn(0f, 1f))
            drawCircle(color = retentionColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = Offset(curX, curY))
            drawCircle(color = retentionColor, radius = 3.5.dp.toPx(), center = Offset(curX, curY))
        }
        if (showBaselineComparison && memoryProfile.isCalibrated) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "实线 个人校准曲线 · 虚线 通用基准",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkTertiary
                )
                Text(
                    text = "α=${String.format(Locale.US, "%.2f", memoryProfile.decayExponent)} · κ=${String.format(Locale.US, "%.2f", memoryProfile.stabilityScale)}×",
                    fontFamily = TabularMonoFamily,
                    fontSize = 11.sp,
                    color = palette.accent
                )
            }
        }
    }
}

private data class QuickTimeOption(
    val label: String,
    val computeMillis: () -> Long
)

private fun defaultQuickTimeOptions(): List<QuickTimeOption> = listOf(
    QuickTimeOption("10分钟后") { System.currentTimeMillis() + 10 * 60_000L },
    QuickTimeOption("2小时后") { System.currentTimeMillis() + 2 * 3_600_000L },
    QuickTimeOption("今晚 21:00") {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    },
    QuickTimeOption("明早 08:00") {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    },
    QuickTimeOption("3天后") { System.currentTimeMillis() + 3 * 86_400_000L },
    QuickTimeOption("7天后") { System.currentTimeMillis() + 7 * 86_400_000L },
    QuickTimeOption("30天后") { System.currentTimeMillis() + 30 * 86_400_000L }
)

fun formatScheduleDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA)
    return sdf.format(Date(millis))
}

/**
 * Orthogonal review & learning-plan scheduler sheet for any Word, Phrase, or Idiom.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorSheet(
    title: String,
    itemType: StudyItemType,
    initialInPlan: Boolean,
    initialReviewMode: ReviewMode,
    initialCustomAt: Long?,
    initialCustomLabel: String?,
    stabilityDays: Double,
    currentRetention: Double,
    lastReviewedAt: Long?,
    threshold: Float,
    memoryProfile: UserMemoryProfile = UserMemoryProfile.DEFAULT,
    onDismiss: () -> Unit,
    onConfirm: (inPlan: Boolean, mode: ReviewMode, customAt: Long?, customLabel: String?) -> Unit
) {
    val palette = MomeTheme.palette
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var inLearningPlan by remember(title, initialInPlan) { mutableStateOf(initialInPlan) }
    var reviewMode by remember(title, initialReviewMode) { mutableStateOf(initialReviewMode) }
    var customAtMillis by remember(title, initialCustomAt) {
        mutableLongStateOf(initialCustomAt?.takeIf { it > System.currentTimeMillis() } ?: (System.currentTimeMillis() + 2 * 3_600_000L))
    }
    var customLabel by remember(title, initialCustomLabel) {
        mutableStateOf(initialCustomLabel ?: "2小时后")
    }
    val quickOptions = remember { defaultQuickTimeOptions() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EditorialTag(
                            text = itemType.labelZh,
                            containerColor = palette.accentSoft,
                            contentColor = palette.accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "复习计划配置",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = title,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        color = palette.inkPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = palette.inkSecondary)
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
            Spacer(Modifier.height(14.dp))

            if (lastReviewedAt != null) {
                RetentionCurveCanvas(
                    stabilityDays = stabilityDays,
                    currentRetention = currentRetention,
                    threshold = threshold,
                    lastReviewedAt = lastReviewedAt,
                    memoryProfile = memoryProfile
                )
                Spacer(Modifier.height(16.dp))
            }

            // Axis 1: Learning Plan Membership (orthogonal!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceSubtle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (inLearningPlan) "位于常规学习计划内" else "已移出学习计划（已熟练/无关紧要）",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (inLearningPlan) {
                            "关闭后将移出日常新学队列，但下方仍可独立保留复习提醒"
                        } else {
                            "不再占用每日新学配额；你仍可在下方单独安排复习计划"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
                Switch(
                    checked = inLearningPlan,
                    onCheckedChange = { inLearningPlan = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent,
                        uncheckedTrackColor = palette.hairlineStrong
                    )
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "复习触发方式",
                style = MaterialTheme.typography.labelLarge,
                color = palette.inkPrimary
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReviewMode.entries.forEach { mode ->
                    val selected = reviewMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) palette.ctaFill else palette.surfaceSubtle)
                            .border(
                                width = if (selected) 1.dp else 0.75.dp,
                                color = if (selected) palette.ctaFill else palette.hairline,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { reviewMode = mode }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.labelZh,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) palette.ctaInk else palette.inkSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = when (reviewMode) {
                    ReviewMode.SYSTEM_CURVE -> "遵循你的动态个人遗忘曲线（随每次认识/模糊/遗忘实时修正），留存低于 ${(threshold * 100).roundToInt()}% 时自动提醒。"
                    ReviewMode.CUSTOM_SCHEDULE -> "按你设定的时间发送定向推送；时间到达并完成复习后，将再次弹窗请你决定下一轮计划。"
                    ReviewMode.NONE -> "不触发任何复习推送（随时可在日程或词库中重新开启）。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )

            AnimatedVisibility(visible = reviewMode == ReviewMode.CUSTOM_SCHEDULE) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(
                        text = "快捷设定时间",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickOptions.forEach { opt ->
                            val active = customLabel == opt.label
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) palette.accentSoft else palette.surfaceElevated)
                                    .border(
                                        width = 0.75.dp,
                                        color = if (active) palette.accent else palette.hairline,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        customAtMillis = opt.computeMillis()
                                        customLabel = opt.label
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.accent else palette.inkPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Exact date + time picker trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceSubtle)
                            .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(8.dp))
                            .clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = customAtMillis }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        cal.set(Calendar.YEAR, y)
                                        cal.set(Calendar.MONTH, m)
                                        cal.set(Calendar.DAY_OF_MONTH, d)
                                        TimePickerDialog(
                                            context,
                                            { _, hh, mm ->
                                                cal.set(Calendar.HOUR_OF_DAY, hh)
                                                cal.set(Calendar.MINUTE, mm)
                                                cal.set(Calendar.SECOND, 0)
                                                customAtMillis = cal.timeInMillis.coerceAtLeast(System.currentTimeMillis() + 60_000L)
                                                customLabel = formatScheduleDateTime(customAtMillis)
                                            },
                                            cal.get(Calendar.HOUR_OF_DAY),
                                            cal.get(Calendar.MINUTE),
                                            true
                                        ).show()
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "自定义精确日期与时间",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = formatScheduleDateTime(customAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.ctaFill)
                    .clickable {
                        onConfirm(
                            inLearningPlan,
                            reviewMode,
                            if (reviewMode == ReviewMode.CUSTOM_SCHEDULE) customAtMillis else null,
                            if (reviewMode == ReviewMode.CUSTOM_SCHEDULE) customLabel else null
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "保存复习计划",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ctaInk
                )
            }
        }
    }
}

/**
 * Modal triggered immediately after reviewing a custom-scheduled item whose target time had elapsed.
 * Lets the learner pick the next round: re-schedule custom time, return to system curve,
 * or exclude from learning plan (with optional independent future reminder).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostExpiryDecisionDialog(
    card: StudyCardItem,
    onChooseSystemCurve: () -> Unit,
    onChooseCustomTime: (inPlan: Boolean, triggerAtMillis: Long, label: String) -> Unit,
    onChooseExcludeNone: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MomeTheme.palette
    val context = LocalContext.current
    var showRule by remember { mutableStateOf(false) }
    var keepInPlanForCustom by remember { mutableStateOf(card.inLearningPlan) }
    var selectedMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 24 * 3_600_000L) }
    var selectedLabel by remember { mutableStateOf("明早 08:00") }
    val presets = remember { defaultQuickTimeOptions().take(5) }

    LaunchedEffect(Unit) { showRule = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(0.75.dp, palette.hairlineStrong)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialTag(
                        text = "自由定时已到期 · ${card.itemType.labelZh}",
                        containerColor = palette.warningAmberSoft,
                        contentColor = palette.warningAmber
                    )
                    Text(
                        text = "留存 ${(card.retention * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = card.title,
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp,
                    color = palette.inkPrimary
                )
                Text(
                    text = card.meaningZh,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )

                Spacer(Modifier.height(12.dp))
                BilateralHairlineRule(visible = showRule)
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "该词条的自由复习时间已过，请选择下一轮安排：",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(14.dp))

                // Option A: Continue custom schedule
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceSubtle)
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(8.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "继续自由安排下一次提醒",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = formatScheduleDateTime(selectedMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { opt ->
                            val active = selectedLabel == opt.label
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (active) palette.accentSoft else palette.surface)
                                    .border(0.75.dp, if (active) palette.accent else palette.hairline, RoundedCornerShape(5.dp))
                                    .clickable {
                                        selectedMillis = opt.computeMillis()
                                        selectedLabel = opt.label
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) palette.accent else palette.inkSecondary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.surface)
                                .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(5.dp))
                                .clickable {
                                    val cal = Calendar.getInstance().apply { timeInMillis = selectedMillis }
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            cal.set(y, m, d)
                                            TimePickerDialog(
                                                context,
                                                { _, hh, mm ->
                                                    cal.set(Calendar.HOUR_OF_DAY, hh)
                                                    cal.set(Calendar.MINUTE, mm)
                                                    selectedMillis = cal.timeInMillis.coerceAtLeast(System.currentTimeMillis() + 60_000L)
                                                    selectedLabel = formatScheduleDateTime(selectedMillis)
                                                },
                                                cal.get(Calendar.HOUR_OF_DAY),
                                                cal.get(Calendar.MINUTE),
                                                true
                                            ).show()
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "自选时间",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (keepInPlanForCustom) "同时保留在日常学习计划中" else "移出学习计划，仅保留本次独立提醒",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Switch(
                            checked = keepInPlanForCustom,
                            onCheckedChange = { keepInPlanForCustom = it }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.ctaFill)
                            .clickable { onChooseCustomTime(keepInPlanForCustom, selectedMillis, selectedLabel) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "确定按此时间再次提醒",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ctaInk
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Option B: Return to System Curve
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .border(0.75.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onChooseSystemCurve)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("切回系统曲线托管", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                            Text("由连续遗忘曲线自动追踪，低于阈值再提醒", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Option C: Exclude completely
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(8.dp))
                        .clickable(onClick = onChooseExcludeNone)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "已熟练掌握 · 移出学习计划且暂不提醒",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkSecondary
                    )
                }
            }
        }
    }
}

/**
 * Confirmation dialog when the user taps "联想" or "问起源" before configuring an AI API Key.
 */
@Composable
fun AiNotConfiguredDialog(
    featureName: String,
    onConfirmNavigate: () -> Unit,
    onDecline: () -> Unit
) {
    val palette = MomeTheme.palette
    Dialog(onDismissRequest = onDecline) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(0.75.dp, palette.hairlineStrong)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FourPointStarVector(size = 16.dp, color = palette.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "尚未配置学习助手",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.inkPrimary
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "「$featureName」需要接入你自己的大模型 API Key（支持 DeepSeek、OpenAI、Gemini、硅基流动、通义千问及任意兼容接口）。密钥仅经系统 Keystore 加密保存在本机。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(6.dp))
                            .clickable(onClick = onDecline),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂不跳转", style = MaterialTheme.typography.labelLarge, color = palette.inkSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.ctaFill)
                            .clickable(onClick = onConfirmNavigate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("前往配置助手", style = MaterialTheme.typography.labelLarge, color = palette.ctaInk)
                    }
                }
            }
        }
    }
}

/**
 * Editorial Association Result Modal Sheet ("联想记忆"):
 * Displays structured Root & Cognate differentiation + playful mnemonic trick + cache status & Regenerate.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssociationResultSheet(
    word: String,
    result: AiAssociationResult,
    isRegenerating: Boolean,
    onRegenerate: () -> Unit,
    onSpeakWord: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MomeTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ruleVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ruleVisible = true }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FourPointStarVector(size = 16.dp, color = palette.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = word,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        color = palette.inkPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRegenerate, enabled = !isRegenerating) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "重新生成",
                            tint = if (isRegenerating) palette.inkTertiary else palette.accent
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = palette.inkSecondary)
                    }
                }
            }

            BilateralHairlineRule(visible = ruleVisible)
            Spacer(Modifier.height(14.dp))

            // Block 1: Root & Cognate Differentiation (when genuine root exists)
            val rootBlock = result.rootAnalysis
            if (result.hasRootAnalysis && rootBlock != null) {
                ArchitecturalSectionHeader(
                    title = "词根拆解与同根辨析",
                    trailing = rootBlock.root
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceSubtle)
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(8.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EditorialTag(
                            text = rootBlock.root,
                            containerColor = palette.ctaFill,
                            contentColor = palette.ctaInk
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = rootBlock.rootMeaning,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                    }
                    if (rootBlock.breakdown.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InlineMarkdownText(
                            text = rootBlock.breakdown,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkSecondary
                        )
                    }
                    if (rootBlock.cognates.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
                        rootBlock.cognates.forEachIndexed { idx, cognate ->
                            val isCurrent = cognate.word.equals(word, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSpeakWord(cognate.word) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = cognate.word,
                                            fontFamily = EditorialSerifFamily,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 17.sp,
                                            color = if (isCurrent) palette.accent else palette.inkPrimary
                                        )
                                        if (cognate.breakdown.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = cognate.breakdown,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.inkTertiary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = cognate.meaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkSecondary
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = "朗读 ${cognate.word}",
                                    tint = palette.inkTertiary,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                            }
                            if (idx < rootBlock.cognates.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // Block 2: Playful Mnemonic Trick
            ArchitecturalSectionHeader(title = "趣味巧记")
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accentSoft)
                    .border(0.75.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                if (result.mnemonicTitle.isNotBlank()) {
                    Text(
                        text = result.mnemonicTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                }
                MarkdownContent(
                    markdown = result.mnemonicBody.ifBlank { result.rawFallback },
                    textColor = palette.inkPrimary,
                    secondaryColor = palette.inkSecondary,
                    accentColor = palette.accent,
                    bodyStyle = MaterialTheme.typography.bodyLarge,
                    lineHeight = 24.sp
                )
                if (result.memoryTip.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = palette.accent.copy(alpha = 0.25f))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GeometricDiamond(size = 5.dp, color = palette.accent)
                        Spacer(Modifier.width(8.dp))
                        InlineMarkdownText(
                            text = result.memoryTip,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "已缓存于本地 · ${result.modelUsed.ifBlank { "AI 助手" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkTertiary
                )
                Text(
                    text = if (isRegenerating) "重新推演中…" else "点击右上角可重新生成",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkTertiary
                )
            }
        }
    }
}

/**
 * Polarity-inverted Archival Manuscript Sheet for Idiom "问起源" (inspired by Video Clip 4 & Clip 8).
 */
@Composable
fun IdiomOriginDialog(
    idiom: String,
    meaningZh: String,
    originText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSpeakIdiom: () -> Unit,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MomeTheme.palette
    var curtainOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { curtainOpen = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SymmetricalCurtainReveal(
            visible = curtainOpen,
            accentEdgeColor = palette.archivalGold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.archivalGround,
                border = BorderStroke(0.75.dp, palette.archivalHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GeometricDiamond(size = 6.dp, color = palette.archivalGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "俗语起源档案",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.archivalGold
                            )
                        }
                        Row {
                            IconButton(onClick = onSpeakIdiom) {
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "朗读俗语", tint = palette.archivalInkMuted)
                            }
                            IconButton(onClick = onRegenerate, enabled = !isLoading) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "重新溯源", tint = palette.archivalGold)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = palette.archivalInkMuted)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = idiom,
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        color = palette.archivalInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = meaningZh,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.archivalInkMuted
                    )

                    Spacer(Modifier.height(14.dp))
                    BilateralHairlineRule(
                        visible = curtainOpen,
                        lineColor = palette.archivalHairline,
                        nodeColor = palette.archivalGold
                    )
                    Spacer(Modifier.height(14.dp))

                    when {
                        isLoading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FourPointStarVector(size = 16.dp, color = palette.archivalGold)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "正在检索历史文献与语源脉络…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.archivalGold
                                )
                            }
                        }
                        !errorMessage.isNullOrBlank() -> {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFB7185)
                            )
                        }
                        !originText.isNullOrBlank() -> {
                            MarkdownContent(
                                markdown = originText,
                                textColor = palette.archivalInk.copy(alpha = 0.94f),
                                secondaryColor = palette.archivalInkMuted,
                                accentColor = palette.archivalGold,
                                codeBgColor = palette.archivalHairline.copy(alpha = 0.55f),
                                surfaceSubtleColor = palette.archivalSurface,
                                dividerColor = palette.archivalHairline,
                                bodyStyle = MaterialTheme.typography.bodyLarge,
                                lineHeight = 25.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = palette.archivalHairline)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "起源内容自动本地缓存 · 点击右上角可重新请求大模型",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.archivalInkMuted
                    )
                }
            }
        }
    }
}
