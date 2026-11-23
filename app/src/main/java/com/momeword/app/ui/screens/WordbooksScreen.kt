package com.momeword.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.momeword.app.data.online.OnlineWordbookCatalogItem
import com.momeword.app.domain.model.ReviewMode
import com.momeword.app.domain.model.StudyCardItem
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.WordbookSummaryUi
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.GeometricDiamond
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import kotlin.math.max
import kotlin.math.roundToInt

private enum class WordbookPane(val label: String) {
    LOCAL("本地词书"),
    ONLINE("联网词书广场")
}

@Composable
fun WordbooksScreen(
    wordbooks: List<WordbookSummaryUi>,
    onlineCatalog: List<OnlineWordbookCatalogItem>,
    downloadingBookId: String?,
    allCards: List<StudyCardItem>,
    onSelectWordbook: (Long) -> Unit,
    onDeleteWordbook: (Long) -> Unit,
    onImportClick: () -> Unit,
    onDownloadOnlineBook: (OnlineWordbookCatalogItem) -> Unit,
    onDownloadCustomUrl: (url: String, name: String) -> Unit,
    onFocusStudyItem: (StudyItemType, Long) -> Unit,
    onEditItemSchedule: (StudyCardItem) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val defaultToOnline = remember(wordbooks) { wordbooks.all { it.totalWords == 0 } }
    var activePane by remember(defaultToOnline) { mutableStateOf(if (defaultToOnline) WordbookPane.ONLINE else WordbookPane.LOCAL) }
    var searchQuery by remember { mutableStateOf("") }
    var browsingBookId by remember { mutableStateOf<Long?>(null) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }

    val selectedBookId = browsingBookId ?: wordbooks.firstOrNull { it.isSelected }?.id ?: wordbooks.firstOrNull()?.id
    val localBookNames = remember(wordbooks) { wordbooks.map { it.name }.toSet() }

    val matchingWords = remember(allCards, selectedBookId, searchQuery) {
        val base = allCards.filter {
            it.itemType == StudyItemType.WORD && (selectedBookId == null || it.wordbookId == selectedBookId)
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter {
            it.title.contains(q, ignoreCase = true) || it.meaningZh.contains(q, ignoreCase = true)
        }
    }
    val visibleWords = remember(matchingWords) { matchingWords.take(150) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = palette.inkPrimary)
                        }
                    }
                    Text(
                        text = "词书管理",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.inkPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        elevation = 4.dp,
                        onClick = { showCustomUrlDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 42.dp).padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("URL", style = MaterialTheme.typography.labelMedium, color = palette.inkPrimary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.ctaFill)
                            .clickable(onClick = onImportClick)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.ctaInk, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("本地导入", style = MaterialTheme.typography.labelLarge, color = palette.ctaInk)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Apple Liquid Glass Segmented Switcher: Local Library vs Cloud Wordbook Plaza
            LiquidGlassSurface(
                cornerRadius = 18.dp,
                elevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WordbookPane.entries.forEach { pane ->
                        val active = activePane == pane
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.ctaFill else Color.Transparent)
                                .clickable { activePane = pane },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (pane == WordbookPane.ONLINE) {
                                    Icon(
                                        Icons.Outlined.CloudDownload,
                                        contentDescription = null,
                                        tint = if (active) palette.ctaInk else palette.inkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (pane == WordbookPane.LOCAL) "${pane.label} (${wordbooks.size})" else "${pane.label} (${onlineCatalog.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) palette.ctaInk else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activePane == WordbookPane.ONLINE) {
            item {
                Text(
                    text = "精选 14 套开源全量考试词书（总计 50,000+ 词），一键下载并永久存入本地数据库，下载后完全离线可用；任意词条均可按需调用 AI 联想或补全例句。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }

            items(onlineCatalog, key = { it.id }) { item ->
                val alreadyLocal = item.name in localBookNames
                val isDownloading = downloadingBookId == item.id
                LiquidGlassSurface(
                    cornerRadius = 20.dp,
                    borderAccent = if (alreadyLocal) palette.safeGreen else null,
                    elevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EditorialTag(item.category, palette.accentSoft, palette.accent)
                                    EditorialTag(item.estimatedCount, palette.surfaceSubtle, palette.inkSecondary)
                                    if (alreadyLocal) {
                                        EditorialTag("已存本地", palette.safeGreenSoft, palette.safeGreen)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = item.englishTitle,
                                    fontFamily = EditorialSerifFamily,
                                    fontSize = 14.sp,
                                    color = palette.inkTertiary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (alreadyLocal) palette.safeGreenSoft else palette.ctaFill)
                                    .clickable(enabled = downloadingBookId == null) { onDownloadOnlineBook(item) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDownloading) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.8.dp,
                                            color = palette.ctaInk
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("下载中", style = MaterialTheme.typography.labelSmall, color = palette.ctaInk)
                                    }
                                } else {
                                    Text(
                                        text = if (alreadyLocal) "设为在学" else "获取词书",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (alreadyLocal) palette.safeGreen else palette.ctaInk
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "支持导入本地 CSV / TXT / JSON / Anki (.apkg)，或切至「联网词书广场」一键拉取四六级、考研红宝书、雅思、托福、GRE 等全量词书。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }

            items(wordbooks, key = { it.id }) { book ->
                val progress = (book.learnedWords.toFloat() / max(1, book.totalWords).toFloat()).coerceIn(0f, 1f)
                val isBrowsing = selectedBookId == book.id
                LiquidGlassSurface(
                    cornerRadius = 20.dp,
                    borderAccent = if (book.isSelected) palette.accent else null,
                    elevation = if (book.isSelected) 10.dp else 6.dp,
                    onClick = { browsingBookId = book.id },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EditorialTag(
                                        text = book.category,
                                        containerColor = if (book.isSelected) palette.accentSoft else palette.surfaceSubtle,
                                        contentColor = if (book.isSelected) palette.accent else palette.inkSecondary
                                    )
                                    if (book.sourceType != "BUILTIN") {
                                        EditorialTag(
                                            text = if (book.sourceType == "ONLINE") "联网已存" else book.sourceType,
                                            containerColor = palette.surfaceSubtle,
                                            contentColor = palette.inkTertiary
                                        )
                                    }
                                    if (book.isSelected) {
                                        EditorialTag("当前在学", palette.safeGreenSoft, palette.safeGreen)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = book.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = book.englishTitle,
                                    fontFamily = EditorialSerifFamily,
                                    fontSize = 14.sp,
                                    color = palette.inkTertiary
                                )
                            }
                            Text(
                                text = "${book.totalWords}",
                                fontFamily = TabularMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 24.sp,
                                color = if (book.isSelected) palette.accent else palette.inkPrimary
                            )
                        }

                        if (book.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = book.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.hairline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (book.isSelected) palette.accent else palette.inkSecondary)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "已学 ${book.learnedWords}/${book.totalWords} · 词组 ${book.phraseCount} · 俗语 ${book.idiomCount}" +
                                    if (book.excludedWords > 0) " · 排除 ${book.excludedWords}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkTertiary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!book.isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.accentSoft)
                                            .clickable {
                                                onSelectWordbook(book.id)
                                                browsingBookId = book.id
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("设为在学", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                    }
                                } else {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.safeGreen, modifier = Modifier.size(18.dp))
                                }
                                if (wordbooks.size > 1 && book.sourceType != "NOTEBOOK") {
                                    IconButton(onClick = { onDeleteWordbook(book.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除词书", tint = palette.inkTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        if (isBrowsing) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GeometricDiamond(size = 5.dp, color = palette.accent)
                                Spacer(Modifier.width(6.dp))
                                Text("正在下方浏览此词书词条", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                ArchitecturalSectionHeader(
                    title = "词条索引与快捷排期",
                    trailing = if (matchingWords.size > visibleWords.size) "前 ${visibleWords.size} / ${matchingWords.size} 词" else "${matchingWords.size} 词"
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("检索英文单词或中文释义（支持全书秒搜）…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.inkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(visibleWords, key = { "w_${it.itemId}" }) { word ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onFocusStudyItem(StudyItemType.WORD, word.itemId) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = word.title,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 19.sp,
                                    color = palette.inkPrimary
                                )
                                if (!word.isNew) {
                                    Text(
                                        text = "${(word.retention * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent
                                    )
                                }
                                if (!word.inLearningPlan) {
                                    EditorialTag("已移出", palette.surfaceSubtle, palette.inkTertiary)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = word.meaningZh,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onEditItemSchedule(word) }) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = "设置复习计划",
                                tint = if (word.reviewMode == ReviewMode.CUSTOM_SCHEDULE) palette.accent else palette.inkTertiary
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }
            }
        }

        item { Spacer(Modifier.height(104.dp)) }
    }

    if (showCustomUrlDialog) {
        CustomOnlineUrlDialog(
            isDownloading = downloadingBookId == "custom_url",
            onDismiss = { showCustomUrlDialog = false },
            onConfirm = { url, name ->
                onDownloadCustomUrl(url, name)
                showCustomUrlDialog = false
            }
        )
    }
}

@Composable
private fun CustomOnlineUrlDialog(
    isDownloading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (url: String, name: String) -> Unit
) {
    val palette = MomeTheme.palette
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            cornerRadius = 24.dp,
            elevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "通过在线 URL 获取词书",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.inkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "支持 MomeWord JSON、Qwerty-Learner 词典 JSON、以及纯文本单词列表链接，下载后自动保存至本地离线词库。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("词书直链（https://...）") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("词书名称（选填）") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(14.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("取消", style = MaterialTheme.typography.labelLarge, color = palette.inkSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.ctaFill)
                            .clickable(enabled = !isDownloading && url.isNotBlank()) { onConfirm(url, name) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDownloading) "下载中…" else "立即获取",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.ctaInk
                        )
                    }
                }
            }
        }
    }
}
