package bo.edu.ucb.encuentra.core.scheduler

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import bo.edu.ucb.encuentra.core.domain.repository.UploadScheduler
import java.util.concurrent.TimeUnit

/**
 * W01 · OneTimeWorkRequest al encolar algo (con red, backoff exponencial) + PeriodicWorkRequest de respaldo cada 6 h.
 * El one-time espera unos segundos: si la app está abierta y con red, la sincronización normal suele confirmar antes
 * y el worker no encuentra nada pendiente.
 */
class WorkManagerUploadScheduler(context: Context) : UploadScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    private val network = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun enqueueUpload() {
        val request = OneTimeWorkRequestBuilder<SyncPendingWorker>()
            .setConstraints(network)
            .setInitialDelay(INITIAL_DELAY_SECONDS, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        // KEEP: si ya hay una subida programada, esa misma se encarga de todo lo pendiente.
        workManager.enqueueUniqueWork(WORK_NAME_ONCE, ExistingWorkPolicy.KEEP, request)
    }

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<SyncPendingWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(network)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_NAME_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val WORK_NAME_ONCE = "syncPendingOnce"
        const val WORK_NAME_PERIODIC = "syncPendingPeriodic"
        const val INITIAL_DELAY_SECONDS = 20L
        const val BACKOFF_SECONDS = 30L
        const val INTERVAL_HOURS = 6L
    }
}
