package bo.edu.ucb.encuentra.core.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import bo.edu.ucb.encuentra.core.data.sync.UploadPendingWritesUseCase
import bo.edu.ucb.encuentra.core.data.sync.UploadResult
import bo.edu.ucb.encuentra.core.util.AppErrors
import bo.edu.ucb.encuentra.core.util.safeCall

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * W01 · Sube lo que se guardó sin conexión (reportes, objetos, reclamos, coincidencias, auditoría) cuando vuelve la
 * red, aunque la app esté cerrada. Lo programa [WorkManagerUploadScheduler] con restricción de red.
 */
class SyncPendingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params), KoinComponent {

    private val upload: UploadPendingWritesUseCase by inject()

    override suspend fun doWork(): Result {
        val result = safeCall { upload() }.getOrElse { error ->
            Log.e(TAG, "Falló la subida diferida (intento ${runAttemptCount + 1})", error)
            AppErrors.report(error, "worker:syncPending")
            UploadResult.RETRY
        }
        Log.d(TAG, "Subida diferida: $result")
        return when (result) {
            UploadResult.DONE, UploadResult.SIGNED_OUT -> Result.success()
            // Backoff exponencial (lo define el request): 30 s, 1 min, 2 min...
            UploadResult.RETRY -> Result.retry()
        }
    }

    private companion object {
        const val TAG = "UcbSync"
    }
}
