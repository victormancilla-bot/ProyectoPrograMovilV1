package bo.edu.ucb.encuentra.core.data.sync

import bo.edu.ucb.encuentra.core.data.local.dao.PendingWriteDao
import bo.edu.ucb.encuentra.core.data.local.entity.PendingWriteEntity
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.domain.repository.UploadScheduler
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlin.time.Clock

/** W01 · Cola de escrituras pendientes vista por la sincronización. */
interface PendingQueue {
    /** Entra a la cola antes de subir. Si la app se cierra antes de la confirmación, la sube el worker. */
    suspend fun add(collection: String, id: String)

    /** El servidor confirmó la escritura. */
    suspend fun remove(collection: String, id: String)
}

object NoPendingQueue : PendingQueue {
    override suspend fun add(collection: String, id: String) = Unit
    override suspend fun remove(collection: String, id: String) = Unit
}

data class PendingWrite(val collection: String, val docId: String, val attempts: Int)

/** La cola completa, para el worker. */
interface PendingStore : PendingQueue {
    suspend fun all(): List<PendingWrite>
    suspend fun failed(collection: String, id: String)
}

/** Room: la cola sobrevive a cerrar la app. Cada vez que algo entra se programa la subida en segundo plano. */
class RoomPendingQueue(
    private val dao: PendingWriteDao,
    private val clock: Clock,
    private val scheduler: UploadScheduler
) : PendingStore {

    override suspend fun add(collection: String, id: String) {
        dao.upsert(PendingWriteEntity(collection, id, clock.now().toEpochMilliseconds()))
        scheduler.enqueueUpload()
    }

    override suspend fun remove(collection: String, id: String) = dao.delete(collection, id)

    override suspend fun all(): List<PendingWrite> = dao.getAll().map { PendingWrite(it.collection, it.docId, it.attempts) }

    override suspend fun failed(collection: String, id: String) = dao.incrementAttempts(collection, id)
}

/** Sube UN documento pendiente leyendo la fila actual de Room. Devuelve false si la fila ya no existe. */
typealias PendingUploader = suspend (docId: String) -> Boolean

enum class UploadResult { DONE, RETRY, SIGNED_OUT }

/**
 * W01 · Lo que hace el worker: sube cada escritura pendiente. Lo que falla se reintenta (Result.retry con backoff);
 * tras [MAX_ATTEMPTS] fallos se descarta (por ejemplo, una escritura que las reglas rechazan siempre).
 */
class UploadPendingWritesUseCase(
    private val store: PendingStore,
    private val uploaders: Map<String, PendingUploader>,
    private val session: SessionRepository,
    private val remoteAuth: RemoteAuth
) {
    suspend operator fun invoke(): UploadResult {
        session.restore()
        // Sin sesión de Firebase las reglas rechazarían todo: se queda en la cola hasta el próximo ingreso.
        if (!remoteAuth.canSync(session.getCurrentUser())) return UploadResult.SIGNED_OUT
        var retry = false
        store.all().forEach { write ->
            val upload = uploaders[write.collection]
            if (upload == null || write.attempts >= MAX_ATTEMPTS) {
                store.remove(write.collection, write.docId)
                return@forEach
            }
            safeCall { upload(write.docId) }
                .onSuccess { store.remove(write.collection, write.docId) }
                .onFailure {
                    println("UcbSync: el worker no pudo subir ${write.collection}/${write.docId}: ${it.message}")
                    store.failed(write.collection, write.docId)
                    retry = true
                }
        }
        return if (retry) UploadResult.RETRY else UploadResult.DONE
    }

    companion object {
        const val MAX_ATTEMPTS = 8
    }
}
