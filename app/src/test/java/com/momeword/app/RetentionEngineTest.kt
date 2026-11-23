package com.momeword.app

import com.momeword.app.data.ai.AiAssistantClient
import com.momeword.app.data.online.DictionaryLookupService
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.ui.components.MarkdownBlock
import com.momeword.app.ui.components.MarkdownInlineNode
import com.momeword.app.ui.components.flattenInlineNodes
import com.momeword.app.ui.components.parseInlineMarkdown
import com.momeword.app.ui.components.parseMarkdownBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetentionEngineTest {

    @Test
    fun retentionStartsAtOneAndHitsNinetyPercentAtStability() {
        val now = 1_700_000_000_000L
        val r0 = RetentionEngine.calculateRetention(stabilityDays = 5.0, lastReviewedAt = now, nowMillis = now)
        assertEquals(1.0, r0, 1e-6)

        val fiveDaysLater = now + (5L * 86_400_000L)
        val rAtS = RetentionEngine.calculateRetention(stabilityDays = 5.0, lastReviewedAt = now, nowMillis = fiveDaysLater)
        assertEquals(0.90, rAtS, 1e-4)
    }

    @Test
    fun thresholdTimeInverseMatchesForwardFormula() {
        val now = 1_700_000_000_000L
        val stability = 3.2
        val threshold = 0.75
        val targetMillis = RetentionEngine.estimateThresholdTimeMillis(stability, now, threshold)
        assertNotNull(targetMillis)
        val evaluated = RetentionEngine.calculateRetention(stability, now, targetMillis!!)
        assertEquals(threshold, evaluated, 1e-3)
    }

    @Test
    fun ratingsAdjustStabilityAppropriately() {
        val now = 1_700_000_000_000L
        val firstKnown = RetentionEngine.updateAfterReview(0.0, 5.0, 0, 0, null, RecallRating.KNOWN, now)
        val firstForgot = RetentionEngine.updateAfterReview(0.0, 5.0, 0, 0, null, RecallRating.FORGOT, now)
        assertTrue(firstKnown.newStabilityDays > firstForgot.newStabilityDays)

        val twoDaysLater = now + 2L * 86_400_000L
        val secondKnown = RetentionEngine.updateAfterReview(
            firstKnown.newStabilityDays, firstKnown.newDifficulty, firstKnown.newStreak, 0, now, RecallRating.KNOWN, twoDaysLater
        )
        assertTrue(secondKnown.newStabilityDays > firstKnown.newStabilityDays)

        val lapsed = RetentionEngine.updateAfterReview(
            secondKnown.newStabilityDays, secondKnown.newDifficulty, secondKnown.newStreak, 0, twoDaysLater, RecallRating.FORGOT, twoDaysLater + 86_400_000L
        )
        assertTrue(lapsed.newStabilityDays < secondKnown.newStabilityDays)
        assertEquals(1, lapsed.newLapseCount)
        assertEquals(0, lapsed.newStreak)
    }

    @Test
    fun lenientEnrichmentParserHandlesAccountWithNullsAndAliasKeys() {
        val messyDeepSeekJson = """
            ```json
            {
              "phoneticUk": null,
              "phoneticUs": "/əˈkaʊnt/",
              "meaningEn": "a report or description of an event; a bank arrangement",
              "senses": [
                {"pos": "n.", "meaning": "账户；账目", "definition": "an arrangement with a bank", "tag": "常考"},
                {"pos": "n.", "meaning": "描述；报道", "definition": "a report of an event", "tag": "熟词僻义"},
                {"pos": "v.", "meaning": "认为；视为", "definition": "consider or regard in a specified way", "tag": "RARE"}
              ],
              "word_forms": [
                {"pos": "adj.", "word": "accountable", "meaning": "负有责任的"},
                {"pos": "n.", "word": "accountability", "meaning": "问责制；责任"}
              ],
              "examples": [
                {"en": "She gave a vivid account of the journey.", "zh": "她生动地描述了这段旅程。"},
                "He opened a savings account."
              ],
              "phrases": [
                {"phrase": "take into account", "meaning": "把……考虑在内", "examples": [{"en": "Take traffic into account.", "translation": "把交通考虑进去。"}]}
              ],
              "idioms": [
                {"idiom": "by all accounts", "meaning": "据大家说；普遍认为", "examples": null}
              ]
            }
            ```
        """.trimIndent()

        val parsed = AiAssistantClient().parseEnrichmentLenient(messyDeepSeekJson)
        assertEquals("", parsed.phoneticUk)
        assertEquals("/əˈkaʊnt/", parsed.phoneticUs)
        assertEquals(3, parsed.senses.size)
        assertEquals("COMMON", parsed.senses[0].tag)
        assertEquals("RARE", parsed.senses[1].tag)
        assertEquals(2, parsed.wordForms.size)
        assertEquals("accountable", parsed.wordForms[0].word)
        assertEquals(2, parsed.examples.size)
        assertEquals(1, parsed.phrases.size)
        assertEquals(1, parsed.idioms.size)
    }

    @Test
    fun freeYoudaoParserExtractsRichDetailsWithoutApiKey() {
        val sampleYoudao = """
            {
              "ec": {"word": [{"usphone": "əˈkaʊnt", "ukphone": "əˈkaʊnt", "trs": [{"tr": [{"l": {"i": ["n. 账户；描述"]}}]}]}]},
              "ee": {"word": {"trs": [{"pos": "n.", "tr": [{"l": {"i": "a formal banking arrangement"}}]}]}},
              "expand_ec": {"word": [{"transList": [
                {"trans": "账户，户头", "content": {"detailPos": "cn.", "examType": [{"en": "CET4", "zh": "四级"}], "sents": [{"sentOrig": "Open a bank <b>account</b>.", "sentTrans": "开一个银行账户。"}]}},
                {"trans": "客户", "content": {"detailPos": "cn.", "examType": []}},
                {"trans": "描述，报道", "content": {"detailPos": "cn."}}
              ]}]},
              "blng_sents_part": {"sentence-pair": [{"sentence": "I don't have a bank account.", "sentence-translation": "我没有银行账户。"}]},
              "individual": {
                "derivative": [{"pos": "adj.", "trans": [{"word": "accountable", "tran": "有责任的"}]}],
                "idiomatic": [{"colloc": {"en": "account for", "zh": "占……；解释"}, "sents": [{"en": "Pressure accounts for the error.", "zh": "压力导致了失误。"}]}],
                "sayings": [{"en": "Happiness takes no account of time.", "zh": "幸福不觉光阴过。"}],
                "mnemonic": {"method": "ac(强调)+count(计算) → 账目"}
              }
            }
        """.trimIndent()

        val rich = DictionaryLookupService().parseYoudaoJsonApi("account", sampleYoudao)
        assertNotNull(rich)
        assertEquals("/əˈkaʊnt/", rich!!.phoneticUs)
        assertEquals("a formal banking arrangement", rich.meaningEn)
        assertEquals(3, rich.senses.size)
        assertEquals("COMMON", rich.senses[0].tag)
        assertEquals("RARE", rich.senses[2].tag)
        assertEquals(1, rich.wordForms.size)
        assertEquals("accountable", rich.wordForms[0].word)
        assertEquals(1, rich.phrases.size)
        assertEquals("account for", rich.phrases[0].phrase)
        assertEquals(1, rich.phrases[0].examples.size)
        assertEquals(1, rich.idioms.size)
        assertEquals(2, rich.examples.size)
        assertTrue(rich.rootSummary.contains("count"))
    }

    @Test
    fun markdownParserRendersBlocksAndInlineWithoutRawResidualSymbols() {
        val sample = """
            ### 1. **核心词根 `pute`（思考\/计算）**
            
            > 记住：＊＊先拆词根，再进语境＊＊。
            
            - **compute** (*v.* 计算)：由 `com-` + `pute` 构成。
            - **dispute** (*v.\/n.* 争论)：分开算账 -> 争执。
            1. 遇到 **a *b*** 或 ~~旧用法~~ 都能正常渲染。
            
            ---
            
            | 单词 | 词根 | 含义 |
            | --- | --- | --- |
            | **account** | ac + count | 账户；解释 |
            | **repute** | re + pute | 名誉 |
            
            **未闭合的末尾加粗提醒
        """.trimIndent()

        val blocks = parseMarkdownBlocks(sample)
        assertTrue(blocks.any { it is MarkdownBlock.Heading && it.level == 3 })
        assertTrue(blocks.any { it is MarkdownBlock.BlockQuote })
        assertEquals(2, blocks.count { it is MarkdownBlock.BulletItem })
        assertEquals(1, blocks.count { it is MarkdownBlock.OrderedItem })
        assertTrue(blocks.any { it is MarkdownBlock.Divider })
        val table = blocks.filterIsInstance<MarkdownBlock.Table>().single()
        assertEquals(listOf("单词", "词根", "含义"), table.headers)
        assertEquals(2, table.rows.size)

        // Verify inline parsing leaves zero residual **, ＊＊, \/, \*, or ` symbols
        val heading = blocks.filterIsInstance<MarkdownBlock.Heading>().single()
        val headingInline = parseInlineMarkdown(heading.text)
        val headingPlain = flattenInlineNodes(headingInline)
        assertEquals("1. 核心词根 pute（思考/计算）", headingPlain)
        assertFalse(headingPlain.contains("**"))
        assertFalse(headingPlain.contains("`"))
        assertFalse(headingPlain.contains("\\/"))

        val quote = blocks.filterIsInstance<MarkdownBlock.BlockQuote>().single()
        val quoteInline = parseInlineMarkdown(quote.text)
        assertTrue(quoteInline.any { it is MarkdownInlineNode.Bold })
        assertEquals("记住：先拆词根，再进语境。", flattenInlineNodes(quoteInline))

        // Verify dangling unclosed `**` is styled cleanly without leaking raw `**`
        val trailingPara = blocks.filterIsInstance<MarkdownBlock.Paragraph>().last()
        val trailingNodes = parseInlineMarkdown(trailingPara.text)
        assertTrue(trailingNodes.any { it is MarkdownInlineNode.Bold })
        assertEquals("未闭合的末尾加粗提醒", flattenInlineNodes(trailingNodes))

        // Verify math `*` and snake_case `_` stay intact
        val literalPlain = flattenInlineNodes(parseInlineMarkdown("2 * 3 = 6 and my_word_key"))
        assertEquals("2 * 3 = 6 and my_word_key", literalPlain)
    }
}
