package com.momeword.app.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.BuildConfig
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.AppIconStyle
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.domain.model.UserSettingsUi
import com.momeword.app.notification.ReviewNotificationHelper
import com.momeword.app.ui.components.AppIconPreviewBadge
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.components.EditorialTag
import com.momeword.app.ui.components.LiquidGlassSurface
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: UserSettingsUi,
    canScheduleExactAlarms: Boolean,
    onOpenAiConfig: () -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onUpdateThreshold: (Float) -> Unit,
    onUpdateIncludePhrases: (Boolean) -> Unit,
    onUpdateIncludeIdioms: (Boolean) -> Unit,
    onUpdateTheme: (ThemePreference) -> Unit,
    onUpdateAppIcon: (AppIconStyle) -> Unit,
    onPickCustomIcon: () -> Unit,
    onPinCustomIcon: (label: String, preventCrop: Boolean) -> Unit,
    onClearCustomIcon: () -> Unit,
    onOpenAppSystemSettings: () -> Unit,
    onUpdateAccent: (AccentPreference) -> Unit,
    onUpdateAutoPronounce: (Boolean) -> Unit,
    onUpdateDnd: (Boolean, Int, Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onResetMemoryProfile: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MomeTheme.palette
    val context = LocalContext.current
    val notifEnabled = ReviewNotificationHelper.canPostNotifications(context)

    Box(modifier = modifier.fillMaxSize()) {
        // Editorial ghosted watermark matching momeword-ui_002.html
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 108.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "设置与主题",
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    letterSpacing = (-0.4).sp,
                    color = palette.inkPrimary
                )
                EditorialTag(
                    text = "v${BuildConfig.VERSION_NAME}",
                    containerColor = palette.surfaceSubtle,
                    contentColor = palette.inkSecondary,
                    borderColor = palette.hairline
                )
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
            Spacer(Modifier.height(20.dp))

        // Section 1: AI Learning Assistant Configuration ("配置学习助手")
        ArchitecturalSectionHeader(
            title = "AI 学习助手",
            trailing = if (settings.aiConfig.isConfigured) "已就绪" else "未配置"
        )
        Spacer(Modifier.height(10.dp))
        LiquidGlassSurface(
            cornerRadius = 20.dp,
            borderAccent = if (!settings.aiConfig.isConfigured) palette.accent else null,
            elevation = 8.dp,
            onClick = onOpenAiConfig,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "配置学习助手",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (settings.aiConfig.isConfigured) {
                                "${settings.aiConfig.preset.displayName} · ${settings.aiConfig.modelName}"
                            } else {
                                "配置大模型 API Key，启用「联想」与俗语「问起源」"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = palette.inkTertiary, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(24.dp))

        // Section 2: Custom App Launcher Icon Studio (Gallery Photo Import + 6 Built-in Presets)
        val customIconBitmap = remember(settings.customIconPath, settings.customIconVersion) {
            if (settings.customIconPath.isBlank()) null
            else runCatching { BitmapFactory.decodeFile(settings.customIconPath)?.asImageBitmap() }.getOrNull()
        }
        var customIconLabel by remember(settings.customIconLabel) { mutableStateOf(settings.customIconLabel) }
        var preventCrop by remember { mutableStateOf(false) }

        ArchitecturalSectionHeader(
            title = "自定义应用图标",
            trailing = if (customIconBitmap != null) "已导入相册图片" else settings.appIconStyle.labelZh
        )
        Spacer(Modifier.height(10.dp))
        LiquidGlassSurface(
            cornerRadius = 22.dp,
            elevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Part A: Import ANY photo from device gallery as Home Screen Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surfaceSubtle)
                            .border(
                                width = 1.dp,
                                color = if (customIconBitmap != null) palette.accentWarm else palette.hairlineStrong,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(onClick = onPickCustomIcon),
                        contentAlignment = Alignment.Center
                    ) {
                        if (customIconBitmap != null) {
                            Image(
                                bitmap = customIconBitmap,
                                contentDescription = "自定义图标预览",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(if (preventCrop) 8.dp else 0.dp)
                                    .clip(RoundedCornerShape(if (preventCrop) 10.dp else 16.dp))
                            )
                        } else {
                            Icon(
                                Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "导入图片",
                                tint = palette.accentWarm,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "导入相册图片作为桌面图标",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (customIconBitmap != null) {
                                "可自定义图标名称与裁切方式，一键生成并添加到手机桌面"
                            } else {
                                "支持任意 JPG / PNG / WebP / HEIC 图片，自动居中高清裁切"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accentWarmSoft)
                                    .border(0.75.dp, palette.accentWarm.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .clickable(onClick = onPickCustomIcon)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (customIconBitmap != null) "更换图片" else "从相册选图",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accentWarm,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (customIconBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surfaceSubtle)
                                        .clickable(onClick = onClearCustomIcon)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "清除图片",
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "清除",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (customIconBitmap != null) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = customIconLabel,
                        onValueChange = { if (it.length <= 24) customIconLabel = it },
                        label = { Text("桌面图标显示名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(false to "满铺填充（推荐）", true to "留白防裁切").forEach { (isInset, title) ->
                            val selected = preventCrop == isInset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.accentSoft else palette.surfaceSubtle.copy(alpha = 0.7f))
                                    .border(
                                        0.75.dp,
                                        if (selected) palette.accent else palette.hairline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { preventCrop = isInset },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else palette.inkSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.ctaFill)
                            .clickable { onPinCustomIcon(customIconLabel, preventCrop) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.AddToHomeScreen,
                                contentDescription = null,
                                tint = palette.ctaInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "生成并添加到手机桌面",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.ctaInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "按 Android 安全规范通过系统桌面快捷图标生成",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkTertiary,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = "权限设置",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenAppSystemSettings)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Spacer(Modifier.height(14.dp))

                // Part B: 6 Built-in System Main Launcher Icons in crisp 3x2 Grid matching momeword-ui_002.html
                Text(
                    text = "或一键切换内置系统主图标（6 套自适应图标 · 适配 Android 9–17）：",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIconStyle.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { style ->
                                val selected = settings.appIconStyle == style
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) palette.accentSoft else palette.surfaceSubtle.copy(alpha = 0.45f))
                                        .border(
                                            width = if (selected) 1.25.dp else 0.75.dp,
                                            color = if (selected) palette.accent else palette.hairline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onUpdateAppIcon(style) }
                                        .padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    AppIconPreviewBadge(style = style, size = 46.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = style.labelZh,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) palette.accent else palette.inkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Section 3: Appearance & Audio
        ArchitecturalSectionHeader(title = "外观与发音")
        Spacer(Modifier.height(10.dp))
        LiquidGlassSurface(
            cornerRadius = 22.dp,
            elevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("色彩主题", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreference.entries.forEach { t ->
                        val selected = settings.themePreference == t
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.ctaFill else palette.surfaceSubtle.copy(alpha = 0.65f))
                                .border(0.75.dp, if (selected) palette.ctaFill else palette.hairline, RoundedCornerShape(14.dp))
                                .clickable { onUpdateTheme(t) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.labelZh,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.ctaInk else palette.inkSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("默认朗读口音", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreference.entries.forEach { a ->
                        val selected = settings.accentPreference == a
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.accentSoft else palette.surfaceSubtle.copy(alpha = 0.65f))
                                .border(0.75.dp, if (selected) palette.accent else palette.hairline, RoundedCornerShape(14.dp))
                                .clickable { onUpdateAccent(a) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = a.labelZh,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.accent else palette.inkSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                SettingSwitchRow(
                    title = "切换卡片时自动发音",
                    subtitle = "优先播放已缓存的真人音频，离线无缝切换系统 TTS",
                    checked = settings.autoPronounce,
                    onCheckedChange = onUpdateAutoPronounce
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Section 4: Learning & Memory Curve
        ArchitecturalSectionHeader(title = "学习目标与记忆曲线")
        Spacer(Modifier.height(10.dp))
        LiquidGlassSurface(
            cornerRadius = 22.dp,
            elevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingSliderRow(
                    title = "每日学习目标",
                    valueLabel = "${settings.dailyGoal} 项",
                    value = settings.dailyGoal.toFloat(),
                    valueRange = 5f..100f,
                    steps = 18,
                    onValueChange = { onUpdateDailyGoal(it.roundToInt()) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                SettingSliderRow(
                    title = "记忆留存推送阈值",
                    subtitle = "当词条在连续遗忘曲线上的留存度低于此阈值时触发汇总提醒",
                    valueLabel = "${(settings.retentionThreshold * 100).roundToInt()}%",
                    value = settings.retentionThreshold,
                    valueRange = 0.50f..0.95f,
                    steps = 8,
                    onValueChange = onUpdateThreshold
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                SettingSwitchRow(
                    title = "复习常用词组搭配",
                    subtitle = "开启后词组将拥有独立记忆曲线、自由定时与复习卡片",
                    checked = settings.includePhrasesInReview,
                    onCheckedChange = onUpdateIncludePhrases
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                SettingSwitchRow(
                    title = "复习地道俗语与习语",
                    subtitle = "开启后俗语将纳入复习流，卡片内直接支持「问起源」与独立排期",
                    checked = settings.includeIdiomsInReview,
                    onCheckedChange = onUpdateIncludeIdioms
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                val profile = settings.memoryProfile
                val portrait = remember(profile) { RetentionEngine.summarizePortrait(profile) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "动态个人曲线画像",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.inkPrimary
                                )
                                EditorialTag(
                                    text = portrait.archetypeLabel,
                                    containerColor = palette.accentSoft,
                                    contentColor = palette.accent
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "α=${String.format(Locale.US, "%.2f", profile.decayExponent)} · κ=${String.format(Locale.US, "%.2f", profile.stabilityScale)}× · γ=${String.format(Locale.US, "%.2f", profile.initialEncodingFactor)} · λ=${String.format(Locale.US, "%.2f", profile.lapseRecoveryFactor)}",
                                fontFamily = TabularMonoFamily,
                                fontSize = 11.sp,
                                color = palette.inkSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (profile.isCalibrated) {
                                    "已采纳 ${profile.totalObservations} 次自评（认识 ${profile.knownCount} · 模糊 ${profile.vagueCount} · 遗忘 ${profile.forgotCount}）"
                                } else {
                                    "每次单词自评都会在线校准衰减斜率与稳定度倍率"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkTertiary
                            )
                        }
                        if (profile.isCalibrated) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceSubtle)
                                    .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(10.dp))
                                    .clickable(onClick = onResetMemoryProfile)
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "重置基准",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Section 5: Notifications & Android 9-17 Permissions
        ArchitecturalSectionHeader(title = "推送提醒与免打扰")
        Spacer(Modifier.height(10.dp))
        LiquidGlassSurface(
            cornerRadius = 22.dp,
            elevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClick = onRequestNotificationPermission)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("系统通知权限", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
                        Text("用于低阈值曲线汇总推送与自由定时定向提醒", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    EditorialTag(
                        text = if (notifEnabled) "已授权" else "点击开启",
                        containerColor = if (notifEnabled) palette.safeGreenSoft else palette.warningAmberSoft,
                        contentColor = if (notifEnabled) palette.safeGreen else palette.warningAmber
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        }
                                    )
                                }
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("精准定时闹钟权限（Android 12–17）", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
                            Text("保证自定义复习时间准时送达；未开启时自动回退为省电调度", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                        EditorialTag(
                            text = if (canScheduleExactAlarms) "精准模式" else "前往授权",
                            containerColor = if (canScheduleExactAlarms) palette.safeGreenSoft else palette.accentSoft,
                            contentColor = if (canScheduleExactAlarms) palette.safeGreen else palette.accent
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }

                SettingSwitchRow(
                    title = "夜间免打扰（${String.format("%02d:00", settings.dndStartHour)} – ${String.format("%02d:00", settings.dndEndHour)}）",
                    subtitle = "免打扰期间静默不弹窗，次日醒来在首页一键复盘",
                    checked = settings.dndEnabled,
                    onCheckedChange = { onUpdateDnd(it, settings.dndStartHour, settings.dndEndHour) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable(onClick = onReplayOnboarding)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("重播开屏初始化与引导动画", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
                        Text("查看墨迹晕染幕与 4 步页面转场，快速调整偏好、词书与 AI 配置", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    EditorialTag(text = "重新进入", containerColor = palette.accentSoft, contentColor = palette.accent)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Section 6: Local Offline Backup
        ArchitecturalSectionHeader(title = "本地数据备份与隐私")
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassSurface(
                cornerRadius = 16.dp,
                elevation = 6.dp,
                onClick = onExportBackup,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Backup, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("导出 JSON 备份", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                }
            }
            LiquidGlassSurface(
                cornerRadius = 16.dp,
                elevation = 6.dp,
                onClick = onRestoreBackup,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("恢复本地备份", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "备份涵盖全部词书、记忆曲线、自由定时与 AI 本地缓存；出于安全考虑，默认不导出 API Key。",
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkTertiary
        )
        }
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    subtitle: String? = null,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    val palette = MomeTheme.palette
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.hairlineStrong
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = MomeTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedTrackColor = palette.hairlineStrong
            )
        )
    }
}
