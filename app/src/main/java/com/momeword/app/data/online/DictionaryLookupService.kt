package com.momeword.app.data.online

import com.momeword.app.domain.model.DictionaryLookupResult
import com.momeword.app.domain.model.LookupSuggestionItem
import com.momeword.app.domain.model.SentencePair
import com.momeword.app.domain.model.WordFormItem
import com.momeword.app.domain.model.WordSenseItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FreePhraseData(
    val phrase: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList()
)

data class FreeIdiomData(
    val idiom: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList()
)

data class FreeRichWordData(
    val word: String,
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val partOfSpeech: String = "",
    val meaningZh: String = "",
    val meaningEn: String = "",
    val senses: List<WordSenseItem> = emptyList(),
    val wordForms: List<WordFormItem> = emptyList(),
    val examples: List<SentencePair> = emptyList(),
    val phrases: List<FreePhraseData> = emptyList(),
    val idioms: List<FreeIdiomData> = emptyList(),
    val rootSummary: String = ""
)

/**
 * Zero-API-Key rich bilingual dictionary engine:
 * 1. Real-time autocomplete suggestions while typing (Youdao Suggest, ~150-250ms).
 * 2. Full rich bilingual hydration (Youdao jsonapi + Free Dictionary API fallback):
 *    English definitions, exam-tagged 常考/生义 multi-senses, morphological word forms,
 *    collocation phrases with bilingual examples, sayings/idioms, and etymology hints.
 */
