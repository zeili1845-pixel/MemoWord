package com.momeword.app.data.ai

import com.momeword.app.domain.model.AiAssociationResult
import com.momeword.app.domain.model.AiConfigUi
import com.momeword.app.domain.model.DictionaryLookupResult
import com.momeword.app.domain.model.RootAnalysisBlock
import com.momeword.app.domain.model.RootCognateItem
import com.momeword.app.domain.model.SentencePair
import com.momeword.app.domain.model.WordFormItem
import com.momeword.app.domain.model.WordSenseItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class EnrichedPhrasePayload(
    val phrase: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList()
)

@Serializable
data class EnrichedIdiomPayload(
    val idiom: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList()
)

@Serializable
data class WordEnrichmentPayload(
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val meaningEn: String = "",
    val senses: List<WordSenseItem> = emptyList(),
    val wordForms: List<WordFormItem> = emptyList(),
    val examples: List<SentencePair> = emptyList(),
    val phrases: List<EnrichedPhrasePayload> = emptyList(),
    val idioms: List<EnrichedIdiomPayload> = emptyList()
)

class AiAssistantClient {

    // Prefer HTTP/1.1 + automatic connection retry to avoid DeepSeek / CDN cold HTTP/2 stream resets
    private val client = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .retryOnConnectionFailure(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun testConnection(baseUrl: String, modelName: String, apiKey: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val start = System.currentTimeMillis()
                val reply = callChatCompletion(
                    baseUrl = baseUrl,
                    modelName = modelName,
                    apiKey = apiKey,
                    systemPrompt = "You are a connectivity test responder. Reply with OK in one word.",
                    userPrompt = "Ping",
                    maxTokens = 32,
                    expectJsonObject = false
                )
                val elapsed = System.currentTimeMillis() - start
                "连接成功（${elapsed}ms · 模型：$modelName · 响应：${reply.take(24).trim()}）"
            }
        }

