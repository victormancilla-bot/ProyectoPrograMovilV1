package bo.edu.ucb.encuentra

import android.app.Application
import bo.edu.ucb.encuentra.core.scheduler.RetentionScheduler
import bo.edu.ucb.encuentra.core.scheduler.WorkManagerUploadScheduler

import bo.edu.ucb.encuentra.di.initKoinAndroid

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinAndroid(this)

        // D04: chequeo diario de retención (WorkManager). Para probar sin esperar un día:
        // RetentionScheduler(this).runOnce()
        RetentionScheduler(this).scheduleDaily()

        // W01: respaldo cada 6 h para subir lo que quedó pendiente sin conexión.
        WorkManagerUploadScheduler(this).schedulePeriodic()
    }
}
