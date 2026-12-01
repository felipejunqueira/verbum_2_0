package com.example.verbum.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MDebertaTokenizerCompatibilityTest {

    private fun createSyntheticDebertaTokenizerJson(modelBeforePostProcessor: Boolean = false): File {
        val tmp = File.createTempFile("mdeberta_tokenizer_test", ".json")
        val addedTokens = """
            "added_tokens": [
              {"id": 0, "content": "[PAD]", "special": true},
              {"id": 1, "content": "[CLS]", "special": true},
              {"id": 2, "content": "[SEP]", "special": true},
              {"id": 3, "content": "[UNK]", "special": true},
              {"id": 12, "content": "[MASK]", "special": true}
            ]
        """.trimIndent()
        val normalizer = """
            "normalizer": {
              "type": "Sequence",
              "normalizers": [
                {"type": "Strip", "strip_left": true, "strip_right": true},
                {"type": "Precompiled", "precompiled_charsmap": "AAAA"},
                {"type": "Replace", "pattern": {"Regex": " {2,}"}, "content": " "}
              ]
            }
        """.trimIndent()
        val preTokenizer = """
            "pre_tokenizer": {
              "type": "Sequence",
              "pretokenizers": [
                {"type": "Metaspace", "replacement": "\u2581", "prepend_scheme": "always", "split": true}
              ]
            }
        """.trimIndent()
        val postProcessor = """
            "post_processor": {
              "type": "TemplateProcessing",
              "single": [
                {"SpecialToken": {"id": "[CLS]", "type_id": 0}},
                {"Sequence": {"id": "A", "type_id": 0}},
                {"SpecialToken": {"id": "[SEP]", "type_id": 0}}
              ],
              "pair": [
                {"SpecialToken": {"id": "[CLS]", "type_id": 0}},
                {"Sequence": {"id": "A", "type_id": 0}},
                {"SpecialToken": {"id": "[SEP]", "type_id": 0}},
                {"Sequence": {"id": "B", "type_id": 1}},
                {"SpecialToken": {"id": "[SEP]", "type_id": 1}}
              ],
              "special_tokens": {
                "[CLS]": {"id": "[CLS]", "ids": [1], "tokens": ["[CLS]"]},
                "[SEP]": {"id": "[SEP]", "ids": [2], "tokens": ["[SEP]"]}
              }
            }
        """.trimIndent()
        val model = """
            "model": {
              "type": "Unigram",
              "unk_id": 3,
              "byte_fallback": false,
              "vocab": [
                ["[PAD]", 0.0],
                ["[CLS]", 0.0],
                ["[SEP]", 0.0],
                ["[UNK]", 0.0],
                ["\u2581", -2.3],
                ["\u2581ouro", -1.5],
                ["\u2581pedra", -1.8],
                ["\u2581reino", -1.6],
                ["\u2581eterno", -1.7],
                ["o", -4.5],
                ["u", -4.5],
                ["r", -4.5]
              ]
            }
        """.trimIndent()

        val sections = if (modelBeforePostProcessor) {
            listOf(model, normalizer, preTokenizer, postProcessor, addedTokens)
        } else {
            listOf(addedTokens, normalizer, preTokenizer, postProcessor, model)
        }
        tmp.writeText("{\n${sections.joinToString(",\n")}\n}", Charsets.UTF_8)
        return tmp
    }

    private fun createSyntheticXlmrTokenizerJson(): File {
        val tmp = File.createTempFile("xlmr_tokenizer_test", ".json")
        tmp.writeText(
            """
            {
              "added_tokens": [
                {"id": 0, "content": "<s>", "special": true},
                {"id": 1, "content": "<pad>", "special": true},
                {"id": 2, "content": "</s>", "special": true},
                {"id": 3, "content": "<unk>", "special": true}
              ],
              "normalizer": {"type": "Precompiled", "precompiled_charsmap": "AAAA"},
              "pre_tokenizer": {
                "type": "Sequence",
                "pretokenizers": [
                  {"type": "WhitespaceSplit"},
                  {"type": "Metaspace", "replacement": "\u2581", "prepend_scheme": "always", "split": true}
                ]
              },
              "post_processor": {
                "type": "TemplateProcessing",
                "pair": [
                  {"SpecialToken": {"id": "<s>", "type_id": 0}},
                  {"Sequence": {"id": "A", "type_id": 0}},
                  {"SpecialToken": {"id": "</s>", "type_id": 0}},
                  {"SpecialToken": {"id": "</s>", "type_id": 0}},
                  {"Sequence": {"id": "B", "type_id": 0}},
                  {"SpecialToken": {"id": "</s>", "type_id": 0}}
                ],
                "special_tokens": {
                  "<s>": {"id": "<s>", "ids": [0], "tokens": ["<s>"]},
                  "</s>": {"id": "</s>", "ids": [2], "tokens": ["</s>"]}
                }
              },
              "model": {
                "type": "Unigram",
                "unk_id": 3,
                "byte_fallback": false,
                "vocab": [
                  ["<s>", 0.0],
                  ["<pad>", 0.0],
                  ["</s>", 0.0],
                  ["<unk>", 0.0],
                  ["\u2581ouro", -1.5],
                  ["\u2581pedra", -1.8]
                ]
              }
            }
            """.trimIndent(),
            Charsets.UTF_8
        )
        return tmp
    }

    @Test
    fun `parses DeBERTa-v3 special tokens and 1-separator pair template dynamically`() {
        val file = createSyntheticDebertaTokenizerJson()
        try {
            val tok = SentencePieceUnigramTokenizer.fromTokenizerJson(file)
            assertEquals(SentencePieceUnigramTokenizer.FAMILY_DEBERTA_V3, tok.modelFamily)
            assertEquals(0, tok.padId)
            assertEquals(1, tok.bosId)
            assertEquals(2, tok.eosId)
            assertEquals(3, tok.unkId)
            assertEquals(1, tok.pairSeparatorCount)
            assertEquals(12, tok.vocabSize)

            // [CLS]=1, ▁ouro=5, ▁pedra=6, [SEP]=2, ▁reino=7, ▁eterno=8, [SEP]=2
            val encoded = tok.encodePair("ouro pedra", "reino eterno")
            assertEquals(listOf(1L, 5L, 6L, 2L, 7L, 8L, 2L), encoded.inputIds.toList())
            assertEquals(listOf(1L, 1L, 1L, 1L, 1L, 1L, 1L), encoded.attentionMask.toList())
            assertEquals(listOf(0L, 0L, 0L, 0L, 1L, 1L, 1L), encoded.tokenTypeIds.toList())
        } finally {
            file.delete()
        }
    }

    @Test
    fun `parses XLM-R special tokens and 2-separator pair template dynamically`() {
        val file = createSyntheticXlmrTokenizerJson()
        try {
            val tok = SentencePieceUnigramTokenizer.fromTokenizerJson(file)
            assertEquals(SentencePieceUnigramTokenizer.FAMILY_XLM_ROBERTA, tok.modelFamily)
            assertEquals(0, tok.bosId)
            assertEquals(1, tok.padId)
            assertEquals(2, tok.eosId)
            assertEquals(3, tok.unkId)
            assertEquals(2, tok.pairSeparatorCount)

            // <s>=0, ▁ouro=4, </s>=2, </s>=2, ▁pedra=5, </s>=2
            val encoded = tok.encodePair("ouro", "pedra")
            assertEquals(listOf(0L, 4L, 2L, 2L, 5L, 2L), encoded.inputIds.toList())
            assertEquals(listOf(0L, 0L, 0L, 0L, 0L, 0L), encoded.tokenTypeIds.toList())
        } finally {
            file.delete()
        }
    }

    @Test
    fun `handles arbitrary top-level JSON key order when model precedes post_processor`() {
        val file = createSyntheticDebertaTokenizerJson(modelBeforePostProcessor = true)
        try {
            val tok = SentencePieceUnigramTokenizer.fromTokenizerJson(file)
            assertEquals(SentencePieceUnigramTokenizer.FAMILY_DEBERTA_V3, tok.modelFamily)
            assertEquals(1, tok.bosId)
            assertEquals(2, tok.eosId)
            assertEquals(1, tok.pairSeparatorCount)

            val encoded = tok.encodePair("ouro", "pedra")
            assertEquals(listOf(1L, 5L, 2L, 6L, 2L), encoded.inputIds.toList())
            assertEquals(listOf(0L, 0L, 0L, 1L, 1L), encoded.tokenTypeIds.toList())
        } finally {
            file.delete()
        }
    }

    @Test
    fun `truncation respects 3-token DeBERTa overhead and 4-token XLM-R overhead`() {
        val debFile = createSyntheticDebertaTokenizerJson()
        val xlmFile = createSyntheticXlmrTokenizerJson()
        try {
            val debTok = SentencePieceUnigramTokenizer.fromTokenizerJson(debFile)
            val debTrunc = debTok.encodePair("ouro pedra ouro", "reino eterno reino", maxLength = 6)
            // maxLength = 6 -> 3 special ([CLS], [SEP], [SEP]) + 3 content tokens
            assertEquals(6, debTrunc.inputIds.size)
            assertEquals(1L, debTrunc.inputIds.first())
            assertEquals(2L, debTrunc.inputIds.last())
            assertEquals(1, debTrunc.inputIds.drop(1).dropLast(1).count { it == 2L })

            val xlmTok = SentencePieceUnigramTokenizer.fromTokenizerJson(xlmFile)
            val xlmTrunc = xlmTok.encodePair("ouro pedra ouro", "pedra ouro pedra", maxLength = 6)
            // maxLength = 6 -> 4 special (<s>, </s>, </s>, </s>) + 2 content tokens
            assertEquals(6, xlmTrunc.inputIds.size)
            assertEquals(0L, xlmTrunc.inputIds.first())
            assertEquals(2L, xlmTrunc.inputIds.last())
            assertEquals(2, xlmTrunc.inputIds.drop(1).dropLast(1).count { it == 2L })
        } finally {
            debFile.delete()
            xlmFile.delete()
        }
    }

    @Test
    fun `metaspace normalization handles whitespace NFKC literal metaspace and unk collapse`() {
        val debFile = createSyntheticDebertaTokenizerJson()
        try {
            val tok = SentencePieceUnigramTokenizer.fromTokenizerJson(debFile)
            // Leading/trailing/multiple spaces, NBSP, tab, newline, literal metaspace, unknown chars
            val ids = tok.encodeText("  \t ouro\u00A0\n  ▁pedra   xyz  ")
            // ▁ouro (5), ▁pedra (6), ▁ (4) + collapsed unk (3)
            assertEquals(listOf(5, 6, 4, 3), ids)
        } finally {
            debFile.delete()
        }
    }

    @Test
    fun `byte fallback encodes unknown UTF-8 sequence when enabled`() {
        val tmp = File.createTempFile("byte_fallback_test", ".json")
        try {
            tmp.writeText(
                """
                {
                  "model": {
                    "type": "Unigram",
                    "unk_id": 3,
                    "byte_fallback": true,
                    "vocab": [
                      ["[PAD]", 0.0],
                      ["[CLS]", 0.0],
                      ["[SEP]", 0.0],
                      ["[UNK]", 0.0],
                      ["\u2581", -2.0],
                      ["<0xE2>", -3.0],
                      ["<0x82>", -3.0],
                      ["<0xAC>", -3.0]
                    ]
                  }
                }
                """.trimIndent(),
                Charsets.UTF_8
            )
            val tok = SentencePieceUnigramTokenizer.fromTokenizerJson(tmp)
            // '€' in UTF-8 is 0xE2 0x82 0xAC -> [▁(4), <0xE2>(5), <0x82>(6), <0xAC>(7)]
            assertEquals(listOf(4, 5, 6, 7), tok.encodeText("€"))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `NliModelProfile and NliLabelMapping detect MiniLMv2 vs mDeBERTa-v3 cleanly`() {
        val debCfg = File.createTempFile("deb_cfg", ".json")
        val miniCfg = File.createTempFile("mini_cfg", ".json")
        try {
            debCfg.writeText(
                """{"model_type": "deberta-v2", "id2label": {"0": "entailment", "1": "neutral", "2": "contradiction"}}"""
            )
            miniCfg.writeText(
                """{"model_type": "xlm-roberta", "id2label": {"0": "entailment", "1": "neutral", "2": "contradiction"}}"""
            )

            val debMap = NliLabelMapping.fromConfigJson(debCfg)
            assertEquals(0, debMap.entailmentIdx)
            assertEquals(1, debMap.neutralIdx)
            assertEquals(2, debMap.contradictionIdx)

            val debInt8Profile = NliModelProfile.detect(debCfg, "nli_mdeberta_selective_int8.onnx")
            assertEquals(NliModelProfile.ARCH_MDEBERTA, debInt8Profile.architecture)
            assertTrue(debInt8Profile.isQuantizedInt8)
            assertEquals(0.65f, debInt8Profile.recommendedEntailmentThreshold, 0.001f)

            val debFp16Profile = NliModelProfile.detect(debCfg, "nli_mdeberta_fp16.onnx")
            assertEquals(NliModelProfile.ARCH_MDEBERTA, debFp16Profile.architecture)
            assertFalse(debFp16Profile.isQuantizedInt8)
            assertEquals(0.50f, debFp16Profile.recommendedEntailmentThreshold, 0.001f)

            val miniProfile = NliModelProfile.detect(miniCfg, "nli_minilm_fp16.onnx")
            assertEquals(NliModelProfile.ARCH_MINILM, miniProfile.architecture)
            assertFalse(miniProfile.isQuantizedInt8)
            assertEquals(0.50f, miniProfile.recommendedEntailmentThreshold, 0.001f)
        } finally {
            debCfg.delete()
            miniCfg.delete()
        }
    }

    @Test
    fun `matches HuggingFace golden vectors bit-for-bit on both MiniLMv2 and mDeBERTa-v3 when cache present`() {
        val miniFile = File("/home/felipe/.cache/verbum_nli_bench/model/tokenizer.json")
        val mdebFile = File("/home/felipe/.cache/verbum_nli_bench/mdeberta/tokenizer.json")
        if (!miniFile.exists() || !mdebFile.exists()) return // Ignora em CI sem cache local

        val miniTok = SentencePieceUnigramTokenizer.fromTokenizerJson(miniFile)
        val mdebTok = SentencePieceUnigramTokenizer.fromTokenizerJson(mdebFile)

        assertEquals(250002, miniTok.vocabSize)
        assertEquals(SentencePieceUnigramTokenizer.FAMILY_XLM_ROBERTA, miniTok.modelFamily)
        assertEquals(0, miniTok.bosId)
        assertEquals(1, miniTok.padId)
        assertEquals(2, miniTok.eosId)
        assertEquals(2, miniTok.pairSeparatorCount)

        assertEquals(250101, mdebTok.vocabSize)
        assertEquals(SentencePieceUnigramTokenizer.FAMILY_DEBERTA_V3, mdebTok.modelFamily)
        assertEquals(1, mdebTok.bosId)
        assertEquals(0, mdebTok.padId)
        assertEquals(2, mdebTok.eosId)
        assertEquals(1, mdebTok.pairSeparatorCount)

        data class GoldenPair(
            val premise: String,
            val hypothesis: String,
            val minilmIds: List<Long>,
            val mdebertaIds: List<Long>,
            val mdebertaTypeIds: List<Long>
        )

        val cases = listOf(
            GoldenPair(
                premise = "Babilônia Grécia médio persa e Roma",
                hypothesis = "Os impérios são Medo-Pérsia, Grécia e Roma.",
                minilmIds = listOf(0L, 335L, 16144L, 176865L, 125730L, 1883L, 124181L, 117L, 433L, 28L, 8321L, 2L, 2L, 2027L, 21980L, 73749L, 7L, 3854L, 2888L, 31L, 9L, 683L, 4757L, 3478L, 4L, 125730L, 1883L, 28L, 8321L, 5L, 2L),
                mdebertaIds = listOf(1L, 67498L, 29829L, 2070L, 6283L, 362L, 1730L, 38318L, 269L, 133727L, 260L, 266L, 7957L, 2L, 3678L, 38274L, 43922L, 264L, 260L, 3529L, 3591L, 269L, 265L, 560L, 4901L, 7278L, 262L, 6283L, 362L, 1730L, 260L, 266L, 7957L, 261L, 2L),
                mdebertaTypeIds = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L)
            ),
            GoldenPair(
                premise = "A cabeça de ouro é Babilônia, o peito de prata é a Medo-Pérsia.",
                hypothesis = "A cabeça de ouro representa Babilônia.",
                minilmIds = listOf(0L, 62L, 68017L, 8L, 2446L, 31L, 393L, 335L, 16144L, 176865L, 4L, 36L, 280L, 2986L, 8L, 60597L, 393L, 10L, 2888L, 31L, 9L, 683L, 4757L, 3478L, 5L, 2L, 2L, 62L, 68017L, 8L, 2446L, 31L, 18811L, 335L, 16144L, 176865L, 5L, 2L),
                mdebertaIds = listOf(1L, 299L, 32884L, 2990L, 270L, 1407L, 269L, 260L, 362L, 67498L, 29829L, 2070L, 262L, 260L, 269L, 604L, 1881L, 270L, 260L, 111318L, 260L, 362L, 260L, 263L, 3591L, 269L, 265L, 560L, 4901L, 7278L, 261L, 2L, 299L, 32884L, 2990L, 270L, 1407L, 269L, 28387L, 67498L, 29829L, 2070L, 261L, 2L),
                mdebertaTypeIds = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L)
            ),
            GoldenPair(
                premise = "O Sábado é o 7º dia (Êxodo 20:8-11).",
                hypothesis = "O sábado é o sétimo dia do quarto mandamento.",
                minilmIds = listOf(0L, 180L, 189344L, 393L, 36L, 361L, 31L, 879L, 15L, 23667L, 5387L, 246L, 387L, 12L, 1019L, 16675L, 194L, 2L, 2L, 180L, 22967L, 393L, 36L, 2168L, 23463L, 879L, 54L, 63772L, 14134L, 6497L, 5L, 2L),
                mdebertaIds = listOf(1L, 444L, 29107L, 19961L, 260L, 362L, 260L, 269L, 618L, 269L, 1620L, 275L, 3512L, 6488L, 538L, 58409L, 179722L, 484L, 2L, 444L, 10191L, 19961L, 260L, 362L, 260L, 269L, 3191L, 18759L, 1620L, 343L, 12299L, 269L, 31643L, 2667L, 261L, 2L),
                mdebertaTypeIds = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L)
            ),
            GoldenPair(
                premise = "A fotossíntese ocorre nos cloroplastos\ncom   energia solar\t(ATP e NADPH).",
                hypothesis = "Os cloroplastos convertem luz solar em energia química.",
                minilmIds = listOf(0L, 62L, 12265L, 14954L, 5286L, 13L, 90808L, 951L, 20450L, 516L, 72325L, 232L, 375L, 9408L, 38549L, 15L, 284L, 23658L, 28L, 6L, 149300L, 54259L, 194L, 2L, 2L, 2027L, 20450L, 516L, 72325L, 232L, 117176L, 39L, 20729L, 38549L, 352L, 9408L, 131932L, 5L, 2L),
                mdebertaIds = listOf(1L, 299L, 7054L, 264L, 4980L, 107500L, 260L, 269L, 32600L, 1758L, 260L, 227840L, 68439L, 338L, 260L, 285L, 16214L, 26827L, 275L, 74647L, 260L, 266L, 131776L, 21303L, 484L, 2L, 3678L, 260L, 227840L, 68439L, 338L, 30299L, 471L, 20080L, 26827L, 725L, 16214L, 260L, 50900L, 263L, 261L, 2L),
                mdebertaTypeIds = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L)
            ),
            GoldenPair(
                premise = "  Não sei... esqueci!  ",
                hypothesis = "A profecia começou com o decreto de Artaxerxes em 457 a.C.",
                minilmIds = listOf(0L, 10527L, 7583L, 27L, 66660L, 318L, 38L, 2L, 2L, 62L, 61835L, 1883L, 90098L, 375L, 36L, 56940L, 8L, 4713L, 11L, 34058L, 31195L, 352L, 201L, 12243L, 10L, 5L, 441L, 5L, 2L),
                mdebertaIds = listOf(1L, 260L, 14338L, 17390L, 303L, 260L, 151911L, 267L, 310L, 2L, 299L, 260L, 80092L, 1730L, 1533L, 4280L, 274L, 260L, 285L, 260L, 269L, 270L, 37827L, 270L, 3010L, 263L, 330L, 296L, 47090L, 725L, 134820L, 260L, 263L, 261L, 425L, 261L, 2L),
                mdebertaTypeIds = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L, 1L)
            )
        )

        for ((idx, c) in cases.withIndex()) {
            val miniEnc = miniTok.encodePair(c.premise, c.hypothesis)
            assertEquals("MiniLMv2 inputIds mismatch on case ${idx + 1}", c.minilmIds, miniEnc.inputIds.toList())
            assertTrue(miniEnc.attentionMask.all { it == 1L })

            val mdebEnc = mdebTok.encodePair(c.premise, c.hypothesis)
            assertEquals("mDeBERTa inputIds mismatch on case ${idx + 1}", c.mdebertaIds, mdebEnc.inputIds.toList())
            assertEquals("mDeBERTa tokenTypeIds mismatch on case ${idx + 1}", c.mdebertaTypeIds, mdebEnc.tokenTypeIds.toList())
            assertTrue(mdebEnc.attentionMask.all { it == 1L })
        }
    }
}
