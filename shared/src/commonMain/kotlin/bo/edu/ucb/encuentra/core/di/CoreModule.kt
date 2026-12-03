package bo.edu.ucb.encuentra.core.di

import bo.edu.ucb.encuentra.core.data.FoundItemLifecycleRepositoryImpl
import bo.edu.ucb.encuentra.core.data.RoomAuditRecorder
import bo.edu.ucb.encuentra.core.data.DataStorePreferencesRepository
import bo.edu.ucb.encuentra.core.data.remote.FirebaseRemoteAuth
import bo.edu.ucb.encuentra.core.data.remote.FirestoreCollection
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemDto
import bo.edu.ucb.encuentra.core.data.remote.dto.LostReportDto
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.sync.FirestoreRemoteSync
import bo.edu.ucb.encuentra.core.data.sync.FirestoreActivitySync
import bo.edu.ucb.encuentra.core.data.sync.CompositeRemoteSync
import bo.edu.ucb.encuentra.core.data.sync.FirestoreUploaders
import bo.edu.ucb.encuentra.core.logs.AppLogger
import bo.edu.ucb.encuentra.core.logs.UploadLogsUseCase

import bo.edu.ucb.encuentra.core.data.sync.FirestoreNotificationOutbox
import bo.edu.ucb.encuentra.core.data.sync.NotificationSync
import bo.edu.ucb.encuentra.core.data.sync.PullRemoteEventsUseCase
import bo.edu.ucb.encuentra.core.data.local.dao.AppNotificationDao
import bo.edu.ucb.encuentra.core.data.remote.dto.NotificationDto
import bo.edu.ucb.encuentra.core.domain.repository.NotificationOutbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

import bo.edu.ucb.encuentra.core.data.photos.OkioPhotoFiles
import bo.edu.ucb.encuentra.core.data.photos.PhotoDto
import bo.edu.ucb.encuentra.core.data.photos.PhotoRef
import bo.edu.ucb.encuentra.core.data.photos.PhotoUploadSync
import bo.edu.ucb.encuentra.core.data.photos.RemotePhotoLoader
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.domain.repository.PhotoFiles
import bo.edu.ucb.encuentra.core.domain.repository.PhotoRedactor

import bo.edu.ucb.encuentra.core.presentation.platformFileSystem

import bo.edu.ucb.encuentra.core.data.sync.PendingStore
import bo.edu.ucb.encuentra.core.data.sync.RoomPendingQueue
import bo.edu.ucb.encuentra.core.data.sync.UploadPendingWritesUseCase

import bo.edu.ucb.encuentra.core.data.local.dao.AuditLogDao
import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.MatchDao
import bo.edu.ucb.encuentra.core.data.remote.dto.AuditLogDto
import bo.edu.ucb.encuentra.core.data.remote.dto.ClaimDto
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemSecretDto
import bo.edu.ucb.encuentra.core.data.remote.dto.MatchDto
import bo.edu.ucb.encuentra.core.data.remote.dto.PublicFoundItemDto

import bo.edu.ucb.encuentra.core.data.sync.LocalTable
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.data.remote.FirestoreUserStore
import bo.edu.ucb.encuentra.core.data.RoomNotificationRepository
import bo.edu.ucb.encuentra.core.data.RoomTransactionRunner
import bo.edu.ucb.encuentra.core.data.SessionRepositoryImpl
import bo.edu.ucb.encuentra.core.data.UserRepositoryImpl
import bo.edu.ucb.encuentra.core.data.local.AppDatabase
import bo.edu.ucb.encuentra.core.data.remoteconfig.AppConfigRepositoryImpl
import bo.edu.ucb.encuentra.core.data.remoteconfig.FirebaseRemoteConfigDataSource
import bo.edu.ucb.encuentra.core.data.remoteconfig.RemoteConfigDataSource
import bo.edu.ucb.encuentra.core.domain.repository.AppConfigRepository
import bo.edu.ucb.encuentra.core.domain.repository.CapturedPhotosStore
import bo.edu.ucb.encuentra.core.data.push.FcmPushTokenRegistry
import bo.edu.ucb.encuentra.core.data.push.PushRegistrationSync
import bo.edu.ucb.encuentra.core.data.push.PushTokenDto
import bo.edu.ucb.encuentra.core.domain.model.Campus

