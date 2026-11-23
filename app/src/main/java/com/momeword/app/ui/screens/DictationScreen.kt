package com.momeword.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.motion.BilateralHairlineRule
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class DictationSource(val label: String) {
    LEARNED("已学单词"),
    STARRED("生词本/收藏"),
    ALL_ACTIVE("当前词书")
}

private enum class DictationMode(val label: String) {
    PAPER_BROADCAST("纸笔语音报听写"),
    PHONE_TYPING("手机盲打核对")
}

private enum class DictationStage {
    SELECT,
    RUNNING,
    REVIEW
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictationScreen(
    allCards: List<StudyCardItem>,
    activeWordbookId: Long?,
    defaultAccent: AccentPreference,
    onSpeak: (String, AccentPreference) -> Unit,
    onMarkMistakesForReview: (List<StudyCardItem>) -> Unit,
    onScheduleWord: (StudyCardItem) -> Unit,
    onBack: () -> Unit
) {
    val palette = MomeTheme.palette

    var stage by remember { mutableStateOf(DictationStage.SELECT) }
    var source by remember { mutableStateOf(DictationSource.LEARNED) }
    var mode by remember { mutableStateOf(DictationMode.PAPER_BROADCAST) }
    var accent by remember { mutableStateOf(defaultAccent) }
    var repeatTimes by remember { mutableIntStateOf(2) }
    var intervalSec by remember { mutableIntStateOf(4) } // 0 = manual advance

    val wordCards = remember(allCards) { allCards.filter { it.itemType == StudyItemType.WORD } }
    val candidates = remember(wordCards, source, activeWordbookId) {
        when (source) {
            DictationSource.LEARNED -> wordCards.filter { !it.isNew }.sortedByDescending { it.lastReviewedAt ?: 0L }
            DictationSource.STARRED -> wordCards.filter { it.isStarred }
            DictationSource.ALL_ACTIVE -> wordCards.filter { activeWordbookId == null || it.wordbookId == activeWordbookId }
        }
    }

    val selectedIds = remember { mutableStateMapOf<Long, Boolean>() }
    // Auto-select up to 15 learned words on first enter if available
    LaunchedEffect(candidates) {
        if (selectedIds.isEmpty() && candidates.isNotEmpty()) {
            candidates.take(15).forEach { selectedIds[it.itemId] = true }
        }
    }

    var shuffledQueue by remember { mutableStateOf<List<StudyCardItem>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var playTrigger by remember { mutableIntStateOf(0) }

    // Phone typing mode state
    var typedInput by remember { mutableStateOf("") }
    var typedChecked by remember { mutableStateOf(false) }
    val typedResults = remember { mutableStateMapOf<Long, Pair<String, Boolean>>() }
    // Paper dictation user-marked mistakes
    val paperMistakes = remember { mutableStateMapOf<Long, Boolean>() }

    // Audio playback loop for current word in RUNNING stage
    LaunchedEffect(stage, currentIndex, playTrigger, isPaused, mode, repeatTimes, intervalSec) {
        if (stage != DictationStage.RUNNING || isPaused) return@LaunchedEffect
        val item = shuffledQueue.getOrNull(currentIndex) ?: return@LaunchedEffect
        for (r in 1..repeatTimes) {
            onSpeak(item.title, accent)
            if (r < repeatTimes) delay(1550L)
        }
        if (mode == DictationMode.PAPER_BROADCAST && intervalSec > 0) {
            delay(intervalSec * 1000L)
            if (!isPaused && stage == DictationStage.RUNNING) {
                if (currentIndex + 1 < shuffledQueue.size) {
                    currentIndex++
                } else {
                    stage = DictationStage.REVIEW
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (stage == DictationStage.SELECT) onBack() else stage = DictationStage.SELECT
                }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = palette.inkPrimary)
                }
                Text(
                    text = when (stage) {
                        DictationStage.SELECT -> "选词随机报听写"
                        DictationStage.RUNNING -> "听写进行中 · ${currentIndex + 1}/${shuffledQueue.size}"
                        DictationStage.REVIEW -> "乱序听写核对清单"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.inkPrimary
                )
            }
            if (stage != DictationStage.SELECT) {
                EditorialTag(
                    text = accent.labelZh,
                    containerColor = palette.accentSoft,
                    contentColor = palette.accent,
                    modifier = Modifier.clickable {
                        accent = if (accent == AccentPreference.US) AccentPreference.UK else AccentPreference.US
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when (stage) {
            DictationStage.SELECT -> {
                val chosenCards = candidates.filter { selectedIds[it.itemId] == true }

                // Source & Mode config inside Liquid Glass
                LiquidGlassSurface(
                    cornerRadius = 20.dp,
                    elevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            DictationSource.entries.forEach { src ->
                                val active = source == src
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) palette.ctaFill else palette.surfaceSubtle.copy(alpha = 0.65f))
                                        .clickable {
                                            source = src
                                            selectedIds.clear()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        src.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) palette.ctaInk else palette.inkSecondary
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            DictationMode.entries.forEach { m ->
                                val active = mode == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) palette.accentSoft else palette.surfaceSubtle.copy(alpha = 0.5f))
                                        .border(0.75.dp, if (active) palette.accent else palette.hairline, RoundedCornerShape(12.dp))
                                        .clickable { mode = m },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        m.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) palette.accent else palette.inkSecondary
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3).forEach { cnt ->
                                SmallOptionPill("每词读 ${cnt} 遍", repeatTimes == cnt) { repeatTimes = cnt }
                            }
                            if (mode == DictationMode.PAPER_BROADCAST) {
                                SmallOptionPill("手动切词", intervalSec == 0) { intervalSec = 0 }
                                SmallOptionPill("间隔 4 秒", intervalSec == 4) { intervalSec = 4 }
                                SmallOptionPill("间隔 6 秒", intervalSec == 6) { intervalSec = 6 }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Quick batch selection actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已勾选 ${chosenCards.size} / ${candidates.size} 词",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallOptionPill("全选", false) { candidates.forEach { selectedIds[it.itemId] = true } }
                        SmallOptionPill("随机20", false) {
                            selectedIds.clear()
                            candidates.shuffled().take(20).forEach { selectedIds[it.itemId] = true }
                        }
                        SmallOptionPill("薄弱优先", false) {
                            selectedIds.clear()
                            candidates.sortedBy { it.retention }.take(20).forEach { selectedIds[it.itemId] = true }
                        }
                        SmallOptionPill("清空", false) { selectedIds.clear() }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (candidates.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (source == DictationSource.LEARNED) {
                                "还没有已学单词记录。先完成几张学习卡片，或切换到「生词本 / 当前词书」体验随机报听写。"
                            } else "当前分类下暂无可选单词，请先从「词书广场」下载词书或查词加入生词本。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(candidates.take(250), key = { it.itemId }) { item ->
                            val checked = selectedIds[item.itemId] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedIds[item.itemId] = !checked }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { selectedIds[item.itemId] = it },
                                    colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = item.title,
                                            fontFamily = EditorialSerifFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 18.sp,
                                            color = palette.inkPrimary
                                        )
                                        if (!item.isNew) {
                                            Text(
                                                text = "留存 ${(item.retention * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.inkTertiary
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.meaningZh,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (chosenCards.isNotEmpty()) palette.ctaFill else palette.surfaceSubtle)
                        .clickable(enabled = chosenCards.isNotEmpty()) {
                            shuffledQueue = chosenCards.shuffled()
                            currentIndex = 0
                            isPaused = false
                            typedInput = ""
                            typedChecked = false
                            typedResults.clear()
                            paperMistakes.clear()
                            playTrigger++
                            stage = DictationStage.RUNNING
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Shuffle,
                            contentDescription = null,
                            tint = if (chosenCards.isNotEmpty()) palette.ctaInk else palette.inkTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "随机打乱并开始报听写（${chosenCards.size} 词）",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (chosenCards.isNotEmpty()) palette.ctaInk else palette.inkTertiary
                        )
                    }
                }
            }

            DictationStage.RUNNING -> {
                val current = shuffledQueue.getOrNull(currentIndex)
                if (current != null) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        LiquidGlassSurface(
                            cornerRadius = 28.dp,
                            elevation = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = String.format("%02d / %02d", currentIndex + 1, shuffledQueue.size),
                                    fontFamily = TabularMonoFamily,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (mode == DictationMode.PAPER_BROADCAST) {
                                        "请听发音在纸上默写 · 顺序已随机打乱"
                                    } else "请听发音并输入完整英文拼写",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )

                                Spacer(Modifier.height(22.dp))
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(palette.accentSoft)
                                        .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                                        .clickable { playTrigger++ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.VolumeUp,
                                        contentDescription = "重播发音",
                                        tint = palette.accent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "点击重播（当前读 $repeatTimes 遍 · ${accent.labelZh}）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkTertiary
                                )

                                if (mode == DictationMode.PHONE_TYPING) {
                                    Spacer(Modifier.height(20.dp))
                                    OutlinedTextField(
                                        value = typedInput,
                                        onValueChange = { typedInput = it; typedChecked = false },
                                        placeholder = { Text("输入听到的英文单词…") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (typedInput.isNotBlank()) {
                                                val ok = typedInput.trim().equals(current.title.trim(), ignoreCase = true)
                                                typedResults[current.itemId] = typedInput.trim() to ok
                                                typedChecked = true
                                            }
                                        }),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.accent,
                                            unfocusedBorderColor = palette.hairlineStrong
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (typedChecked) {
                                        val ok = typedResults[current.itemId]?.second == true
                                        Spacer(Modifier.height(10.dp))
                                        EditorialTag(
                                            text = if (ok) "拼写正确 · ${current.title}（${current.meaningZh}）" else "正确拼写：${current.title}（${current.meaningZh}）",
                                            containerColor = if (ok) palette.safeGreenSoft else palette.dangerCrimsonSoft,
                                            contentColor = if (ok) palette.safeGreen else palette.dangerCrimson
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (mode == DictationMode.PAPER_BROADCAST && intervalSec > 0) {
                                LiquidGlassSurface(
                                    cornerRadius = 16.dp,
                                    elevation = 4.dp,
                                    onClick = { isPaused = !isPaused },
                                    modifier = Modifier.weight(1f).height(52.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                                contentDescription = null,
                                                tint = palette.inkPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isPaused) "继续播报" else "暂停", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.ctaFill)
                                    .clickable {
                                        if (mode == DictationMode.PHONE_TYPING && !typedChecked && typedInput.isNotBlank()) {
                                            val ok = typedInput.trim().equals(current.title.trim(), ignoreCase = true)
                                            typedResults[current.itemId] = typedInput.trim() to ok
                                            typedChecked = true
                                        } else {
                                            if (mode == DictationMode.PHONE_TYPING && !typedChecked) {
                                                typedResults[current.itemId] = "" to false
                                            }
                                            typedInput = ""
                                            typedChecked = false
                                            if (currentIndex + 1 < shuffledQueue.size) {
                                                currentIndex++
                                            } else {
                                                stage = DictationStage.REVIEW
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        mode == DictationMode.PHONE_TYPING && !typedChecked && typedInput.isNotBlank() -> "核对拼写"
                                        currentIndex + 1 < shuffledQueue.size -> "报下一个词"
                                        else -> "结束听写 · 揭晓答案"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.ctaInk
                                )
                            }
                        }
                    }
                }
            }

            DictationStage.REVIEW -> {
                val mistakeCards = shuffledQueue.filter { card ->
                    if (mode == DictationMode.PHONE_TYPING) typedResults[card.itemId]?.second == false
                    else paperMistakes[card.itemId] == true
                }
                val rightCount = shuffledQueue.size - mistakeCards.size

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = palette.safeGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "听写完成 · 正确 $rightCount / ${shuffledQueue.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.inkPrimary
                        )
                    }
                    Text(
                        text = if (mode == DictationMode.PAPER_BROADCAST) "点击写错词标红" else "已自动批改",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkTertiary
                    )
                }

                Spacer(Modifier.height(8.dp))
                BilateralHairlineRule(visible = true)
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(shuffledQueue, key = { _, it -> it.itemId }) { idx, item ->
                        val isWrong = if (mode == DictationMode.PHONE_TYPING) {
                            typedResults[item.itemId]?.second == false
                        } else paperMistakes[item.itemId] == true
                        val typedText = typedResults[item.itemId]?.first.orEmpty()

                        LiquidGlassSurface(
                            cornerRadius = 16.dp,
                            borderAccent = if (isWrong) palette.dangerCrimson else null,
                            elevation = 4.dp,
                            onClick = {
                                if (mode == DictationMode.PAPER_BROADCAST) {
                                    paperMistakes[item.itemId] = !isWrong
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = String.format("%02d", idx + 1),
                                        fontFamily = TabularMonoFamily,
                                        fontSize = 13.sp,
                                        color = palette.inkTertiary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = item.title,
                                                fontFamily = EditorialSerifFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 20.sp,
                                                color = if (isWrong) palette.dangerCrimson else palette.inkPrimary
                                            )
                                            if (isWrong) {
                                                EditorialTag(
                                                    text = if (mode == DictationMode.PHONE_TYPING && typedText.isNotBlank()) "错拼：$typedText" else "写错",
                                                    containerColor = palette.dangerCrimsonSoft,
                                                    contentColor = palette.dangerCrimson
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.meaningZh,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { onSpeak(item.title, accent) }) {
                                        Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "朗读", tint = palette.inkTertiary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onScheduleWord(item) }) {
                                        Icon(Icons.Outlined.Schedule, contentDescription = "设定自由定时", tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mistakeCards.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.dangerCrimsonSoft)
                                .border(0.75.dp, palette.dangerCrimson.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .clickable {
                                    onMarkMistakesForReview(mistakeCards)
                                    onBack()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "同步 ${mistakeCards.size} 个错词至遗忘曲线",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.dangerCrimson
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.ctaFill)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("完成听写", style = MaterialTheme.typography.labelLarge, color = palette.ctaInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallOptionPill(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = MomeTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) palette.accentSoft else palette.surfaceSubtle.copy(alpha = 0.7f))
            .border(0.75.dp, if (active) palette.accent else palette.hairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) palette.accent else palette.inkSecondary
        )
    }
}
