package bo.edu.ucb.encuentra.core.data.sync

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.remote.FirestoreCollection
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemDto

import bo.edu.ucb.encuentra.core.data.remote.dto.LostReportDto
import bo.edu.ucb.encuentra.core.data.remote.dto.PublicFoundItemDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toPublicDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase.Companion.DEMO_ID_PREFIX
import bo.edu.ucb.encuentra.core.util.AppErrors
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * L06 · Repositorios offline-first de reportes de pérdida y objetos encontrados: Room + Firestore.
 *
 * Qué se sincroniza (las reglas de `firebase/firestore.rules` exigen lo mismo):
 * - `lost_reports`: el estudiante escucha y sube **solo los suyos**; el staff escucha todos (los necesita para el
 *   matching y los reclamos) y sube los cambios de estado que hace.
 * - `found_items` (S04): solo el staff la escucha y la escribe. El estudiante escucha `found_items_public`, una copia
 *   con campos limitados (categoría, zona, fecha, estado, preguntas) que el teléfono del staff mantiene al día.
 * - Los datos de prueba del seed (dueño o registrador `u-...`) se quedan en el teléfono: no se suben.
 */
class FirestoreRemoteSync(
    private val lostReportTable: LocalTable<LostReportEntity>,
    private val foundItemTable: LocalTable<FoundItemEntity>,
    private val remoteAuth: RemoteAuth,
    private val lostReports: RemoteCollection<LostReportDto>,
    private val foundItems: RemoteCollection<FoundItemDto>,
    private val publicFoundItems: RemoteCollection<PublicFoundItemDto>,
    private val pending: PendingQueue = NoPendingQueue
) : RemoteSync {

    override suspend fun syncWhileSignedIn(user: UserModel?) {
        // Sin cuenta de Google con sesión en Firebase, las reglas rechazarían todo: se trabaja solo con Room.
        if (user == null || user.id.startsWith(DEMO_ID_PREFIX) || remoteAuth.currentUid() != user.id) return
        coroutineScope {
            launch { runLogged("lost_reports") { lostReportsSync(user).run() } }
            if (user.role.isStaff) {
                launch { runLogged("found_items") { foundItemsSync().run() } }
                launch { runLogged("found_items_public") { publicMirrorSync().run() } }
            } else {
                launch { runLogged("found_items_public") { publicFoundItemsSync().run() } }
            }
        }
    }

    internal fun lostReportsSync(user: UserModel) = OfflineFirstSync<LostReportEntity, LostReportDto>(
        local = lostReportTable.rows,
        saveLocal = lostReportTable.upsertAll,
        remote = lostReports,
        idOf = LostReportEntity::id,
        toDto = LostReportEntity::toDto,
        toEntity = { id, dto, _ -> dto.toEntity(id) },
        // El estudiante solo escribe sus reportes; el staff también actualiza los ajenos (reclamos y entregas).
        shouldPush = { !it.ownerId.startsWith(DEMO_ID_PREFIX) && (user.role.isStaff || it.ownerId == user.id) },
        filter = if (user.role.isStaff) null else RemoteFilter(OWNER_FIELD, user.id),
        onPushFailed = ::logPushFailed
    ).withPendingQueue(pending, FirestoreCollection.LOST_REPORTS)

    internal fun foundItemsSync() = OfflineFirstSync<FoundItemEntity, FoundItemDto>(
        local = foundItemTable.rows,
        saveLocal = foundItemTable.upsertAll,
        remote = foundItems,
        idOf = FoundItemEntity::id,
        toDto = FoundItemEntity::toDto,
        toEntity = { id, dto, local -> dto.toEntity(id, local) },
        shouldPush = { !it.registeredBy.startsWith(DEMO_ID_PREFIX) },
        onPushFailed = ::logPushFailed
    ).withPendingQueue(pending, FirestoreCollection.FOUND_ITEMS)

    /** S04 · Estudiante: baja la copia pública. No sube nada (los objetos los edita solo el staff). */
    internal fun publicFoundItemsSync() = OfflineFirstSync<FoundItemEntity, PublicFoundItemDto>(
        local = foundItemTable.rows,
        saveLocal = foundItemTable.upsertAll,
        remote = publicFoundItems,
        idOf = FoundItemEntity::id,
        toDto = FoundItemEntity::toPublicDto,
        toEntity = { id, dto, local -> dto.toEntity(id, local) },
        shouldPush = { false }
    )

    /** S04 · Staff: mantiene `found_items_public` igual a lo que tiene en Room (solo sube; la verdad es found_items). */
    internal fun publicMirrorSync() = OfflineFirstSync<FoundItemEntity, PublicFoundItemDto>(
        local = foundItemTable.rows,
        saveLocal = {},
        remote = publicFoundItems,
        idOf = FoundItemEntity::id,
        toDto = FoundItemEntity::toPublicDto,
        toEntity = { _, _, _ -> null },
        shouldPush = { !it.registeredBy.startsWith(DEMO_ID_PREFIX) },
        onPushFailed = ::logPushFailed
    ).withPendingQueue(pending, FirestoreCollection.FOUND_ITEMS_PUBLIC)

    /** Si Firebase no está configurado o el listener falla, la app sigue con Room (offline). */

    private suspend fun runLogged(name: String, block: suspend () -> Unit) {
        safeCall { block() }.onFailure { AppErrors.report(it, "sync:$name") }
    }

    private fun logPushFailed(id: String, error: Throwable) {
        println("$TAG: no se pudo subir $id: ${error.message}")
    }

    private companion object {
        const val OWNER_FIELD = "ownerId"
        const val TAG = "UcbSync"
    }
}