import bo.edu.ucb.encuentra.core.domain.repository.NotificationRepository
import bo.edu.ucb.encuentra.core.domain.repository.PreferencesRepository
import bo.edu.ucb.encuentra.core.domain.repository.PushTokenRegistry
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteUserStore
import bo.edu.ucb.encuentra.core.domain.usecase.GetAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.RefreshAppConfigUseCase
import bo.edu.ucb.encuentra.core.data.local.seed.DatabaseSeeder
import bo.edu.ucb.encuentra.core.domain.repository.AuditRecorder
import bo.edu.ucb.encuentra.core.domain.repository.FoundItemLifecycleRepository
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.domain.repository.TransactionRunner
import bo.edu.ucb.encuentra.core.domain.repository.UserRepository
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.GetContactPhoneUseCase
import bo.edu.ucb.encuentra.core.presentation.UserMessages
import bo.edu.ucb.encuentra.core.presentation.UserMessenger
import bo.edu.ucb.encuentra.core.domain.usecase.NotificationCenter
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveDevicePreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveUserPreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SaveContactPhoneUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetLanguageUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetNotificationPreferenceUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetThemeUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.ChangeItemStatusUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.ClaimItemUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.DeliverItemUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.DiscardItemUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.DonateItemUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.MoveCustodyUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.ObserveCustodyHistoryUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.ReleaseItemUseCase
import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Clock

