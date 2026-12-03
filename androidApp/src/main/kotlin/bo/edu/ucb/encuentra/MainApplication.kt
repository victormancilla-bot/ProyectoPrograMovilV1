package bo.edu.ucb.encuentra

import android.app.Application
import bo.edu.ucb.encuentra.core.scheduler.RetentionScheduler
import bo.edu.ucb.encuentra.core.scheduler.WorkManagerUploadScheduler
import bo.edu.ucb.encuentra.core.scheduler.RemoteEventsWorker
import bo.edu.ucb.encuentra.core.scheduler.WorkManagerLogScheduler




import bo.edu.ucb.encuentra.di.initKoinAndroid

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // F07: flavor, menú de desarrollo y Sentry, antes que todo lo demás.
        setUpEnvironmentAndMonitoring()
        initKoinAndroid(this)


        // D04: chequeo diario de retención (WorkManager). Para probar sin esperar un día:
        // RetentionScheduler(this).runOnce()
        RetentionScheduler(this).scheduleDaily()

        // W01: respaldo cada 6 h para subir lo que quedó pendiente sin conexión.
        WorkManagerUploadScheduler(this).schedulePeriodic()

        // N03: con la app cerrada, revisa cada 15 min si llegaron avisos (Plan B del push de servidor).
        RemoteEventsWorker.schedule(this)

        // G01: envío de logs por lotes cada hora (AppLogger ya recibe los errores, ver initKoinAndroid).
        WorkManagerLogScheduler(this).schedulePeriodic()
    }
}
