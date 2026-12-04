package com.momeword.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.data.repository.StudyQueueScope
import com.momeword.app.domain.model.DashboardStatsUi
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.StudySessionMode
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.GeometricDiamond
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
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
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val heroAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduced) tween(1) else tween(320, easing = MotionTokens.EditorialExpoOut),
        label = "homeHeroAlpha"
    )
    val heroShiftY by animateFloatAsState(
        targetValue = if (entered) 0f else 18f,
        animationSpec = if (reduced) tween(1) else tween(340, easing = MotionTokens.EditorialExpoOut),
        label = "homeHeroY"
    )

    val todayDone = dashboard?.todayCompletedCount ?: 0
    val goal = dashboard?.dailyGoal ?: settings.dailyGoal
    val goalProgress = (todayDone.toFloat() / max(1, goal).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = goalProgress,
        animationSpec = if (reduced) tween(1) else tween(500, easing = MotionTokens.EditorialExpoOut),
        label = "goalProgress"
    )

    val activeBook = dashboard?.activeWordbook
    val watermarkGlyph = activeBook?.englishTitle?.firstOrNull()?.uppercaseChar()?.toString() ?: "M"

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        // Subtle architectural background watermark glyph matching momeword-ui_002.html
        Text(
            text = watermarkGlyph,
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 200.sp,
            lineHeight = 180.sp,
            color = palette.watermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 108.dp)
                .graphicsLayer {
                    alpha = heroAlpha
                    translationY = heroShiftY
                }
        ) {
            // Top telemetry bar (clean pipe-separated metrics, zero eyebrows)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MomeWord",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.4).sp,
                    color = palette.inkPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "连续 ${dashboard?.streakDays ?: 0} 天",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentWarm,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.hairlineStrong
                    )
                    Text(
                        text = "留存 ${((dashboard?.averageRetention ?: 1.0) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Instant Dictionary Lookup Bar (like 不背单词: tap anytime to search words & add to Notebook!)
            LiquidGlassSurface(
                cornerRadius = 18.dp,
                elevation = 5.dp,
                onClick = onOpenDictionarySearch,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "查词",
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "查单词 · 英释、常考/生义与加入生词本",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkTertiary
                        )
                    }
                    EditorialTag("查词", palette.accentSoft, palette.accent)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Primary Hero Focus Area: Active wordbook & today's quota
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$todayDone",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 52.sp,
                            lineHeight = 54.sp,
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
                        text = if (todayDone >= goal) "今日学习目标已达成，可随时复盘调整计划" else "今日学习进度 · 剩余 ${(goal - todayDone).coerceAtLeast(0)} 项",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary
                    )
                }
                if (todayDone > 0) {
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        elevation = 4.dp,
                        onClick = onOpenTodayPlanner
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "今日复盘规划",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Precision 2dp progress thread with luminous tip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            ) {
                val cy = size.height / 2f
                drawLine(
                    color = palette.hairline,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 1.5.dp.toPx()
                )
                val fillW = size.width * animatedProgress
                if (fillW > 1f) {
                    drawLine(
                        color = palette.accent,
                        start = Offset(0f, cy),
                        end = Offset(fillW, cy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = Offset(fillW, cy)
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 3.5.dp.toPx(),
                        center = Offset(fillW, cy)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Primary Action Pair: Start Card Recall + Spelling Reinforcement
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.ctaFill)
                        .clickable { onStartStudy(StudyQueueScope.DAILY_MIX, StudySessionMode.CARD_RECALL) }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = palette.ctaInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (todayDone == 0) "开始今日学习" else "继续学习",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ctaInk,
                            fontSize = 15.sp
                        )
                    }
                }
                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    elevation = 6.dp,
                    onClick = { onStartStudy(StudyQueueScope.DAILY_MIX, StudySessionMode.SPELLING) },
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Spellcheck,
                                contentDescription = null,
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "拼写巩固",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Random Dictation Launcher (已学单词选词随机报听写!)
            LiquidGlassSurface(
                cornerRadius = 18.dp,
                elevation = 5.dp,
                onClick = onOpenDictation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = palette.accentWarm,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "已学单词 · 选词随机报听写",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "支持纸笔语音播报或手机盲打核对，每次随机乱序",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "进入随机听写",
                        tint = palette.inkTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expired Custom Schedule Priority Alert Strip (when user has elapsed custom reminders)
            val expiredItems = dashboard?.expiredCustomItems.orEmpty()
            if (expiredItems.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                ExpiredCustomAlertBlock(
                    items = expiredItems,
                    onReviewItem = onReviewExpiredItem,
                    onSnoozeItem = onSnoozeExpiredItem
                )
            }

            Spacer(Modifier.height(26.dp))
            BilateralHairlineRule(visible = entered)
            Spacer(Modifier.height(20.dp))

            // Wordbook Selection & Online Wordbook Plaza integrated directly inside 「学习」!
            ArchitecturalSectionHeader(
                title = "词书与联网选书",
                trailing = activeBook?.category ?: "点击选书"
            )
            Spacer(Modifier.height(12.dp))
            LiquidGlassSurface(
                cornerRadius = 20.dp,
                borderAccent = if ((activeBook?.totalWords ?: 0) == 0) palette.accent else null,
                elevation = 7.dp,
                onClick = onOpenWordbooks,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeBook?.name ?: "尚未选择词书",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (activeBook != null && activeBook.totalWords > 0) {
                                    "${activeBook.englishTitle} · 已学 ${activeBook.learnedWords}/${activeBook.totalWords} 词 · 词组 ${activeBook.phraseCount} · 俗语 ${activeBook.idiomCount}"
                                } else {
                                    "当前暂无词条 · 点击前往「联网词书广场」一键拉取四六级/考研/雅思/托福/GRE（50,000+ 真词）或导入本地词书"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentWarmSoft)
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text("切换 / 选书", style = MaterialTheme.typography.labelSmall, color = palette.accentWarm)
                        }
                    }
                    if ((activeBook?.totalWords ?: 0) == 0) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.accent, palette.accentWarm)
                                    )
                                ),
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

            Spacer(Modifier.height(22.dp))

            // Dedicated Review Lanes (Curve due + Phrases & Idioms)
            ArchitecturalSectionHeader(
                title = "记忆曲线与专项复习",
                trailing = "阈值 ${(settings.retentionThreshold * 100).roundToInt()}%"
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val dueTotal = (dashboard?.dueCurveCount ?: 0) + (dashboard?.dueCustomCount ?: 0)
                ReviewLaneStrip(
                    title = "低于阈值待复习",
                    metric = "$dueTotal",
                    subtitle = if (dueTotal > 0) "曲线预警 ${dashboard?.dueCurveCount ?: 0} · 自定义 ${dashboard?.dueCustomCount ?: 0}" else "当前记忆状态稳固",
                    accentColor = if (dueTotal > 0) palette.warningAmber else palette.safeGreen,
                    onClick = { onStartStudy(StudyQueueScope.DUE_ONLY, StudySessionMode.CARD_RECALL) },
                    modifier = Modifier.weight(1f)
                )
                ReviewLaneStrip(
                    title = "词组与俗语专练",
                    metric = "${(activeBook?.phraseCount ?: 0) + (activeBook?.idiomCount ?: 0)}",
                    subtitle = buildString {
                        append(if (settings.includePhrasesInReview) "词组开" else "词组关")
                        append(" · ")
                        append(if (settings.includeIdiomsInReview) "俗语开" else "俗语关")
                    },
                    accentColor = palette.accent,
                    onClick = { onStartStudy(StudyQueueScope.PHRASES_AND_IDIOMS, StudySessionMode.CARD_RECALL) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(22.dp))

            // 7-day architectural rhythm chart
            ArchitecturalSectionHeader(
                title = "近七日学习节律",
                trailing = "累计 ${dashboard?.totalLearnedCount ?: 0} 项"
            )
            Spacer(Modifier.height(12.dp))
            SevenDayRhythmBar(
                days = dashboard?.recentDailyCounts.orEmpty(),
                goal = goal
            )

            // Quiet AI Assistant readiness prompt if not yet configured
            if (!settings.aiConfig.isConfigured) {
                Spacer(Modifier.height(20.dp))
                LiquidGlassSurface(
                    cornerRadius = 20.dp,
                    borderAccent = palette.accentPlum,
                    elevation = 6.dp,
                    onClick = onOpenAiSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accentPlum,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "配置 AI 学习助手",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "接入 API Key 以解锁「联想记忆」与俗语「问起源」",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = palette.accentPlum,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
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
    LiquidGlassSurface(
        cornerRadius = 20.dp,
        borderAccent = palette.warningAmber,
        elevation = 8.dp,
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
                    text = "有 ${items.size} 项自由定时复习已到期",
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
                            containerColor = palette.surface,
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
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(5.dp))
                            .clickable { onSnoozeItem(item.itemType, item.itemId, 60L, "顺延 1 小时") }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("顺延1h", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.ctaFill)
                            .clickable { onReviewItem(item.itemType, item.itemId) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("立即复习", style = MaterialTheme.typography.labelSmall, color = palette.ctaInk)
                    }
                }
            }
            if (idx < items.take(3).lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.warningAmber.copy(alpha = 0.25f))
            }
        }
        }
    }
}

@Composable
private fun ReviewLaneStrip(
    title: String,
    metric: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    LiquidGlassSurface(
        cornerRadius = 18.dp,
        elevation = 4.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = metric,
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                color = accentColor
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SevenDayRhythmBar(
    days: List<Pair<String, Int>>,
    goal: Int
) {
    val palette = MomeTheme.palette
    val list = if (days.isEmpty()) List(7) { "--" to 0 } else days
    val maxVal = max(goal, list.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    LiquidGlassSurface(
        cornerRadius = 18.dp,
        elevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            list.forEachIndexed { idx, (label, count) ->
                val isToday = idx == list.lastIndex
                val ratio = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (10 + (48 * ratio)).dp
                val barShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (count > 0) "$count" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday || count >= goal) palette.accent else palette.inkTertiary
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(60.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barH)
                                .clip(barShape)
                                .background(
                                    when {
                                        isToday && count > 0 -> palette.accent
                                        count > 0 -> palette.accentSoft
                                        else -> palette.hairline
                                    }
                                )
                                .then(
                                    if (count > 0) {
                                        Modifier.border(1.dp, palette.accent, barShape)
                                    } else Modifier
                                )
                        )
                    }
                    Spacer(Modifier.height(6.dp))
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
