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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.DictionaryLookupResult
import com.momeword.app.domain.model.LookupSuggestionItem
import com.momeword.app.domain.model.SenseTag
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.motion.LiquidGlassProgressiveEnrichButton
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DictionaryLookupSheet(
    query: String,
    suggestions: List<LookupSuggestionItem>,
    result: DictionaryLookupResult?,
    isLoading: Boolean,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onAiDeepLookup: (String) -> Unit,
    onSpeak: (String, AccentPreference?) -> Unit,
    onAddToNotebook: (DictionaryLookupResult) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = MomeTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "查词与生词本",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.inkPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = palette.inkSecondary)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("输入英文单词（如 compute / loom）…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.inkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairlineStrong
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.ctaFill)
                        .clickable(enabled = query.isNotBlank() && !isLoading) { onSearch(query) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("查词", style = MaterialTheme.typography.labelLarge, color = palette.ctaInk)
                }
            }

            // Real-time local + online autocomplete suggestions right underneath input (like 不背单词)
            if (result == null && suggestions.isNotEmpty() && !isLoading) {
                Spacer(Modifier.height(10.dp))
                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    elevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        suggestions.take(8).forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onQueryChange(item.word)
                                        onSearch(item.word)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = item.word,
                                        fontFamily = EditorialSerifFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 18.sp,
                                        color = palette.inkPrimary
                                    )
                                    if (item.meaningPreview.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.meaningPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                EditorialTag(
                                    text = if (item.isLocal) "本地" else "在线",
                                    containerColor = if (item.isLocal) palette.safeGreenSoft else palette.accentSoft,
                                    contentColor = if (item.isLocal) palette.safeGreen else palette.accent
                                )
                            }
                            if (idx < suggestions.take(8).lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                    Spacer(Modifier.width(10.dp))
                    Text("正在查询双语词典…", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
                }
            }

            if (!errorMessage.isNullOrBlank() && !isLoading) {
                Spacer(Modifier.height(14.dp))
                Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = palette.dangerCrimson)
            }

            if (result != null && !isLoading) {
                Spacer(Modifier.height(16.dp))
                LiquidGlassSurface(
                    cornerRadius = 22.dp,
                    elevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = result.word,
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 30.sp,
                                    color = palette.inkPrimary
                                )
                                if (result.sourceLabel.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    EditorialTag(result.sourceLabel, palette.accentSoft, palette.accent)
                                }
                            }
                            Row {
                                IconButton(onClick = { onSpeak(result.word, AccentPreference.US) }) {
                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "美音", tint = palette.accent)
                                }
                            }
                        }

                        if (result.phoneticUs.isNotBlank() || result.phoneticUk.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(
                                    result.phoneticUs.takeIf { it.isNotBlank() }?.let { "美 $it" },
                                    result.phoneticUk.takeIf { it.isNotBlank() }?.let { "英 $it" }
                                ).joinToString("   "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkTertiary
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = result.meaningZh,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.inkPrimary
                        )
                        if (result.meaningEn.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = result.meaningEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = palette.inkSecondary
                            )
                        }

                        // Multi-senses with 常考 / 生义 badges
                        if (result.senses.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            ArchitecturalSectionHeader(title = "一词多义与英释")
                            Spacer(Modifier.height(8.dp))
                            result.senses.forEach { s ->
                                val tag = SenseTag.fromKey(s.tag)
                                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (tag != SenseTag.NORMAL) {
                                            EditorialTag(
                                                text = tag.labelZh,
                                                containerColor = if (tag == SenseTag.COMMON) palette.safeGreenSoft else palette.warningAmberSoft,
                                                contentColor = if (tag == SenseTag.COMMON) palette.safeGreen else palette.warningAmber
                                            )
                                        }
                                        if (s.partOfSpeech.isNotBlank()) {
                                            Text(s.partOfSpeech, style = MaterialTheme.typography.labelSmall, color = palette.inkTertiary)
                                        }
                                        if (s.meaningZh.isNotBlank()) {
                                            Text(s.meaningZh, style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                                        }
                                    }
                                    if (s.meaningEn.isNotBlank()) {
                                        Text(
                                            text = s.meaningEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontStyle = FontStyle.Italic,
                                            color = palette.inkSecondary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Word Forms Family
                        if (result.wordForms.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            ArchitecturalSectionHeader(title = "词性变形")
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                result.wordForms.forEach { f ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.surfaceSubtle)
                                            .clickable { onSpeak(f.word, null) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${f.partOfSpeech} ${f.word} · ${f.meaningZh}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (result.examples.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            ArchitecturalSectionHeader(title = "语境例句")
                            Spacer(Modifier.height(6.dp))
                            result.examples.take(2).forEach { ex ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text(ex.en, style = MaterialTheme.typography.bodySmall, color = palette.inkPrimary)
                                    if (ex.zh.isNotBlank()) {
                                        Text(ex.zh, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Apple Liquid Glass AI Deep Lookup + Add to Vocabulary Notebook CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassSurface(
                        cornerRadius = 16.dp,
                        elevation = 5.dp,
                        onClick = { onAiDeepLookup(result.word) },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI 深度释义", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (result.alreadyInNotebook) palette.safeGreenSoft else palette.ctaFill)
                            .clickable { onAddToNotebook(result) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (result.alreadyInNotebook) Icons.Outlined.BookmarkAdded else Icons.Outlined.Add,
                                contentDescription = null,
                                tint = if (result.alreadyInNotebook) palette.safeGreen else palette.ctaInk,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (result.alreadyInNotebook) "已在生词本中" else "加入生词本",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (result.alreadyInNotebook) palette.safeGreen else palette.ctaInk
                            )
                        }
                    }
                }
            } else if (query.isNotBlank() && !isLoading) {
                Spacer(Modifier.height(14.dp))
                LiquidGlassProgressiveEnrichButton(
                    isThinking = isLoading,
                    idleLabel = "用 AI 深度解析「$query」（英释 · 常考/生义 · 变形）",
                    onClick = { onAiDeepLookup(query) }
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
