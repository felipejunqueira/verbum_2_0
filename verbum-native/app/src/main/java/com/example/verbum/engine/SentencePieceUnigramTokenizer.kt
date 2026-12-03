package com.example.verbum.engine

import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.text.Normalizer
import java.util.Locale

/**
 * Saída tokenizada pronta para tensores ONNX (`input_ids`, `attention_mask` e `token_type_ids`).
 */
data class EncodedPair(
    val inputIds: LongArray,
    val attentionMask: LongArray,
    val tokenTypeIds: LongArray = LongArray(inputIds.size)
)

/**
 * Tokenizador SentencePiece Unigram (Viterbi DP) em Kotlin puro compatível dinamicamente com
 * XLM-RoBERTa (`multilingual-MiniLMv2-L6-mnli-xnli-ONNX`) e DeBERTa-v3
 * (`mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX`).
 *
 * Lê `tokenizer.json` em streaming real caractere-a-caractere via [BufferedReader] de 64 KB
 * (NUNCA carrega o arquivo de ~16 MB nem o `precompiled_charsmap` inteiro na Heap JVM),
 * evitando picos de RAM em aparelhos de 4 GB (ex.: Moto G30).
 */
class SentencePieceUnigramTokenizer private constructor(
    private val pieceToId: HashMap<String, Int>,
    private val scores: FloatArray,
    private val maxPieceLen: Int,
    val unkId: Int = DEFAULT_UNK_ID,
    val padId: Int = DEFAULT_PAD_ID,
    val bosId: Int = DEFAULT_BOS_ID,
    val eosId: Int = DEFAULT_EOS_ID,
    private val pairMiddleSepIds: IntArray = intArrayOf(eosId, eosId),
    private val pairEndSepIds: IntArray = intArrayOf(eosId),
    private val singleStartIds: IntArray = intArrayOf(bosId),
    private val singleStartTypeIds: IntArray = intArrayOf(0),
    private val singleEndIds: IntArray = intArrayOf(eosId),
    private val singleEndTypeIds: IntArray = intArrayOf(0),
    private val segmentATypeId: Int = 0,
    private val segmentBTypeId: Int = 0,
    private val middleSepTypeIds: IntArray = IntArray(pairMiddleSepIds.size) { 0 },
    private val endSepTypeIds: IntArray = IntArray(pairEndSepIds.size) { segmentBTypeId },
    private val byteFallback: Boolean = false,
    private val metaspaceReplacement: Char = METASPACE,
    private val prependScheme: String = "always",
    private val splitOnMetaspace: Boolean = true,
    private val lowercase: Boolean = false,
    val modelFamily: String = FAMILY_XLM_ROBERTA,
    private val unkPenalty: Float = DEFAULT_UNK_PENALTY
) {
    companion object {
        private const val METASPACE = '\u2581'
        const val DEFAULT_BOS_ID = 0
        const val DEFAULT_PAD_ID = 1
        const val DEFAULT_EOS_ID = 2
        const val DEFAULT_UNK_ID = 3

        const val DEBERTA_PAD_ID = 0
        const val DEBERTA_CLS_ID = 1
        const val DEBERTA_SEP_ID = 2
        const val DEBERTA_UNK_ID = 3

        const val FAMILY_XLM_ROBERTA = "xlm-roberta"
        const val FAMILY_DEBERTA_V3 = "deberta-v3"

        private const val DEFAULT_UNK_PENALTY = 10.0f
        const val DEFAULT_MAX_LENGTH = 256

        fun fromVocab(
            vocab: List<Pair<String, Float>>,
            unkId: Int = DEFAULT_UNK_ID,
            bosId: Int = DEFAULT_BOS_ID,
            eosId: Int = DEFAULT_EOS_ID,
            padId: Int = DEFAULT_PAD_ID,
            pairSeparatorCount: Int = 2,
            segmentBTypeId: Int = 0,
            byteFallback: Boolean = false,
            lowercase: Boolean = false
        ): SentencePieceUnigramTokenizer {
            val map = HashMap<String, Int>(vocab.size * 4 / 3 + 16)
            val scoreArr = FloatArray(vocab.size)
            var maxLen = 1
            var minScore = 0f
            for (i in vocab.indices) {
                val (piece, score) = vocab[i]
                map[piece] = i
                scoreArr[i] = score
                if (piece.length > maxLen) maxLen = piece.length
                if (score < minScore) minScore = score
            }
            val sepCount = pairSeparatorCount.coerceIn(1, 2)
            val middleSeps = IntArray(sepCount) { eosId }
            val middleTypes = IntArray(sepCount) { 0 }
            val endSeps = intArrayOf(eosId)
            val endTypes = intArrayOf(segmentBTypeId)
            val family = if (sepCount == 1 && (map.containsKey("[CLS]") || bosId == DEBERTA_CLS_ID)) {
                FAMILY_DEBERTA_V3
            } else {
                FAMILY_XLM_ROBERTA
            }
            return SentencePieceUnigramTokenizer(
                pieceToId = map,
                scores = scoreArr,
                maxPieceLen = maxLen,
                unkId = unkId,
                padId = padId,
                bosId = bosId,
                eosId = eosId,
                pairMiddleSepIds = middleSeps,
                pairEndSepIds = endSeps,
                segmentATypeId = 0,
                segmentBTypeId = segmentBTypeId,
                middleSepTypeIds = middleTypes,
                endSepTypeIds = endTypes,
                byteFallback = byteFallback,
                lowercase = lowercase,
                modelFamily = family,
                unkPenalty = minScore - DEFAULT_UNK_PENALTY
            )
        }

        /**
         * Parser em streaming real sobre `tokenizer.json` (buffer fixo de 64 KB, sem `readText()`).
         * Extrai dinamicamente `added_tokens`, `normalizer`, `pre_tokenizer`, `post_processor` e `model.vocab`.
         */
        fun fromTokenizerJson(file: File): SentencePieceUnigramTokenizer {
            val pieceToId = HashMap<String, Int>(300_000, 0.85f)
            val scoreList = ArrayList<Float>(250_200)
            val addedTokens = HashMap<String, Int>(16)
            val postSpecialTokens = HashMap<String, Int>(16)
            val singleElements = ArrayList<PairElement>(4)
            val pairElements = ArrayList<PairElement>(8)

            var maxLen = 1
            var minScore = 0f
            var parsedUnkId: Int? = null
            var byteFallback = false
            var lowercase = false
            var metaspaceReplacement = METASPACE
            var prependScheme = "always"
            var splitOnMetaspace = true
            var foundVocab = false

            BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8), 64 * 1024).use { reader ->
                val stream = JsonStreamReader(reader)
                require(stream.expectChar('{')) { "Objeto JSON raiz esperado em ${file.name}" }

                while (!stream.eof) {
                    stream.skipWhitespace()
                    val ch = stream.peek()
                    if (ch == -1 || ch == '}'.code) {
                        if (ch == '}'.code) stream.next()
                        break
                    }
                    if (ch == ','.code) {
                        stream.next()
                        continue
                    }
                    if (ch != '"'.code) {
                        stream.next()
                        continue
                    }

                    val topKey = stream.readQuotedString()
                    require(stream.expectChar(':')) { "':' esperado após '$topKey' em ${file.name}" }

                    when (topKey) {
                        "added_tokens" -> parseAddedTokens(stream, addedTokens)
                        "normalizer" -> lowercase = parseNormalizerLowercase(stream)
                        "pre_tokenizer" -> {
                            val pre = parsePreTokenizer(stream)
                            metaspaceReplacement = pre.replacement
                            prependScheme = pre.prependScheme
                            splitOnMetaspace = pre.split
                        }
                        "post_processor" -> parsePostProcessor(stream, postSpecialTokens, singleElements, pairElements)
                        "model" -> {
                            val modelMeta = parseModelSection(stream, pieceToId, scoreList)
                            foundVocab = modelMeta.foundVocab
                            parsedUnkId = modelMeta.unkId
                            byteFallback = modelMeta.byteFallback
                            maxLen = modelMeta.maxPieceLen
                            minScore = modelMeta.minScore
                        }
                        else -> stream.skipValue()
                    }
                }
            }

            require(foundVocab) { "Campo 'vocab' não encontrado em ${file.name}" }

            val scoreArr = FloatArray(scoreList.size) { scoreList[it] }

            fun resolveTokenId(tokenName: String): Int? =
                postSpecialTokens[tokenName] ?: addedTokens[tokenName] ?: pieceToId[tokenName]

            val unkId = parsedUnkId
                ?: resolveTokenId("<unk>")
                ?: resolveTokenId("[UNK]")
                ?: DEFAULT_UNK_ID

            val isDebertaByTokens =
                (addedTokens.containsKey("[CLS]") || pieceToId.containsKey("[CLS]")) &&
                    !(addedTokens.containsKey("<s>") || pieceToId.containsKey("<s>"))

            var bosId = if (isDebertaByTokens) {
                resolveTokenId("[CLS]") ?: DEBERTA_CLS_ID
            } else {
                resolveTokenId("<s>") ?: resolveTokenId("[CLS]") ?: DEFAULT_BOS_ID
            }
            var eosId = if (isDebertaByTokens) {
                resolveTokenId("[SEP]") ?: DEBERTA_SEP_ID
            } else {
                resolveTokenId("</s>") ?: resolveTokenId("[SEP]") ?: DEFAULT_EOS_ID
            }
            val padId = if (isDebertaByTokens) {
                resolveTokenId("[PAD]") ?: resolveTokenId("<pad>") ?: DEBERTA_PAD_ID
            } else {
                resolveTokenId("<pad>") ?: resolveTokenId("[PAD]") ?: DEFAULT_PAD_ID
            }

            var segATypeId = 0
            var segBTypeId = if (isDebertaByTokens) 1 else 0
            var middleIds = if (isDebertaByTokens) intArrayOf(eosId) else intArrayOf(eosId, eosId)
            var middleTypes = IntArray(middleIds.size) { 0 }
            var endIds = intArrayOf(eosId)
            var endTypes = intArrayOf(segBTypeId)
            var singleStartIds = intArrayOf(bosId)
            var singleStartTypes = intArrayOf(0)
            var singleEndIds = intArrayOf(eosId)
            var singleEndTypes = intArrayOf(0)

            if (singleElements.isNotEmpty()) {
                val sStart = ArrayList<Pair<Int, Int>>(2)
                val sEnd = ArrayList<Pair<Int, Int>>(2)
                var seenSeqA = false
                for (elem in singleElements) {
                    if (elem.isSequence) {
                        seenSeqA = true
                    } else {
                        val resolved = resolveTokenId(elem.id) ?: if (!seenSeqA) bosId else eosId
                        if (!seenSeqA) sStart.add(resolved to elem.typeId) else sEnd.add(resolved to elem.typeId)
                    }
                }
                if (sStart.isNotEmpty()) {
                    singleStartIds = IntArray(sStart.size) { sStart[it].first }
                    singleStartTypes = IntArray(sStart.size) { sStart[it].second }
                }
                if (sEnd.isNotEmpty()) {
                    singleEndIds = IntArray(sEnd.size) { sEnd[it].first }
                    singleEndTypes = IntArray(sEnd.size) { sEnd[it].second }
                }
            }

            if (pairElements.isNotEmpty()) {
                val startSpecs = ArrayList<Pair<Int, Int>>(2)
                val midSpecs = ArrayList<Pair<Int, Int>>(2)
                val endSpecs = ArrayList<Pair<Int, Int>>(2)
                var seenA = false
                var seenB = false

                for (elem in pairElements) {
                    if (elem.isSequence) {
                        if (elem.id == "A") {
                            seenA = true
                            segATypeId = elem.typeId
                        } else if (elem.id == "B") {
                            seenB = true
                            segBTypeId = elem.typeId
                        }
                    } else {
                        val resolved = resolveTokenId(elem.id) ?: eosId
                        when {
                            !seenA -> startSpecs.add(resolved to elem.typeId)
                            !seenB -> midSpecs.add(resolved to elem.typeId)
                            else -> endSpecs.add(resolved to elem.typeId)
                        }
                    }
                }

                if (startSpecs.isNotEmpty()) {
                    bosId = startSpecs.first().first
                }
                if (midSpecs.isNotEmpty()) {
                    middleIds = IntArray(midSpecs.size) { midSpecs[it].first }
                    middleTypes = IntArray(midSpecs.size) { midSpecs[it].second }
                }
                if (endSpecs.isNotEmpty()) {
                    eosId = endSpecs.first().first
                    endIds = IntArray(endSpecs.size) { endSpecs[it].first }
                    endTypes = IntArray(endSpecs.size) { endSpecs[it].second }
                }
            }

            val family = if (isDebertaByTokens || (middleIds.size == 1 && segBTypeId == 1)) {
                FAMILY_DEBERTA_V3
            } else {
                FAMILY_XLM_ROBERTA
            }

            return SentencePieceUnigramTokenizer(
                pieceToId = pieceToId,
                scores = scoreArr,
                maxPieceLen = maxLen,
                unkId = unkId,
                padId = padId,
                bosId = bosId,
                eosId = eosId,
                pairMiddleSepIds = middleIds,
                pairEndSepIds = endIds,
                singleStartIds = singleStartIds,
                singleStartTypeIds = singleStartTypes,
                singleEndIds = singleEndIds,
                singleEndTypeIds = singleEndTypes,
                segmentATypeId = segATypeId,
                segmentBTypeId = segBTypeId,
                middleSepTypeIds = middleTypes,
                endSepTypeIds = endTypes,
                byteFallback = byteFallback,
                metaspaceReplacement = metaspaceReplacement,
                prependScheme = prependScheme,
                splitOnMetaspace = splitOnMetaspace,
                lowercase = lowercase,
                modelFamily = family,
                unkPenalty = minScore - DEFAULT_UNK_PENALTY
            )
        }

        private data class PairElement(val isSequence: Boolean, val id: String, val typeId: Int)
        private data class PreTokenizerMeta(val replacement: Char, val prependScheme: String, val split: Boolean)
        private data class ModelMeta(
            val foundVocab: Boolean,
            val unkId: Int?,
            val byteFallback: Boolean,
            val maxPieceLen: Int,
            val minScore: Float
        )

        private fun parseAddedTokens(stream: JsonStreamReader, out: MutableMap<String, Int>) {
            stream.skipWhitespace()
            if (stream.peek() != '['.code) {
                stream.skipValue()
                return
            }
            stream.next() // '['
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == ']'.code) {
                    if (ch == ']'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '{'.code) {
                    stream.skipValue()
                    continue
                }
                var id: Int? = null
                var content: String? = null
                stream.next() // '{'
                while (!stream.eof) {
                    stream.skipWhitespace()
                    val c = stream.peek()
                    if (c == -1 || c == '}'.code) {
                        if (c == '}'.code) stream.next()
                        break
                    }
                    if (c == ','.code) {
                        stream.next()
                        continue
                    }
                    if (c != '"'.code) {
                        stream.next()
                        continue
                    }
                    val k = stream.readQuotedString()
                    stream.expectChar(':')
                    when (k) {
                        "id" -> id = stream.readNumberString().toIntOrNull()
                        "content" -> {
                            stream.skipWhitespace()
                            if (stream.peek() == '"'.code) content = stream.readQuotedString() else stream.skipValue()
                        }
                        else -> stream.skipValue()
                    }
                }
                if (id != null && content != null) {
                    out[content] = id
                }
            }
        }

        private fun parseNormalizerLowercase(stream: JsonStreamReader): Boolean {
            stream.skipWhitespace()
            if (stream.peek() != '{'.code) {
                stream.skipValue()
                return false
            }
            var lowercase = false
            stream.next() // '{'
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == '}'.code) {
                    if (ch == '}'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '"'.code) {
                    stream.next()
                    continue
                }
                val k = stream.readQuotedString()
                stream.expectChar(':')
                when (k) {
                    "precompiled_charsmap" -> stream.skipValue() // nunca aloca ~400 KB na Heap
                    "type" -> {
                        stream.skipWhitespace()
                        if (stream.peek() == '"'.code) {
                            if (stream.readQuotedString() == "Lowercase") lowercase = true
                        } else {
                            stream.skipValue()
                        }
                    }
                    "normalizers" -> {
                        stream.skipWhitespace()
                        if (stream.peek() == '['.code) {
                            stream.next()
                            while (!stream.eof) {
                                stream.skipWhitespace()
                                val c = stream.peek()
                                if (c == -1 || c == ']'.code) {
                                    if (c == ']'.code) stream.next()
                                    break
                                }
                                if (c == ','.code) {
                                    stream.next()
                                    continue
                                }
                                if (parseNormalizerLowercase(stream)) lowercase = true
                            }
                        } else {
                            stream.skipValue()
                        }
                    }
                    else -> stream.skipValue()
                }
            }
            return lowercase
        }

        private fun parsePreTokenizer(stream: JsonStreamReader): PreTokenizerMeta {
            var replacement = METASPACE
            var prependScheme = "always"
            var split = true

            fun walk(objStream: JsonStreamReader) {
                objStream.skipWhitespace()
                if (objStream.peek() != '{'.code) {
                    objStream.skipValue()
                    return
                }
                objStream.next() // '{'
                while (!objStream.eof) {
                    objStream.skipWhitespace()
                    val ch = objStream.peek()
                    if (ch == -1 || ch == '}'.code) {
                        if (ch == '}'.code) objStream.next()
                        break
                    }
                    if (ch == ','.code) {
                        objStream.next()
                        continue
                    }
                    if (ch != '"'.code) {
                        objStream.next()
                        continue
                    }
                    val k = objStream.readQuotedString()
                    objStream.expectChar(':')
                    when (k) {
                        "replacement" -> {
                            objStream.skipWhitespace()
                            if (objStream.peek() == '"'.code) {
                                val s = objStream.readQuotedString()
                                if (s.isNotEmpty()) replacement = s[0]
                            } else {
                                objStream.skipValue()
                            }
                        }
                        "prepend_scheme" -> {
                            objStream.skipWhitespace()
                            if (objStream.peek() == '"'.code) {
                                prependScheme = objStream.readQuotedString()
                            } else {
                                objStream.skipValue()
                            }
                        }
                        "split" -> split = objStream.readBooleanOrDefault(true)
                        "pretokenizers" -> {
                            objStream.skipWhitespace()
                            if (objStream.peek() == '['.code) {
                                objStream.next()
                                while (!objStream.eof) {
                                    objStream.skipWhitespace()
                                    val c = objStream.peek()
                                    if (c == -1 || c == ']'.code) {
                                        if (c == ']'.code) objStream.next()
                                        break
                                    }
                                    if (c == ','.code) {
                                        objStream.next()
                                        continue
                                    }
                                    walk(objStream)
                                }
                            } else {
                                objStream.skipValue()
                            }
                        }
                        else -> objStream.skipValue()
                    }
                }
            }

            walk(stream)
            return PreTokenizerMeta(replacement, prependScheme, split)
        }

        private fun parsePostProcessor(
            stream: JsonStreamReader,
            specialTokensOut: MutableMap<String, Int>,
            singleOut: MutableList<PairElement>,
            pairOut: MutableList<PairElement>
        ) {
            stream.skipWhitespace()
            if (stream.peek() != '{'.code) {
                stream.skipValue()
                return
            }
            stream.next() // '{'
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == '}'.code) {
                    if (ch == '}'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '"'.code) {
                    stream.next()
                    continue
                }
                val k = stream.readQuotedString()
                stream.expectChar(':')
                when (k) {
                    "special_tokens" -> parsePostSpecialTokens(stream, specialTokensOut)
                    "single" -> parseTemplateArray(stream, singleOut)
                    "pair" -> parseTemplateArray(stream, pairOut)
                    else -> stream.skipValue()
                }
            }
        }

        private fun parsePostSpecialTokens(stream: JsonStreamReader, out: MutableMap<String, Int>) {
            stream.skipWhitespace()
            if (stream.peek() != '{'.code) {
                stream.skipValue()
                return
            }
            stream.next() // '{'
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == '}'.code) {
                    if (ch == '}'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '"'.code) {
                    stream.next()
                    continue
                }
                val entryKey = stream.readQuotedString()
                stream.expectChar(':')
                stream.skipWhitespace()
                if (stream.peek() != '{'.code) {
                    stream.skipValue()
                    continue
                }
                var firstId: Int? = null
                stream.next() // '{'
                while (!stream.eof) {
                    stream.skipWhitespace()
                    val c = stream.peek()
                    if (c == -1 || c == '}'.code) {
                        if (c == '}'.code) stream.next()
                        break
                    }
                    if (c == ','.code) {
                        stream.next()
                        continue
                    }
                    if (c != '"'.code) {
                        stream.next()
                        continue
                    }
                    val subKey = stream.readQuotedString()
                    stream.expectChar(':')
                    if (subKey == "ids") {
                        stream.skipWhitespace()
                        if (stream.peek() == '['.code) {
                            stream.next()
                            while (!stream.eof) {
                                stream.skipWhitespace()
                                val ac = stream.peek()
                                if (ac == -1 || ac == ']'.code) {
                                    if (ac == ']'.code) stream.next()
                                    break
                                }
                                if (ac == ','.code) {
                                    stream.next()
                                    continue
                                }
                                val parsed = stream.readNumberString().toIntOrNull()
                                if (firstId == null && parsed != null) firstId = parsed
                            }
                        } else {
                            stream.skipValue()
                        }
                    } else {
                        stream.skipValue()
                    }
                }
                if (firstId != null) {
                    out[entryKey] = firstId
                }
            }
        }

        private fun parseTemplateArray(stream: JsonStreamReader, out: MutableList<PairElement>) {
            stream.skipWhitespace()
            if (stream.peek() != '['.code) {
                stream.skipValue()
                return
            }
            stream.next() // '['
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == ']'.code) {
                    if (ch == ']'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '{'.code) {
                    stream.skipValue()
                    continue
                }
                stream.next() // '{'
                while (!stream.eof) {
                    stream.skipWhitespace()
                    val c = stream.peek()
                    if (c == -1 || c == '}'.code) {
                        if (c == '}'.code) stream.next()
                        break
                    }
                    if (c == ','.code) {
                        stream.next()
                        continue
                    }
                    if (c != '"'.code) {
                        stream.next()
                        continue
                    }
                    val kind = stream.readQuotedString()
                    stream.expectChar(':')
                    if (kind == "SpecialToken" || kind == "Sequence") {
                        var id: String? = null
                        var typeId = 0
                        stream.skipWhitespace()
                        if (stream.peek() == '{'.code) {
                            stream.next()
                            while (!stream.eof) {
                                stream.skipWhitespace()
                                val ic = stream.peek()
                                if (ic == -1 || ic == '}'.code) {
                                    if (ic == '}'.code) stream.next()
                                    break
                                }
                                if (ic == ','.code) {
                                    stream.next()
                                    continue
                                }
                                if (ic != '"'.code) {
                                    stream.next()
                                    continue
                                }
                                val ik = stream.readQuotedString()
                                stream.expectChar(':')
                                when (ik) {
                                    "id" -> {
                                        stream.skipWhitespace()
                                        if (stream.peek() == '"'.code) id = stream.readQuotedString() else stream.skipValue()
                                    }
                                    "type_id" -> typeId = stream.readNumberString().toIntOrNull() ?: 0
                                    else -> stream.skipValue()
                                }
                            }
                        } else {
                            stream.skipValue()
                        }
                        if (id != null) {
                            out.add(PairElement(isSequence = (kind == "Sequence"), id = id, typeId = typeId))
                        }
                    } else {
                        stream.skipValue()
                    }
                }
            }
        }

        private fun parseModelSection(
            stream: JsonStreamReader,
            pieceToId: HashMap<String, Int>,
            scoreList: ArrayList<Float>
        ): ModelMeta {
            stream.skipWhitespace()
            if (stream.peek() != '{'.code) {
                stream.skipValue()
                return ModelMeta(false, null, false, 1, 0f)
            }
            var foundVocab = false
            var unkId: Int? = null
            var byteFallback = false
            var maxLen = 1
            var minScore = 0f

            stream.next() // '{'
            while (!stream.eof) {
                stream.skipWhitespace()
                val ch = stream.peek()
                if (ch == -1 || ch == '}'.code) {
                    if (ch == '}'.code) stream.next()
                    break
                }
                if (ch == ','.code) {
                    stream.next()
                    continue
                }
                if (ch != '"'.code) {
                    stream.next()
                    continue
                }
                val key = stream.readQuotedString()
                stream.expectChar(':')
                when (key) {
                    "unk_id" -> unkId = stream.readNumberString().toIntOrNull()
                    "byte_fallback" -> byteFallback = stream.readBooleanOrDefault(false)
                    "vocab" -> {
                        foundVocab = true
                        stream.skipWhitespace()
                        require(stream.expectChar('[')) { "Array 'vocab' malformado" }
                        var id = 0
                        while (!stream.eof) {
                            stream.skipWhitespace()
                            val vc = stream.peek()
                            if (vc == -1 || vc == ']'.code) {
                                if (vc == ']'.code) stream.next()
                                break
                            }
                            if (vc == ','.code) {
                                stream.next()
                                continue
                            }
                            if (vc != '['.code) {
                                stream.skipValue()
                                continue
                            }
                            stream.next() // '['
                            stream.skipWhitespace()
                            if (stream.peek() != '"'.code) {
                                // ignora entrada malformada até ']'
                                while (!stream.eof && stream.peek() != ']'.code) stream.next()
                                if (stream.peek() == ']'.code) stream.next()
                                continue
                            }
                            val piece = stream.readQuotedString()
                            stream.expectChar(',')
                            val score = stream.readNumberString().toFloatOrNull() ?: 0f
                            while (!stream.eof) {
                                stream.skipWhitespace()
                                val endCh = stream.peek()
                                if (endCh == -1) break
                                if (endCh == ']'.code) {
                                    stream.next()
                                    break
                                }
                                stream.next()
                            }
                            pieceToId[piece] = id
                            scoreList.add(score)
                            if (piece.length > maxLen) maxLen = piece.length
                            if (score < minScore) minScore = score
                            id++
                        }
                    }
                    else -> stream.skipValue()
                }
            }
            return ModelMeta(foundVocab, unkId, byteFallback, maxLen, minScore)
        }
    }

    private class JsonStreamReader(private val reader: BufferedReader) {
        var eof: Boolean = false
            private set
        private var lookahead: Int = -2
        private val sb = StringBuilder(64)

        fun peek(): Int {
            if (lookahead == -2) {
                val c = reader.read()
                if (c == -1) eof = true
                lookahead = c
            }
            return lookahead
        }

        fun next(): Int {
            val c = peek()
            lookahead = -2
            return c
        }

        fun skipWhitespace() {
            while (true) {
                val c = peek()
                if (c == -1 || !c.toChar().isWhitespace()) return
                next()
            }
        }

        fun expectChar(expected: Char): Boolean {
            skipWhitespace()
            if (peek() == expected.code) {
                next()
                return true
            }
            return false
        }

        fun readQuotedString(): String {
            skipWhitespace()
            if (peek() == '"'.code) next()
            sb.setLength(0)
            while (true) {
                val c = next()
                if (c == -1 || c == '"'.code) break
                if (c == '\\'.code) {
                    val esc = next()
                    if (esc == -1) break
                    when (esc.toChar()) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val h1 = next()
                            val h2 = next()
                            val h3 = next()
                            val h4 = next()
                            if (h4 != -1) {
                                val hex = charArrayOf(h1.toChar(), h2.toChar(), h3.toChar(), h4.toChar()).concatToString()
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            }
                        }
                        else -> sb.append(esc.toChar())
                    }
                } else {
                    sb.append(c.toChar())
                }
            }
            return sb.toString()
        }

        fun skipQuotedString() {
            skipWhitespace()
            if (peek() == '"'.code) next()
            while (true) {
                val c = next()
                if (c == -1 || c == '"'.code) break
                if (c == '\\'.code) {
                    val esc = next()
                    if (esc == -1) break
                }
            }
        }

        fun readNumberString(): String {
            skipWhitespace()
            sb.setLength(0)
            while (true) {
                val c = peek()
                if (c == -1) break
                val ch = c.toChar()
                if (ch == ']' || ch == ',' || ch == '}' || ch.isWhitespace()) break
                sb.append(ch)
                next()
            }
            return sb.toString()
        }

        fun readBooleanOrDefault(defaultValue: Boolean): Boolean {
            val tok = readNumberString()
            return when (tok) {
                "true" -> true
                "false" -> false
                else -> defaultValue
            }
        }

        fun skipValue() {
            skipWhitespace()
            when (peek()) {
                -1 -> return
                '"'.code -> skipQuotedString()
                '{'.code -> {
                    next()
                    var depth = 1
                    while (depth > 0 && !eof) {
                        when (peek()) {
                            -1 -> return
                            '"'.code -> skipQuotedString()
                            '{'.code -> {
                                depth++
                                next()
                            }
                            '}'.code -> {
                                depth--
                                next()
                            }
                            else -> next()
                        }
                    }
                }
                '['.code -> {
                    next()
                    var depth = 1
                    while (depth > 0 && !eof) {
                        when (peek()) {
                            -1 -> return
                            '"'.code -> skipQuotedString()
                            '['.code -> {
                                depth++
                                next()
                            }
                            ']'.code -> {
                                depth--
                                next()
                            }
                            else -> next()
                        }
                    }
                }
                else -> {
                    while (true) {
                        val c = peek()
                        if (c == -1) break
                        val ch = c.toChar()
                        if (ch == ']' || ch == ',' || ch == '}' || ch.isWhitespace()) break
                        next()
                    }
                }
            }
        }
    }

    val vocabSize: Int get() = scores.size
    val pairSeparatorCount: Int get() = pairMiddleSepIds.size

    fun encodeSingle(
        text: String,
        maxLength: Int = DEFAULT_MAX_LENGTH
    ): EncodedPair {
        val contentIds = encodeText(text).toMutableList()
        val specialTokenCount = singleStartIds.size + singleEndIds.size
        val budget = (maxLength - specialTokenCount).coerceAtLeast(0)
        while (contentIds.size > budget && contentIds.isNotEmpty()) {
            contentIds.removeAt(contentIds.lastIndex)
        }

        val totalLen = contentIds.size + specialTokenCount
        val ids = LongArray(totalLen)
        val mask = LongArray(totalLen) { 1L }
        val typeIds = LongArray(totalLen)

        var idx = 0
        for (i in singleStartIds.indices) {
            ids[idx] = singleStartIds[i].toLong()
            typeIds[idx++] = singleStartTypeIds[i].toLong()
        }
        for (t in contentIds) {
            ids[idx] = t.toLong()
            typeIds[idx++] = segmentATypeId.toLong()
        }
        for (i in singleEndIds.indices) {
            ids[idx] = singleEndIds[i].toLong()
            typeIds[idx++] = singleEndTypeIds[i].toLong()
        }
        return EncodedPair(inputIds = ids, attentionMask = mask, tokenTypeIds = typeIds)
    }

    fun encodePair(
        premise: String,
        hypothesis: String,
        maxLength: Int = DEFAULT_MAX_LENGTH
    ): EncodedPair {
        val premiseIds = encodeText(premise).toMutableList()
        val hypothesisIds = encodeText(hypothesis).toMutableList()

        val specialTokenCount = 1 + pairMiddleSepIds.size + pairEndSepIds.size
        val budget = (maxLength - specialTokenCount).coerceAtLeast(0)
        while (premiseIds.size + hypothesisIds.size > budget) {
            if (premiseIds.size >= hypothesisIds.size && premiseIds.isNotEmpty()) {
                premiseIds.removeAt(premiseIds.lastIndex)
            } else if (hypothesisIds.isNotEmpty()) {
                hypothesisIds.removeAt(hypothesisIds.lastIndex)
            } else {
                break
            }
        }

        val totalLen = premiseIds.size + hypothesisIds.size + specialTokenCount
        val ids = LongArray(totalLen)
        val mask = LongArray(totalLen) { 1L }
        val typeIds = LongArray(totalLen)

        var idx = 0
        ids[idx] = bosId.toLong()
        typeIds[idx++] = segmentATypeId.toLong()

        for (t in premiseIds) {
            ids[idx] = t.toLong()
            typeIds[idx++] = segmentATypeId.toLong()
        }
        for (i in pairMiddleSepIds.indices) {
            ids[idx] = pairMiddleSepIds[i].toLong()
            typeIds[idx++] = middleSepTypeIds[i].toLong()
        }
        for (t in hypothesisIds) {
            ids[idx] = t.toLong()
            typeIds[idx++] = segmentBTypeId.toLong()
        }
        for (i in pairEndSepIds.indices) {
            ids[idx] = pairEndSepIds[i].toLong()
            typeIds[idx++] = endSepTypeIds[i].toLong()
        }

        return EncodedPair(inputIds = ids, attentionMask = mask, tokenTypeIds = typeIds)
    }

    fun encodeText(rawText: String): List<Int> {
        val words = splitNormalizedWords(rawText)
        if (words.isEmpty()) return emptyList()

        val result = ArrayList<Int>(words.size * 2)
        for (wordIdx in words.indices) {
            val word = words[wordIdx]
            if (splitOnMetaspace && word.indexOf(metaspaceReplacement) >= 0) {
                segmentWordWithMetaspace(word, isFirstWord = wordIdx == 0, out = result)
            } else {
                val shouldPrepend = when (prependScheme) {
                    "always" -> true
                    "first" -> wordIdx == 0
                    else -> false
                }
                val token = if (shouldPrepend) "$metaspaceReplacement$word" else word
                viterbiSegment(token, result)
            }
        }
        return result
    }

    private fun segmentWordWithMetaspace(word: String, isFirstWord: Boolean, out: MutableList<Int>) {
        var start = 0
        var firstChunk = true
        while (start < word.length) {
            val nextMeta = word.indexOf(metaspaceReplacement, start + 1)
            val end = if (nextMeta < 0) word.length else nextMeta
            val chunk = word.substring(start, end)
            val token = if (chunk.startsWith(metaspaceReplacement)) {
                chunk
            } else {
                val shouldPrepend = when (prependScheme) {
                    "always" -> true
                    "first" -> isFirstWord && firstChunk
                    else -> false
                }
                if (shouldPrepend) "$metaspaceReplacement$chunk" else chunk
            }
            viterbiSegment(token, out)
            firstChunk = false
            start = end
        }
    }

    private fun splitNormalizedWords(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC)
        val normalized = if (lowercase) nfkc.lowercase(Locale.ROOT) else nfkc
        val words = ArrayList<String>()
        val cur = StringBuilder()
        for (ch in normalized) {
            val isWs = ch.isWhitespace() || ch == '\u00A0' || ch == '\u2007' || ch == '\u202F'
            if (isWs) {
                if (cur.isNotEmpty()) {
                    words.add(cur.toString())
                    cur.setLength(0)
                }
            } else if (Character.getType(ch) != Character.CONTROL.toInt()) {
                cur.append(ch)
            }
        }
        if (cur.isNotEmpty()) {
            words.add(cur.toString())
        }
        return words
    }

    private fun viterbiSegment(token: String, out: MutableList<Int>) {
        val n = token.length
        if (n == 0) return

        val bestScore = DoubleArray(n + 1) { Double.NEGATIVE_INFINITY }
        val bestPrev = IntArray(n + 1) { -1 }
        val bestId = IntArray(n + 1) { unkId }
        val isUnkStep = BooleanArray(n + 1)
        bestScore[0] = 0.0

        for (i in 0 until n) {
            val base = bestScore[i]
            if (base == Double.NEGATIVE_INFINITY) continue

            var matchedAny = false
            val limit = minOf(n, i + maxPieceLen)
            for (end in (i + 1)..limit) {
                val sub = token.substring(i, end)
                val id = pieceToId[sub]
                if (id != null) {
                    matchedAny = true
                    val candidate = base + scores[id].toDouble()
                    if (candidate > bestScore[end]) {
                        bestScore[end] = candidate
                        bestPrev[end] = i
                        bestId[end] = id
                        isUnkStep[end] = false
                    }
                }
            }

            if (!matchedAny) {
                val charStep = if (Character.isHighSurrogate(token[i]) && i + 1 < n) 2 else 1
                val end = i + charStep
                val candidate = base + unkPenalty.toDouble()
                if (candidate > bestScore[end]) {
                    bestScore[end] = candidate
                    bestPrev[end] = i
                    bestId[end] = unkId
                    isUnkStep[end] = true
                }
            }
        }

        val reversedTokens = ArrayList<Pair<Int, String?>>()
        var cur = n
        while (cur > 0) {
            val prev = bestPrev[cur]
            if (prev < 0) break
            val unkSlice = if (isUnkStep[cur] && byteFallback) token.substring(prev, cur) else null
            reversedTokens.add(bestId[cur] to unkSlice)
            cur = prev
        }
        reversedTokens.reverse()

        var prevWasUnk = false
        for ((id, unkSlice) in reversedTokens) {
            if (unkSlice != null && byteFallback) {
                val bytes = unkSlice.toByteArray(Charsets.UTF_8)
                var allBytesMapped = true
                val byteIds = IntArray(bytes.size)
                for (bIdx in bytes.indices) {
                    val hex = String.format(Locale.US, "<0x%02X>", bytes[bIdx].toInt() and 0xFF)
                    val mapped = pieceToId[hex]
                    if (mapped == null) {
                        allBytesMapped = false
                        break
                    }
                    byteIds[bIdx] = mapped
                }
                if (allBytesMapped) {
                    for (bid in byteIds) out.add(bid)
                    prevWasUnk = false
                    continue
                }
            }
            if (id == unkId) {
                if (!prevWasUnk) {
                    out.add(unkId)
                    prevWasUnk = true
                }
            } else {
                out.add(id)
                prevWasUnk = false
            }
        }
    }
}
