package com.momeword.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.data.repository.StudyQueueScope
import com.momeword.app.domain.model.DashboardStatsUi
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.StudySessionMode
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.domain.model.WordbookSummaryUi
import com.momeword.app.ui.components.AdaptiveCurveVisualizerCanvas
import com.momeword.app.ui.components.DoubleBezelCard
import com.momeword.app.ui.components.EditorialSectionEyebrow
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.MachinedFluidEase
import com.momeword.app.ui.components.NestedIslandCtaButton
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    dashboard: DashboardStatsUi?,
    settings: UserSettingsUi,
    onStartStudy: (StudyQueueScope, StudySessionMode) -> Unit,
    onOpenDictation: () -> Unit,
    onOpenDictionarySearch: () -> Unit,
    onReviewExpiredItem: (StudyItemType, Long) -> Unit,
    onSnoozeExpiredItem: (StudyItemType, Long, Long, String) -> Unit,
    onOpenTodayPlanner: () -> Unit,
    onOpenWordbooks: () -> Unit,
    onOpenSchedule: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()

    // Staggered GPU-only entry choreography (alpha + translationY, zero layout passes)
    val s0 = remember { Animatable(if (reduced) 1f else 0f) }
    val s1 = remember { Animatable(if (reduced) 1f else 0f) }
    val s2 = remember { Animatable(if (reduced) 1f else 0f) }
    val s3 = remember { Animatable(if (reduced) 1f else 0f) }
    val s4 = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(reduced) {
        if (reduced) {
            s0.snapTo(1f); s1.snapTo(1f); s2.snapTo(1f); s3.snapTo(1f); s4.snapTo(1f)
        } else {
            launch { s0.animateTo(1f, tween(420, easing = MachinedFluidEase)) }
            delay(55)
            launch { s1.animateTo(1f, tween(480, easing = MachinedFluidEase)) }
            delay(60)
            launch { s2.animateTo(1f, tween(520, easing = MachinedFluidEase)) }
            delay(65)
            launch { s3.animateTo(1f, tween(540, easing = MachinedFluidEase)) }
            delay(65)
            launch { s4.animateTo(1f, tween(560, easing = MachinedFluidEase)) }
        }
    }

    val todayDone = dashboard?.todayCompletedCount ?: 0
    val goal = dashboard?.dailyGoal ?: settings.dailyGoal
    val goalProgress = (todayDone.toFloat() / max(1, goal).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = goalProgress,
        animationSpec = if (reduced) tween(1) else tween(680, easing = MachinedFluidEase),
        label = "homeGoalArcProgress"
    )

    val activeBook = dashboard?.activeWordbook
    val watermarkGlyph = activeBook?.englishTitle?.firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    val memoryProfile = settings.memoryProfile
    val portrait = remember(memoryProfile) { RetentionEngine.summarizePortrait(memoryProfile) }
    val dueTotal = (dashboard?.dueCurveCount ?: 0) + (dashboard?.dueCustomCount ?: 0)

    Box(modifier = modifier.fillMaxSize()) {
        // Whisper architectural serif watermark on the twilight sky canvas
        Text(
            text = watermarkGlyph,
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 204.sp,
            lineHeight = 184.sp,
            color = palette.watermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 114.dp)
        ) {
            // 1. Editorial Wordmark + Floating Machined Telemetry Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(s0.value),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MomeWord",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp,
                    color = palette.inkPrimary
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (palette.isDark) Color(0xCC161C30) else Color(0xE8FFFEFA)
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (palette.isDark) Color(0x22FFFFFF) else Color(0x22171C2E),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accentWarm)
                    )
                    Text(
                        text = "连续 ${dashboard?.streakDays ?: 0} 天",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(10.dp)
                            .background(palette.hairlineStrong)
                    )
                    Text(
                        text = "留存 ${((dashboard?.averageRetention ?: 1.0) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // 2. Machined Double-Bezel Dictionary Search Capsule
            DoubleBezelCard(
                outerRadius = 999.dp,
                bezelPadding = 4.dp,
                onClick = onOpenDictionarySearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(s0.value)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "查词",
                                tint = palette.accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "查单词 · 英释、常考/生义与加入生词本",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.surfaceSubtle)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "查词",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 3. Hero Study Console — Double-Bezel Machined Stage + Button-in-Button CTA
            DoubleBezelCard(
                outerRadius = 28.dp,
                bezelPadding = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(s1.value)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    // Top Row: Editorial Quota Numerals + Sculpted Precision Radial Arc
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (todayDone >= goal) "GOAL REACHED · 已达标" else "DAILY FOCUS · 今日配额",
                                    fontFamily = TabularMonoFamily,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$todayDone",
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 52.sp,
                                    lineHeight = 52.sp,
                                    letterSpacing = (-1.2).sp,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = " / $goal",
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 20.sp,
                                    color = palette.inkTertiary,
                                    modifier = Modifier.padding(bottom = 7.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (todayDone >= goal) {
                                    "今日目标已达成，可复盘巩固或调整计划"
                                } else {
                                    "剩余 ${(goal - todayDone).coerceAtLeast(0)} 项待完成"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Sculpted Precision Radial Progress Ring
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(72.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 5.dp.toPx()
                                    val inset = strokeW / 2f + 2.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                    val topLeft = Offset(inset, inset)
                                    // Whisper track ring
                                    drawArc(
                                        color = palette.hairline,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                    val sweep = (360f * animatedProgress).coerceAtLeast(if (todayDone > 0) 8f else 0f)
                                    if (sweep > 0f) {
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                colors = listOf(palette.accent, palette.accentWarm, palette.accent)
                                            ),
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Text(
                                    text = "${(goalProgress * 100).roundToInt()}%",
                                    fontFamily = TabularMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = palette.inkPrimary
                                )
                            }
                            if (todayDone > 0) {
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.surfaceSubtle)
                                        .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(999.dp))
                                        .clickable(onClick = onOpenTodayPlanner)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "今日复盘",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Signature Button-in-Button Primary CTA
                    NestedIslandCtaButton(
                        text = if (todayDone == 0) "开始今日学习" else "继续学习",
                        subtitle = if (dueTotal > 0) "智能融合 $dueTotal 项待复习与今日新词" else "语境主动回忆 · 自适应动态排期",
                        icon = Icons.Outlined.PlayArrow,
                        onClick = { onStartStudy(StudyQueueScope.DAILY_MIX, StudySessionMode.CARD_RECALL) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))

                    // Asymmetrical Recessed Tool Strip (1.0f : 1.32f — sleek horizontal capsules)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecondaryModePill(
                            title = "拼写巩固",
                            subtitle = "键入拼写",
                            icon = Icons.Outlined.Spellcheck,
                            iconTint = palette.accent,
                            iconBg = palette.accentSoft,
                            onClick = { onStartStudy(StudyQueueScope.DAILY_MIX, StudySessionMode.SPELLING) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryModePill(
                            title = "随机报听写",
                            subtitle = "已学乱序抽听",
                            icon = Icons.Outlined.RecordVoiceOver,
                            iconTint = palette.accentWarm,
                            iconBg = palette.accentWarmSoft,
                            onClick = onOpenDictation,
                            modifier = Modifier.weight(1.25f)
                        )
                    }
                }
            }

            // Expired Custom Schedule Priority Alert Strip
            val expiredItems = dashboard?.expiredCustomItems.orEmpty()
            if (expiredItems.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                ExpiredCustomAlertBlock(
                    items = expiredItems,
                    onReviewItem = onReviewExpiredItem,
                    onSnoozeItem = onSnoozeExpiredItem
                )
            }

            Spacer(Modifier.height(26.dp))

            // 4. Dynamic Personal Memory Curve & Asymmetrical Review Bento
            EditorialSectionEyebrow(
                eyebrow = "MEMORY CURVE",
                title = "动态记忆画像",
                trailing = "预警阈值 ${(settings.retentionThreshold * 100).roundToInt()}%",
                modifier = Modifier.staggerReveal(s2.value)
            )
            Spacer(Modifier.height(12.dp))

            // Wide Featured Personal Curve Card (Double-Bezel)
            DoubleBezelCard(
                outerRadius = 24.dp,
                bezelPadding = 5.dp,
                onClick = onOpenSchedule,
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(s2.value)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = portrait.archetypeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = portrait.badgeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "α=${String.format(Locale.US, "%.2f", memoryProfile.decayExponent)} · κ=${String.format(Locale.US, "%.2f", memoryProfile.stabilityScale)}×",
                            fontFamily = TabularMonoFamily,
                            fontSize = 11.sp,
                            color = palette.inkSecondary
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (memoryProfile.isCalibrated) {
                            "已采纳 ${memoryProfile.totalObservations} 次自评（认识 ${memoryProfile.knownCount} · 模糊 ${memoryProfile.vagueCount} · 遗忘 ${memoryProfile.forgotCount}）"
                        } else {
                            "每次点击「认识 / 模糊 / 遗忘」都会实时修正你的专属记忆曲线"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))
                    AdaptiveCurveVisualizerCanvas(
                        profile = memoryProfile,
                        threshold = settings.retentionThreshold,
                        referenceStabilityDays = 2.0,
                        height = 96.dp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Asymmetrical Bento Action Row (1.36f : 1f — replaces the stiff equal-width standing squares!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(s2.value),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Wider horizontal priority review lane
                DoubleBezelCard(
                    outerRadius = 22.dp,
                    bezelPadding = 4.dp,
                    accentBorder = if (dueTotal > 0) palette.warningAmber else null,
                    onClick = { onStartStudy(StudyQueueScope.DUE_ONLY, StudySessionMode.CARD_RECALL) },
                    modifier = Modifier.weight(1.36f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "低于阈值待复习",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$dueTotal",
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 30.sp,
                                    lineHeight = 32.sp,
                                    color = if (dueTotal > 0) palette.warningAmber else palette.safeGreen
                                )
                                Text(
                                    text = "项",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkTertiary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (dueTotal > 0) {
                                    "曲线 ${dashboard?.dueCurveCount ?: 0} · 定时 ${dashboard?.dueCustomCount ?: 0}"
                                } else {
                                    "当前留存稳固"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (dueTotal > 0) palette.warningAmberSoft else palette.safeGreenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "复习待复习队列",
                                tint = if (dueTotal > 0) palette.warningAmber else palette.safeGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Compact side tile for Phrases & Idioms
                DoubleBezelCard(
                    outerRadius = 22.dp,
                    bezelPadding = 4.dp,
                    onClick = { onStartStudy(StudyQueueScope.PHRASES_AND_IDIOMS, StudySessionMode.CARD_RECALL) },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "词组与俗语",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${(activeBook?.phraseCount ?: 0) + (activeBook?.idiomCount ?: 0)}",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 30.sp,
                            lineHeight = 32.sp,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(if (settings.includePhrasesInReview) "词组开" else "词组关")
                                append(" · ")
                                append(if (settings.includeIdiomsInReview) "俗语开" else "俗语关")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 5. Compact Collapsible Archive Drawer: 「词书与联网选书」 + 「近七日学习节律」
            // Keeps the home layout serene and breathable while remaining 1 tap away.
            HomeCompactArchiveDrawer(
                activeBook = activeBook,
                days = dashboard?.recentDailyCounts.orEmpty(),
                goal = goal,
                totalLearnedCount = dashboard?.totalLearnedCount ?: 0,
                onOpenWordbooks = onOpenWordbooks,
                modifier = Modifier.staggerReveal(s3.value)
            )

            // 7. Quiet AI Assistant Readiness Banner
            if (!settings.aiConfig.isConfigured) {
                Spacer(Modifier.height(18.dp))
                DoubleBezelCard(
                    outerRadius = 24.dp,
                    bezelPadding = 5.dp,
                    accentBorder = palette.accentPlum,
                    onClick = onOpenAiSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggerReveal(s4.value)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentPlumSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentPlum,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "配置 AI 学习助手",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "接入 API Key 解锁「联想记忆」与俗语「问起源」",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(palette.accentPlumSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = palette.accentPlum,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.staggerReveal(progress: Float): Modifier = this.graphicsLayer {
    val p = progress.coerceIn(0f, 1f)
    alpha = p
    translationY = (1f - p) * 18.dp.toPx()
}

@Composable
private fun SecondaryModePill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val pillShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(pillShape)
            .background(palette.surfaceSubtle.copy(alpha = if (palette.isDark) 0.72f else 0.85f))
            .border(0.75.dp, palette.hairline, pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = palette.inkTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpiredCustomAlertBlock(
    items: List<StudyCardItem>,
    onReviewItem: (StudyItemType, Long) -> Unit,
    onSnoozeItem: (StudyItemType, Long, Long, String) -> Unit
) {
    val palette = MomeTheme.palette
    DoubleBezelCard(
        outerRadius = 24.dp,
        bezelPadding = 5.dp,
        accentBorder = palette.warningAmber,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = palette.warningAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "有 ${items.size} 项自由定时已到期",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.inkPrimary
                    )
                }
                Text(
                    text = "复习后重选计划",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warningAmber
                )
            }
            Spacer(Modifier.height(10.dp))
            items.take(3).forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.title,
                                fontFamily = EditorialSerifFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            EditorialTag(
                                text = item.itemType.labelZh,
                                containerColor = palette.surfaceSubtle,
                                contentColor = palette.inkSecondary
                            )
                        }
                        Text(
                            text = item.meaningZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(999.dp))
                                .clickable { onSnoozeItem(item.itemType, item.itemId, 60L, "顺延 1 小时") }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("顺延1h", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.ctaFill)
                                .clickable { onReviewItem(item.itemType, item.itemId) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("立即复习", style = MaterialTheme.typography.labelSmall, color = palette.ctaInk)
                        }
                    }
                }
                if (idx < items.take(3).lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = palette.warningAmber.copy(alpha = 0.22f))
                }
            }
        }
    }
}

/**
 * Unified Double-Bezel Collapsible Archive Drawer consolidating
 * 「词书与联网选书」 and 「近七日学习节律」 into one calm, compact island.
 *
 * - Default collapsed when a wordbook is active so the Home layout stays airy and focused.
 * - Auto-expands the wordbook panel only when zero words exist so first-time users never miss picking a book.
 * - Features a whisper inline mini-sparkline on the collapsed 7-day row and smooth MachinedFluidEase expansion.
 */
@Composable
private fun HomeCompactArchiveDrawer(
    activeBook: WordbookSummaryUi?,
    days: List<Pair<String, Int>>,
    goal: Int,
    totalLearnedCount: Int,
    onOpenWordbooks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val hasNoWords = (activeBook?.totalWords ?: 0) == 0

    var wordbookExpanded by remember(hasNoWords) { mutableStateOf(hasNoWords) }
    var rhythmExpanded by remember { mutableStateOf(false) }

    val wordbookChevronDeg by animateFloatAsState(
        targetValue = if (wordbookExpanded) 180f else 0f,
        animationSpec = if (reduced) tween(1) else tween(300, easing = MachinedFluidEase),
        label = "wordbookDrawerChevron"
    )
    val rhythmChevronDeg by animateFloatAsState(
        targetValue = if (rhythmExpanded) 180f else 0f,
        animationSpec = if (reduced) tween(1) else tween(300, easing = MachinedFluidEase),
        label = "rhythmDrawerChevron"
    )

    val enterSpec = if (reduced) {
        fadeIn(tween(1))
    } else {
        fadeIn(tween(220, easing = MachinedFluidEase)) +
            expandVertically(tween(300, easing = MachinedFluidEase))
    }
    val exitSpec = if (reduced) {
        fadeOut(tween(1))
    } else {
        fadeOut(tween(160)) +
            shrinkVertically(tween(240, easing = MachinedFluidEase))
    }

    DoubleBezelCard(
        outerRadius = 24.dp,
        bezelPadding = 5.dp,
        accentBorder = if (hasNoWords) palette.accent else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // --- Row 1: 词书与联网选书 ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clickable { wordbookExpanded = !wordbookExpanded }
                    .padding(horizontal = 15.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accentWarmSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Book,
                            contentDescription = null,
                            tint = palette.accentWarm,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "词书与联网选书",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeBook != null && activeBook.totalWords > 0) {
                                "${activeBook.name} · ${activeBook.learnedWords}/${activeBook.totalWords}"
                            } else {
                                "尚未选择词书 · 点按展开联网广场"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentWarmSoft)
                            .border(0.65.dp, palette.accentWarm.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenWordbooks)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "选书",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentWarm,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (wordbookExpanded) "收起词书详情" else "展开词书详情",
                            tint = palette.inkSecondary,
                            modifier = Modifier
                                .size(17.dp)
                                .graphicsLayer { rotationZ = wordbookChevronDeg }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = wordbookExpanded,
                enter = enterSpec,
                exit = exitSpec
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceSubtle.copy(alpha = if (palette.isDark) 0.55f else 0.72f))
                        .border(0.65.dp, palette.hairline, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (activeBook != null && activeBook.totalWords > 0) {
                        val bookRatio = (activeBook.learnedWords.toFloat() / max(1, activeBook.totalWords).toFloat()).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeBook.englishTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = activeBook.category,
                                fontFamily = TabularMonoFamily,
                                fontSize = 10.5.sp,
                                color = palette.inkTertiary
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "已学 ${activeBook.learnedWords}/${activeBook.totalWords} 词 · 词组 ${activeBook.phraseCount} · 俗语 ${activeBook.idiomCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.hairline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bookRatio.coerceAtLeast(if (activeBook.learnedWords > 0) 0.03f else 0f))
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentWarm)))
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surface)
                                .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenWordbooks),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "切换词书 / 浏览联网词书广场",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary
                            )
                        }
                    } else {
                        Text(
                            text = "当前暂无词条 · 前往联网广场一键拉取四六级 / 考研 / 雅思 / 托福 / GRE（50,000+ 真词）或导入本地词书。",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentWarm)))
                                .clickable(onClick = onOpenWordbooks),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "打开联网词书广场（14 套全量考试词书）",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = palette.hairline,
                modifier = Modifier.padding(horizontal = 15.dp)
            )

            // --- Row 2: 近七日学习节律 ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clickable { rhythmExpanded = !rhythmExpanded }
                    .padding(horizontal = 15.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Insights,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "近七日学习节律",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "累计已学 $totalLearnedCount 项 · 每日目标 $goal 词",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!rhythmExpanded) {
                        MiniRhythmSparkline(
                            days = days,
                            goal = goal,
                            modifier = Modifier.width(46.dp).height(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (rhythmExpanded) "收起七日节律" else "展开七日节律",
                            tint = palette.inkSecondary,
                            modifier = Modifier
                                .size(17.dp)
                                .graphicsLayer { rotationZ = rhythmChevronDeg }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = rhythmExpanded,
                enter = enterSpec,
                exit = exitSpec
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceSubtle.copy(alpha = if (palette.isDark) 0.55f else 0.72f))
                        .border(0.65.dp, palette.hairline, RoundedCornerShape(16.dp))
                ) {
                    SevenDayRhythmWaveContent(
                        days = days,
                        goal = goal
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniRhythmSparkline(
    days: List<Pair<String, Int>>,
    goal: Int,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val list = if (days.isEmpty()) List(7) { "--" to 0 } else days
    val maxVal = max(goal, list.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Canvas(modifier = modifier) {
        val n = list.size.coerceAtLeast(2)
        val pad = 3.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)
        val pts = list.mapIndexed { idx, (_, count) ->
            val x = pad + (idx.toFloat() / (n - 1).toFloat()) * w
            val ratio = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val y = pad + h * (1f - ratio)
            Offset(x, y)
        }
        val path = Path()
        pts.forEachIndexed { idx, pt ->
            if (idx == 0) {
                path.moveTo(pt.x, pt.y)
            } else {
                val prev = pts[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                path.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            }
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(palette.accentPlum.copy(alpha = 0.65f), palette.accent)),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = palette.accent,
            radius = 2.4.dp.toPx(),
            center = pts.last()
        )
    }
}

/**
 * Fluid Smooth-Bezier 7-Day Rhythm Wave Content rendered cleanly inside the expanded drawer.
 */
@Composable
private fun SevenDayRhythmWaveContent(
    days: List<Pair<String, Int>>,
    goal: Int,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val list = if (days.isEmpty()) List(7) { "--" to 0 } else days
    val maxVal = max(goal, list.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Top numeric value row aligned over each day slot
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            list.forEachIndexed { idx, (_, count) ->
                val isToday = idx == list.lastIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (count > 0) "$count" else "·",
                        fontFamily = TabularMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isToday || count >= goal) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isToday && count > 0 -> palette.accent
                            count >= goal -> palette.accentWarm
                            count > 0 -> palette.inkSecondary
                            else -> palette.inkTertiary.copy(alpha = 0.55f)
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Smooth cubic-bezier rhythm spline & gradient wash
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            val n = list.size.coerceAtLeast(2)
            val slotW = size.width / n.toFloat()
            val topPad = 8.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val baseY = topPad + plotH

            // Subtle goal dashed reference line
            val goalRatio = (goal.toFloat() / maxVal.toFloat()).coerceIn(0.15f, 1f)
            val goalY = baseY - plotH * goalRatio
            drawLine(
                color = palette.hairlineStrong.copy(alpha = 0.7f),
                start = Offset(slotW * 0.25f, goalY),
                end = Offset(size.width - slotW * 0.25f, goalY),
                strokeWidth = 0.85.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f)
            )

            val pts = list.mapIndexed { idx, (_, count) ->
                val cx = slotW * idx + slotW * 0.5f
                val ratio = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val cy = baseY - plotH * ratio
                Offset(cx, cy)
            }

            // Smooth cubic Bezier curve
            val strokePath = Path()
            val areaPath = Path()
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    strokePath.moveTo(pt.x, pt.y)
                    areaPath.moveTo(pt.x, baseY)
                    areaPath.lineTo(pt.x, pt.y)
                } else {
                    val prev = pts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    strokePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    areaPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            areaPath.lineTo(pts.last().x, baseY)
            areaPath.close()

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.26f else 0.18f),
                        palette.accentWarm.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = topPad,
                    endY = baseY
                )
            )
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.accentPlum.copy(alpha = 0.75f), palette.accent, palette.accentWarm)
                ),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Whisper stems & luminous dots per day
            pts.forEachIndexed { idx, pt ->
                val count = list[idx].second
                val isToday = idx == list.lastIndex
                if (count > 0) {
                    drawLine(
                        color = (if (isToday) palette.accent else palette.hairlineStrong).copy(alpha = 0.45f),
                        start = Offset(pt.x, pt.y),
                        end = Offset(pt.x, baseY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                if (isToday) {
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.24f),
                        radius = 8.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 3.8.dp.toPx(),
                        center = pt
                    )
                } else if (count > 0) {
                    drawCircle(
                        color = if (count >= goal) palette.accentWarm else palette.accent,
                        radius = 3.dp.toPx(),
                        center = pt
                    )
                } else {
                    drawCircle(
                        color = palette.hairlineStrong,
                        radius = 2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Weekday labels row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            list.forEachIndexed { idx, (label, _) ->
                val isToday = idx == list.lastIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) palette.accent else palette.inkTertiary
                    )
                }
            }
        }
    }
}
