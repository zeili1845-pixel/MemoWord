package com.momeword.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.components.RetentionCurveCanvas
import com.momeword.app.ui.components.formatScheduleDateTime
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import kotlin.math.roundToInt

private enum class ScheduleFilter(val label: String) {
    ALL("全部追踪"),
    EXPIRED_CUSTOM("自由已到期"),
    BELOW_THRESHOLD("低于阈值"),
    UPCOMING_CUSTOM("自由定时中"),
    EXCLUDED("已移出计划")
}

@Composable
fun ScheduleScreen(
    allCards: List<StudyCardItem>,
    settings: UserSettingsUi,
    todayReviewedCount: Int,
    onOpenTodayPlanner: () -> Unit,
    onEditSchedule: (StudyCardItem) -> Unit,
    onFocusStudyItem: (StudyItemType, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    var statusFilter by remember { mutableStateOf(ScheduleFilter.ALL) }
    var typeFilter by remember { mutableStateOf<StudyItemType?>(null) }

    val now = System.currentTimeMillis()
    val threshold = settings.retentionThreshold.toDouble()

    val filtered = remember(allCards, statusFilter, typeFilter, threshold) {
        allCards.filter { card ->
            if (typeFilter != null && card.itemType != typeFilter) return@filter false
            when (statusFilter) {
                ScheduleFilter.ALL -> !card.isNew || card.reviewMode == ReviewMode.CUSTOM_SCHEDULE || !card.inLearningPlan
                ScheduleFilter.EXPIRED_CUSTOM -> card.reviewMode == ReviewMode.CUSTOM_SCHEDULE &&
                    ((card.customReviewAt != null && card.customReviewAt <= now) || card.pendingPostExpiryChoice)
                ScheduleFilter.BELOW_THRESHOLD -> card.reviewMode == ReviewMode.SYSTEM_CURVE &&
                    !card.isNew && card.retention < threshold
                ScheduleFilter.UPCOMING_CUSTOM -> card.reviewMode == ReviewMode.CUSTOM_SCHEDULE &&
                    card.customReviewAt != null && card.customReviewAt > now
                ScheduleFilter.EXCLUDED -> !card.inLearningPlan
            }
        }.sortedWith(
            compareByDescending<StudyCardItem> { it.pendingPostExpiryChoice }
                .thenBy { it.reviewMode != ReviewMode.CUSTOM_SCHEDULE }
                .thenBy { it.retention }
        )
    }

    val trackedCards = remember(allCards) { allCards.filter { !it.isNew } }
    val avgStability = remember(trackedCards) {
        if (trackedCards.isEmpty()) 2.5 else trackedCards.map { it.stabilityDays.coerceAtLeast(0.4) }.average()
    }
    val avgRetention = remember(trackedCards) {
        if (trackedCards.isEmpty()) 0.86 else trackedCards.map { it.retention }.average()
    }
    val latestReviewAt = remember(trackedCards) {
        trackedCards.mapNotNull { it.lastReviewedAt }.maxOrNull() ?: (now - 8 * 3_600_000L)
    }
    val memoryProfile = settings.memoryProfile
    val portrait = remember(memoryProfile) { RetentionEngine.summarizePortrait(memoryProfile) }

    Box(modifier = modifier.fillMaxSize()) {
        // Editorial ghosted "S" serif watermark matching momeword-ui_002.html
        Text(
            text = "S",
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 200.sp,
            lineHeight = 180.sp,
            color = palette.watermark,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 8.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "复习日程与曲线",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.4).sp,
                        color = palette.inkPrimary
                    )
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        elevation = 3.dp,
                        onClick = onOpenTodayPlanner
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "今日复盘 ($todayReviewedCount)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "个性化动态记忆曲线 · 实时采纳每次「认识 / 模糊 / 遗忘」修正你的专属衰减模型。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
                Spacer(Modifier.height(14.dp))

                // Continuous Personalized Retention Curve Overview Card
                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    elevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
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
                                    text = "个人动态记忆曲线 R(t)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.inkPrimary
                                )
                                EditorialTag(
                                    text = portrait.archetypeLabel,
                                    containerColor = palette.accentSoft,
                                    contentColor = palette.accent
                                )
                            }
                            Text(
                                text = "预警线 ${(settings.retentionThreshold * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentWarm,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (memoryProfile.isCalibrated) {
                                "${portrait.description}（已采集 ${memoryProfile.totalObservations} 次：认识 ${memoryProfile.knownCount} · 模糊 ${memoryProfile.vagueCount} · 遗忘 ${memoryProfile.forgotCount}）"
                            } else {
                                portrait.description
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        RetentionCurveCanvas(
                            stabilityDays = avgStability,
                            currentRetention = avgRetention,
                            threshold = settings.retentionThreshold,
                            lastReviewedAt = latestReviewAt,
                            memoryProfile = memoryProfile
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

            // Status filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScheduleFilter.entries.forEach { f ->
                    val active = statusFilter == f
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.ctaFill else palette.surface.copy(alpha = 0.78f))
                            .border(0.75.dp, if (active) palette.ctaFill else palette.hairline, RoundedCornerShape(12.dp))
                            .clickable { statusFilter = f }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = f.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) palette.ctaInk else palette.inkSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Type filter strip (Word / Phrase / Idiom)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterTypeChip("全部", typeFilter == null) { typeFilter = null }
                StudyItemType.entries.forEach { t ->
                    FilterTypeChip(t.labelZh, typeFilter == t) { typeFilter = t }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 42.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "当前筛选下暂无词条",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.inkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "完成一轮学习或为任意单词、词组、俗语设定自由定时后，将在此实时显示记忆曲线与排期。",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkTertiary
                    )
                }
            }
        } else {
            items(filtered, key = { "${it.itemType.key}_${it.itemId}" }) { card ->
                val pct = (card.retention * 100).roundToInt()
                val retColor = when {
                    card.isNew -> palette.inkTertiary
                    card.retention < threshold -> palette.dangerCrimson
                    card.retention < threshold + 0.12 -> palette.warningAmber
                    else -> palette.safeGreen
                }

                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    elevation = 3.dp,
                    onClick = { onEditSchedule(card) },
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = card.title,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                EditorialTag(
                                    text = card.itemType.labelZh,
                                    containerColor = palette.surfaceSubtle,
                                    contentColor = palette.inkTertiary
                                )
                                if (!card.isNew) {
                                    EditorialTag(
                                        text = "$pct%",
                                        containerColor = retColor.copy(alpha = 0.13f),
                                        contentColor = retColor
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = card.meaningZh,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!card.inLearningPlan) {
                                    EditorialTag(
                                        text = "已移出学习计划",
                                        containerColor = palette.surfaceSubtle,
                                        contentColor = palette.inkTertiary
                                    )
                                }
                                when (card.reviewMode) {
                                    ReviewMode.CUSTOM_SCHEDULE -> {
                                        val timeTxt = card.customReviewAt?.let {
                                            if (it <= now) "自由定时已到期" else "自由 · ${formatScheduleDateTime(it)} (${RetentionEngine.formatDurationUntil(it, now)})"
                                        } ?: "自由定时"
                                        EditorialTag(
                                            text = timeTxt,
                                            containerColor = if (card.pendingPostExpiryChoice) palette.warningAmberSoft else palette.accentWarmSoft,
                                            contentColor = if (card.pendingPostExpiryChoice) palette.warningAmber else palette.accentWarm
                                        )
                                    }
                                    ReviewMode.SYSTEM_CURVE -> {
                                        val nextThreshold = RetentionEngine.estimateThresholdTimeMillis(
                                            card.stabilityDays,
                                            card.lastReviewedAt,
                                            threshold,
                                            memoryProfile
                                        )
                                        val curveTxt = if (nextThreshold != null) {
                                            "曲线 · ${RetentionEngine.formatDurationUntil(nextThreshold, now)}"
                                        } else "系统曲线"
                                        EditorialTag(
                                            text = curveTxt,
                                            containerColor = palette.surfaceSubtle,
                                            contentColor = palette.inkSecondary
                                        )
                                    }
                                    ReviewMode.NONE -> {
                                        EditorialTag(
                                            text = "暂不复习",
                                            containerColor = palette.surfaceSubtle,
                                            contentColor = palette.inkTertiary
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onFocusStudyItem(card.itemType, card.itemId) }) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "立即复习", tint = palette.accent)
                            }
                            IconButton(onClick = { onEditSchedule(card) }) {
                                Icon(Icons.Outlined.Schedule, contentDescription = "调整计划", tint = palette.inkSecondary)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(104.dp)) }
        }
    }
}

@Composable
private fun FilterTypeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = MomeTheme.palette
    Box(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accentSoft else palette.surface.copy(alpha = 0.65f))
            .border(0.75.dp, if (selected) palette.accent else palette.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.accent else palette.inkTertiary
        )
    }
}
