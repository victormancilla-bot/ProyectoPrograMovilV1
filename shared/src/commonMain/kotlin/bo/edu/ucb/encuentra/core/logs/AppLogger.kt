package bo.edu.ucb.encuentra.core.logs

import bo.edu.ucb.encuentra.core.data.local.dao.AppLogDao
import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import bo.edu.ucb.encuentra.core.util.ErrorReporter
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Clock

enum class LogLevel { ERROR, WARN, INFO }

/** G01 · Envía un lote al servidor. true si el servidor lo recibió. */
fun interface LogSender {
    suspend fun send(logs: List<AppLogEntity>): Boolean
}

/** Sin servidor configurado (LOGS_URL vacío, iOS o tests): no se envía y el buffer se recorta. */
val NoLogSender = LogSender { false }

/** Pide el envío en segundo plano (WorkManager en Android). */
fun interface LogUploadScheduler {
    fun enqueue()
}

/**
 * G01 · Logger común: nivel, tag, mensaje, stacktrace, usuario y versión (la versión y el flavor salen de
 * [AppEnvironment] al enviar). Guarda en Room y pide el envío por lotes; también recibe los errores de [AppErrors]
 * de F07 (es un [ErrorReporter]).
 */
class AppLogger(
    private val dao: AppLogDao,
    private val session: SessionRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val scheduler: LogUploadScheduler
) : ErrorReporter {

    fun log(level: LogLevel, tag: String, message: String, error: Throwable? = null) {
        val entry = AppLogEntity(
            level = level.name,
            tag = tag.take(MAX_TAG),
            message = message.take(MAX_MESSAGE),
            stacktrace = error?.stackTraceToString()?.take(MAX_STACK).orEmpty(),
            userId = session.getCurrentUser()?.id.orEmpty(),
            at = clock.now().toEpochMilliseconds()
        )
        scope.launch {
            safeCall {
                dao.insert(entry)
                dao.trimTo(MAX_BUFFER)
            }
            // Los errores se envían pronto; los eventos esperan al envío periódico.
            if (level == LogLevel.ERROR) scheduler.enqueue()
        }
    }

    fun event(tag: String, message: String) = log(LogLevel.INFO, tag, message)

    override fun report(error: Throwable, where: String) =
        log(LogLevel.ERROR, where, error.message ?: error::class.simpleName.orEmpty(), error)

    companion object {
        const val MAX_BUFFER = 500
        const val MAX_TAG = 60
        const val MAX_MESSAGE = 1000
        const val MAX_STACK = 8000
    }
}

enum class LogUploadResult { SENT, NOTHING, RETRY }

/** G01 · Lo que hace el worker: envía de a [BATCH] y borra lo confirmado. */
class UploadLogsUseCase(private val dao: AppLogDao, private val sender: LogSender) {
    suspend operator fun invoke(): LogUploadResult {
        var sent = 0
        while (true) {
            val batch = dao.oldest(BATCH)
            if (batch.isEmpty()) break
            val ok = safeCall { sender.send(batch) }.getOrDefault(false)
            if (!ok) return if (sent == 0) LogUploadResult.RETRY else LogUploadResult.SENT
            dao.deleteByIds(batch.map { it.id })
            sent += batch.size
            if (batch.size < BATCH) break
        }
        return if (sent > 0) LogUploadResult.SENT else LogUploadResult.NOTHING
    }

    companion object {
        const val BATCH = 100
    }
}