    suspend fun fetchWordAssociation(
        config: AiConfigUi,
        word: String,
        meaningZh: String,
        rootHint: String
    ): Result<AiAssociationResult> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            你是 MomeWord 的顶级英语词源学家兼记忆法导师。请用优雅、准确、通俗易记的中文为给定英语单词一次性输出完整高质量的「联想记忆方案」。
            必须严格返回一个合法 JSON 对象（不要输出任何解释或 Markdown 围栏），字段如下：
            {
              "hasRootAnalysis": true,
              "rootAnalysis": {
                "root": "-pute",
                "rootMeaning": "思考、计算、评价",
                "breakdown": "com-(共同) + -pute(计算) → 汇总计算 → compute",
                "cognates": [
                  {"word": "compute", "breakdown": "com-(共同)+pute(算)", "meaning": "计算；估算"},
                  {"word": "impute", "breakdown": "im-(强加)+pute(算)", "meaning": "归咎于；把过错算到某人头上"},
                  {"word": "dispute", "breakdown": "dis-(分开)+pute(想)", "meaning": "想法分歧 → 争论；质疑"},
                  {"word": "repute", "breakdown": "re-(反复)+pute(评价)", "meaning": "反复评价 → 声誉；名望"}
                ]
              },
              "mnemonicTitle": "趣味巧记标题（例：滚100m远 → 沮丧）",
              "mnemonicBody": "生动具体的拆分/谐音/画面巧记（例：gloom 可看作 g(滚) + l00(100) + m(米) = 被叫滚100米远，心里自然沮丧阴郁）",
              "memoryTip": "一句话点睛记忆锚点（不超过28字）"
            }
            规则：
            1. 仅当该词确实存在真实、有教学价值的英语词根/词缀时，hasRootAnalysis 为 true 并给出 3-5 个高频同根词辨析（含当前词）；若无明显词根，则 hasRootAnalysis 为 false 且 rootAnalysis 为 null；
            2. 无论有无词根，都必须写出脑洞清晰、过目不忘的 mnemonicTitle、mnemonicBody 和 memoryTip，绝不留空；
            3. 严格输出单个合法 JSON 对象。
        """.trimIndent()

        val userPrompt = buildString {
            append("目标单词：$word\n")
            if (meaningZh.isNotBlank()) append("中文释义：$meaningZh\n")
            if (rootHint.isNotBlank()) append("词根参考：$rootHint\n")
            append("请直接返回完整合法 JSON。")
        }

        // Up to 2 automatic attempts so transient DeepSeek socket drops or malformed JSON succeed on tap 1!
        var lastError: Throwable? = null
        for (attempt in 1..2) {
            val attemptResult = runCatching {
                val raw = callChatCompletion(
                    baseUrl = config.baseUrl,
                    modelName = config.modelName,
                    apiKey = config.apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = if (attempt == 1) userPrompt else "$userPrompt\n注意：仅输出纯净 JSON 对象，确保所有引号正确转义且结构完整。",
                    maxTokens = if (isReasoningModel(config.modelName)) 4096 else 2048,
                    expectJsonObject = true
                )
                val parsed = parseAssociationStrict(word, raw, config.modelName)
                if (parsed != null && parsed.mnemonicBody.isNotBlank()) {
                    return@withContext Result.success(parsed)
                }
                if (attempt == 2) {
                    val cleanedRaw = stripThinkTags(raw).trim()
                    if (cleanedRaw.isNotBlank()) {
                        return@withContext Result.success(
                            AiAssociationResult(
                                word = word,
                                hasRootAnalysis = false,
                                rootAnalysis = null,
                                mnemonicTitle = "联想记忆",
                                mnemonicBody = cleanedRaw,
                                memoryTip = "",
                                rawFallback = cleanedRaw,
                                modelUsed = config.modelName,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
                throw IOException("模型返回结构不完整，正在重试")
            }
            if (attemptResult.isSuccess) return@withContext attemptResult
            lastError = attemptResult.exceptionOrNull()
            // Don't retry auth/quota errors (401/402/403)
            val msg = lastError?.message.orEmpty()
            if (msg.contains("401") || msg.contains("402") || msg.contains("403") || msg.contains("未配置")) {
                break
            }
            if (attempt == 1) delay(350)
        }
        Result.failure(lastError ?: IOException("联想生成失败，请稍后重试"))
    }

    suspend fun fetchIdiomOrigin(
        config: AiConfigUi,
        idiom: String,
        meaningZh: String,
        parentWord: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            你是博学的英语文化史与习语词源学者。请用清晰优美、结构分明的中文讲述该英语俗语/习语的起源故事。
            请直接以【历史起源】开头输出最终正文，禁止输出任何思考过程、草稿分析或开场白。
            请按以下四个清晰段落输出（纯文本分段，不要使用多余星号或表情符号）：
            【历史起源】说明最早出现的时代、文献或社会典故（若起源存在多种学术假说，如实说明主流考据）。
            【字面意象】拆解字面画面如何自然引申出今日比喻义。
            【语义演变】简述它在历史中如何普及并定型。
            【地道用法】补充语境色彩（正式/口语/幽默）与 1 个高频自然例句（附中文翻译）。
            字数控制在 220–360 字，耐读有质感。
        """.trimIndent()

        val userPrompt = "俗语：$idiom\n释义：$meaningZh\n关联词：$parentWord\n请直接输出以【历史起源】开头的正文，不要展示思考过程。"