class DictionaryLookupService {

    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchOnlineSuggestions(prefix: String, limit: Int = 8): List<LookupSuggestionItem> =
        withContext(Dispatchers.IO) {
            val clean = prefix.trim()
            if (clean.isBlank()) return@withContext emptyList()
            runCatching {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val req = Request.Builder()
                    .url("https://dict.youdao.com/suggest?num=$limit&ver=3.0&doctype=json&cache=false&le=en&q=$encoded")
                    .header("User-Agent", "MomeWord-Android/1.3")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    val body = resp.body?.string().orEmpty()
                    val entries = json.parseToJsonElement(body).jsonObject["data"]
                        ?.jsonObject?.get("entries") as? JsonArray ?: return@runCatching emptyList()
                    entries.mapNotNull { el ->
                        val o = el as? JsonObject ?: return@mapNotNull null
                        val entry = o["entry"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val explain = o["explain"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        if (entry.isBlank()) null else LookupSuggestionItem(
                            word = entry,
                            meaningPreview = explain,
                            isLocal = false
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

    /**
     * Fetches full bilingual dictionary details with ZERO API Key required.
     * Uses Youdao jsonapi first (rich Chinese+English+ExamTags+Phrases+WordForms+Examples),
     * supplementing missing English definitions from Free Dictionary API when needed.
     */
    suspend fun fetchFreeRichDetails(word: String): FreeRichWordData? = withContext(Dispatchers.IO) {
        val clean = word.trim()
        if (clean.isBlank()) return@withContext null
        val encoded = URLEncoder.encode(clean, "UTF-8")

        val youdaoData = runCatching {
            val req = Request.Builder()
                .url("https://dict.youdao.com/jsonapi?q=$encoded")
                .header("User-Agent", "MomeWord-Android/1.3")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@runCatching null
                parseYoudaoJsonApi(clean, raw)
            }
        }.getOrNull()

        if (youdaoData != null && (youdaoData.meaningEn.isNotBlank() || youdaoData.examples.isNotEmpty() || youdaoData.phrases.isNotEmpty())) {
            // If Youdao didn't include an English definition, supplement cleanly from Free Dictionary API
            if (youdaoData.meaningEn.isBlank()) {
                val enSupplement = fetchFreeDictionary(encoded)
                if (enSupplement != null && enSupplement.meaningEn.isNotBlank()) {
                    return@withContext youdaoData.copy(
                        meaningEn = enSupplement.meaningEn,
                        phoneticUk = youdaoData.phoneticUk.ifBlank { enSupplement.phoneticUk },
                        phoneticUs = youdaoData.phoneticUs.ifBlank { enSupplement.phoneticUs }
                    )
                }
            }
            return@withContext youdaoData
        }

        // Fallback to Free Dictionary API + Youdao Suggest
        val enData = fetchFreeDictionary(encoded)
        val zhHint = fetchYoudaoSuggest(encoded, clean).orEmpty()
        if (enData == null && zhHint.isBlank()) return@withContext null

        val fallbackSenses = buildList {
            val zhParts = splitChineseSenses(zhHint)
            val enDefs = enData?.senses.orEmpty()
            if (zhParts.isNotEmpty()) {
                zhParts.forEachIndexed { idx, (pos, meaning) ->
                    add(
                        WordSenseItem(
                            partOfSpeech = pos.ifBlank { enDefs.getOrNull(idx)?.partOfSpeech.orEmpty() },
                            meaningZh = meaning,
                            meaningEn = enDefs.getOrNull(idx)?.meaningEn.orEmpty(),
                            tag = if (idx == 0) "COMMON" else if (idx >= 2) "RARE" else "NORMAL"
                        )
                    )
                }
            } else {
                addAll(enDefs)
            }
        }

        FreeRichWordData(
            word = enData?.word?.ifBlank { clean } ?: clean,
            phoneticUk = enData?.phoneticUk.orEmpty(),
            phoneticUs = enData?.phoneticUs.orEmpty(),
            partOfSpeech = fallbackSenses.firstOrNull()?.partOfSpeech ?: enData?.partOfSpeech.orEmpty(),
            meaningZh = zhHint,
            meaningEn = enData?.meaningEn.orEmpty(),
            senses = fallbackSenses,
            examples = enData?.examples.orEmpty()
        )
    }

    suspend fun lookupOnline(query: String): Result<DictionaryLookupResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = query.trim()
            require(clean.isNotBlank()) { "请输入要查询的英文单词" }
            val rich = fetchFreeRichDetails(clean)
                ?: throw IllegalStateException("未查到「$clean」的在线释义，可检查拼写或使用 AI 深度查询")
            DictionaryLookupResult(
                word = rich.word.ifBlank { clean },
                phoneticUk = rich.phoneticUk,
                phoneticUs = rich.phoneticUs,
                partOfSpeech = rich.partOfSpeech,
                meaningZh = rich.meaningZh.ifBlank { rich.meaningEn },
                meaningEn = rich.meaningEn,
                senses = rich.senses,
                wordForms = rich.wordForms,
                examples = rich.examples,
                rootSummary = rich.rootSummary,
                sourceLabel = "免费双语词典（免 API Key）"
            )
        }
    }

    internal fun parseYoudaoJsonApi(queryWord: String, raw: String): FreeRichWordData? {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null

        // 1. Phonetics & base Chinese gloss from `ec`
        val ecWord = (root["ec"] as? JsonObject)?.get("word")?.let { it as? JsonArray }?.firstOrNull() as? JsonObject
        val usPhone = formatIpa(ecWord?.get("usphone")?.jsonPrimitive?.contentOrNull.orEmpty())
        val ukPhone = formatIpa(ecWord?.get("ukphone")?.jsonPrimitive?.contentOrNull.orEmpty())
        val ecLines = (ecWord?.get("trs") as? JsonArray)?.mapNotNull { trWrap ->
            val inner = ((trWrap as? JsonObject)?.get("tr") as? JsonArray)?.firstOrNull() as? JsonObject
            val arr = (inner?.get("l") as? JsonObject)?.get("i") as? JsonArray
            arr?.firstOrNull()?.jsonPrimitive?.contentOrNull?.trim()
        }.orEmpty()
        val baseZh = ecLines.joinToString("；")

        // 2. English definitions from `ee` and `collins`
        val eeDefs = mutableListOf<Pair<String, String>>()
        val eeTrs = ((root["ee"] as? JsonObject)?.get("word") as? JsonObject)?.get("trs") as? JsonArray
        eeTrs?.forEach { posBlock ->
            val pb = posBlock as? JsonObject ?: return@forEach
            val pos = pb["pos"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val trArr = pb["tr"] as? JsonArray ?: return@forEach
            trArr.take(2).forEach { tEl ->
                val def = ((tEl as? JsonObject)?.get("l") as? JsonObject)?.get("i")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (def.isNotBlank()) eeDefs += (pos to def)
            }
        }

        val collinsDefs = mutableListOf<String>()
        val collinsExamples = mutableListOf<SentencePair>()
        val collinsEntries = (((root["collins"] as? JsonObject)?.get("collins_entries") as? JsonArray)
            ?.firstOrNull() as? JsonObject)?.get("entries")?.let { it as? JsonObject }?.get("entry") as? JsonArray
        collinsEntries?.take(4)?.forEach { entryEl ->
            val tranEntry = ((entryEl as? JsonObject)?.get("tran_entry") as? JsonArray)?.firstOrNull() as? JsonObject ?: return@forEach
            val tranRaw = stripHtml(tranEntry["tran"]?.jsonPrimitive?.contentOrNull.orEmpty())
            // Collins `tran` typically has English sentence followed by Chinese gloss; extract English portion
            val enPart = tranRaw.substringBeforeLast('.').let { if (it.length > 15 && it.any { c -> c in 'a'..'z' }) "$it." else "" }
            if (enPart.isNotBlank()) collinsDefs += enPart
            val sents = (tranEntry["exam_sents"] as? JsonObject)?.get("sent") as? JsonArray
            sents?.firstOrNull()?.let { sEl ->
                val sObj = sEl as? JsonObject ?: return@let
                val en = stripHtml(sObj["eng_sent"]?.jsonPrimitive?.contentOrNull.orEmpty())
                val zh = stripHtml(sObj["chn_sent"]?.jsonPrimitive?.contentOrNull.orEmpty())
                if (en.isNotBlank()) collinsExamples += SentencePair(en, zh)
            }
        }

        val primaryMeaningEn = eeDefs.firstOrNull()?.second ?: collinsDefs.firstOrNull().orEmpty()

        // 3. Multi-sense list with REAL exam tags (常考 vs 生义) from `expand_ec`!
        val senses = mutableListOf<WordSenseItem>()
        val expandExamples = mutableListOf<SentencePair>()
        val expandWords = (root["expand_ec"] as? JsonObject)?.get("word") as? JsonArray
        expandWords?.forEach { ewEl ->
            val ew = ewEl as? JsonObject ?: return@forEach
            val blockPos = ew["pos"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val transList = ew["transList"] as? JsonArray ?: return@forEach
            transList.forEachIndexed { idx, tEl ->
                if (senses.size >= 6) return@forEachIndexed
                val tObj = tEl as? JsonObject ?: return@forEachIndexed
                val transZh = tObj["trans"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (transZh.isBlank()) return@forEachIndexed
                val content = tObj["content"] as? JsonObject
                val detailPos = content?.get("detailPos")?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { blockPos }
                val examTypes = content?.get("examType") as? JsonArray
                val hasExamTag = examTypes != null && examTypes.isNotEmpty()
                val tag = when {
                    hasExamTag -> "COMMON"
                    idx >= 2 || transZh.contains("<古>") || transZh.contains("<罕>") -> "RARE"
                    senses.isEmpty() -> "COMMON"
                    else -> "NORMAL"
                }
                val matchedEn = eeDefs.getOrNull(senses.size)?.second
                    ?: collinsDefs.getOrNull(senses.size).orEmpty()
                senses += WordSenseItem(
                    partOfSpeech = normalizeDetailPos(detailPos),
                    meaningZh = transZh,
                    meaningEn = matchedEn,
                    tag = tag
                )
                val sents = content?.get("sents") as? JsonArray
                sents?.firstOrNull()?.let { sEl ->
                    val sObj = sEl as? JsonObject ?: return@let
                    val en = stripHtml(sObj["sentOrig"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    val zh = stripHtml(sObj["sentTrans"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    if (en.isNotBlank() && expandExamples.size < 3) {
                        expandExamples += SentencePair(en, zh)
                    }
                }
            }
        }
        // Fallback multi-senses from `ec` + `ee` if `expand_ec` absent
        if (senses.isEmpty() && baseZh.isNotBlank()) {
            splitChineseSenses(baseZh).take(5).forEachIndexed { idx, (pos, zh) ->
                senses += WordSenseItem(
                    partOfSpeech = pos,
                    meaningZh = zh,
                    meaningEn = eeDefs.getOrNull(idx)?.second ?: collinsDefs.getOrNull(idx).orEmpty(),
                    tag = if (idx == 0) "COMMON" else if (idx >= 2) "RARE" else "NORMAL"
                )
            }
        }

        // 4. Bilingual Example Sentences (`blng_sents_part` + `expand_ec` + `collins`)
        val blngExamples = mutableListOf<SentencePair>()
        val blngPairs = (root["blng_sents_part"] as? JsonObject)?.get("sentence-pair") as? JsonArray
        blngPairs?.take(4)?.forEach { pEl ->
            val pObj = pEl as? JsonObject ?: return@forEach
            val en = stripHtml(pObj["sentence"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val zh = stripHtml(pObj["sentence-translation"]?.jsonPrimitive?.contentOrNull.orEmpty())
            if (en.isNotBlank()) blngExamples += SentencePair(en, zh)
        }
        val mergedExamples = (expandExamples + blngExamples + collinsExamples)
            .distinctBy { it.en.lowercase() }
            .take(4)

        // 5. Morphological Word Forms (`individual.derivative` + `rel_word.rels`)
        val wordForms = mutableListOf<WordFormItem>()
        val indiv = root["individual"] as? JsonObject
        val derivatives = indiv?.get("derivative") as? JsonArray
        derivatives?.forEach { dEl ->
            val dObj = dEl as? JsonObject ?: return@forEach
            val pos = dObj["pos"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val transArr = dObj["trans"] as? JsonArray ?: return@forEach
            transArr.forEach { tEl ->
                val tObj = tEl as? JsonObject ?: return@forEach
                val w = tObj["word"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val tran = tObj["tran"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (w.isNotBlank() && !w.equals(queryWord, ignoreCase = true)) {
                    wordForms += WordFormItem(pos, w, tran)
                }
            }
        }
        val rels = (root["rel_word"] as? JsonObject)?.get("rels") as? JsonArray
        rels?.forEach { rEl ->
            val relObj = (rEl as? JsonObject)?.get("rel") as? JsonObject ?: return@forEach
            val pos = relObj["pos"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val wordsArr = relObj["words"] as? JsonArray ?: return@forEach
            wordsArr.take(2).forEach { wEl ->
                val wObj = wEl as? JsonObject ?: return@forEach
                val w = wObj["word"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val tran = wObj["tran"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (w.isNotBlank() && !w.equals(queryWord, ignoreCase = true)) {
                    wordForms += WordFormItem(pos, w, tran)
                }
            }
        }
        val distinctForms = wordForms.distinctBy { it.word.lowercase() }.take(6)

        // 6. Collocation Phrases (`individual.idiomatic` + `phrs.phrs`)
        val phrases = mutableListOf<FreePhraseData>()
        val idiomaticArr = indiv?.get("idiomatic") as? JsonArray
        idiomaticArr?.take(5)?.forEach { iEl ->
            val iObj = iEl as? JsonObject ?: return@forEach
            val colloc = iObj["colloc"] as? JsonObject ?: return@forEach
            val en = colloc["en"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val zh = colloc["zh"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (en.isBlank()) return@forEach
            val exList = (iObj["sents"] as? JsonArray)?.mapNotNull { sEl ->
                val sObj = sEl as? JsonObject ?: return@mapNotNull null
                val sEn = stripHtml(sObj["en"]?.jsonPrimitive?.contentOrNull.orEmpty())
                val sZh = stripHtml(sObj["zh"]?.jsonPrimitive?.contentOrNull.orEmpty())
                if (sEn.isBlank()) null else SentencePair(sEn, sZh)
            }.orEmpty()
            phrases += FreePhraseData(phrase = en, meaningZh = zh, examples = exList)
        }
        val phrsArr = (root["phrs"] as? JsonObject)?.get("phrs") as? JsonArray
        phrsArr?.take(5)?.forEach { pEl ->
            val phrObj = (pEl as? JsonObject)?.get("phr") as? JsonObject ?: return@forEach
            val hw = ((phrObj["headword"] as? JsonObject)?.get("l") as? JsonObject)
                ?.get("i")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val tr = (((phrObj["trs"] as? JsonArray)?.firstOrNull() as? JsonObject)?.get("tr") as? JsonObject)
                ?.get("l")?.let { it as? JsonObject }?.get("i")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (hw.isNotBlank()) {
                phrases += FreePhraseData(phrase = hw, meaningZh = tr)
            }
        }
        val distinctPhrases = phrases.distinctBy { it.phrase.lowercase() }.take(5)

        // 7. Idioms / Sayings (`individual.sayings`)
        val idioms = mutableListOf<FreeIdiomData>()
        val sayingsArr = indiv?.get("sayings") as? JsonArray
        sayingsArr?.take(2)?.forEach { sEl ->
            val sObj = sEl as? JsonObject ?: return@forEach
            val en = stripHtml(sObj["en"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val zh = stripHtml(sObj["zh"]?.jsonPrimitive?.contentOrNull.orEmpty())
            if (en.isNotBlank() && zh.isNotBlank()) {
                idioms += FreeIdiomData(idiom = en, meaningZh = zh)
            }
        }

        // 8. Free concise root/mnemonic hint (`individual.mnemonic.method` or concise `etym`)
        val mnemonicHint = (indiv?.get("mnemonic") as? JsonObject)?.get("method")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val etymHint = (((root["etym"] as? JsonObject)?.get("etyms") as? JsonObject)?.get("zh") as? JsonArray)
            ?.firstOrNull()?.let { it as? JsonObject }?.get("value")?.jsonPrimitive?.contentOrNull?.trim()
            ?.lines()?.firstOrNull { it.length > 8 }?.take(110).orEmpty()

        val hasAny = baseZh.isNotBlank() || primaryMeaningEn.isNotBlank() || mergedExamples.isNotEmpty() || distinctPhrases.isNotEmpty()
        if (!hasAny) return null

        return FreeRichWordData(
            word = queryWord,
            phoneticUk = ukPhone,
            phoneticUs = usPhone,
            partOfSpeech = senses.firstOrNull()?.partOfSpeech.orEmpty(),
            meaningZh = baseZh,
            meaningEn = primaryMeaningEn,
            senses = senses,
            wordForms = distinctForms,
            examples = mergedExamples,
            phrases = distinctPhrases,
            idioms = idioms,
            rootSummary = mnemonicHint.ifBlank { etymHint }
        )
    }

    private fun fetchYoudaoSuggest(encoded: String, rawQuery: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url("https://dict.youdao.com/suggest?num=5&ver=3.0&doctype=json&cache=false&le=en&q=$encoded")
                .header("User-Agent", "MomeWord-Android/1.3")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                val entries = json.parseToJsonElement(body).jsonObject["data"]
                    ?.jsonObject?.get("entries") as? JsonArray ?: return@runCatching null
                val exact = entries.firstOrNull { el ->
                    (el as? JsonObject)?.get("entry")?.jsonPrimitive?.contentOrNull
                        ?.equals(rawQuery, ignoreCase = true) == true
                } ?: entries.firstOrNull()
                (exact as? JsonObject)?.get("explain")?.jsonPrimitive?.contentOrNull?.trim()
            }
        }.getOrNull()
    }

    private data class EnDictData(
        val word: String,
        val phoneticUk: String,
        val phoneticUs: String,
        val partOfSpeech: String,
        val meaningEn: String,
        val senses: List<WordSenseItem>,
        val examples: List<SentencePair>
    )

    private fun fetchFreeDictionary(encoded: String): EnDictData? {
        return runCatching {
            val req = Request.Builder()
                .url("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
                .header("User-Agent", "MomeWord-Android/1.3")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                val firstEntry = json.parseToJsonElement(body).jsonArray.firstOrNull()?.jsonObject
                    ?: return@runCatching null
                val word = firstEntry["word"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val defaultPhonetic = firstEntry["phonetic"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val phoneticsArr = firstEntry["phonetics"] as? JsonArray
                var uk = ""
                var us = ""
                phoneticsArr?.forEach { pEl ->
                    val pObj = pEl as? JsonObject ?: return@forEach
                    val text = pObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val audio = pObj["audio"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (text.isNotBlank()) {
                        if (audio.contains("-uk", ignoreCase = true) && uk.isBlank()) uk = text
                        else if (audio.contains("-us", ignoreCase = true) && us.isBlank()) us = text
                        else if (us.isBlank()) us = text
                    }
                }
                if (us.isBlank()) us = defaultPhonetic
                if (uk.isBlank()) uk = us

                val senses = mutableListOf<WordSenseItem>()
                val examples = mutableListOf<SentencePair>()
                val meaningsArr = firstEntry["meanings"] as? JsonArray
                meaningsArr?.forEach { mEl ->
                    val mObj = mEl as? JsonObject ?: return@forEach
                    val pos = abbreviatePos(mObj["partOfSpeech"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    val defs = mObj["definitions"] as? JsonArray ?: return@forEach
                    defs.take(3).forEachIndexed { idx, dEl ->
                        val dObj = dEl as? JsonObject ?: return@forEach
                        val defText = dObj["definition"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                        val exText = dObj["example"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                        if (defText.isNotBlank() && senses.size < 5) {
                            senses += WordSenseItem(
                                partOfSpeech = pos,
                                meaningZh = "",
                                meaningEn = defText,
                                tag = if (senses.isEmpty()) "COMMON" else if (idx >= 2) "RARE" else "NORMAL"
                            )
                        }
                        if (exText.isNotBlank() && examples.size < 3) {
                            examples += SentencePair(en = exText, zh = "")
                        }
                    }
                }
                EnDictData(
                    word = word,
                    phoneticUk = uk,
                    phoneticUs = us,
                    partOfSpeech = senses.firstOrNull()?.partOfSpeech.orEmpty(),
                    meaningEn = senses.firstOrNull()?.meaningEn.orEmpty(),
                    senses = senses,
                    examples = examples
                )
            }
        }.getOrNull()
    }

    private fun formatIpa(raw: String): String {
        val clean = raw.trim().removePrefix("/").removeSuffix("/").removePrefix("[").removeSuffix("]").trim()
        return if (clean.isBlank()) "" else "/$clean/"
    }

    private fun normalizeDetailPos(raw: String): String = when (raw.lowercase()) {
        "cn.", "un." -> "n."
        "vt.", "vi." -> "v."
        else -> raw
    }

    private fun stripHtml(raw: String): String {
        return raw.replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim()
    }

    private fun abbreviatePos(raw: String): String = when (raw.lowercase()) {
        "noun" -> "n."
        "verb" -> "v."
        "adjective" -> "adj."
        "adverb" -> "adv."
        "preposition" -> "prep."
        "conjunction" -> "conj."
        "pronoun" -> "pron."
        else -> raw
    }

    private fun splitChineseSenses(raw: String): List<Pair<String, String>> {
        if (raw.isBlank()) return emptyList()
        val regex = Regex("(?:^|\\s)([a-zA-Z]{1,5}\\.)\\s*([^a-zA-Z]+?)(?=\\s+[a-zA-Z]{1,5}\\.|$)")
        val matches = regex.findAll(raw).toList()
        if (matches.isNotEmpty()) {
            return matches.map { m ->
                m.groupValues[1].trim() to m.groupValues[2].trim().trimEnd('；', ';', ' ')
            }.filter { it.second.isNotBlank() }
        }
        return raw.split('；', ';').map { it.trim() }.filter { it.isNotBlank() }.map { "" to it }
    }
}
