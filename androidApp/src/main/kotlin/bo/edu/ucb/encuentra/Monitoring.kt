package bo.edu.ucb.encuentra

import android.app.Application
import android.util.Log
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import bo.edu.ucb.encuentra.core.util.AppErrors
import io.sentry.Sentry
import io.sentry.android.core.SentryAndroid

/**
 * F07 · Datos del flavor para el código común y monitoreo con Sentry. Sin DSN (local.properties vacío) Sentry no se
 * inicia y los errores solo van al log.
 */
internal fun Application.setUpEnvironmentAndMonitoring() {
    AppEnvironment.current = AppEnvironment(
        flavor = BuildConfig.FLAVOR,
        debugHub = BuildConfig.DEBUG_HUB,
        logsUrl = BuildConfig.LOGS_URL,
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE.toLong()
    )
    if (BuildConfig.SENTRY_DSN.isBlank()) {
        Log.i("UcbSentry", "Sentry desactivado: falta SENTRY_DSN en local.properties")
        return
    }
    SentryAndroid.init(this) { options ->
        options.dsn = BuildConfig.SENTRY_DSN
        options.environment = BuildConfig.FLAVOR
        options.release = "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
        // Privacidad (S04): sin datos personales por defecto.
        options.isSendDefaultPii = false
        options.tracesSampleRate = if (BuildConfig.FLAVOR == "dev") 1.0 else 0.2
    }
    // Las caídas las captura Sentry solo; los errores manejados llegan por AppErrors.
    AppErrors.addReporter { error, where -> Sentry.captureException(error) { scope -> scope.setTag("where", where) } }
}
