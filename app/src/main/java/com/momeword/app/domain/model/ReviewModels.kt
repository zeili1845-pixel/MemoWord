package com.momeword.app.domain.model

import kotlinx.serialization.Serializable

enum class StudyItemType(val key: String, val labelZh: String) {
    WORD("WORD", "单词"),
    PHRASE("PHRASE", "词组"),
    IDIOM("IDIOM", "俗语");

    companion object {
        fun fromKey(key: String): StudyItemType = entries.firstOrNull { it.key == key } ?: WORD
    }
}

enum class ReviewMode(val key: String, val labelZh: String) {
    SYSTEM_CURVE("SYSTEM_CURVE", "系统曲线"),
    CUSTOM_SCHEDULE("CUSTOM_SCHEDULE", "自由定时"),
    NONE("NONE", "暂不复习");

    companion object {
        fun fromKey(key: String): ReviewMode = entries.firstOrNull { it.key == key } ?: SYSTEM_CURVE
    }
}

enum class RecallRating(val key: String, val labelZh: String) {
    KNOWN("KNOWN", "认识"),
    VAGUE("VAGUE", "模糊"),
    FORGOT("FORGOT", "忘记")
}

enum class StudySessionMode(val labelZh: String) {
    CARD_RECALL("卡片回忆"),
    SPELLING("拼写巩固")
}

enum class ThemePreference(val key: String, val labelZh: String) {
    SYSTEM("SYSTEM", "跟随系统"),
    LIGHT("LIGHT", "晨雾暮光"),
    DARK("DARK", "午夜星幕");

    companion object {
        fun fromKey(key: String): ThemePreference = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppIconStyle(
    val key: String,
    val labelZh: String,
    val aliasClassName: String,
    val bgHex: Long,
    val fgHex: Long,
    val accentHex: Long
) {
    ABYSSAL("ABYSSAL", "暮金深渊", "com.momeword.app.LauncherAbyssal", 0xFF10131C, 0xFFE8C67A, 0xFFFFF0B3),
    LIQUID_FROST("LIQUID_FROST", "液态冰晶", "com.momeword.app.LauncherLiquidFrost", 0xFFEEF5F3, 0xFF145F56, 0xFF1E7E6C),
    ARCHIVAL_GOLD("ARCHIVAL_GOLD", "赤金典藏", "com.momeword.app.LauncherArchivalGold", 0xFF1C1610, 0xFFE3C182, 0xFFF3D59A),
    PRISM_AURORA("PRISM_AURORA", "极光棱镜", "com.momeword.app.LauncherPrismAurora", 0xFF5E7CE2, 0xFFFFFFFF, 0xFFFDE68A),
    EDITORIAL_PAPER("EDITORIAL_PAPER", "素笺纸墨", "com.momeword.app.LauncherEditorialPaper", 0xFFF7F3E7, 0xFF16191A, 0xFF145F56),
    CELADON_MIST("CELADON_MIST", "晨雾青瓷", "com.momeword.app.LauncherCeladonMist", 0xFFD7EBE7, 0xFF145F56, 0xFF0E4A43);

    companion object {
        fun fromKey(key: String): AppIconStyle = entries.firstOrNull { it.key == key } ?: ABYSSAL
    }
}

enum class AccentPreference(val key: String, val labelZh: String, val code: Int) {
    US("US", "美音", 2),
    UK("UK", "英音", 1);

    companion object {
        fun fromKey(key: String): AccentPreference = entries.firstOrNull { it.key == key } ?: US
    }
}

enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val hint: String
) {
    DEEPSEEK(
        id = "DEEPSEEK",
        displayName = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        hint = "性价比高，中文词根与巧记生成极佳"
    ),
    OPENAI(
        id = "OPENAI",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        hint = "官方接口，支持 GPT-4o / 4.1 系列"
    ),
    GEMINI(
        id = "GEMINI",
        displayName = "Gemini (OpenAI 兼容)",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.5-flash",
        hint = "Google Gemini OpenAI 兼容端点"
    ),
    SILICONFLOW(
        id = "SILICONFLOW",
        displayName = "硅基流动 SiliconFlow",
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        defaultModel = "Qwen/Qwen2.5-72B-Instruct",
        hint = "国内高速直连，支持 Qwen / DeepSeek"
    ),
    QWEN(
        id = "QWEN",
        displayName = "通义千问 DashScope",
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-plus",
        hint = "阿里云百炼 OpenAI 兼容协议"
    ),
    CUSTOM(
        id = "CUSTOM",
        displayName = "自定义兼容站点",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        hint = "支持任意 OpenAI Chat Completions 协议中转站"
    );

    companion object {
        fun fromId(id: String): AiProviderPreset = entries.firstOrNull { it.id == id } ?: DEEPSEEK
    }
}

@Serializable
data class SentencePair(
    val en: String,
    val zh: String
)

enum class SenseTag(val key: String, val labelZh: String) {
    COMMON("COMMON", "常考"),
    RARE("RARE", "生义"),
    NORMAL("NORMAL", "");

