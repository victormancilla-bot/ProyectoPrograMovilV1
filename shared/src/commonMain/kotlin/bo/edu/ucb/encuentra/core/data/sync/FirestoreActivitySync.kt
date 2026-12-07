package bo.edu.ucb.encuentra.core.data.sync

import bo.edu.ucb.encuentra.core.data.local.entity.AuditLogEntity
import bo.edu.ucb.encuentra.core.data.local.entity.ClaimEntity
import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.entity.MatchEntity
import bo.edu.ucb.encuentra.core.data.remote.FirestoreCollection

import bo.edu.ucb.encuentra.core.data.remote.dto.AuditLogDto
import bo.edu.ucb.encuentra.core.data.remote.dto.ClaimDto
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemSecretDto
import bo.edu.ucb.encuentra.core.data.remote.dto.MatchDto
import bo.edu.ucb.encuentra.core.data.remote.dto.auditKey
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.model.UserModel

import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase.Companion.DEMO_ID_PREFIX
import bo.edu.ucb.encuentra.core.util.AppErrors
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * L06b · Completa la capa remota de L06: reclamos, coincidencias, auditoría y respuestas esperadas.
 *
 * - `claims`: el estudiante escucha y sube **sus** reclamos; el staff, todos. El listener trae en tiempo real los
 *   cambios de estado que hace el staff desde otro teléfono (aprobado, entrega programada, entregado).
 * - `matches`: el documento lleva el dueño del reporte; el estudiante escucha solo los suyos.
 * - `audit_logs`: append-only. Cada teléfono sube las acciones de su usuario; solo el staff baja las de todos (visor).
 * - `found_item_secrets`: respuestas esperadas, solo staff. El estudiante nunca las recibe: su reclamo pasa a
 *   "En verificación" y el staff compara las respuestas en el panel (V03).
 */
