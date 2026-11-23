package com.momeword.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.ui.theme.MomeTheme
import com.momeword.app.ui.theme.TabularMonoFamily

// ---- Pure Kotlin Markdown AST & Deterministic Parser (unit-testable without Android runtime) ----

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val indentLevel: Int, val text: String) : MarkdownBlock
    data class OrderedItem(val indentLevel: Int, val marker: String, val text: String) : MarkdownBlock
    data class BlockQuote(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

internal sealed interface MarkdownInlineNode {
    data class Plain(val text: String) : MarkdownInlineNode
    data class Bold(val children: List<MarkdownInlineNode>) : MarkdownInlineNode
    data class Italic(val children: List<MarkdownInlineNode>) : MarkdownInlineNode
    data class BoldItalic(val children: List<MarkdownInlineNode>) : MarkdownInlineNode
    data class Strike(val children: List<MarkdownInlineNode>) : MarkdownInlineNode
    data class Code(val code: String) : MarkdownInlineNode
    data class Link(val label: List<MarkdownInlineNode>, val url: String) : MarkdownInlineNode
}

private val HTML_BR_REGEX = Regex("(?i)<br\\s*/?>")
private val DIVIDER_REGEX = Regex("^\\s*([-*_—])(?:\\s*\\1){2,}\\s*$")
private val HEADING_REGEX = Regex("^\\s*(#{1,6})\\s+(.+?)\\s*#*$")
private val COMPACT_HEADING_REGEX = Regex("^\\s*(#{2,6})([^#\\s].*?)\\s*#*$")
private val BULLET_REGEX = Regex("^(\\s*)([-*+•▪◦])\\s+(.+)$")
private val ORDERED_REGEX = Regex("^(\\s*)(\\d+[.)、])\\s+(.+)$")
private val QUOTE_REGEX = Regex("^\\s*>\\s?(.*)$")
private val TABLE_SEP_REGEX = Regex("^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)+\\|?\\s*$")
private val SINGLE_COL_TABLE_SEP_REGEX = Regex("^\\s*\\|\\s*:?-{2,}:?\\s*\\|\\s*$")

private fun isFenceStart(line: String): Pair<Char, Int>? {
    val t = line.trimStart()
    if (t.startsWith("```")) {
        val count = t.takeWhile { it == '`' }.length
        return '`' to count
    }
    if (t.startsWith("~~~")) {
        val count = t.takeWhile { it == '~' }.length
        return '~' to count
    }
    return null
}

private fun isTableSeparator(line: String): Boolean =
    TABLE_SEP_REGEX.matches(line) || SINGLE_COL_TABLE_SEP_REGEX.matches(line)

private fun splitTableRow(line: String): List<String> {
    var trimmed = line.trim()
    if (trimmed.startsWith("|")) trimmed = trimmed.substring(1)
    if (trimmed.endsWith("|") && !trimmed.endsWith("\\|")) {
        trimmed = trimmed.substring(0, trimmed.length - 1)
    }
    val cells = mutableListOf<String>()
    val cur = StringBuilder()
    var i = 0
    while (i < trimmed.length) {
        if (trimmed[i] == '\\' && i + 1 < trimmed.length && trimmed[i + 1] == '|') {
            cur.append('|')
            i += 2
        } else if (trimmed[i] == '|') {
            cells += cur.toString().trim()
            cur.clear()
            i++
        } else {
            cur.append(trimmed[i])
            i++
        }
    }
    cells += cur.toString().trim()
    return cells
}

private fun matchHeading(line: String): Pair<Int, String>? {
    val m1 = HEADING_REGEX.matchEntire(line)
    if (m1 != null) return m1.groupValues[1].length to m1.groupValues[2].trim()
    val m2 = COMPACT_HEADING_REGEX.matchEntire(line)
    if (m2 != null) return m2.groupValues[1].length to m2.groupValues[2].trim()
    return null
}

private fun startsSpecialBlock(lines: List<String>, idx: Int): Boolean {
    val line = lines[idx]
    if (line.isBlank()) return true
    if (isFenceStart(line) != null) return true
    if (DIVIDER_REGEX.matches(line)) return true
    if (matchHeading(line) != null) return true
    if (QUOTE_REGEX.matches(line)) return true
    if (BULLET_REGEX.matches(line)) return true
    if (ORDERED_REGEX.matches(line)) return true
    if (line.contains('|') && idx + 1 < lines.size && isTableSeparator(lines[idx + 1])) return true
    return false
}

internal fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val normalized = raw
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace(HTML_BR_REGEX, "\n")
    val lines = normalized.split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        if (line.isBlank()) {
            i++
            continue
        }

        // 1. Fenced code block
        val fence = isFenceStart(line)
        if (fence != null) {
            val (ch, count) = fence
            val lang = line.trimStart().drop(count).trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size) {
                val closeTrim = lines[i].trim()
                if (closeTrim.length >= count && closeTrim.all { it == ch }) {
                    i++
                    break
                }
                codeLines += lines[i]
                i++
            }
            blocks += MarkdownBlock.CodeBlock(language = lang, code = codeLines.joinToString("\n"))
            continue
        }

        // 2. Horizontal rule (must come before bullet check so `***` / `---` aren't treated as bullets)
        if (DIVIDER_REGEX.matches(line)) {
            blocks += MarkdownBlock.Divider
            i++
            continue
        }

        // 3. Heading
        val heading = matchHeading(line)
        if (heading != null) {
            blocks += MarkdownBlock.Heading(level = heading.first, text = heading.second)
            i++
            continue
        }

        // 4. Table
        if (line.contains('|') && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
            val headers = splitTableRow(line)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i]
                if (rowLine.isBlank() || !rowLine.contains('|') || isFenceStart(rowLine) != null || matchHeading(rowLine) != null) {
                    break
                }
                val rawCells = splitTableRow(rowLine)
                val normalizedRow = List(headers.size) { col -> rawCells.getOrElse(col) { "" } }
                rows += normalizedRow
                i++
            }
            blocks += MarkdownBlock.Table(headers = headers, rows = rows)
            continue
        }

        // 5. Blockquote
        if (QUOTE_REGEX.matches(line)) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size) {
                val qm = QUOTE_REGEX.matchEntire(lines[i]) ?: break
                var content = qm.groupValues[1]
                while (content.trimStart().startsWith(">")) {
                    content = content.trimStart().removePrefix(">").trimStart()
                }
                quoteLines += content
                i++
            }
            blocks += MarkdownBlock.BlockQuote(quoteLines.joinToString("\n").trim())
            continue
        }

        // 6. Unordered bullet list
        val bulletMatch = BULLET_REGEX.matchEntire(line)
        if (bulletMatch != null) {
            val indent = (bulletMatch.groupValues[1].length / 2).coerceIn(0, 3)
            val content = bulletMatch.groupValues[3].trim()
            blocks += MarkdownBlock.BulletItem(indentLevel = indent, text = content)
            i++
            continue
        }

        // 7. Ordered list
        val orderedMatch = ORDERED_REGEX.matchEntire(line)
        if (orderedMatch != null) {
            val indent = (orderedMatch.groupValues[1].length / 2).coerceIn(0, 3)
            val marker = orderedMatch.groupValues[2].trim()
            val content = orderedMatch.groupValues[3].trim()
            blocks += MarkdownBlock.OrderedItem(indentLevel = indent, marker = marker, text = content)
            i++
            continue
        }

        // 8. Paragraph (preserve intentional single line breaks for bilingual output)
        val paraLines = mutableListOf<String>()
        while (i < lines.size && !startsSpecialBlock(lines, i)) {
            paraLines += lines[i].trimEnd()
            i++
        }
        if (paraLines.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paraLines.joinToString("\n"))
        } else {
            // Defensive progress guarantee
            i++
        }
    }

    return blocks
}