// Lo que comparten todas las features: sesión persistente del usuario y los DAOs de Room (AppDatabase viene de platformModule).
val coreModule = module {
    single<SessionRepository> { SessionRepositoryImpl(get(), get()) }
    single<UserRepository> { UserRepositoryImpl(get()) }
    singleOf(::GetCurrentUserUseCase)
    singleOf(::RestoreSessionUseCase)

    // Configuración remota (F08): un solo data source de Remote Config para toda la app (también el matching).
    single<RemoteConfigDataSource> { FirebaseRemoteConfigDataSource() }
    single<AppConfigRepository> { AppConfigRepositoryImpl(get()) }
    singleOf(::GetAppConfigUseCase)
    singleOf(::ObserveAppConfigUseCase)
    singleOf(::RefreshAppConfigUseCase)

    // Notificaciones internas (N01): Room + sistema (LocalNotifier viene de platformModule).
    single<NotificationRepository> { RoomNotificationRepository(get(), get()) }
    // N03: los avisos para otras personas viajan por Firestore (Plan B del push de servidor).
    single<NotificationOutbox> {
        FirestoreNotificationOutbox(
            remote = FirestoreCollection(FirestoreCollection.NOTIFICATIONS, NotificationDto.serializer()),
            remoteAuth = get(),
            session = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            pending = get<PendingStore>()
        )
    }
    single { NotificationCenter(get(), get(), get(), get(), get()) }
    single {
        PullRemoteEventsUseCase(
            session = get(),
            remoteSync = get(),
            remoteAuth = get(),
            deliverPending = { get<NotificationCenter>().deliverPending() }
        )
    }

    // Perfil y Ajustes (S07): preferencias en la DataStore de la sesión; el token push lo reemplaza N02.
    single<PreferencesRepository> { DataStorePreferencesRepository(get()) }
    // N02: token FCM por usuario y tópicos (PushMessaging viene de platformModule).
    single {
        FcmPushTokenRegistry(
            messaging = get(),
            tokens = FirestoreCollection(FirestoreCollection.PUSH_TOKENS, PushTokenDto.serializer()),
            remoteAuth = get(),
            allCampuses = Campus.entries.map { it.name },
            platform = "android-ios",
            clock = get()
        )
    }
    single<PushTokenRegistry> { get<FcmPushTokenRegistry>() }

    // S02: Firebase Auth + users/{uid} en Firestore.
    single<RemoteAuth> { FirebaseRemoteAuth() }
    single<RemoteUserStore> { FirestoreUserStore() }

    // L06: reportes y objetos encontrados offline-first (Room + listeners de Firestore).
    // L06b: reclamos, coincidencias, auditoría y respuestas esperadas (staff).
    single<RemoteSync> {
        val foundItemTable = get<FoundItemDao>().let { LocalTable(it.observeAll(), it::upsertAll) }
        CompositeRemoteSync(
            listOf(
                FirestoreRemoteSync(
                    lostReportTable = get<LostReportDao>().let { LocalTable(it.observeAll(), it::upsertAll) },
                    foundItemTable = foundItemTable,
                    remoteAuth = get(),
                    lostReports = FirestoreCollection(FirestoreCollection.LOST_REPORTS, LostReportDto.serializer()),
                    foundItems = FirestoreCollection(FirestoreCollection.FOUND_ITEMS, FoundItemDto.serializer()),
                    publicFoundItems = FirestoreCollection(
                        FirestoreCollection.FOUND_ITEMS_PUBLIC,
                        PublicFoundItemDto.serializer()
                    ),
                    pending = get<PendingStore>()
                ),
                FirestoreActivitySync(
                    claimTable = get<ClaimDao>().let { LocalTable(it.observeAll(), it::upsertAll) },
                    matchTable = get<MatchDao>().let { LocalTable(it.observeAll(), it::upsertAll) },
                    lostReports = get<LostReportDao>().observeAll(),
                    foundItemTable = foundItemTable,
                    auditTable = get<AuditLogDao>().let { LocalTable(it.observeAll(), it::insertAll) },
                    remoteAuth = get(),
                    claims = FirestoreCollection(FirestoreCollection.CLAIMS, ClaimDto.serializer()),
                    matches = FirestoreCollection(FirestoreCollection.MATCHES, MatchDto.serializer()),
                    auditLogs = FirestoreCollection(FirestoreCollection.AUDIT_LOGS, AuditLogDto.serializer()),
                    secrets = FirestoreCollection(FirestoreCollection.FOUND_ITEM_SECRETS, FoundItemSecretDto.serializer()),
                    pending = get<PendingStore>()
                ),
                NotificationSync(
                    table = get<AppNotificationDao>().let { LocalTable(it.observeAll(), it::upsertAll) },
                    remote = FirestoreCollection(FirestoreCollection.NOTIFICATIONS, NotificationDto.serializer()),
                    remoteAuth = get(),
                    deliverPending = { get<NotificationCenter>().deliverPending() },
                    pending = get<PendingStore>()
                ),
                PushRegistrationSync(get()),
                PhotoUploadSync(
                    foundItemTable = foundItemTable,
                    lostReportTable = get<LostReportDao>().let { LocalTable(it.observeAll(), it::upsertAll) },
                    codec = get(),
                    files = get(),
                    remoteAuth = get(),
                    originals = photoCollection(PhotoRef.FOUND_ITEM_PHOTOS),
                    thumbs = photoCollection(PhotoRef.FOUND_ITEM_THUMBS),
                    reportPhotos = photoCollection(PhotoRef.REPORT_PHOTOS),
                    pending = get<PendingStore>(),
                    redactor = getOrNull<PhotoRedactor>()
                )
            )
        )
    }


    // F11: mensajes unificados (snackbar).
    single<UserMessages> { UserMessenger() }
    singleOf(::ObserveDevicePreferencesUseCase)
    singleOf(::SetThemeUseCase)
    singleOf(::SetLanguageUseCase)
    singleOf(::ObserveUserPreferencesUseCase)
    singleOf(::SetNotificationPreferenceUseCase)
    singleOf(::SaveContactPhoneUseCase)
    singleOf(::GetContactPhoneUseCase)

    // Fotos del objeto que se está registrando (H01 → H03).
    singleOf(::CapturedPhotosStore)

    // Reloj y zona horaria inyectables: los tests usan un reloj fijo.
    single<Clock> { Clock.System }
    single { TimeZone.currentSystemDefault() }

    single { get<AppDatabase>().userDao() }
    single { get<AppDatabase>().lostReportDao() }
    single { get<AppDatabase>().foundItemDao() }
    single { get<AppDatabase>().custodyEventDao() }
    single { get<AppDatabase>().matchDao() }
    single { get<AppDatabase>().claimDao() }
    single { get<AppDatabase>().auditLogDao() }
    single { get<AppDatabase>().appNotificationDao() }
    single { get<AppDatabase>().pendingWriteDao() }
    single { get<AppDatabase>().appLogDao() }

    // G01: logs remotos (buffer en Room + envío por lotes; LogSender y LogUploadScheduler vienen de platformModule).
    single { AppLogger(get(), get(), get(), CoroutineScope(SupervisorJob() + Dispatchers.Default), get()) }
    single { UploadLogsUseCase(get(), get()) }

    // H06: fotos en Firestore (Plan B): caché local y carga con Coil (PhotoCodec viene de platformModule).
    single<PhotoFiles> { OkioPhotoFiles(platformFileSystem(), get<PhotoCodec>().cacheDir) }
    single {
        RemotePhotoLoader(
            files = get(),
            collections = listOf(PhotoRef.FOUND_ITEM_PHOTOS, PhotoRef.FOUND_ITEM_THUMBS, PhotoRef.REPORT_PHOTOS)
                .associateWith { photoCollection(it) }
        )
    }

    // W01: cola de escrituras pendientes + subida con WorkManager (UploadScheduler viene de platformModule).
    single<PendingStore> { RoomPendingQueue(get(), get(), get()) }
    single {
        UploadPendingWritesUseCase(
            store = get(),
            uploaders = FirestoreUploaders(get(), get(), get(), get(), get(), get(), get()).all(),
            session = get(),
            remoteAuth = get()
        )
    }
    singleOf(::DatabaseSeeder)

    // Ciclo de vida del objeto encontrado (H05): máquina de estados, custodia y hook de auditoría (S05).
    single<TransactionRunner> { RoomTransactionRunner(get()) }
    single<AuditRecorder> { RoomAuditRecorder(get(), get()) }
    single<FoundItemLifecycleRepository> { FoundItemLifecycleRepositoryImpl(get(), get()) }
    singleOf(::ChangeItemStatusUseCase)
    singleOf(::ClaimItemUseCase)
    singleOf(::ReleaseItemUseCase)
    singleOf(::DeliverItemUseCase)
    singleOf(::DiscardItemUseCase)
    singleOf(::DonateItemUseCase)
    singleOf(::MoveCustodyUseCase)
    singleOf(::ObserveCustodyHistoryUseCase)
}

/** H06: una colección de fotos de Firestore. */
private fun photoCollection(name: String) = FirestoreCollection(name, PhotoDto.serializer())