    companion object {
        fun fromKey(key: String): SenseTag = entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

@Serializable
data class WordSenseItem(
    val partOfSpeech: String = "",
    val meaningZh: String = "",
    val meaningEn: String = "",
    val tag: String = "NORMAL" // COMMON | RARE | NORMAL
)

@Serializable
data class WordFormItem(
    val partOfSpeech: String = "",
    val word: String = "",
    val meaningZh: String = ""
)

data class LookupSuggestionItem(
    val word: String,
    val meaningPreview: String,
    val isLocal: Boolean
)

data class DictionaryLookupResult(
    val word: String,
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val partOfSpeech: String = "",
    val meaningZh: String = "",
    val meaningEn: String = "",
    val senses: List<WordSenseItem> = emptyList(),
    val wordForms: List<WordFormItem> = emptyList(),
    val examples: List<SentencePair> = emptyList(),
    val rootSummary: String = "",
    val alreadyInNotebook: Boolean = false,
    val localWordId: Long? = null,
    val sourceLabel: String = ""
)

data class ChatMessageUi(
    val id: Long,
    val isUser: Boolean,
    val content: String,
    val createdAt: Long
)

@Serializable
data class RootCognateItem(
    val word: String,
    val breakdown: String,
    val meaning: String
)

@Serializable
data class RootAnalysisBlock(
    val root: String,
    val rootMeaning: String,
    val breakdown: String,
    val cognates: List<RootCognateItem> = emptyList()
)

@Serializable
data class AiAssociationResult(
    val word: String,
    val hasRootAnalysis: Boolean,
    val rootAnalysis: RootAnalysisBlock? = null,
    val mnemonicTitle: String = "",
    val mnemonicBody: String = "",
    val memoryTip: String = "",
    val rawFallback: String = "",
    val modelUsed: String = "",
    val updatedAt: Long = 0L
)

data class PhraseItemUi(
    val id: Long,
    val wordId: Long,
    val phrase: String,
    val meaningZh: String,
    val examples: List<SentencePair>,
    val inLearningPlan: Boolean,
    val reviewMode: ReviewMode,
    val retention: Double,
    val customReviewAt: Long?,
    val aiGenerated: Boolean
)

data class IdiomItemUi(
    val id: Long,
    val wordId: Long,
    val idiom: String,
    val meaningZh: String,
    val examples: List<SentencePair>,
    val originCached: String?,
    val inLearningPlan: Boolean,
    val reviewMode: ReviewMode,
    val retention: Double,
    val customReviewAt: Long?,
    val aiGenerated: Boolean
)

data class StudyCardItem(
    val itemType: StudyItemType,
    val itemId: Long,
    val wordbookId: Long,
    val title: String,
    val subtitleParentWord: String? = null,
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val partOfSpeech: String = "",
    val meaningZh: String,
    val meaningEn: String = "",
    val senses: List<WordSenseItem> = emptyList(),
    val wordForms: List<WordFormItem> = emptyList(),
    val primaryExample: SentencePair? = null,
    val extraExamples: List<SentencePair> = emptyList(),
    val rootSummary: String = "",
    val phrases: List<PhraseItemUi> = emptyList(),
    val idioms: List<IdiomItemUi> = emptyList(),
    val idiomOriginCached: String? = null,
    val inLearningPlan: Boolean = true,
    val reviewMode: ReviewMode = ReviewMode.SYSTEM_CURVE,
    val retention: Double = 1.0,
    val stabilityDays: Double = 0.0,
    val reviewCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val customReviewAt: Long? = null,
    val customLabel: String? = null,
    val pendingPostExpiryChoice: Boolean = false,
    val isStarred: Boolean = false,
    val isNew: Boolean = true
)

data class TodayReviewedItemUi(
    val itemType: StudyItemType,
    val itemId: Long,
    val title: String,
    val meaningZh: String,
    val lastRating: RecallRating,
    val inLearningPlan: Boolean,
    val reviewMode: ReviewMode,
    val retention: Double,
    val stabilityDays: Double,
    val customReviewAt: Long?,
    val customLabel: String?,
    val pendingPostExpiryChoice: Boolean
)

data class WordbookSummaryUi(
    val id: Long,
    val name: String,
    val englishTitle: String,
    val description: String,
    val category: String,
    val sourceType: String,
    val isSelected: Boolean,
    val totalWords: Int,
    val learnedWords: Int,
    val excludedWords: Int,
    val phraseCount: Int,
    val idiomCount: Int
)

data class DashboardStatsUi(
    val activeWordbook: WordbookSummaryUi?,
    val todayCompletedCount: Int,
    val dailyGoal: Int,
    val dueCurveCount: Int,
    val dueCustomCount: Int,
    val expiredCustomItems: List<StudyCardItem>,
    val streakDays: Int,
    val averageRetention: Double,
    val totalLearnedCount: Int,
    val recentDailyCounts: List<Pair<String, Int>>
)

data class AiConfigUi(
    val preset: AiProviderPreset = AiProviderPreset.DEEPSEEK,
    val baseUrl: String = AiProviderPreset.DEEPSEEK.defaultBaseUrl,
    val modelName: String = AiProviderPreset.DEEPSEEK.defaultModel,
    val apiKey: String = "",
    val isConfigured: Boolean = false
)

@Serializable
data class UserMemoryProfile(
    val decayExponent: Double = 0.50,
    val stabilityScale: Double = 1.00,
    val initialEncodingFactor: Double = 1.00,
    val lapseRecoveryFactor: Double = 1.00,
    val totalObservations: Int = 0,
    val knownCount: Int = 0,
    val vagueCount: Int = 0,
    val forgotCount: Int = 0,
    val ewmaResidual: Double = 0.0,
    val ewmaBrierError: Double = 0.12,
    val lastCalibratedAt: Long = 0L
) {
    val isCalibrated: Boolean get() = totalObservations > 0

    companion object {
        val DEFAULT = UserMemoryProfile()
    }
}

data class MemoryPortraitSummary(
    val archetypeLabel: String,
    val badgeTag: String,
    val description: String,
    val retentionIndex: Double,
    val calibrationConfidence: Double
)

data class UserSettingsUi(
    val dailyGoal: Int = 20,
    val retentionThreshold: Float = 0.75f,
    val includePhrasesInReview: Boolean = true,
    val includeIdiomsInReview: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val accentPreference: AccentPreference = AccentPreference.US,
    val autoPronounce: Boolean = true,
    val dndEnabled: Boolean = true,
    val dndStartHour: Int = 23,
    val dndEndHour: Int = 7,
    val appIconStyle: AppIconStyle = AppIconStyle.ABYSSAL,
    val customIconPath: String = "",
    val customIconLabel: String = "MomeWord",
    val customIconVersion: Long = 0L,
    val aiConfig: AiConfigUi = AiConfigUi(),
    val memoryProfile: UserMemoryProfile = UserMemoryProfile.DEFAULT,
    val onboardingCompleted: Boolean = false
)
