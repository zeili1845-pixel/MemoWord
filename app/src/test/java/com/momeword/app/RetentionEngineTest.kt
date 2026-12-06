package com.momeword.app

import com.momeword.app.data.ai.AiAssistantClient
import com.momeword.app.data.online.DictionaryLookupService
import com.momeword.app.domain.model.RecallRating
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.UserMemoryProfile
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
    fun personalizedCurvePreservesNinetyPercentAnchorAndExactInverse() {
        val now = 1_700_000_000_000L
        val profiles = listOf(
            UserMemoryProfile(decayExponent = 0.28, stabilityScale = 1.45),
            UserMemoryProfile(decayExponent = 0.50, stabilityScale = 1.00),
            UserMemoryProfile(decayExponent = 0.78, stabilityScale = 0.68)
        )
        val stability = 4.0
        for (profile in profiles) {
            val effS = RetentionEngine.effectiveStabilityDays(stability, profile)
            val atEffS = now + (effS * 86_400_000.0).toLong()
            val rAtEffS = RetentionEngine.calculateRetention(stability, now, atEffS, profile)
            assertEquals(0.90, rAtEffS, 1e-3)

            for (th in listOf(0.65, 0.75, 0.85)) {
                val targetMs = RetentionEngine.estimateThresholdTimeMillis(stability, now, th, profile)
                assertNotNull(targetMs)
                val evaluated = RetentionEngine.calculateRetention(stability, now, targetMs!!, profile)
                assertEquals(th, evaluated, 1e-3)
            }
        }
    }

    @Test
    fun repeatedKnownVagueForgotCalibrateUserMemoryProfileDistinctly() {
        val dayMs = 86_400_000L
        val now = 1_700_000_000_000L
        val twoDaysAgo = now - 2L * dayMs

        // Learner A: consistently knows words well past stability -> slower decay & higher stabilityScale
        var knownProfile = UserMemoryProfile.DEFAULT
        repeat(15) {
            knownProfile = RetentionEngine.calibrateProfile(
                currentProfile = knownProfile,
                currentStabilityDays = 1.5,
                currentDifficulty = 5.0,
                currentLapses = 0,
                lastReviewedAt = twoDaysAgo,
                rating = RecallRating.KNOWN,
                nowMillis = now
            )
        }
        assertTrue(knownProfile.stabilityScale > 1.15)
        assertTrue(knownProfile.decayExponent < RetentionEngine.DEFAULT_DECAY_EXPONENT)
        assertEquals(15, knownProfile.totalObservations)
        assertEquals(15, knownProfile.knownCount)
        assertEquals("长效稳固型", RetentionEngine.summarizePortrait(knownProfile).archetypeLabel)

        // Learner B: frequently forgets when predicted retention is still high -> faster decay & shorter interval
        var forgotProfile = UserMemoryProfile.DEFAULT
        repeat(15) {
            forgotProfile = RetentionEngine.calibrateProfile(
                currentProfile = forgotProfile,
                currentStabilityDays = 3.0,
                currentDifficulty = 5.0,
                currentLapses = 1,
                lastReviewedAt = now - dayMs,
                rating = RecallRating.FORGOT,
                nowMillis = now
            )
        }
        assertTrue(forgotProfile.stabilityScale < 0.80)
        assertTrue(forgotProfile.decayExponent > RetentionEngine.DEFAULT_DECAY_EXPONENT)
        assertTrue(forgotProfile.lapseRecoveryFactor < 0.85)
        assertEquals(15, forgotProfile.forgotCount)
        assertEquals("高频强化型", RetentionEngine.summarizePortrait(forgotProfile).archetypeLabel)

        // Threshold time for Learner A must be strictly longer than baseline, and Learner B strictly shorter
        val baseNext = RetentionEngine.estimateThresholdTimeMillis(2.0, now, 0.75, UserMemoryProfile.DEFAULT)!!
        val knownNext = RetentionEngine.estimateThresholdTimeMillis(2.0, now, 0.75, knownProfile)!!
        val forgotNext = RetentionEngine.estimateThresholdTimeMillis(2.0, now, 0.75, forgotProfile)!!
        assertTrue(knownNext > baseNext)
        assertTrue(forgotNext < baseNext)

        // Learner C: consistently VAGUE when curve predicted high (~0.88) -> negative residual tightens curve
        var vagueProfile = UserMemoryProfile.DEFAULT
        repeat(12) {
            vagueProfile = RetentionEngine.calibrateProfile(
                currentProfile = vagueProfile,
                currentStabilityDays = 3.0,
                currentDifficulty = 5.0,
                currentLapses = 0,
                lastReviewedAt = now - dayMs,
                rating = RecallRating.VAGUE,
                nowMillis = now
            )
        }
        assertTrue(vagueProfile.stabilityScale < 1.0)
        assertTrue(vagueProfile.lapseRecoveryFactor < 1.0)
        assertEquals(12, vagueProfile.vagueCount)

        // Learner D: empirical recall matches 75% predicted threshold (3 KNOWN + 1 FORGOT repeated)
        // -> stays well-centered near baseline without drift!
        var balancedProfile = UserMemoryProfile.DEFAULT
        val thTime = RetentionEngine.estimateThresholdTimeMillis(2.0, 0L, 0.75, UserMemoryProfile.DEFAULT)!!
        val balancedLastAt = now - thTime
        repeat(8) {
            listOf(RecallRating.KNOWN, RecallRating.KNOWN, RecallRating.KNOWN, RecallRating.FORGOT).forEach { r ->
                balancedProfile = RetentionEngine.calibrateProfile(
                    currentProfile = balancedProfile,
                    currentStabilityDays = 2.0,
                    currentDifficulty = 5.0,
                    currentLapses = 0,
                    lastReviewedAt = balancedLastAt,
                    rating = r,
                    nowMillis = now
                )
            }
        }
        assertTrue("Expected near-baseline kappa, got ${balancedProfile.stabilityScale}", balancedProfile.stabilityScale in 0.85..1.18)
        assertTrue("Expected near-baseline alpha, got ${balancedProfile.decayExponent}", balancedProfile.decayExponent in 0.38..0.62)
    }

    @Test
    fun extremeObservationsStayStrictlyBoundedWithoutNaN() {
        val now = 1_700_000_000_000L
        var high = UserMemoryProfile.DEFAULT
        var low = UserMemoryProfile.DEFAULT
        repeat(200) { idx ->
            val lastAt = if (idx % 3 == 0) null else now - 4L * 86_400_000L
            high = RetentionEngine.calibrateProfile(high, if (lastAt == null) 0.0 else 1.5, 5.0, 0, lastAt, RecallRating.KNOWN, now)
            low = RetentionEngine.calibrateProfile(low, if (lastAt == null) 0.0 else 4.0, 6.0, 2, lastAt, RecallRating.FORGOT, now)
        }
        listOf(high, low).forEach { p ->
            assertFalse(p.decayExponent.isNaN())
            assertFalse(p.stabilityScale.isNaN())
            assertFalse(p.initialEncodingFactor.isNaN())
            assertFalse(p.lapseRecoveryFactor.isNaN())
            assertTrue(p.decayExponent in RetentionEngine.MIN_DECAY_EXPONENT..RetentionEngine.MAX_DECAY_EXPONENT)
            assertTrue(p.stabilityScale in RetentionEngine.MIN_STABILITY_SCALE..RetentionEngine.MAX_STABILITY_SCALE)
            assertTrue(p.initialEncodingFactor in RetentionEngine.MIN_INITIAL_ENCODING..RetentionEngine.MAX_INITIAL_ENCODING)
            assertTrue(p.lapseRecoveryFactor in RetentionEngine.MIN_LAPSE_RECOVERY..RetentionEngine.MAX_LAPSE_RECOVERY)
        }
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

    @Test
    fun idiomOriginSanitizerStripsAllThinkingTraces() {
        val pairedThink = """
            <think>
            用户问 break the ice 的起源，我先分析一下航海破冰船的历史……
            </think>
            【历史起源】该习语最早见于 16 世纪末的英语文献。
            【字面意象】凿开河道坚冰让船通行。
        """.trimIndent()
        val cleanPaired = AiAssistantClient.sanitizeIdiomOrigin(pairedThink)
        assertTrue(cleanPaired.startsWith("【历史起源】"))
        assertFalse(cleanPaired.contains("先分析一下"))

        // Orphan closing tag (SiliconFlow / vLLM / Qwen3 style without opening <think>)
        val orphanClose = "好的，先梳理一下词源和典故……</think>\n\n【历史起源】源自古罗马时期。"
        assertEquals("【历史起源】源自古罗马时期。", AiAssistantClient.sanitizeIdiomOrigin(orphanClose))

        // <thought> block + English Thinking Process preamble before 【历史起源】
        val thoughtPreamble = """
            <thought>Let me check the etymology carefully.</thought>
            Thinking Process:
            1. Identify the idiom.
            2. Draft 4 concise sections.

            【历史起源】出自 19 世纪水手俚语。
            【字面意象】……
        """.trimIndent()
        val cleanPreamble = AiAssistantClient.sanitizeIdiomOrigin(thoughtPreamble)
        assertTrue(cleanPreamble.startsWith("【历史起源】"))
        assertFalse(cleanPreamble.contains("Thinking Process"))

        // Unclosed <think> or pure reasoning trace must return blank so caller retries instead of leaking
        assertEquals("", AiAssistantClient.sanitizeIdiomOrigin("<think>模型思考到一半被截断了"))
        assertEquals("", AiAssistantClient.sanitizeIdiomOrigin("Thinking Process:\n1. Analyze idiom without writing body."))
    }
}