private const val ESCAPABLE_CHARS = "\\*_/#`[]-~>|()"

private fun isAsciiWordChar(c: Char?): Boolean =
    c != null && (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9')

private fun countStandaloneSingleStars(segment: String): Int {
    var count = 0
    var k = 0
    var inBacktick = false
    while (k < segment.length) {
        val ch = segment[k]
        if (ch == '\\' && k + 1 < segment.length) {
            k += 2
            continue
        }
        if (ch == '`') {
            inBacktick = !inBacktick
            k++
            continue
        }
        if (!inBacktick && ch == '*') {
            val prevStar = k > 0 && segment[k - 1] == '*'
            val nextStar = k + 1 < segment.length && segment[k + 1] == '*'
            if (!prevStar && !nextStar) count++
        }
        k++
    }
    return count
}

private fun findClosingMarker(
    text: String,
    fromIndex: Int,
    marker: String,
    allowNewline: Boolean = true,
    requireNonWordAfter: Boolean = false
): Int {
    val n = text.length
    val mLen = marker.length
    var j = fromIndex
    var inBacktick = false
    while (j <= n - mLen) {
        val ch = text[j]
        if (!allowNewline && ch == '\n') return -1
        if (ch == '\\' && j + 1 < n) {
            j += 2
            continue
        }
        if (ch == '`') {
            inBacktick = !inBacktick
            j++
            continue
        }
        if (!inBacktick && text.startsWith(marker, j)) {
            // Special case: `**a *b***` -> inner italic closes on first `*`, outer bold closes on `**` at j+1
            if (marker == "**" && j + 2 < n && text[j + 2] == '*') {
                val inside = text.substring(fromIndex, j)
                if (countStandaloneSingleStars(inside) % 2 == 1) {
                    return j + 1
                }
            }
            val afterChar = text.getOrNull(j + mLen)
            if (requireNonWordAfter && isAsciiWordChar(afterChar)) {
                j++
                continue
            }
            if (j > fromIndex) {
                return j
            }
        }
        j++
    }
    return -1
}

private fun findClosingSingleMarker(text: String, fromIndex: Int, markerChar: Char): Int {
    val n = text.length
    var j = fromIndex
    var inBacktick = false
    while (j < n) {
        val ch = text[j]
        if (ch == '\n') return -1
        if (ch == '\\' && j + 1 < n) {
            j += 2
            continue
        }
        if (ch == '`') {
            inBacktick = !inBacktick
            j++
            continue
        }
        if (!inBacktick && ch == markerChar) {
            // Skip double marker (e.g., `**` inside `*...*` won't close prematurely unless run is odd)
            val nextSame = j + 1 < n && text[j + 1] == markerChar
            if (nextSame) {
                j += 2
                continue
            }
            val prevChar = text.getOrNull(j - 1)
            val nextChar = text.getOrNull(j + 1)
            val validBoundary = prevChar != null && !prevChar.isWhitespace() &&
                (markerChar != '_' || !isAsciiWordChar(nextChar))
            if (validBoundary && j > fromIndex) {
                return j
            }
        }
        j++
    }
    return -1
}

internal fun parseInlineMarkdown(raw: String, depth: Int = 0): List<MarkdownInlineNode> {
    if (raw.isEmpty()) return emptyList()
    if (depth > 6) return listOf(MarkdownInlineNode.Plain(raw))

    // Normalize accidental full-width bold asterisks (e.g. `＊＊重点＊＊`) emitted by CJK LLMs
    val text = raw
        .replace("＊＊＊", "***")
        .replace("＊＊", "**")
    val n = text.length
    val nodes = mutableListOf<MarkdownInlineNode>()
    val plainBuf = StringBuilder()

    fun flushPlain() {
        if (plainBuf.isNotEmpty()) {
            nodes += MarkdownInlineNode.Plain(plainBuf.toString())
            plainBuf.clear()
        }
    }

    var i = 0
    while (i < n) {
        val ch = text[i]

        // 1. Backslash escapes (\*, \/, \_, \#, \`, \\, etc.)
        if (ch == '\\' && i + 1 < n && text[i + 1] in ESCAPABLE_CHARS) {
            plainBuf.append(text[i + 1])
            i += 2
            continue
        }

        // 2. Inline code (``code`` or `code`)
        if (ch == '`') {
            val isDouble = text.startsWith("``", i)
            val delim = if (isDouble) "``" else "`"
            val close = text.indexOf(delim, i + delim.length)
            if (close > i + delim.length && !text.substring(i + delim.length, close).contains("\n\n")) {
                flushPlain()
                val inner = text.substring(i + delim.length, close).let { if (isDouble) it.trim() else it }
                nodes += MarkdownInlineNode.Code(inner)
                i = close + delim.length
                continue
            }
        }

        // 3. Image ![alt](url) -> clean alt text
        if (ch == '!' && i + 1 < n && text[i + 1] == '[') {
            val closeBracket = text.indexOf(']', i + 2)
            if (closeBracket > i + 1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 1 && !text.substring(i + 2, closeParen).contains('\n')) {
                    val alt = text.substring(i + 2, closeBracket).trim()
                    if (alt.isNotEmpty()) plainBuf.append(alt)
                    i = closeParen + 1
                    continue
                }
            }
        }

        // 4. Link [label](url)
        if (ch == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 1 && !text.substring(i + 1, closeParen).contains('\n')) {
                    flushPlain()
                    val label = text.substring(i + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen).trim()
                    nodes += MarkdownInlineNode.Link(parseInlineMarkdown(label, depth + 1), url)
                    i = closeParen + 1
                    continue
                }
            }
        }

        // 5. Bold + Italic (***text*** or ___text___)
        if (text.startsWith("***", i)) {
            val close = findClosingMarker(text, i + 3, "***")
            if (close > i + 3) {
                flushPlain()
                nodes += MarkdownInlineNode.BoldItalic(parseInlineMarkdown(text.substring(i + 3, close), depth + 1))
                i = close + 3
                continue
            }
        }
        if (text.startsWith("___", i) && !isAsciiWordChar(text.getOrNull(i - 1))) {
            val close = findClosingMarker(text, i + 3, "___", requireNonWordAfter = true)
            if (close > i + 3) {
                flushPlain()
                nodes += MarkdownInlineNode.BoldItalic(parseInlineMarkdown(text.substring(i + 3, close), depth + 1))
                i = close + 3
                continue
            }
        }

        // 6. Bold (**text** or __text__)
        if (text.startsWith("**", i)) {
            val close = findClosingMarker(text, i + 2, "**")
            if (close > i + 2) {
                flushPlain()
                nodes += MarkdownInlineNode.Bold(parseInlineMarkdown(text.substring(i + 2, close), depth + 1))
                i = close + 2
                continue
            } else {
                // Dangling/unclosed `**` (e.g. truncated LLM reply) — style cleanly to end of line instead of leaking `**`
                val eol = text.indexOf('\n', i + 2).let { if (it < 0) n else it }
                if (eol > i + 2) {
                    val rest = text.substring(i + 2, eol)
                    if (rest.isNotBlank()) {
                        flushPlain()
                        nodes += MarkdownInlineNode.Bold(parseInlineMarkdown(rest, depth + 1))
                    }
                    i = eol
                    continue
                } else {
                    i += 2
                    continue
                }
            }
        }
        if (text.startsWith("__", i) && !isAsciiWordChar(text.getOrNull(i - 1))) {
            val close = findClosingMarker(text, i + 2, "__", requireNonWordAfter = true)
            if (close > i + 2) {
                flushPlain()
                nodes += MarkdownInlineNode.Bold(parseInlineMarkdown(text.substring(i + 2, close), depth + 1))
                i = close + 2
                continue
            }
        }

        // 7. Strikethrough (~~text~~)
        if (text.startsWith("~~", i)) {
            val close = findClosingMarker(text, i + 2, "~~")
            if (close > i + 2) {
                flushPlain()
                nodes += MarkdownInlineNode.Strike(parseInlineMarkdown(text.substring(i + 2, close), depth + 1))
                i = close + 2
                continue
            }
        }

        // 8. Italic (*text* or _text_)
        if (ch == '*' && i + 1 < n && !text[i + 1].isWhitespace() && text[i + 1] != '*') {
            val close = findClosingSingleMarker(text, i + 1, '*')
            if (close > i + 1) {
                flushPlain()
                nodes += MarkdownInlineNode.Italic(parseInlineMarkdown(text.substring(i + 1, close), depth + 1))
                i = close + 1
                continue
            }
        }
        if (ch == '_' && !isAsciiWordChar(text.getOrNull(i - 1)) &&
            i + 1 < n && !text[i + 1].isWhitespace() && text[i + 1] != '_'
        ) {
            val close = findClosingSingleMarker(text, i + 1, '_')
            if (close > i + 1) {
                flushPlain()
                nodes += MarkdownInlineNode.Italic(parseInlineMarkdown(text.substring(i + 1, close), depth + 1))
                i = close + 1
                continue
            }
        }

        plainBuf.append(ch)
        i++
    }

    flushPlain()
    return nodes
}

