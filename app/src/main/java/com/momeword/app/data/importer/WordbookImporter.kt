package com.momeword.app.data.importer

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import com.momeword.app.domain.model.SentencePair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

@Serializable
data class ImportPhraseSpec(
    val phrase: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList()
)

@Serializable
data class ImportIdiomSpec(
    val idiom: String,
    val meaningZh: String,
    val examples: List<SentencePair> = emptyList(),
    val origin: String? = null
)

@Serializable
data class ImportWordSpec(
    val word: String,
    val phoneticUk: String = "",
    val phoneticUs: String = "",
    val partOfSpeech: String = "",
    val meaningZh: String = "",
    val meaningEn: String = "",
    val exampleEn: String = "",
    val exampleZh: String = "",
    val extraExamples: List<SentencePair> = emptyList(),
    val rootSummary: String = "",
    val phrases: List<ImportPhraseSpec> = emptyList(),
    val idioms: List<ImportIdiomSpec> = emptyList()
)

@Serializable
data class ImportWordbookSpec(
    val name: String,
    val englishTitle: String = "Imported Wordbook",
    val description: String = "",
    val category: String = "自定义",
    val words: List<ImportWordSpec>
)

data class ImportedWordbookResult(
    val name: String,
    val englishTitle: String,
    val description: String,
    val category: String,
    val sourceType: String,
    val words: List<ImportWordSpec>
)

/**
 * Multi-format wordbook importer supporting JSON, CSV, TXT, and Anki .apkg packages
 * via Android Storage Access Framework (Android 9-17 scoped storage safe).
 */
