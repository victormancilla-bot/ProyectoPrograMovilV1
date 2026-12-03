package bo.edu.ucb.encuentra.core.util

import kotlin.coroutines.cancellation.CancellationException

/** F07 · Datos del build que el código común necesita (los pone MainApplication desde el BuildConfig del flavor). */
data class AppEnvironment(
    val flavor: String = "dev",
    /** Menú de desarrollo (DevMenu y demo del Design System): solo en dev. */
    val debugHub: Boolean = true,
    /** Servidor LogService (gRPC, G01). Vacío = no se envían logs. */
    val logsUrl: String = "",
    val versionName: String = "",
    val versionCode: Long = 0
) {
    companion object {
        var current = AppEnvironment()
    }
}

/** Destino de los errores: Sentry en Android (F07), el log remoto de G01, o la consola. */
fun interface ErrorReporter {
    fun report(error: Throwable, where: String)
}

/**
 * F07 · Único punto por donde pasan los errores inesperados de la app (sincronización, workers, Firebase, cámara…).
 * Los esperados (sin internet, formulario inválido) se manejan con Result y no llegan aquí.
 */
object AppErrors {
    private val reporters = mutableListOf<ErrorReporter>(ErrorReporter { e, where -> println("UcbError [$where]: $e") })

    fun addReporter(reporter: ErrorReporter) {
        reporters += reporter
    }

    fun report(error: Throwable, where: String) {
        if (error is CancellationException) return
        reporters.forEach { reporter -> runCatching { reporter.report(error, where) } }
    }
}
