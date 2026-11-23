package com.momeword.app.data.online

import com.momeword.app.data.importer.ImportWordSpec
import com.momeword.app.data.importer.ImportWordbookSpec
import com.momeword.app.data.importer.ImportedWordbookResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class OnlineWordbookCatalogItem(
    val id: String,
    val name: String,
    val englishTitle: String,
    val category: String,
    val estimatedCount: String,
    val description: String,
    val dictFileName: String
)

@Serializable
private data class QwertyDictWord(
    val name: String = "",
    val trans: List<String> = emptyList(),
    val usphone: String = "",
    val ukphone: String = ""
)

/**
 * Cloud Wordbook Plaza: fetches complete multi-thousand-word open-source dictionaries
 * over fast multi-CDN fallback mirrors (jsDelivr / Fastly / GitHub Raw) or custom URLs,
 * then persists them locally into Room for 100% offline use.
 */
class OnlineWordbookFetcher {

    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val catalog: List<OnlineWordbookCatalogItem> = listOf(
        OnlineWordbookCatalogItem(
            id = "online_cet4",
            name = "大学英语四级全量词书",
            englishTitle = "CET-4 Complete",
            category = "CET-4",
            estimatedCount = "2,600+ 词",
            description = "大学英语四级考试高频与核心全量词汇，含完整英/美音标与中文释义",
            dictFileName = "CET4_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_cet6",
            name = "大学英语六级全量词书",
            englishTitle = "CET-6 Complete",
            category = "CET-6",
            estimatedCount = "2,300+ 词",
            description = "大学英语六级学术与阅读核心全量词汇，下载后全离线学习",
            dictFileName = "CET6_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_kaoyan_2025",
            name = "2025 考研红宝书全量",
            englishTitle = "Postgraduate 2025",
            category = "考研",
            estimatedCount = "6,000+ 词",
            description = "2025 考研英语大纲与红宝书全量词库，覆盖必考词、基础词与超纲词",
            dictFileName = "2025KaoYanHongBaoShu.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_kaoyan_core",
            name = "考研英语核心词库",
            englishTitle = "Postgraduate Core",
            category = "考研",
            estimatedCount = "3,700+ 词",
            description = "考研英语一/二高频核心精编词库，适合快速刷词与曲线强化",
            dictFileName = "KaoYan_3_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_ielts_full",
            name = "雅思核心全量词书",
            englishTitle = "IELTS Complete",
            category = "雅思",
            estimatedCount = "3,600+ 词",
            description = "雅思听说读写核心高频词汇全集，附精确美/英音标",
            dictFileName = "DuckCircle_IELTS.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_ielts_hq",
            name = "雅思冲刺高频精简",
            englishTitle = "IELTS Sprint",
            category = "雅思",
            estimatedCount = "2,400+ 词",
            description = "浓缩真题高频核心词，适合考前 30–60 天集中突破",
            dictFileName = "HeQiong_IELTS.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_toefl",
            name = "托福全量核心词书",
            englishTitle = "TOEFL Core",
            category = "托福",
            estimatedCount = "4,200+ 词",
            description = "托福阅读与听力学科核心全量词库",
            dictFileName = "TOEFL_3_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_gre_3000",
            name = "GRE 再要你命 3000",
            englishTitle = "GRE 3000",
            category = "GRE",
            estimatedCount = "3,000+ 词",
            description = "经典 GRE 核心 3000 词汇，适合配合 AI 词根联想深度辨析",
            dictFileName = "GRE3000_3_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_gre_full",
            name = "GRE 全量进阶词库",
            englishTitle = "GRE Complete",
            category = "GRE",
            estimatedCount = "7,000+ 词",
            description = "覆盖 GRE 填空与阅读的高阶全量词表",
            dictFileName = "GRE_3_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_gaozhong",
            name = "高中 / 高考乱序全量",
            englishTitle = "Gaokao 3500",
            category = "高考",
            estimatedCount = "3,500+ 词",
            description = "高中新课标与高考英语乱序全量词书，夯实基础必备",
            dictFileName = "GaoZhongluan_2_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_tem8",
            name = "英语专八 TEM-8 全量",
            englishTitle = "TEM-8 Lexicon",
            category = "专八",
            estimatedCount = "12,000+ 词",
            description = "英语专业八级乱序全量大型词库，高阶阅读与翻译利器",
            dictFileName = "Level8luan_2_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_oxford3000",
            name = "牛津核心 3000 词",
            englishTitle = "Oxford 3000",
            category = "通用进阶",
            estimatedCount = "3,000+ 词",
            description = "牛津权威 CEFR A1–B2 核心词汇表，覆盖日常英文文本 85% 用词",
            dictFileName = "Oxford3000.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_bec",
            name = "商务英语 BEC 中级",
            englishTitle = "BEC Vantage",
            category = "商务英语",
            estimatedCount = "2,700+ 词",
            description = "职场沟通、邮件、会议与商业分析核心词汇",
            dictFileName = "BEC_2_T.json"
        ),
        OnlineWordbookCatalogItem(
            id = "online_sat",
            name = "SAT 学术核心词书",
            englishTitle = "SAT Academic",
            category = "出国考试",
            estimatedCount = "4,400+ 词",
            description = "美本申请 SAT 阅读与写作高阶学术词汇",
            dictFileName = "SAT_3_T.json"
        )
    )

