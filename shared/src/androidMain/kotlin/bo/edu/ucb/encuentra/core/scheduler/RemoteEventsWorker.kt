package bo.edu.ucb.encuentra.core.scheduler

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import bo.edu.ucb.encuentra.core.data.sync.PullRemoteEventsUseCase
import bo.edu.ucb.encuentra.core.util.AppErrors
import bo.edu.ucb.encuentra.core.util.safeCall

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * N03 · Plan B del push con la app cerrada: cada 15 min (el mínimo de WorkManager) y con red, abre la
 * sincronización unos segundos para bajar lo nuevo (coincidencias, reclamos, avisos) y muestra las notificaciones
 * que llegaron. Con la app abierta lo hacen los listeners al instante.
 */
class RemoteEventsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params), KoinComponent {

    private val pull: PullRemoteEventsUseCase by inject()

    override suspend fun doWork(): Result {
        safeCall { pull() }
            .onSuccess { synced -> Log.d(TAG, if (synced) "Eventos remotos revisados" else "Sin sesión de Firebase") }
            .onFailure {
                Log.w(TAG, "No se pudieron revisar los eventos remotos", it)
                AppErrors.report(it, "worker:remoteEvents")
            }
        return Result.success()
    }

    companion object {
        private const val TAG = "UcbSync"
        private const val WORK_NAME = "remoteEventsPeriodic"
        private const val INTERVAL_MINUTES = 15L

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RemoteEventsWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