        var lastError: Throwable? = null
        for (attempt in 1..2) {
            val res = runCatching {
                val tokens = when {
                    attempt >= 2 -> 6144
                    isReasoningModel(config.modelName) -> 4096
                    else -> 2048
                }
                val raw = callChatCompletion(
                    baseUrl = config.baseUrl,
                    modelName = config.modelName,
                    apiKey = config.apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    maxTokens = tokens,
                    expectJsonObject = false
                )
                val clean = sanitizeIdiomOrigin(raw)
                if (clean.isBlank()) throw IOException("模型仅返回思考过程，未输出起源正文")
                clean
            }
            if (res.isSuccess) return@withContext res
            lastError = res.exceptionOrNull()
            val msg = lastError?.message.orEmpty()
            if (msg.contains("401") || msg.contains("402") || msg.contains("403")) break
            if (attempt == 1) delay(350)
        }
        Result.failure(lastError ?: IOException("起源溯源失败"))
    }

    suspend fun enrichWordDetails(
        config: AiConfigUi,
        word: String,
        meaningZh: String
    ): Result<WordEnrichmentPayload> = withContext(Dispatchers.IO) {
        val systemPrompt = """
            你是权威英语词典编纂专家与考研/雅思命题研究专家。请为给定英语单词补全深度词典信息，严格只输出一个合法 JSON 对象：
            {
              "phoneticUk": "/英音音标/",
              "phoneticUs": "/美音音标/",
              "meaningEn": "简洁地道的英文核心释义",
              "senses": [
                {"partOfSpeech": "v.", "meaningZh": "最常考中文释义", "meaningEn": "English definition", "tag": "COMMON"},
                {"partOfSpeech": "n.", "meaningZh": "考试高频熟词僻义或生义", "meaningEn": "Less common English sense", "tag": "RARE"}
              ],
              "wordForms": [
                {"partOfSpeech": "n.", "word": "对应名词变形", "meaningZh": "名词释义"},
                {"partOfSpeech": "adj.", "word": "对应形容词变形", "meaningZh": "形容词释义"},
                {"partOfSpeech": "adv.", "word": "对应副词变形", "meaningZh": "副词释义"}
              ],
              "examples": [
                {"en": "自然高频英文例句", "zh": "地道中文翻译"}
              ],
              "phrases": [
                {
                  "phrase": "高频词组搭配",
                  "meaningZh": "中文释义",
                  "examples": [{"en": "词组例句1", "zh": "译文1"}, {"en": "词组例句2", "zh": "译文2"}]
                }
              ],
              "idioms": [
                {
                  "idiom": "含该词或密切相关的地道俗语/俚语",
                  "meaningZh": "中文释义",
                  "examples": [{"en": "俗语例句1", "zh": "译文1"}]
                }
              ]
            }
            严格要求：
            1. senses 给出该词的 2–5 个重要义项，每个义项都带英文释义 meaningEn，且明确用 tag 标出 "COMMON"（常考义）、"RARE"（熟词僻义/生义）或 "NORMAL"（一般义）；
            2. wordForms 给出真实存在的常见词性变形（如动词→名词/形容词/副词，或反之，2–4 个，不要编造不存在的词）；
            3. 提供 2 条例句、2–3 条高频词组搭配、1–2 条地道俗语/习语。
        """.trimIndent()

        var lastErr: Throwable? = null
        for (attempt in 1..2) {
            val res = runCatching {
                val raw = callChatCompletion(
                    baseUrl = config.baseUrl,
                    modelName = config.modelName,
                    apiKey = config.apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = if (attempt == 1) {
                        "单词：$word\n参考释义：${meaningZh.ifBlank { "请自动给出完整释义" }}"
                    } else {
                        "单词：$word\n参考释义：${meaningZh.ifBlank { "请给出精简完整释义" }}\n注意：严格只输出合法 JSON 对象，字段不要省略引号。"
                    },
                    maxTokens = if (isReasoningModel(config.modelName)) 4096 else 3000,
                    expectJsonObject = true
                )
                val parsed = parseEnrichmentLenient(raw)
                val hasUsefulContent = parsed.meaningEn.isNotBlank() ||
                    parsed.senses.isNotEmpty() ||
                    parsed.wordForms.isNotEmpty() ||
                    parsed.examples.isNotEmpty() ||
                    parsed.phrases.isNotEmpty() ||
                    parsed.idioms.isNotEmpty()
                if (!hasUsefulContent) throw IOException("模型返回有效字段为空，正在重试")
                parsed
            }
            if (res.isSuccess) return@withContext res
            lastErr = res.exceptionOrNull()
            val msg = lastErr?.message.orEmpty()
            if (msg.contains("401") || msg.contains("402") || msg.contains("403")) break
            if (attempt == 1) delay(350)
        }
        Result.failure(lastErr ?: IOException("深度词典补全失败，请稍后重试"))
    }

    /**
     * Null-safe, alias-tolerant JSON tree parser for deep word enrichment so rich polysemous
     * words like "account" never fail on null fields, omitted optional keys, or Chinese tags.
     */
    internal fun parseEnrichmentLenient(raw: String): WordEnrichmentPayload {
        val cleaned = extractJsonObject(stripThinkTags(raw))
        val root = json.parseToJsonElement(cleaned).jsonObject

        fun JsonObject.str(vararg keys: String): String {
            for (k in keys) {
                val el = this[k] ?: continue
                if (el is JsonPrimitive && !el.content.equals("null", ignoreCase = true)) {
                    val v = el.contentOrNull?.trim().orEmpty()
                    if (v.isNotBlank()) return v
                }
            }
            return ""
        }

        fun parseSentenceArray(el: kotlinx.serialization.json.JsonElement?): List<SentencePair> {
            val arr = el as? JsonArray ?: return emptyList()
            return arr.mapNotNull { item ->
                when (item) {
                    is JsonObject -> {
                        val en = item.str("en", "english", "sentence", "example")
                        val zh = item.str("zh", "chinese", "translation", "cn", "meaning")
                        if (en.isBlank()) null else SentencePair(en = en, zh = zh)
                    }
                    is JsonPrimitive -> {
                        val text = item.contentOrNull?.trim().orEmpty()
                        if (text.isBlank()) null else SentencePair(en = text, zh = "")
                    }
                    else -> null
                }
            }
        }

        fun normalizeSenseTag(rawTag: String): String {
            val t = rawTag.trim().uppercase()
            return when {
                t == "COMMON" || t.contains("常考") || t.contains("高频") || t.contains("核心") -> "COMMON"
                t == "RARE" || t.contains("生义") || t.contains("僻义") || t.contains("熟词") -> "RARE"
                else -> "NORMAL"
            }
        }

        val senses = ((root["senses"] ?: root["meanings"] ?: root["definitions"]) as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val zh = o.str("meaningZh", "meaning_zh", "meaning", "zh", "cn")
            val en = o.str("meaningEn", "meaning_en", "english", "definition", "en")
            if (zh.isBlank() && en.isBlank()) return@mapNotNull null
            WordSenseItem(
                partOfSpeech = o.str("partOfSpeech", "part_of_speech", "pos"),
                meaningZh = zh,
                meaningEn = en,
                tag = normalizeSenseTag(o.str("tag", "level", "type", "frequency"))
            )
        }.orEmpty()

        val wordForms = ((root["wordForms"] ?: root["word_forms"] ?: root["forms"] ?: root["derivatives"]) as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val w = o.str("word", "form", "text")
            if (w.isBlank()) return@mapNotNull null
            WordFormItem(
                partOfSpeech = o.str("partOfSpeech", "part_of_speech", "pos"),
                word = w,
                meaningZh = o.str("meaningZh", "meaning_zh", "meaning", "zh", "cn")
            )
        }.orEmpty()

        val examples = parseSentenceArray(root["examples"] ?: root["sentences"])

        val phrases = ((root["phrases"] ?: root["collocations"]) as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val phrase = o.str("phrase", "expression", "text", "collocation")
            if (phrase.isBlank()) return@mapNotNull null
            EnrichedPhrasePayload(
                phrase = phrase,
                meaningZh = o.str("meaningZh", "meaning_zh", "meaning", "zh", "cn"),
                examples = parseSentenceArray(o["examples"] ?: o["sentences"])
            )
        }.orEmpty()

        val idioms = ((root["idioms"] ?: root["slang"] ?: root["expressions"]) as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val idiom = o.str("idiom", "expression", "text", "phrase")
            if (idiom.isBlank()) return@mapNotNull null
            EnrichedIdiomPayload(
                idiom = idiom,
                meaningZh = o.str("meaningZh", "meaning_zh", "meaning", "zh", "cn"),
                examples = parseSentenceArray(o["examples"] ?: o["sentences"])
            )
        }.orEmpty()

        return WordEnrichmentPayload(
            phoneticUk = root.str("phoneticUk", "phonetic_uk", "ukphone"),
            phoneticUs = root.str("phoneticUs", "phonetic_us", "usphone", "phonetic"),
            meaningEn = root.str("meaningEn", "meaning_en", "englishDefinition", "definition")
                .ifBlank { senses.firstOrNull { it.meaningEn.isNotBlank() }?.meaningEn.orEmpty() },
            senses = senses,
            wordForms = wordForms,
            examples = examples,
            phrases = phrases,
            idioms = idioms
        )
    }

    suspend fun chatWithTutor(
        config: AiConfigUi,
        history: List<Pair<String, String>>,
        userMessage: String,
        learnerContextSummary: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.apiKey.isBlank()) throw IllegalStateException("API_KEY_NOT_CONFIGURED")
            val endpoint = normalizeEndpoint(config.baseUrl)
            val reasoning = isReasoningModel(config.modelName)
            val systemPrompt = buildString {
                append("你是 MomeWord 内置的专属英语私教与记忆规划师，风格温和专业、回答清晰有条理、善用词根辨析、语境造句与记忆心理学。可使用标准简洁的 Markdown 排版（标题、加粗、列表、表格、引用），避免输出 LaTeX 数学公式或冗余转义符号。")
                if (!learnerContextSummary.isNullOrBlank()) {
                    append("\n\n【用户当前实时学习状态（已获用户授权读取）】\n")
                    append(learnerContextSummary)
                    append("\n请结合上述真实学习进度、薄弱词与计划给出贴身建议；若用户要求抽查、写串联故事或调整计划，请直接基于上面的真实单词展开。")
                }
            }

            val bodyJson = buildJsonObject {
                put("model", JsonPrimitive(config.modelName.trim()))
                if (!reasoning) put("temperature", JsonPrimitive(0.7))
                put("max_tokens", JsonPrimitive(if (reasoning) 4096 else 1800))
                put(
                    "messages",
                    buildJsonArray {
                        add(buildJsonObject {
                            put("role", JsonPrimitive("system"))
                            put("content", JsonPrimitive(systemPrompt))
                        })
                        history.takeLast(12).forEach { (role, text) ->
                            add(buildJsonObject {
                                put("role", JsonPrimitive(role))
                                put("content", JsonPrimitive(text))
                            })
                        }
                        add(buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("content", JsonPrimitive(userMessage))
                        })
                    }
                )
            }.toString()

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching {
                        json.parseToJsonElement(responseBody).jsonObject["error"]
                            ?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                    }.getOrNull()
                    throw IOException("接口返回 ${response.code}：${detail ?: responseBody.take(180)}")
                }
                val parsed = json.parseToJsonElement(responseBody).jsonObject
                val msgObj = parsed["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
                val content = extractMessageContent(msgObj)
                val clean = stripThinkTags(content).trim()
                if (clean.isBlank()) throw IOException("AI 未返回有效回复")
                clean
            }
        }
    }

    private fun parseAssociationStrict(word: String, raw: String, modelName: String): AiAssociationResult? {
        val now = System.currentTimeMillis()
        val noThink = stripThinkTags(raw)
        val cleaned = extractJsonObject(noThink)
        return runCatching {
            val rootObj = json.parseToJsonElement(cleaned).jsonObject
            val rootBlockObj = (rootObj["rootAnalysis"] ?: rootObj["root_analysis"] ?: rootObj["etymology"]) as? JsonObject
            val rootAnalysis = if (rootBlockObj != null) {
                val rootStr = (rootBlockObj["root"] ?: rootBlockObj["morpheme"])?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val rootMean = (rootBlockObj["rootMeaning"] ?: rootBlockObj["root_meaning"] ?: rootBlockObj["meaning"])?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val breakdown = rootBlockObj["breakdown"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val cognatesArr = ((rootBlockObj["cognates"] ?: rootBlockObj["relatedWords"]) as? JsonArray)?.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    val w = o["word"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                    if (w.isBlank()) null else RootCognateItem(
                        word = w,
                        breakdown = o["breakdown"]?.jsonPrimitive?.contentOrNull.orEmpty().trim(),
                        meaning = o["meaning"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                    )
                }.orEmpty()
                if (rootStr.isBlank() && breakdown.isBlank() && cognatesArr.isEmpty()) null
                else RootAnalysisBlock(root = rootStr, rootMeaning = rootMean, breakdown = breakdown, cognates = cognatesArr)
            } else null

            val explicitHasRoot = (rootObj["hasRootAnalysis"] ?: rootObj["has_root_analysis"])
                ?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()
            val hasRoot = (explicitHasRoot ?: (rootAnalysis != null)) && rootAnalysis != null

            val title = (rootObj["mnemonicTitle"] ?: rootObj["mnemonic_title"] ?: rootObj["title"])
                ?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val body = (rootObj["mnemonicBody"] ?: rootObj["mnemonic_body"] ?: rootObj["mnemonic"])
                ?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val tip = (rootObj["memoryTip"] ?: rootObj["memory_tip"] ?: rootObj["tip"])
                ?.jsonPrimitive?.contentOrNull.orEmpty().trim()

            if (body.isBlank() && rootAnalysis == null) return@runCatching null

            AiAssociationResult(
                word = word,
                hasRootAnalysis = hasRoot,
                rootAnalysis = rootAnalysis,
                mnemonicTitle = title.ifBlank { "趣味巧记" },
                mnemonicBody = body.ifBlank { rootAnalysis?.breakdown.orEmpty() },
                memoryTip = tip,
                rawFallback = "",
                modelUsed = modelName,
                updatedAt = now
            )
        }.getOrNull()
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        val insideFence = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        val candidate = insideFence ?: trimmed
        val firstBrace = candidate.indexOf('{')
        val lastBrace = candidate.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            candidate.substring(firstBrace, lastBrace + 1)
        } else candidate
    }

    private fun isReasoningModel(modelName: String): Boolean {
        val lower = modelName.lowercase()
        return lower.contains("reasoner") ||
            lower.contains("deepseek-r1") ||
            Regex("(^|[-/_])r1($|[-/_])").containsMatchIn(lower) ||
            lower.startsWith("o1") ||
            lower.startsWith("o3") ||
            lower.startsWith("o4") ||
            lower.contains("qwq") ||
            lower.contains("thinking") ||
            lower.contains("gemini-2.5") ||
            lower.contains("gemini-3") ||
            lower.contains("qwen3") ||
            lower.contains("glm-z1") ||
            lower.contains("gpt-5")
    }

    private fun normalizeEndpoint(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return when {
            trimmed.endsWith("/chat/completions") -> trimmed
            trimmed.endsWith("/v1") || trimmed.endsWith("/openai") -> "$trimmed/chat/completions"
            else -> "$trimmed/v1/chat/completions"
        }
    }

    private fun callChatCompletion(
        baseUrl: String,
        modelName: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        expectJsonObject: Boolean
    ): String {
        if (apiKey.isBlank()) throw IllegalStateException("未配置 API Key")
        val endpoint = normalizeEndpoint(baseUrl)
        val reasoning = isReasoningModel(modelName)

        // Attempt with response_format=json_object first when requested (supported natively by DeepSeek/OpenAI/Qwen)
        val firstResponse = executeChatRequest(
            endpoint = endpoint,
            modelName = modelName,
            apiKey = apiKey,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            maxTokens = maxTokens,
            isReasoning = reasoning,
            useJsonMode = expectJsonObject && !reasoning
        )
        if (firstResponse.first) return firstResponse.second

        // If provider returned HTTP 400 rejecting response_format, gracefully retry once without it
        if (expectJsonObject && !reasoning && firstResponse.second.contains("400")) {
            val fallback = executeChatRequest(
                endpoint = endpoint,
                modelName = modelName,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                maxTokens = maxTokens,
                isReasoning = reasoning,
                useJsonMode = false
            )
            if (fallback.first) return fallback.second
            throw IOException(fallback.second)
        }

        throw IOException(firstResponse.second)
    }

    private fun executeChatRequest(
        endpoint: String,
        modelName: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        isReasoning: Boolean,
        useJsonMode: Boolean
    ): Pair<Boolean, String> {
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(modelName.trim()))
            if (!isReasoning) {
                put("temperature", JsonPrimitive(0.55))
            }
            put("max_tokens", JsonPrimitive(maxTokens))
            if (useJsonMode) {
                put("response_format", buildJsonObject {
                    put("type", JsonPrimitive("json_object"))
                })
            }
            put(
                "messages",
                buildJsonArray {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("system"))
                        put("content", JsonPrimitive(systemPrompt))
                    })
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("content", JsonPrimitive(userPrompt))
                    })
                }
            )
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer ${apiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching {
                    json.parseToJsonElement(responseBody).jsonObject["error"]
                        ?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                return false to "接口返回 ${response.code}：${detail ?: responseBody.take(180)}"
            }
            val parsed = json.parseToJsonElement(responseBody).jsonObject
            val messageObj = parsed["choices"]
                ?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")
                ?.jsonObject
            val content = extractMessageContent(messageObj)
            if (content.isNotBlank()) return true to content
            val hasReasoningOnly = !messageObj?.get("reasoning_content")?.jsonPrimitive?.contentOrNull.isNullOrBlank() ||
                !messageObj?.get("reasoning")?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            if (hasReasoningOnly) {
                return false to "模型思考内容超出长度上限，未生成正文（已过滤思考过程）"
            }
            return false to "模型未返回有效文本内容"
        }
    }

    private fun extractMessageContent(messageObj: JsonObject?): String {
        val contentEl = messageObj?.get("content") ?: return ""
        return when (contentEl) {
            is JsonPrimitive -> contentEl.contentOrNull.orEmpty()
            is JsonArray -> contentEl.mapNotNull { part ->
                when (part) {
                    is JsonPrimitive -> part.contentOrNull
                    is JsonObject -> {
                        val type = part["type"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
                        val isThoughtFlag = part["thought"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
                        if (isThoughtFlag || type.contains("think") || type.contains("thought") || type.contains("reason")) {
                            null
                        } else {
                            (part["text"] ?: part["content"])?.jsonPrimitive?.contentOrNull
                        }
                    }
                    else -> null
                }
            }.joinToString("\n").trim()
            else -> ""
        }
    }

    companion object {
        private val PAIRED_THINK_REGEX = Regex(
            "<(?:think|thinking|thought|reasoning|reflection)>([\\s\\S]*?)</(?:think|thinking|thought|reasoning|reflection)>|<\\|thought\\|>[\\s\\S]*?<\\|/thought\\|>",
            RegexOption.IGNORE_CASE
        )
        private val CLOSING_THINK_REGEX = Regex(
            "</(?:think|thinking|thought|reasoning|reflection)>|<\\|/thought\\|>",
            RegexOption.IGNORE_CASE
        )
        private val UNCLOSED_THINK_REGEX = Regex(
            "(?:<(?:think|thinking|thought|reasoning|reflection)>|<\\|thought\\|>)[\\s\\S]*$",
            RegexOption.IGNORE_CASE
        )
        private val PURE_THINKING_HEADER_REGEX = Regex(
            "^\\s*(?:Thinking Process|Thought|Reasoning|Chain of Thought|思考过程|推理过程|分析过程)\\s*[:：]",
            RegexOption.IGNORE_CASE
        )

        /**
         * Strips paired, orphan-closing, and unclosed AI reasoning tags across DeepSeek-R1,
         * Qwen3/QwQ, Gemini Thinking, Claude Thinking, and OpenAI-compatible gateways.
         */
        fun stripThinkTags(raw: String): String {
            var text = raw.replace(PAIRED_THINK_REGEX, "")
            // Handle providers that omit the opening <think> tag and only emit </think> before the answer
            val lastClose = CLOSING_THINK_REGEX.findAll(text).lastOrNull()
            if (lastClose != null) {
                text = text.substring(lastClose.range.last + 1)
            }
            // Drop any unclosed trailing reasoning block so truncated scratchpads never leak
            text = text.replace(UNCLOSED_THINK_REGEX, "")
            return text.trim()
        }

        /**
         * Sanitizes an idiom origin story so leaked reasoning traces, draft preambles,
         * or cached thinking scratchpads never appear in the archival origin sheet.
         */
        fun sanitizeIdiomOrigin(raw: String): String {
            var text = stripThinkTags(raw)
            if (text.isBlank()) return ""

            // Our structured prompt starts with 【历史起源】; drop any preamble/thinking text before it
            val originAnchor = Regex("(?:[#*\\s]*)【历史起源】").find(text)
            if (originAnchor != null) {
                val anchorIdx = text.indexOf("【历史起源】", startIndex = originAnchor.range.first)
                if (anchorIdx > 0) {
                    text = text.substring(anchorIdx)
                }
            } else if (PURE_THINKING_HEADER_REGEX.containsMatchIn(text)) {
                // Model emitted an untagged Thinking Process block without reaching 【历史起源】
                val secondAnchor = Regex("(?:历史起源|起源故事)\\s*[：:]").find(text)
                if (secondAnchor != null) {
                    text = text.substring(secondAnchor.range.first)
                } else {
                    return ""
                }
            }

            return text
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
        }
    }
}