internal fun flattenInlineNodes(nodes: List<MarkdownInlineNode>): String = buildString {
    nodes.forEach { node ->
        when (node) {
            is MarkdownInlineNode.Plain -> append(node.text)
            is MarkdownInlineNode.Bold -> append(flattenInlineNodes(node.children))
            is MarkdownInlineNode.Italic -> append(flattenInlineNodes(node.children))
            is MarkdownInlineNode.BoldItalic -> append(flattenInlineNodes(node.children))
            is MarkdownInlineNode.Strike -> append(flattenInlineNodes(node.children))
            is MarkdownInlineNode.Code -> append(node.code)
            is MarkdownInlineNode.Link -> append(flattenInlineNodes(node.label))
        }
    }
}

private fun buildMarkdownAnnotatedString(
    raw: String,
    accentColor: Color,
    mutedColor: Color,
    codeBgColor: Color,
    codeTextColor: Color
): AnnotatedString {
    val nodes = parseInlineMarkdown(raw)
    return buildAnnotatedString {
        fun emit(list: List<MarkdownInlineNode>) {
            list.forEach { node ->
                when (node) {
                    is MarkdownInlineNode.Plain -> append(node.text)
                    is MarkdownInlineNode.Bold -> {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        emit(node.children)
                        pop()
                    }
                    is MarkdownInlineNode.Italic -> {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        emit(node.children)
                        pop()
                    }
                    is MarkdownInlineNode.BoldItalic -> {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                        emit(node.children)
                        pop()
                    }
                    is MarkdownInlineNode.Strike -> {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor))
                        emit(node.children)
                        pop()
                    }
                    is MarkdownInlineNode.Code -> {
                        pushStyle(
                            SpanStyle(
                                fontFamily = TabularMonoFamily,
                                fontWeight = FontWeight.Medium,
                                color = codeTextColor,
                                background = codeBgColor,
                                fontSize = 13.sp
                            )
                        )
                        append(" ${node.code} ")
                        pop()
                    }
                    is MarkdownInlineNode.Link -> {
                        pushStyle(SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline))
                        emit(node.label)
                        pop()
                    }
                }
            }
        }
        emit(nodes)
    }
}

