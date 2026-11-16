package com.example.verbum

import android.content.Context
import com.example.verbum.data.ChatMentorRepository
import com.example.verbum.data.CurriculumRepository
import com.example.verbum.data.UserProgressRepository
import com.example.verbum.engine.HybridAiEngine

/**
 * Contêiner singleton de dependências do Verbum 2.0.
 * Garante instância única compartilhada de progresso, currículo, motor Orbis-4/MediaPipe e chat,
 * preservando fallbacks seguros quando executado sem Context em testes unitários ou Previews.
 */
object VerbumApp {

    private const val PREFS_NAME = "verbum_progress_prefs"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var _progressRepository: UserProgressRepository? = null

    @Volatile
    private var _curriculumRepository: CurriculumRepository? = null

    @Volatile
    private var _aiEngine: HybridAiEngine? = null

    @Volatile
    private var _chatMentorRepository: ChatMentorRepository? = null

    fun init(context: Context) {
        val ctx = context.applicationContext
        if (appContext === ctx && _aiEngine != null) return
        synchronized(this) {
            appContext = ctx
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val progressRepo = UserProgressRepository(prefs)
            val curriculumRepo = CurriculumRepository()
            val engine = HybridAiEngine(ctx)
            val mentorRepo = ChatMentorRepository(ctx, engine)

            _progressRepository = progressRepo
            _curriculumRepository = curriculumRepo
            _aiEngine = engine
            _chatMentorRepository = mentorRepo
        }
    }

    val progressRepository: UserProgressRepository
        get() = _progressRepository ?: synchronized(this) {
            _progressRepository ?: UserProgressRepository(
                appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ).also { _progressRepository = it }
        }

    val curriculumRepository: CurriculumRepository
        get() = _curriculumRepository ?: synchronized(this) {
            _curriculumRepository ?: CurriculumRepository().also { _curriculumRepository = it }
        }

    val aiEngine: HybridAiEngine
        get() = _aiEngine ?: synchronized(this) {
            _aiEngine ?: (appContext?.let { HybridAiEngine(it) } ?: HybridAiEngine())
                .also { _aiEngine = it }
        }

    val chatMentorRepository: ChatMentorRepository
        get() = _chatMentorRepository ?: synchronized(this) {
            _chatMentorRepository ?: ChatMentorRepository(appContext, aiEngine)
                .also { _chatMentorRepository = it }
        }
}
