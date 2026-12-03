package bo.edu.ucb.encuentra.core.scheduler

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import bo.edu.ucb.encuentra.core.logs.LogUploadResult
import bo.edu.ucb.encuentra.core.logs.LogUploadScheduler
import bo.edu.ucb.encuentra.core.logs.UploadLogsUseCase
import bo.edu.ucb.encuentra.core.util.safeCall
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/** G01 · Envía el buffer de logs por lotes cuando hay red; reintenta con backoff si el servidor no responde. */
class LogUploadWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params), KoinComponent {

    private val upload: UploadLogsUseCase by inject()

    override suspend fun doWork(): Result {
        val result = safeCall { upload() }.getOrDefault(LogUploadResult.RETRY)
        Log.d(TAG, "Envío de logs: $result")
        return if (result == LogUploadResult.RETRY && runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.success()
    }

    private companion object {
        const val TAG = "UcbLogs"
        const val MAX_ATTEMPTS = 5
    }
}

class WorkManagerLogScheduler(context: Context) : LogUploadScheduler {
    private val workManager = WorkManager.getInstance(context.applicationContext)
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    override fun enqueue() {
        val request = OneTimeWorkRequestBuilder<LogUploadWorker>()
            .setConstraints(network)
            .setInitialDelay(DELAY_SECONDS, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(ONCE, ExistingWorkPolicy.KEEP, request)
    }

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<LogUploadWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(network)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val ONCE = "logUploadOnce"
        const val PERIODIC = "logUploadPeriodic"
        const val DELAY_SECONDS = 30L
        const val BACKOFF_SECONDS = 60L
        const val INTERVAL_HOURS = 1L
    }
}
