package com.example.verbum.data

import com.example.verbum.model.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Repositório do Guia Teológico Temático Offline.
 * Fornece respostas didáticas estruturadas por tópicos sobre as profecias bíblicas de Daniel e Apocalipse.
 */
class ChatMentorRepository {

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome_1",
                isFromUser = false,
                text = "Graça e paz, jovem pesquisador da profecia! 🕊️ Sou Elias, seu Mentor Bíblico. Estou aqui para decifrar visões, símbolos e datas proféticas de Daniel e Apocalipse com você. O que gostaria de explorar hoje?",
                biblicalReferences = listOf("Dn 12:4", "Ap 1:3")
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    val suggestedQuestions = listOf(
        "Quem é a pedra que atinge a estátua em Daniel 2?",
        "O que significam as 2300 tardes e manhãs?",
        "Por que os 3 hebreus foram para a fornalha ardente?",
        "Qual é o remédio de Cristo para a igreja de Laodiceia?",
        "O que significa a hora do Seu juízo em Apocalipse 14?",
        "Como será a vida dos salvos na Nova Jerusalém?"
    )

    fun sendUserMessage(text: String) {
        if (text.isBlank()) return

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isFromUser = true,
            text = text.trim()
        )

        val mentorReply = generateMentorResponse(text.trim())

        _messages.update { current ->
            current + userMsg + mentorReply
        }
    }

    private fun generateMentorResponse(query: String): ChatMessage {
        val q = query.lowercase()

        return when {
            q.contains("pedra") || q.contains("estatua") || q.contains("daniel 2") || q.contains("ouro") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "A estátua de Daniel 2 é a espinha dorsal de toda a profecia bíblica! A cabeça de ouro era Babilônia, seguida pela Média-Pérsia (prata), Grécia (bronze), Roma (ferro) e os reinos divididos da Europa (ferro e barro). A Pedra cortada sem o auxílio de mãos humanas representa a Segunda Vinda de Jesus Cristo e o Seu Reino Eterno, que jamais passará a outro povo e encherá toda a Terra!",
                    biblicalReferences = listOf("Dn 2:34-35", "Dn 2:44-45", "Lc 20:18")
                )
            }
            q.contains("2300") || q.contains("tardes e manhas") || q.contains("1844") || q.contains("santuario") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "As 2300 tardes e manhãs de Daniel 8:14 formam a mais longa profecia de tempo da Bíblia! Aplicando o princípio dia-ano (Ezequiel 4:6), ela iniciou no outono de 457 a.C. com o decreto de Artaxerxes e terminou no outono de 1844 d.C. Nesse momento, Jesus iniciou no Santuário Celestial o Juízo Investigativo (o antítipo do Dia da Expiação / Yom Kippur), purificando os registros dos santos antes de Seu regresso triunfal!",
                    biblicalReferences = listOf("Dn 8:14", "Dn 9:25", "Hb 9:23-24", "Lv 16")
                )
            }
            q.contains("fornalha") || q.contains("sadraque") || q.contains("ouro") && q.contains("adorar") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "Sadraque, Mesaque e Abede-Nego nos ensinam o valor eterno da integridade! Quando o rei exigiu adoração à imagem de ouro na planície de Dura, eles escolheram a morte a transgredir o Decálogo. E na fornalha aquecida 7 vezes, o próprio Filho de Deus Se uniu a eles no meio do fogo! O fogo apenas destruiu suas correntes; eles saíram ilesos, provando que Deus nunca abandona Seus fiéis na hora da prova.",
                    biblicalReferences = listOf("Dn 3:16-18", "Dn 3:25", "Is 43:2")
                )
            }
            q.contains("igreja") || q.contains("laodiceia") || q.contains("efeso") || q.contains("sete igrejas") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "As sete igrejas de Apocalipse 2 e 3 descrevem tanto congregações históricas quanto as sete épocas do cristianismo. Laodiceia representa a igreja do tempo do fim: orgulhosa de seus bens, mas espiritualmente cega e morna. Cristo, como Testemunha Fiel, não a condena sem dar a cura: Ele nos oferece 'ouro provado no fogo' (a fé viva que opera pelo amor), 'vestiduras brancas' (Sua justiça imaculada) e 'colírio' (o discernimento pelo Espírito Santo).",
                    biblicalReferences = listOf("Ap 2:1-5", "Ap 3:14-20", "Tg 2:5")
                )
            }
            q.contains("selos") || q.contains("cavalo") || q.contains("quatro cavaleiros") || q.contains("lisboa") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "Os Sete Selos mostram o evangelho em confronto com a história humana. O Cavalo Branco é a pureza do evangelho apostólico vencendo. Os cavalos Vermelho, Preto e Amarelo retratam a perseguição, corrupção da Palavra e morte espiritual. Já o sexto selo descreveu sinais literais na natureza: o grande Terremoto de Lisboa (1755), o Dia Escuro (1780) e a Queda das Estrelas (1833), anunciando a iminência do Dia do Senhor!",
                    biblicalReferences = listOf("Ap 6:1-17", "Jl 2:31", "Mt 24:29")
                )
            }
            q.contains("tres anjos") || q.contains("mensagens angelicas") || q.contains("marca da besta") || q.contains("juizo") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "As Três Mensagens Angélicas de Apocalipse 14 são o último apelo de Deus ao mundo! O 1º Anjo anuncia o evangelho eterno e a hora do juízo, chamando a adorar o Criador (Êxodo 20:8-11). O 2º Anjo proclama a queda de Babilônia espiritual. O 3º Anjo adverte contra receber a marca da besta. O versículo 12 conclui com a marca do povo fiel: 'Aqui está a paciência dos santos; aqui estão os que guardam os mandamentos de Deus e a fé de Jesus.'",
                    biblicalReferences = listOf("Ap 14:6-12", "Êx 20:8-11", "Ap 12:17")
                )
            }
            q.contains("nova jerusalem") || q.contains("ceu") || q.contains("vida eterna") || q.contains("lagrima") -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "A Nova Jerusalém é a consumação de todas as esperanças! Em Apocalipse 21, Deus promete habitar face a face conosco. 'E lhes enxugará dos olhos toda lágrima, e a morte já não existirá, já não haverá luto, nem pranto, nem dor, porque as primeiras coisas passaram.' Do trono de Deus manará o rio da água da vida cristalino, ladeado pela árvore da vida que cura as nações!",
                    biblicalReferences = listOf("Ap 21:1-5", "Ap 22:1-5", "1Co 2:9")
                )
            }
            else -> {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isFromUser = false,
                    text = "Excelente pergunta sobre as Sagradas Escrituras! Daniel e Apocalipse se complementam de forma harmônica: o que Daniel selou até ao tempo do fim (Dn 12:4), Cristo desvelou a João em Patmos (Ap 1:1). As profecias nos mostram que a história deste mundo não está à deriva; Deus tem as rédeas de todas as coisas em Suas mãos de amor!",
                    biblicalReferences = listOf("Dn 12:4", "Ap 1:1-3", "2Pe 1:19-21")
                )
            }
        }
    }
}