// ---- Compose Editorial Markdown Components ----

@Composable
fun InlineMarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MomeTheme.palette.inkPrimary,
    lineHeight: TextUnit = TextUnit.Unspecified,
    accentColor: Color = MomeTheme.palette.accent,
    mutedColor: Color = MomeTheme.palette.inkTertiary,
    codeBgColor: Color = MomeTheme.palette.accentSoft
) {
    val annotated = remember(text, accentColor, mutedColor, codeBgColor) {
        buildMarkdownAnnotatedString(
            raw = text,
            accentColor = accentColor,
            mutedColor = mutedColor,
            codeBgColor = codeBgColor,
            codeTextColor = accentColor
        )
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else style.lineHeight,
        modifier = modifier
    )
}

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MomeTheme.palette.inkPrimary,
    secondaryColor: Color = MomeTheme.palette.inkSecondary,
    accentColor: Color = MomeTheme.palette.accent,
    codeBgColor: Color = MomeTheme.palette.accentSoft,
    surfaceSubtleColor: Color = MomeTheme.palette.surfaceSubtle,
    dividerColor: Color = MomeTheme.palette.hairlineStrong,
    bodyStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    lineHeight: TextUnit = 23.sp
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    if (idx > 0) Spacer(Modifier.height(2.dp))
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        3 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                        else -> bodyStyle.copy(fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (block.level <= 2) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (block.level == 1) 18.dp else 15.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor)
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        InlineMarkdownText(
                            text = block.text,
                            style = headingStyle,
                            color = textColor,
                            lineHeight = if (block.level <= 2) 24.sp else 22.sp,
                            accentColor = accentColor,
                            mutedColor = secondaryColor,
                            codeBgColor = codeBgColor
                        )
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    InlineMarkdownText(
                        text = block.text,
                        style = bodyStyle,
                        color = textColor,
                        lineHeight = lineHeight,
                        accentColor = accentColor,
                        mutedColor = secondaryColor,
                        codeBgColor = codeBgColor
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    val indentDp: Dp = (block.indentLevel * 14).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = if (block.indentLevel == 0) "•" else "◦",
                            style = bodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            lineHeight = lineHeight,
                            modifier = Modifier.width(16.dp)
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = bodyStyle,
                            color = textColor,
                            lineHeight = lineHeight,
                            accentColor = accentColor,
                            mutedColor = secondaryColor,
                            codeBgColor = codeBgColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.OrderedItem -> {
                    val indentDp: Dp = (block.indentLevel * 14).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = block.marker,
                            fontFamily = TabularMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = accentColor,
                            lineHeight = lineHeight,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = bodyStyle,
                            color = textColor,
                            lineHeight = lineHeight,
                            accentColor = accentColor,
                            mutedColor = secondaryColor,
                            codeBgColor = codeBgColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.BlockQuote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(10.dp))
                            .background(surfaceSubtleColor.copy(alpha = 0.72f))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(accentColor.copy(alpha = 0.75f))
                        )
                        InlineMarkdownText(
                            text = block.text,
                            style = bodyStyle,
                            color = secondaryColor,
                            lineHeight = lineHeight,
                            accentColor = accentColor,
                            mutedColor = secondaryColor,
                            codeBgColor = codeBgColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(surfaceSubtleColor.copy(alpha = 0.9f))
                            .border(0.75.dp, dividerColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (block.language.isNotBlank()) {
                            Text(
                                text = block.language.uppercase(),
                                fontFamily = TabularMonoFamily,
                                fontSize = 10.5.sp,
                                color = secondaryColor,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Text(
                                text = block.code,
                                fontFamily = TabularMonoFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = textColor
                            )
                        }
                    }
                }

                is MarkdownBlock.Table -> {
                    val colWidths = remember(block) {
                        List(block.headers.size) { col ->
                            val headerLen = flattenInlineNodes(parseInlineMarkdown(block.headers[col])).length
                            val maxCellLen = block.rows.maxOfOrNull { row ->
                                flattenInlineNodes(parseInlineMarkdown(row.getOrElse(col) { "" })).length
                            } ?: 0
                            val chars = maxOf(headerLen, maxCellLen)
                            (chars * 9 + 28).coerceIn(84, 210).dp
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.75.dp, dividerColor.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column {
                            // Header row
                            Row(
                                modifier = Modifier
                                    .background(surfaceSubtleColor.copy(alpha = 0.95f))
                                    .padding(vertical = 8.dp)
                            ) {
                                block.headers.forEachIndexed { col, header ->
                                    InlineMarkdownText(
                                        text = header,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = textColor,
                                        lineHeight = 19.sp,
                                        accentColor = accentColor,
                                        mutedColor = secondaryColor,
                                        codeBgColor = codeBgColor,
                                        modifier = Modifier
                                            .width(colWidths[col])
                                            .padding(horizontal = 10.dp)
                                    )
                                }
                            }
                            block.rows.forEachIndexed { rIdx, row ->
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor.copy(alpha = 0.65f))
                                Row(
                                    modifier = Modifier
                                        .background(
                                            if (rIdx % 2 == 1) surfaceSubtleColor.copy(alpha = 0.32f) else Color.Transparent
                                        )
                                        .padding(vertical = 8.dp)
                                ) {
                                    row.forEachIndexed { col, cell ->
                                        InlineMarkdownText(
                                            text = cell,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor,
                                            lineHeight = 19.sp,
                                            accentColor = accentColor,
                                            mutedColor = secondaryColor,
                                            codeBgColor = codeBgColor,
                                            modifier = Modifier
                                                .width(colWidths[col])
                                                .padding(horizontal = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = dividerColor.copy(alpha = 0.8f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
