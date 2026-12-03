package bo.edu.ucb.encuentra.core.di

import android.content.Context
import bo.edu.ucb.encuentra.core.data.AndroidConnectivityMonitor
import bo.edu.ucb.encuentra.core.data.AndroidLocalNotifier
import bo.edu.ucb.encuentra.core.data.local.AppDatabase
import bo.edu.ucb.encuentra.core.data.local.SESSION_DATASTORE_FILE
import bo.edu.ucb.encuentra.core.data.local.createSessionDataStore
import bo.edu.ucb.encuentra.core.data.local.getDatabaseBuilder
import bo.edu.ucb.encuentra.core.data.local.getRoomDatabase
import bo.edu.ucb.encuentra.core.domain.repository.ConnectivityMonitor
import bo.edu.ucb.encuentra.core.domain.repository.LocalNotifier
import bo.edu.ucb.encuentra.core.domain.repository.UploadScheduler
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging
import bo.edu.ucb.encuentra.core.push.AndroidPushMessaging
import bo.edu.ucb.encuentra.core.logs.GrpcLogSender
import bo.edu.ucb.encuentra.core.logs.LogSender
import bo.edu.ucb.encuentra.core.logs.LogUploadScheduler
import bo.edu.ucb.encuentra.core.logs.NoLogSender
import bo.edu.ucb.encuentra.core.scheduler.WorkManagerLogScheduler
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import bo.edu.ucb.encuentra.core.vision.MlKitImageAnalyzer
import bo.edu.ucb.encuentra.core.vision.MlKitPhotoRedactor
import bo.edu.ucb.encuentra.core.domain.repository.PhotoRedactor

import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageAnalyzer



import bo.edu.ucb.encuentra.core.data.AndroidPhotoCodec

import bo.edu.ucb.encuentra.core.scheduler.WorkManagerUploadScheduler

import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<AppDatabase> { getRoomDatabase(getDatabaseBuilder(get())) }
    single { createSessionDataStore { get<Context>().filesDir.resolve(SESSION_DATASTORE_FILE).absolutePath } }
    // N01: notificaciones del sistema con canales.
    single<LocalNotifier> { AndroidLocalNotifier(get()) }
    // F11: banner sin conexión.
    single<ConnectivityMonitor> { AndroidConnectivityMonitor(get()) }
    // W01: subida diferida con WorkManager.
    single<UploadScheduler> { WorkManagerUploadScheduler(get()) }
    // H06: fotos reducidas para subir a Firestore.
    single<PhotoCodec> { AndroidPhotoCodec(get()) }
    // N02: Firebase Cloud Messaging.
    single<PushMessaging> { AndroidPushMessaging() }
    // G01: logs por gRPC (URL del flavor, F07). Sin URL no se envían.
    single<LogSender> { AppEnvironment.current.logsUrl.takeIf { it.isNotBlank() }?.let(::GrpcLogSender) ?: NoLogSender }
    single<LogUploadScheduler> { WorkManagerLogScheduler(get()) }
    // H02: ML Kit Image Labeling.
    single<ImageAnalyzer> { MlKitImageAnalyzer(get()) }
    // S06: texto sensible difuminado en la miniatura pública.
    single<PhotoRedactor> { MlKitPhotoRedactor(get()) }
}