    suspend fun downloadCatalogBook(item: OnlineWordbookCatalogItem): Result<ImportedWordbookResult> =
        withContext(Dispatchers.IO) {
            val urls = listOf(
                "https://cdn.jsdelivr.net/gh/RealKai42/qwerty-learner@master/public/dicts/${item.dictFileName}",
                "https://fastly.jsdelivr.net/gh/RealKai42/qwerty-learner@master/public/dicts/${item.dictFileName}",
                "https://raw.githubusercontent.com/RealKai42/qwerty-learner/master/public/dicts/${item.dictFileName}"
            )
            var lastErr: Throwable? = null
            for (url in urls) {
                val res = runCatching {
                    val body = fetchUrlText(url)
                    val parsedWords = parseQwertyOrGenericJson(body)
                    require(parsedWords.isNotEmpty()) { "远程词书内容为空" }
                    ImportedWordbookResult(
                        name = item.name,
                        englishTitle = item.englishTitle,
                        description = "${item.description}（联网获取，已保存本地 ${parsedWords.size} 词）",
                        category = item.category,
                        sourceType = "ONLINE",
                        words = parsedWords
                    )
                }
                if (res.isSuccess) return@withContext res
                lastErr = res.exceptionOrNull()
            }
            Result.failure(lastErr ?: IOException("无法连接在线词库节点，请检查网络"))
        }

    suspend fun downloadCustomUrl(url: String, customName: String): Result<ImportedWordbookResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = url.trim()
                require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                    "请输入以 http:// 或 https:// 开头的有效词书链接"
                }
                val body = fetchUrlText(cleanUrl)
                val trimmed = body.trim().removePrefix("\uFEFF")
                val fallbackName = customName.trim().ifBlank {
                    cleanUrl.substringAfterLast('/').substringBefore('?').substringBeforeLast('.').ifBlank { "在线自定义词书" }
                }

                val words = when {
                    trimmed.startsWith("{") -> {
                        val spec = json.decodeFromString<ImportWordbookSpec>(trimmed)
                        return@runCatching ImportedWordbookResult(
                            name = customName.trim().ifBlank { spec.name.ifBlank { fallbackName } },
                            englishTitle = spec.englishTitle.ifBlank { "Online Custom" },
                            description = spec.description.ifBlank { "来自在线 URL 导入（${spec.words.size} 词）" },
                            category = spec.category.ifBlank { "在线导入" },
                            sourceType = "ONLINE",
                            words = spec.words.filter { it.word.isNotBlank() }
                        )
                    }
                    trimmed.startsWith("[") -> parseQwertyOrGenericJson(trimmed)
                    else -> parsePlainTextLines(trimmed)
                }
                require(words.isNotEmpty()) { "未从该链接解析出有效词条" }
                ImportedWordbookResult(
                    name = fallbackName,
                    englishTitle = "Online Wordbook",
                    description = "来自在线 URL 获取，已本地保存 ${words.size} 词",
                    category = "在线导入",
                    sourceType = "ONLINE",
                    words = words
                )
            }
        }

    private fun fetchUrlText(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "MomeWord-Android/1.1")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("下载失败（HTTP ${resp.code}）")
            return resp.body?.string() ?: throw IOException("远程响应为空")
        }
    }

    private fun parseQwertyOrGenericJson(raw: String): List<ImportWordSpec> {
        val trimmed = raw.trim().removePrefix("\uFEFF")
        val arr = json.parseToJsonElement(trimmed).jsonArray
        val result = ArrayList<ImportWordSpec>(arr.size)
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val word = (obj["name"] ?: obj["word"] ?: obj["headword"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (word.isBlank()) continue

            val transList = (obj["trans"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
                ?.filter { it.isNotBlank() }.orEmpty()
            val rawMeaning = if (transList.isNotEmpty()) {
                transList.joinToString("；")
            } else {
                (obj["meaningZh"] ?: obj["meaning"] ?: obj["translation"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            }
            val (pos, cleanMeaning) = splitPosAndMeaning(rawMeaning)

            val usRaw = (obj["usphone"] ?: obj["phoneticUs"] ?: obj["phonetic"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val ukRaw = (obj["ukphone"] ?: obj["phoneticUk"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

            result += ImportWordSpec(
                word = word,
                phoneticUs = normalizePhonetic(usRaw),
                phoneticUk = normalizePhonetic(ukRaw),
                partOfSpeech = (obj["partOfSpeech"] ?: obj["pos"])?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { pos } ?: pos,
                meaningZh = cleanMeaning.ifBlank { "待补充释义（可点 AI 补全）" },
                exampleEn = obj["exampleEn"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                exampleZh = obj["exampleZh"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            )
        }
        return result
    }

    private fun parsePlainTextLines(text: String): List<ImportWordSpec> {
        return text.lines().mapNotNull { raw ->
            val line = raw.trim()
            if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
            val parts = when {
                line.contains('\t') -> line.split('\t', limit = 3)
                line.contains(" - ") -> line.split(" - ", limit = 2)
                line.contains(',') -> line.split(',', limit = 3)
                else -> listOf(line)
            }.map { it.trim() }
            val w = parts.firstOrNull().orEmpty()
            if (w.isBlank()) null else ImportWordSpec(
                word = w,
                meaningZh = parts.getOrNull(1).orEmpty().ifBlank { "待补充释义（可点 AI 补全）" },
                exampleEn = parts.getOrNull(2).orEmpty()
            )
        }
    }

    private fun normalizePhonetic(raw: String): String {
        val clean = raw.trim().removePrefix("[").removeSuffix("]").removePrefix("/").removeSuffix("/").trim()
        return if (clean.isBlank()) "" else "/$clean/"
    }

    private fun splitPosAndMeaning(raw: String): Pair<String, String> {
        val trimmed = raw.trim()
        val match = Regex("^([a-zA-Z]{1,5}\\.(?:/[a-zA-Z]{1,5}\\.)?)\\s*(.+)$").find(trimmed)
        return if (match != null) {
            match.groupValues[1] to match.groupValues[2].trim()
        } else {
            "" to trimmed
        }
    }
}
