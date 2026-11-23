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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.momeword.app.domain.model.AiConfigUi
import com.momeword.app.domain.model.AiProviderPreset
import com.momeword.app.ui.components.ArchitecturalSectionHeader
import com.momeword.app.ui.theme.MomeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantConfigScreen(
    config: AiConfigUi,
    isTesting: Boolean,
    testStatus: String?,
    onBack: () -> Unit,
    onTestConnection: (baseUrl: String, modelName: String, apiKey: String) -> Unit,
    onSave: (preset: AiProviderPreset, baseUrl: String, modelName: String, apiKey: String) -> Unit
) {
    val palette = MomeTheme.palette
    var selectedPreset by remember(config) { mutableStateOf(config.preset) }
    var baseUrl by remember(config) { mutableStateOf(config.baseUrl) }
    var modelName by remember(config) { mutableStateOf(config.modelName) }
    var apiKey by remember(config) { mutableStateOf(config.apiKey) }
    var keyVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = palette.inkPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "配置学习助手",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.inkPrimary
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.75.dp, color = palette.hairline)
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceSubtle)
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp).padding(top = 2.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = "支持任意 OpenAI Chat Completions 兼容协议。API Key 通过系统 AndroidKeyStore AES-256-GCM 加密保存在本机，不会上传至任何第三方中转服务器；生成结果会自动缓存到本地以节省 Token。",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
        }

        Spacer(Modifier.height(20.dp))
        ArchitecturalSectionHeader(title = "快速选择模型服务商")
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiProviderPreset.entries.forEach { preset ->
                val active = selectedPreset == preset
                Box(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.ctaFill else palette.surface)
                        .border(0.75.dp, if (active) palette.ctaFill else palette.hairline, RoundedCornerShape(14.dp))
                        .clickable {
                            selectedPreset = preset
                            baseUrl = preset.defaultBaseUrl
                            modelName = preset.defaultModel
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) palette.ctaInk else palette.inkPrimary
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = selectedPreset.hint,
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkTertiary
        )

        Spacer(Modifier.height(20.dp))
        ArchitecturalSectionHeader(title = "接口参数")
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Base URL（兼容 /v1 或 /chat/completions）") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.hairlineStrong
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = modelName,
            onValueChange = { modelName = it },
            label = { Text("模型名称（如 deepseek-chat / gpt-4o-mini / gemini-2.5-flash）") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.hairlineStrong
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        imageVector = if (keyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (keyVisible) "隐藏密钥" else "显示密钥",
                        tint = palette.inkSecondary
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.hairlineStrong
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (!testStatus.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            val isOk = testStatus.startsWith("连接成功")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isOk) palette.safeGreenSoft else palette.warningAmberSoft)
                    .padding(12.dp)
            ) {
                Text(
                    text = testStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOk) palette.safeGreen else palette.inkPrimary
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.75.dp, palette.hairlineStrong, RoundedCornerShape(16.dp))
                    .clickable(enabled = !isTesting && apiKey.isNotBlank()) {
                        onTestConnection(baseUrl, modelName, apiKey)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isTesting) "测试中…" else "测试连通性",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (apiKey.isNotBlank()) palette.inkPrimary else palette.inkTertiary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.ctaFill)
                    .clickable {
                        onSave(selectedPreset, baseUrl, modelName, apiKey)
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "加密保存配置",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ctaInk,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
