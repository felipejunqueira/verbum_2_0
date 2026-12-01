package com.example.verbum.engine

import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.text.Normalizer

/**
 * Saída tokenizada pronta para tensores ONNX (`input_ids` e `attention_mask`).
 */
data class EncodedPair(
    val inputIds: LongArray,
    val attentionMask: LongArray
)

/**
 * Tokenizador SentencePiece Unigram (Viterbi DP) em Kotlin puro para modelos XLM-RoBERTa
 * (`multilingual-MiniLMv2-L6-mnli-xnli-ONNX`).
 *
 * Lê `tokenizer.json` em streaming real caractere-a-caractere via [BufferedReader]
 * (NUNCA carrega o arquivo de 16 MB inteiro como String em UTF-16 na Heap JVM),
 * evitando picos de 35–50 MB de RAM em aparelhos de 4 GB (ex.: Moto G30).
 */
class SentencePieceUnigramTokenizer private constructor(
    private val pieceToId: HashMap<String, Int>,
    private val scores: FloatArray,
    private val maxPieceLen: Int,
    private val unkId: Int = DEFAULT_UNK_ID,
    private val bosId: Int = DEFAULT_BOS_ID,
    private val eosId: Int = DEFAULT_EOS_ID,
    private val unkPenalty: Float = DEFAULT_UNK_PENALTY
) {
    companion object {
        private const val METASPACE = '\u2581'
        const val DEFAULT_BOS_ID = 0
        const val DEFAULT_PAD_ID = 1
        const val DEFAULT_EOS_ID = 2
        const val DEFAULT_UNK_ID = 3
        private const val DEFAULT_UNK_PENALTY = 10.0f
        const val DEFAULT_MAX_LENGTH = 256

        fun fromVocab(
            vocab: List<Pair<String, Float>>,
            unkId: Int = DEFAULT_UNK_ID,
            bosId: Int = DEFAULT_BOS_ID,
            eosId: Int = DEFAULT_EOS_ID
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
            return SentencePieceUnigramTokenizer(
                pieceToId = map,
                scores = scoreArr,
                maxPieceLen = maxLen,
                unkId = unkId,
                bosId = bosId,
                eosId = eosId,
                unkPenalty = minScore - DEFAULT_UNK_PENALTY
            )
        }

        /**
         * Parser em streaming real sobre `tokenizer.json` (buffer fixo de 64 KB, sem `readText()`).
         */
        fun fromTokenizerJson(file: File): SentencePieceUnigramTokenizer {
            val pieceToId = HashMap<String, Int>(300_000, 0.85f)
            val scoreList = ArrayList<Float>(250_016)
            var maxLen = 1
            var minScore = 0f
            var unkId = DEFAULT_UNK_ID

            BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8), 64 * 1024).use { reader ->
                val stream = CharStream(reader)
                // Avança até a chave "model" e captura "unk_id" e "vocab" sem alocar o arquivo inteiro
                if (!stream.seekKey("model")) {
                    throw IllegalArgumentException("Seção 'model' não encontrada em ${file.name}")
                }

                // Percorre até encontrar "vocab" (capturando "unk_id" se aparecer antes)
                var foundVocab = false
                while (!stream.eof) {
                    val ch = stream.nextNonWhitespace()
                    if (ch == -1) break
                    if (ch == '"'.code) {
                        val key = stream.readQuotedContent()
                        if (key == "unk_id") {
                            stream.skipUntilChar(':')
                            val parsed = stream.readNumberToken().toIntOrNull()
                            if (parsed != null) unkId = parsed
                        } else if (key == "vocab") {
                            foundVocab = true
                            break
                        }
                    }
                }
                require(foundVocab) { "Campo 'vocab' não encontrado em ${file.name}" }
                require(stream.skipUntilChar('[')) { "Array 'vocab' malformado em ${file.name}" }

                var id = 0
                while (!stream.eof) {
                    val ch = stream.nextNonWhitespace()
                    if (ch == -1 || ch == ']'.code) break
                    if (ch == ','.code) continue
                    if (ch != '['.code) continue

                    // Início de entrada [piece, score]
                    val quote = stream.nextNonWhitespace()
                    if (quote != '"'.code) {
                        stream.skipUntilChar(']')
                        continue
                    }
                    val piece = stream.readQuotedContent()
                    stream.skipUntilChar(',')
                    val score = stream.readNumberToken().toFloatOrNull() ?: 0f
                    if (stream.lastChar != ']'.code) {
                        stream.skipUntilChar(']')
                    }

                    pieceToId[piece] = id
                    scoreList.add(score)
                    if (piece.length > maxLen) maxLen = piece.length
                    if (score < minScore) minScore = score
                    id++
                }
            }

            val scoreArr = FloatArray(scoreList.size) { scoreList[it] }
            val bosId = pieceToId["<s>"] ?: DEFAULT_BOS_ID
            val eosId = pieceToId["</s>"] ?: DEFAULT_EOS_ID

            return SentencePieceUnigramTokenizer(
                pieceToId = pieceToId,
                scores = scoreArr,
                maxPieceLen = maxLen,
                unkId = unkId,
                bosId = bosId,
                eosId = eosId,
                unkPenalty = minScore - DEFAULT_UNK_PENALTY
            )
        }
    }

    private class CharStream(private val reader: BufferedReader) {
        var eof: Boolean = false
            private set
        var lastChar: Int = -1
            private set
        private val sb = StringBuilder(64)

        fun read(): Int {
            val c = reader.read()
            if (c == -1) eof = true
            lastChar = c
            return c
        }

        fun nextNonWhitespace(): Int {
            while (true) {
                val c = read()
                if (c == -1 || !c.toChar().isWhitespace()) return c
            }
        }

        fun skipUntilChar(target: Char): Boolean {
            val code = target.code
            while (true) {
                val c = read()
                if (c == -1) return false
                if (c == code) return true
            }
        }

        fun seekKey(targetKey: String): Boolean {
            while (!eof) {
                val c = read()
                if (c == '"'.code) {
                    val str = readQuotedContent()
                    if (str == targetKey) {
                        val next = nextNonWhitespace()
                        if (next == ':'.code) return true
                    }
                }
            }
            return false
        }

        fun readQuotedContent(): String {
            sb.setLength(0)
            while (true) {
                val c = read()
                if (c == -1 || c == '"'.code) break
                if (c == '\\'.code) {
                    val esc = read()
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
                            val h1 = read()
                            val h2 = read()
                            val h3 = read()
                            val h4 = read()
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

        fun readNumberToken(): String {
            sb.setLength(0)
            var c = nextNonWhitespace()
            while (c != -1) {
                val ch = c.toChar()
                if (ch == ']' || ch == ',' || ch == '}' || ch.isWhitespace()) break
                sb.append(ch)
                c = read()
            }
            return sb.toString()
        }
    }

    val vocabSize: Int get() = scores.size

    fun encodePair(
        premise: String,
        hypothesis: String,
        maxLength: Int = DEFAULT_MAX_LENGTH
    ): EncodedPair {
        val premiseIds = encodeText(premise).toMutableList()
        val hypothesisIds = encodeText(hypothesis).toMutableList()

        val budget = (maxLength - 4).coerceAtLeast(2)
        while (premiseIds.size + hypothesisIds.size > budget) {
            if (premiseIds.size >= hypothesisIds.size && premiseIds.isNotEmpty()) {
                premiseIds.removeAt(premiseIds.lastIndex)
            } else if (hypothesisIds.isNotEmpty()) {
                hypothesisIds.removeAt(hypothesisIds.lastIndex)
            } else {
                break
            }
        }

        val totalLen = premiseIds.size + hypothesisIds.size + 4
        val ids = LongArray(totalLen)
        val mask = LongArray(totalLen) { 1L }

        var idx = 0
        ids[idx++] = bosId.toLong()
        for (t in premiseIds) ids[idx++] = t.toLong()
        ids[idx++] = eosId.toLong()
        ids[idx++] = eosId.toLong()
        for (t in hypothesisIds) ids[idx++] = t.toLong()
        ids[idx] = eosId.toLong()

        return EncodedPair(inputIds = ids, attentionMask = mask)
    }

    fun encodeText(rawText: String): List<Int> {
        val normalized = normalizeForSentencePiece(rawText)
        if (normalized.isEmpty()) return emptyList()

        val words = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val result = ArrayList<Int>(words.size * 2)
        for (word in words) {
            viterbiSegment("$METASPACE$word", result)
        }
        return result
    }

    private fun normalizeForSentencePiece(text: String): String {
        val nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC)
        return nfkc
            .replace('\u00A0', ' ')
            .replace(Regex("[\\p{Cc}&&[^\\t\\n\\r]]"), "")
            .trim()
    }

    private fun viterbiSegment(token: String, out: MutableList<Int>) {
        val n = token.length
        if (n == 0) return

        val bestScore = DoubleArray(n + 1) { Double.NEGATIVE_INFINITY }
        val bestPrev = IntArray(n + 1) { -1 }
        val bestId = IntArray(n + 1) { unkId }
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
                }
            }
        }

        val reversed = ArrayList<Int>()
        var cur = n
        while (cur > 0) {
            val prev = bestPrev[cur]
            if (prev < 0) break
            reversed.add(bestId[cur])
            cur = prev
        }
        reversed.reverse()

        var prevWasUnk = false
        for (id in reversed) {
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
