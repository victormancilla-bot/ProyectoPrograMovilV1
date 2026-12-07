package bo.edu.ucb.encuentra.core.di

import bo.edu.ucb.encuentra.core.data.local.AppDatabase
import bo.edu.ucb.encuentra.core.data.local.SESSION_DATASTORE_FILE
import bo.edu.ucb.encuentra.core.data.local.createSessionDataStore
import bo.edu.ucb.encuentra.core.data.local.documentDirectory
import bo.edu.ucb.encuentra.core.data.local.getDatabaseBuilder
import bo.edu.ucb.encuentra.core.data.local.getRoomDatabase
import bo.edu.ucb.encuentra.core.data.IosLocalNotifier
import bo.edu.ucb.encuentra.core.domain.repository.AlwaysOnline
import bo.edu.ucb.encuentra.core.domain.repository.ConnectivityMonitor
import bo.edu.ucb.encuentra.core.domain.repository.LocalNotifier
import bo.edu.ucb.encuentra.core.domain.repository.NoUploadScheduler
import bo.edu.ucb.encuentra.core.domain.repository.UploadScheduler
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.data.IosPhotoCodec
import bo.edu.ucb.encuentra.core.data.iosPushMessaging
import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging
import bo.edu.ucb.encuentra.core.logs.LogSender
import bo.edu.ucb.encuentra.core.logs.LogUploadScheduler
import bo.edu.ucb.encuentra.core.logs.NoLogSender
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageAnalyzer
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.NoImageAnalyzer





import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<AppDatabase> { getRoomDatabase(getDatabaseBuilder()) }
    single { createSessionDataStore { documentDirectory() + "/" + SESSION_DATASTORE_FILE } }
    single<LocalNotifier> { IosLocalNotifier() }
    single<ConnectivityMonitor> { AlwaysOnline() }
    // W01: sin WorkManager en iOS; lo pendiente se sube al volver a abrir la app (la sincronización arranca sola).
    single<UploadScheduler> { NoUploadScheduler }
    single<PhotoCodec> { IosPhotoCodec() }
    single<PushMessaging> { iosPushMessaging() }
    // G01: el cliente gRPC de Wire usa OkHttp (solo JVM); en iOS los logs se guardan pero no se envían.
    single<LogSender> { NoLogSender }
    single<LogUploadScheduler> { LogUploadScheduler {} }
    // H02: sin ML Kit en iOS: categoría y color se eligen a mano (fallback manual).
    single<ImageAnalyzer> { NoImageAnalyzer }
}
