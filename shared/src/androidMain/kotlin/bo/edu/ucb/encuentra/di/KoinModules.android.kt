package bo.edu.ucb.encuentra.di

import android.content.Context
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.mp.KoinPlatform
import bo.edu.ucb.encuentra.core.logs.AppLogger
import bo.edu.ucb.encuentra.core.util.AppErrors


fun initKoinAndroid(context: Context) {
    initKoin {
        androidLogger()
        androidContext(context)
    }
    // G01: los errores reportados con AppErrors (F07) también quedan en el log remoto (gRPC).
    AppErrors.addReporter(KoinPlatform.getKoin().get<AppLogger>())

}