class WordbookImporter(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun parseFromUri(uri: Uri): Result<ImportedWordbookResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "imported_wordbook.txt"
            val baseName = fileName.substringBeforeLast('.').ifBlank { "导入词书" }
            val ext = fileName.substringAfterLast('.', "").lowercase()

            when (ext) {
                "apkg" -> parseApkg(uri, baseName)
                "json" -> parseJson(uri, baseName)
                "csv" -> parseCsv(uri, baseName)
                else -> parseTxtOrAuto(uri, baseName)
            }
        }
    }

    private fun parseJson(uri: Uri, fallbackName: String): ImportedWordbookResult {
        val text = readAllText(uri)
        val trimmed = text.trim()
        return if (trimmed.startsWith("{")) {
            val book = json.decodeFromString<ImportWordbookSpec>(trimmed)
            require(book.words.isNotEmpty()) { "JSON 词书中没有有效单词条目" }
            ImportedWordbookResult(
                name = book.name.ifBlank { fallbackName },
                englishTitle = book.englishTitle.ifBlank { "Custom Lexicon" },
                description = book.description.ifBlank { "从 JSON 导入，共 ${book.words.size} 个词条" },
                category = book.category.ifBlank { "自定义" },
                sourceType = "JSON",
                words = book.words.filter { it.word.isNotBlank() }
            )
        } else {
            val list = json.decodeFromString<List<ImportWordSpec>>(trimmed)
            require(list.isNotEmpty()) { "JSON 列表中没有有效单词条目" }
            ImportedWordbookResult(
                name = fallbackName,
                englishTitle = "Imported JSON",
                description = "从 JSON 列表导入，共 ${list.size} 个词条",
                category = "自定义",
                sourceType = "JSON",
                words = list.filter { it.word.isNotBlank() }
            )
        }
    }

    private fun parseCsv(uri: Uri, fallbackName: String): ImportedWordbookResult {
        val lines = readAllText(uri).lines().filter { it.isNotBlank() }
        require(lines.isNotEmpty()) { "CSV 文件为空" }
        val rows = lines.map { parseCsvRow(it) }.filter { it.isNotEmpty() }
        val firstRowLower = rows.first().map { it.lowercase().trim() }
        val hasHeader = firstRowLower.any {
            it in setOf("word", "headword", "单词", "term", "meaning", "translation", "释义")
        }

        val wordCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("word", "headword", "单词", "term", "english") }.coerceAtLeast(0)
        } else 0
        val meaningCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("meaning", "meaningzh", "translation", "中文", "释义", "definition") }
                .let { if (it >= 0) it else 1 }
        } else 1
        val phoneticCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("phonetic", "phoneticus", "ipa", "音标") }
        } else -1
        val posCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("pos", "partofspeech", "词性") }
        } else -1
        val exampleEnCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("example", "exampleen", "sentence", "例句") }
        } else -1
        val exampleZhCol = if (hasHeader) {
            firstRowLower.indexOfFirst { it in setOf("examplezh", "translation_example", "例句翻译") }
        } else -1

        val dataRows = if (hasHeader) rows.drop(1) else rows
        val words = dataRows.mapNotNull { cols ->
            val w = cols.getOrNull(wordCol)?.trim().orEmpty()
            if (w.isBlank()) return@mapNotNull null
            ImportWordSpec(
                word = w,
                meaningZh = cols.getOrNull(meaningCol)?.trim().orEmpty().ifBlank { "待补充释义（可点 AI 补全）" },
                phoneticUs = if (phoneticCol >= 0) cols.getOrNull(phoneticCol)?.trim().orEmpty() else "",
                partOfSpeech = if (posCol >= 0) cols.getOrNull(posCol)?.trim().orEmpty() else "",
                exampleEn = if (exampleEnCol >= 0) cols.getOrNull(exampleEnCol)?.trim().orEmpty() else "",
                exampleZh = if (exampleZhCol >= 0) cols.getOrNull(exampleZhCol)?.trim().orEmpty() else ""
            )
        }
        require(words.isNotEmpty()) { "未能从 CSV 中解析出有效单词" }
        return ImportedWordbookResult(
            name = fallbackName,
            englishTitle = "Imported CSV",
            description = "从 CSV 表格导入，共 ${words.size} 个词条",
            category = "自定义",
            sourceType = "CSV",
            words = words
        )
    }

    private fun parseTxtOrAuto(uri: Uri, fallbackName: String): ImportedWordbookResult {
        val text = readAllText(uri)
        val trimmed = text.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return parseJson(uri, fallbackName)
        }
        val words = trimmed.lines().mapNotNull { rawLine ->
            val line = rawLine.trim()
            if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
            val parts = when {
                line.contains('\t') -> line.split('\t', limit = 4)
                line.contains(" - ") -> line.split(" - ", limit = 2)
                line.contains("：") -> line.split("：", limit = 2)
                line.contains(": ") -> line.split(": ", limit = 2)
                line.contains(',') -> line.split(',', limit = 3)
                else -> listOf(line)
            }.map { it.trim() }

            val word = parts.firstOrNull().orEmpty()
            if (word.isBlank()) return@mapNotNull null
            val meaning = parts.getOrNull(1).orEmpty().ifBlank { "待补充释义（可点 AI 补全）" }
            val example = parts.getOrNull(2).orEmpty()
            ImportWordSpec(
                word = word,
                meaningZh = meaning,
                exampleEn = example
            )
        }
        require(words.isNotEmpty()) { "未能从文本文件中解析出单词" }
        return ImportedWordbookResult(
            name = fallbackName,
            englishTitle = "Imported List",
            description = "从 TXT 文本导入，共 ${words.size} 个词条",
            category = "自定义",
            sourceType = "TXT",
            words = words
        )
    }

    /**
     * Parses standard Anki .apkg archive (ZIP containing collection.anki2 / collection.anki21 SQLite DB).
     */
    private fun parseApkg(uri: Uri, fallbackName: String): ImportedWordbookResult {
        val tempDir = File(context.cacheDir, "apkg_import_${System.currentTimeMillis()}").apply { mkdirs() }
        var dbFile: File? = null
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.lowercase()
                        if (name.endsWith("collection.anki21") || (name.endsWith("collection.anki2") && dbFile == null)) {
                            val out = File(tempDir, name.substringAfterLast('/'))
                            out.outputStream().use { zis.copyTo(it) }
                            dbFile = out
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: throw IllegalArgumentException("无法读取 .apkg 文件")

            val sqliteFile = dbFile ?: throw IllegalArgumentException("未在 .apkg 中找到 Anki 数据库（暂不支持 zstd 压缩的 anki21b 格式，请导出标准 .apkg）")
            val words = mutableListOf<ImportWordSpec>()
            val db = SQLiteDatabase.openDatabase(sqliteFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { database ->
                database.rawQuery("SELECT flds FROM notes LIMIT 5000", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val rawFlds = cursor.getString(0) ?: continue
                        val fields = rawFlds.split('\u001F').map { cleanHtml(it) }.filter { it.isNotBlank() }
                        if (fields.isEmpty()) continue
                        val headword = fields[0].take(80)
                        val meaning = fields.getOrNull(1)?.take(240).orEmpty().ifBlank { "Anki 卡片内容" }
                        val example = fields.getOrNull(2)?.take(280).orEmpty()
                        words += ImportWordSpec(
                            word = headword,
                            meaningZh = meaning,
                            exampleEn = example
                        )
                    }
                }
            }
            require(words.isNotEmpty()) { "Anki 牌组中未找到可解析词条" }
            return ImportedWordbookResult(
                name = fallbackName,
                englishTitle = "Anki Deck",
                description = "从 Anki .apkg 牌组导入，共 ${words.size} 张卡片",
                category = "Anki 导入",
                sourceType = "APKG",
                words = words
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun cleanHtml(raw: String): String {
        return raw
            .replace(Regex("\\[sound:[^]]+]"), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result += sb.toString()
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result += sb.toString()
        return result
    }

    private fun readAllText(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("无法打开所选文件")
        return stream.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                .removePrefix("\uFEFF")
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment
    }
}
