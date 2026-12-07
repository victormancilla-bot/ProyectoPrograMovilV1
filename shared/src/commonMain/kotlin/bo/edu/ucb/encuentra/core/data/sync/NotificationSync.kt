package bo.edu.ucb.encuentra.core.data.sync

import bo.edu.ucb.encuentra.core.data.local.entity.AppNotificationEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.remote.FirestoreCollection
import bo.edu.ucb.encuentra.core.data.remote.dto.NotificationDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.domain.model.AppNotification
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.NotificationOutbox
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.domain.usecase.NotificationCenter
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase.Companion.DEMO_ID_PREFIX
import bo.edu.ucb.encuentra.core.util.AppErrors
import bo.edu.ucb.encuentra.core.util.safeCall

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * N03 · Plan B (sin Cloud Functions ni servidor de FCM): listener de Firestore + notificación local.
 *
 * - Cada teléfono escucha `notifications` con su `userId` y las guarda en Room; al llegar una nueva la muestra el
 *   [NotificationCenter] (mismo camino que N01, respeta las preferencias de S07).
 * - Solo sube SUS cambios (marcar como leída). Los avisos para otras personas los manda [FirestoreNotificationOutbox].
 */
class NotificationSync(
    private val table: LocalTable<AppNotificationEntity>,
    private val remote: RemoteCollection<NotificationDto>,
    private val remoteAuth: RemoteAuth,
    private val deliverPending: suspend () -> Unit,
    private val pending: PendingQueue = NoPendingQueue
) : RemoteSync {

    override suspend fun syncWhileSignedIn(user: UserModel?) {
        if (!remoteAuth.canSync(user)) return
        val me = user ?: return
        coroutineScope {
            launch {
                safeCall {
                    OfflineFirstSync<AppNotificationEntity, NotificationDto>(
                        local = table.rows,
                        saveLocal = table.upsertAll,
                        remote = remote,
                        idOf = AppNotificationEntity::id,
                        toDto = AppNotificationEntity::toDto,
                        toEntity = { id, dto, local -> dto.toEntity(id, local) },
                        shouldPush = { it.userId == me.id },
                        filter = RemoteFilter(USER_FIELD, me.id)
                    ).withPendingQueue(pending, FirestoreCollection.NOTIFICATIONS).run()
                }.onFailure { AppErrors.report(it, "sync:notifications") }
            }
            // Cada vez que cambian mis avisos se muestran los nuevos (los ya mostrados no se repiten).
            launch {
                table.rows.map { rows -> rows.filter { it.userId == me.id && !it.read }.map { it.id }.toSet() }
                    .distinctUntilChanged()
                    .collect { deliverPending() }
            }
        }
    }

    private companion object {
        const val USER_FIELD = "userId"
    }
}

/** N03 · Envía a Firestore los avisos para otras personas (no los de cuentas de prueba). */
class FirestoreNotificationOutbox(
    private val remote: RemoteCollection<NotificationDto>,
    private val remoteAuth: RemoteAuth,
    private val session: SessionRepository,
    private val scope: CoroutineScope,
    private val pending: PendingQueue = NoPendingQueue
) : NotificationOutbox {

    override suspend fun send(notifications: List<AppNotification>) {
        if (!remoteAuth.canSync(session.getCurrentUser())) return
        notifications.filter { !it.userId.startsWith(DEMO_ID_PREFIX) }.forEach { notification ->
            val id = notification.id.value
            pending.add(FirestoreCollection.NOTIFICATIONS, id)
            // Sin esperar al servidor: sin conexión la escritura queda en la cola de Firestore y en la de W01.
            scope.launch {
                safeCall { remote.push(id, notification.toEntity().toDto()) }
                    .onSuccess { pending.remove(FirestoreCollection.NOTIFICATIONS, id) }
                    .onFailure { println("UcbSync: no se pudo enviar el aviso $id: ${it.message}") }
            }
        }
    }
}

/**
 * N03 · Con la app cerrada: el worker periódico abre la sincronización un rato (los listeners bajan lo nuevo a Room)
 * y muestra los avisos que llegaron.
 */
class PullRemoteEventsUseCase(
    private val session: SessionRepository,
    private val remoteSync: RemoteSync,
    private val remoteAuth: RemoteAuth,
    private val deliverPending: suspend () -> Unit,
    private val window: Duration = 25.seconds
) {
    suspend operator fun invoke(): Boolean {
        session.restore()
        val user = session.getCurrentUser()
        if (!remoteAuth.canSync(user)) return false
        withTimeoutOrNull(window) { remoteSync.syncWhileSignedIn(user) }
        deliverPending()
        return true
    }
}
