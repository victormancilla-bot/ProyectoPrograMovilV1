package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemDto
import bo.edu.ucb.encuentra.core.data.remote.dto.LostReportDto
import bo.edu.ucb.encuentra.core.data.remote.dto.PublicFoundItemDto
import bo.edu.ucb.encuentra.core.data.sync.FirestoreRemoteSync
import bo.edu.ucb.encuentra.core.data.sync.PendingStore
import bo.edu.ucb.encuentra.core.data.sync.PendingWrite
import bo.edu.ucb.encuentra.core.data.sync.UploadPendingWritesUseCase
import bo.edu.ucb.encuentra.core.data.sync.UploadResult
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.matching.lostReport
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Cola en memoria con el mismo contrato que la de Room. */
internal class FakePendingStore : PendingStore {
    val writes = linkedMapOf<Pair<String, String>, Int>()
    override suspend fun add(collection: String, id: String) {
        writes[collection to id] = writes[collection to id] ?: 0
    }
    override suspend fun remove(collection: String, id: String) {
        writes.remove(collection to id)
    }
    override suspend fun all() = writes.map { (k, attempts) -> PendingWrite(k.first, k.second, attempts) }
    override suspend fun failed(collection: String, id: String) {
        writes[collection to id] = (writes[collection to id] ?: 0) + 1
    }
}

private val alumno = mateo.copy(id = "uid-mateo")

class PendingWritesTest {

    private val store = FakePendingStore()
    private val auth = FakeRemoteAuth().apply { uid = alumno.id }

    private fun useCase(uploaders: Map<String, suspend (String) -> Boolean>, user: UserModel? = alumno) =
        UploadPendingWritesUseCase(store, uploaders, FakeSession(user), auth)

    // ---- La sincronización usa la cola ----

    @Test
    fun aWriteWithoutConnectionStaysPendingAndLeavesTheQueueWhenConfirmed() = runTest {
        val reports = FakeTable<LostReportEntity>(emptyList()) { it.id }
        val remote = FakeRemote<LostReportDto>(fieldOf = { dto, f -> if (f == "ownerId") dto.ownerId else null })
        remote.offline = true
        backgroundScope.launch {
            FirestoreRemoteSync(
                reports.table, FakeTable<FoundItemEntity>(emptyList()) { it.id }.table,
                auth, remote, FakeRemote<FoundItemDto>(), FakeRemote<PublicFoundItemDto>(), store
            ).syncWhileSignedIn(alumno)
        }
        runCurrent()
        reports.upsert(listOf(lostReport(id = "lr-sin-red").toEntity().copy(ownerId = alumno.id)))
        runCurrent()
        assertEquals(listOf("lost_reports" to "lr-sin-red"), store.writes.keys.toList())

        remote.offline = false
        reports.upsert(listOf(lostReport(id = "lr-con-red").toEntity().copy(ownerId = alumno.id)))
        runCurrent()
        assertTrue(("lost_reports" to "lr-con-red") !in store.writes)
    }

    // ---- El worker ----

    @Test
    fun theWorkerUploadsEverythingPendingAndEmptiesTheQueue() = runTest {
        store.add("lost_reports", "lr-1")
        store.add("claims", "cl-1")
        val uploaded = mutableListOf<String>()
        val result = useCase(mapOf("lost_reports" to { id -> uploaded += id; true }, "claims" to { id -> uploaded += id; true }))()
        assertEquals(UploadResult.DONE, result)
        assertEquals(listOf("lr-1", "cl-1"), uploaded)
        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun aFailedUploadIsRetriedLaterWithItsAttemptCounted() = runTest {
        store.add("lost_reports", "lr-1")
        val result = useCase(mapOf("lost_reports" to { _ -> error("UNAVAILABLE") }))()
        assertEquals(UploadResult.RETRY, result)
        assertEquals(1, store.writes["lost_reports" to "lr-1"])
    }

    @Test
    fun afterTooManyAttemptsOrWithoutRowTheWriteIsDropped() = runTest {
        store.add("lost_reports", "lr-viejo")
        repeat(UploadPendingWritesUseCase.MAX_ATTEMPTS) { store.failed("lost_reports", "lr-viejo") }
        store.add("claims", "cl-borrado")
        store.add("coleccion_desconocida", "x")
        val result = useCase(mapOf("lost_reports" to { _ -> error("nunca") }, "claims" to { _ -> false }))()
        assertEquals(UploadResult.DONE, result)
        assertTrue(store.writes.isEmpty())
    }

    @Test
    fun withoutAFirebaseSessionNothingIsUploadedAndTheQueueStays() = runTest {
        store.add("lost_reports", "lr-1")
        auth.uid = null
        assertEquals(UploadResult.SIGNED_OUT, useCase(mapOf("lost_reports" to { _ -> true }))())
        assertEquals(UploadResult.SIGNED_OUT, useCase(mapOf("lost_reports" to { _ -> true }), user = null)())
        assertEquals(1, store.writes.size)
    }
}
