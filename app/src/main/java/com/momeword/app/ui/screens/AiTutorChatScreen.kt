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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.domain.model.ChatMessageUi
import com.momeword.app.domain.model.DashboardStatsUi
import com.momeword.app.domain.model.UserSettingsUi
import androidx.compose.foundation.text.selection.SelectionContainer
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.components.MarkdownContent
import com.momeword.app.ui.motion.FourPointStarVector
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTutorChatScreen(
    messages: List<ChatMessageUi>,
    settings: UserSettingsUi,
    dashboard: DashboardStatsUi?,
    includeStudyContext: Boolean,
    isSending: Boolean,
    onToggleStudyContext: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenAiConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    val starterPrompts = remember {
        listOf(
            "根据我今天学过的单词，写一段简短有趣的英文故事帮我串联记忆",
            "分析我目前留存较低的薄弱词，告诉我该怎么重点攻克",
            "从我最近学过的单词里随机抽 5 个，出语境填空题考考我",
            "结合我当前的词书进度和每日目标，帮我优化明天的复习节奏"
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Editorial ghosted "AI" serif watermark matching momeword-ui_002.html
        Text(
            text = "AI",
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
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(top = 14.dp, bottom = 94.dp)
        ) {
            // Header bar matching momeword-ui_002.html
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "AI 英语私教",
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 23.sp,
                            letterSpacing = (-0.4).sp,
                            color = palette.inkPrimary
                        )
                        EditorialTag(
                            text = if (settings.aiConfig.isConfigured) "${settings.aiConfig.preset.displayName} · 已连接" else "未配置",
                            containerColor = palette.accentPlumSoft,
                            contentColor = palette.accentPlum
                        )
                    }
                    if (settings.aiConfig.isConfigured) {
                        Text(
                            text = settings.aiConfig.modelName,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkTertiary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClearHistory) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "清空对话", tint = palette.inkSecondary)
                        }
                    }
                    IconButton(onClick = onOpenAiConfig) {
                        Icon(Icons.Outlined.Tune, contentDescription = "配置模型", tint = palette.accentPlum)
                    }
                }
            }

        Spacer(Modifier.height(10.dp))

        // Explicit Live Learning-State Sync Bar (reminds user that AI can read their study progress & plan!)
        LiquidGlassSurface(
            cornerRadius = 18.dp,
            borderAccent = if (includeStudyContext) palette.accentPlum else null,
            elevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = if (includeStudyContext) palette.accentPlum else palette.inkTertiary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (includeStudyContext) "已开启学习状态感知" else "学习状态感知已暂停",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (includeStudyContext) {
                                "AI 可读取当前词书、已学 ${dashboard?.totalLearnedCount ?: 0} 词、今日 ${dashboard?.todayCompletedCount ?: 0}/${settings.dailyGoal} 计划与薄弱词"
                            } else {
                                "开启后可让 AI 基于你的真实已学词汇和复习计划陪练、抽查或写故事"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
                Switch(
                    checked = includeStudyContext,
                    onCheckedChange = onToggleStudyContext,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accentPlum,
                        uncheckedTrackColor = palette.hairlineStrong
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (!settings.aiConfig.isConfigured) {
            // Unconfigured state
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    cornerRadius = 24.dp,
                    borderAccent = palette.accentPlum,
                    elevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accentPlum,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "接入 API Key，唤醒专属英语私教",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.inkPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "配置 DeepSeek / OpenAI / Gemini / 通义千问等任意兼容密钥后，你不仅可以在卡片里使用「联想」与「问起源」，还能在这里直接与 AI 交流——AI 可以读取你学过哪些词、记忆留存曲线与每日计划，为你定制抽查、串联短文与复习建议。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkSecondary
                        )
                        Spacer(Modifier.height(20.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.accentPlum, palette.accent)
                                    )
                                )
                                .clickable(onClick = onOpenAiConfig),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "前往配置学习助手",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // Chat message stream or onboarding capability cards
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        LiquidGlassSurface(
                            cornerRadius = 22.dp,
                            elevation = 6.dp,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EditorialTag("实时同步", palette.accentSoft, palette.accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "我可以读取你的学习档案为你服务",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.inkPrimary
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "当前词书：${dashboard?.activeWordbook?.name ?: "我的生词本"} · 平均留存 ${((dashboard?.averageRetention ?: 1.0) * 100).roundToInt()}% · 待复习 ${(dashboard?.dueCurveCount ?: 0) + (dashboard?.dueCustomCount ?: 0)} 项。\n你可以直接向我提问，或点选下方快捷指令试试：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                                Spacer(Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    starterPrompts.forEach { prompt ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(palette.surfaceSubtle.copy(alpha = 0.8f))
                                                .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(14.dp))
                                                .clickable(enabled = !isSending) { onSendMessage(prompt) }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.inkPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        if (msg.isUser) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                                    .background(palette.ctaFill)
                                    .padding(horizontal = 15.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ctaInk,
                                    lineHeight = 22.sp
                                )
                            }
                        } else {
                            LiquidGlassSurface(
                                cornerRadius = 20.dp,
                                elevation = 5.dp,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FourPointStarVector(size = 12.dp, color = palette.accentPlum)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "MomeWord AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentPlum
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    SelectionContainer {
                                        MarkdownContent(
                                            markdown = msg.content,
                                            textColor = palette.inkPrimary,
                                            secondaryColor = palette.inkSecondary,
                                            accentColor = palette.accent,
                                            codeBgColor = palette.accentSoft,
                                            surfaceSubtleColor = palette.surfaceSubtle,
                                            dividerColor = palette.hairlineStrong,
                                            bodyStyle = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 23.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isSending) {
                    item {
                        LiquidGlassSurface(
                            cornerRadius = 18.dp,
                            elevation = 4.dp,
                            modifier = Modifier.fillMaxWidth(0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (includeStudyContext) "正在结合你的学习状态思考…" else "AI 正在回复…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }

            Spacer(Modifier.height(8.dp))

            // Liquid Glass Chat Input Capsule
            LiquidGlassSurface(
                cornerRadius = 22.dp,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("问语法、辨析易混词，或让我抽查你学过的词…", fontSize = 13.sp) },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && !isSending) {
                                    onSendMessage(inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (inputText.isNotBlank() && !isSending) palette.ctaFill else palette.surfaceSubtle
                            )
                            .clickable(enabled = inputText.isNotBlank() && !isSending) {
                                onSendMessage(inputText)
                                inputText = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "发送",
                            tint = if (inputText.isNotBlank() && !isSending) palette.ctaInk else palette.inkTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
        }
    }
}