class FirestoreActivitySync(
    private val claimTable: LocalTable<ClaimEntity>,
    private val matchTable: LocalTable<MatchEntity>,
    private val lostReports: Flow<List<LostReportEntity>>,
    private val foundItemTable: LocalTable<FoundItemEntity>,
    private val auditTable: LocalTable<AuditLogEntity>,
    private val remoteAuth: RemoteAuth,
    private val claims: RemoteCollection<ClaimDto>,
    private val matches: RemoteCollection<MatchDto>,
    private val auditLogs: RemoteCollection<AuditLogDto>,
    private val secrets: RemoteCollection<FoundItemSecretDto>,
    private val pending: PendingQueue = NoPendingQueue
) : RemoteSync {

    override suspend fun syncWhileSignedIn(user: UserModel?) {
        if (!remoteAuth.canSync(user)) return
        val signedIn = user ?: return
        coroutineScope {
            launch { runLogged("claims") { claimsSync(signedIn).run() } }
            launch { runLogged("matches") { matchesSync(signedIn).run() } }
            launch { runLogged("audit_logs") { syncAudit(signedIn) } }
            if (signedIn.role.isStaff) {
                launch { runLogged("found_item_secrets") { syncSecrets() } }
                launch { runLogged("claimed_items") { markClaimedItems() } }
            }
        }
    }

    internal fun claimsSync(user: UserModel) = OfflineFirstSync<ClaimEntity, ClaimDto>(
        local = claimTable.rows,
        saveLocal = { rows -> rows.forEach { saveClaim(it) } },
        remote = claims,
        idOf = ClaimEntity::id,
        toDto = ClaimEntity::toDto,
        toEntity = { id, dto, _ -> dto.toEntity(id) },
        shouldPush = { !it.claimantId.startsWith(DEMO_ID_PREFIX) && (user.role.isStaff || it.claimantId == user.id) },
        filter = if (user.role.isStaff) null else RemoteFilter(CLAIMANT_FIELD, user.id),
        onPushFailed = ::logPushFailed
    ).withPendingQueue(pending, FirestoreCollection.CLAIMS)

    /** Un número de reclamo repetido (dos teléfonos sin conexión) no frena el resto: esa fila se salta. */
    private suspend fun saveClaim(row: ClaimEntity) {
        safeCall { claimTable.upsertAll(listOf(row)) }
            .onFailure { println("$TAG: no se pudo guardar el reclamo ${row.id}: ${it.message}") }
    }

    internal fun matchesSync(user: UserModel): OfflineFirstSync<MatchEntity, MatchDto> {
        var owners = emptyMap<String, String>()
        return OfflineFirstSync(
            // Cada cambio de reportes vuelve a revisar las coincidencias: así se suben las que esperaban a su dueño.
            local = matchTable.rows.combine(lostReports) { rows, reports ->
                owners = reports.associate { it.id to it.ownerId }
                rows
            },
            saveLocal = matchTable.upsertAll,
            remote = OwnedMatches(matches) { reportId -> owners[reportId] },
            idOf = MatchEntity::id,
            toDto = { it.toDto(ownerId = "") },
            toEntity = { id, dto, _ -> dto.toEntity(id) },
            shouldPush = { match ->
                val owner = owners[match.lostReportId]
                owner != null && !owner.startsWith(DEMO_ID_PREFIX) && (user.role.isStaff || owner == user.id)
            },
            filter = if (user.role.isStaff) null else RemoteFilter(OWNER_FIELD, user.id),
            onPushFailed = ::logPushFailed
        ).withPendingQueue(pending, FirestoreCollection.MATCHES)
    }

    /**
     * Auditoría append-only: la clave del documento sale del contenido, así que subir dos veces la misma acción no la
     * duplica y al bajarla se reconoce la que ya está en Room. Solo el staff lee la colección (reglas de S05).
     */
    internal suspend fun syncAudit(user: UserModel) = coroutineScope {
        val remoteDocs = if (user.role.isStaff) auditLogs.observe() else flowOf(emptyMap())
        val pushed = mutableSetOf<String>()
        val inserted = mutableSetOf<String>()
        auditTable.rows.combine(remoteDocs) { rows, docs -> rows to docs }.collect { (rows, docs) ->
            val localKeys = rows.mapTo(mutableSetOf()) { it.auditKey() }
            val incoming = docs.filterKeys { it !in localKeys && it !in inserted }
                .mapNotNull { (key, dto) -> dto.toEntity()?.also { inserted += key } }
            if (incoming.isNotEmpty()) auditTable.upsertAll(incoming)
            rows.filter { it.actorId == user.id && !it.actorId.startsWith(DEMO_ID_PREFIX) }.forEach { row ->
                val key = row.auditKey()
                if (key !in docs && pushed.add(key)) {
                    launch {
                        pending.add(FirestoreCollection.AUDIT_LOGS, key)
                        safeCall { auditLogs.push(key, row.toDto()) }
                            .onSuccess { pending.remove(FirestoreCollection.AUDIT_LOGS, key) }
                            .onFailure { logPushFailed(key, it) }
                    }
                }
            }
        }
    }

    /**
     * Respuestas esperadas (solo staff): el remoto gana; lo registrado en este teléfono y que el remoto no tiene se sube.
     */
    internal suspend fun syncSecrets() = coroutineScope {
        val pushed = mutableSetOf<String>()
        foundItemTable.rows.combine(secrets.observe()) { rows, docs -> rows to docs }.collect { (rows, docs) ->
            val fromRemote = rows.mapNotNull { row ->
                val answers = docs[row.id]?.expectedAnswers.orEmpty()
                row.copy(expectedAnswers = answers).takeIf { answers.isNotEmpty() && answers != row.expectedAnswers }
            }
            if (fromRemote.isNotEmpty()) foundItemTable.upsertAll(fromRemote)
            rows.filter { row ->
                row.id !in docs && row.expectedAnswers.isNotEmpty() && !row.registeredBy.startsWith(DEMO_ID_PREFIX)
            }.forEach { row ->
                if (pushed.add(row.id)) {
                    launch {
                        safeCall { secrets.push(row.id, FoundItemSecretDto(row.expectedAnswers)) }
                            .onFailure { logPushFailed(row.id, it) }
                    }
                }
            }
        }
    }

    /**
     * S04 · El estudiante ya no escribe `found_items`: cuando a este teléfono del staff le llega un reclamo abierto de
     * un objeto que sigue DISPONIBLE, lo marca RECLAMADO (como hacía CreateClaimUseCase en el teléfono del estudiante)
     * y L06 lo sube. Si el reclamo se rechaza, V02 lo devuelve a DISPONIBLE y ya no hay reclamo abierto: sin bucles.
     */
    internal suspend fun markClaimedItems() {
        claimTable.rows.combine(foundItemTable.rows) { claims, items ->
            val claimed = claims.filter { it.status in OPEN_CLAIMS }.mapTo(mutableSetOf()) { it.foundItemId }
            items.filter { it.status == ItemStatus.DISPONIBLE && it.id in claimed }
                .map { it.copy(status = ItemStatus.RECLAMADO) }
        }.collect { toClaim -> if (toClaim.isNotEmpty()) foundItemTable.upsertAll(toClaim) }
    }

    private suspend fun runLogged(name: String, block: suspend () -> Unit) {
        safeCall { block() }.onFailure { AppErrors.report(it, "sync:$name") }
    }

    private fun logPushFailed(id: String, error: Throwable) {
        println("$TAG: no se pudo subir $id: ${error.message}")
    }

    private companion object {
        const val CLAIMANT_FIELD = "claimantId"
        const val OWNER_FIELD = "ownerId"
        const val TAG = "UcbSync"
        val OPEN_CLAIMS = setOf(ClaimStatus.PENDIENTE, ClaimStatus.EN_VERIFICACION, ClaimStatus.APROBADO)
    }
}

/**
 * Las coincidencias en Room no saben de quién es el reporte. Hacia el motor de sincronización se ven sin dueño (así
 * se comparan igual que las de Room) y al subirlas se completa el [MatchDto.ownerId] que piden las reglas.
 */
private class OwnedMatches(
    private val remote: RemoteCollection<MatchDto>,
    private val ownerOf: (reportId: String) -> String?
) : RemoteCollection<MatchDto> {

    override fun observe(filter: RemoteFilter?): Flow<Map<String, MatchDto>> =
        remote.observe(filter).map { docs -> docs.mapValues { (_, dto) -> dto.copy(ownerId = "") } }

    override suspend fun push(id: String, dto: MatchDto) {
        val owner = ownerOf(dto.lostReportId) ?: error("Reporte ${dto.lostReportId} sin dueño conocido")
        remote.push(id, dto.copy(ownerId = owner))
    }
}

/** Solo con una cuenta de Google con sesión en Firebase: con las de prueba (`u-...`) las reglas rechazarían todo. */
internal fun RemoteAuth.canSync(user: UserModel?): Boolean =
    user != null && !user.id.startsWith(DEMO_ID_PREFIX) && currentUid() == user.id

/** Corre varias sincronizaciones a la vez mientras dure la sesión. */
class CompositeRemoteSync(private val parts: List<RemoteSync>) : RemoteSync {
    override suspend fun syncWhileSignedIn(user: UserModel?) = coroutineScope {
        parts.forEach { part -> launch { part.syncWhileSignedIn(user) } }
    }
}
