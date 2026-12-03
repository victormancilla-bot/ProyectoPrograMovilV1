package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.data.local.entity.AuditLogEntity
import bo.edu.ucb.encuentra.core.data.local.entity.ClaimEntity
import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.local.entity.MatchEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.remote.dto.AuditLogDto
import bo.edu.ucb.encuentra.core.data.remote.dto.ClaimDto
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemSecretDto
import bo.edu.ucb.encuentra.core.data.remote.dto.MatchDto
import bo.edu.ucb.encuentra.core.data.remote.dto.auditKey
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.data.sync.FirestoreActivitySync
import bo.edu.ucb.encuentra.core.data.sync.LocalTable
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus

import bo.edu.ucb.encuentra.core.domain.model.MatchStatus
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.matching.foundItem
import bo.edu.ucb.encuentra.feature.matching.lostReport
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val alumno = mateo.copy(id = "uid-mateo")
private val otroAlumno = mateo.copy(id = "uid-luis")
private val encargada = mateo.copy(id = "uid-ana", role = Role.STAFF)

private fun claim(id: String, by: String, number: Int = 10_001, status: ClaimStatus = ClaimStatus.PENDIENTE) =
    ClaimEntity(
        id = id, number = number, foundItemId = "fi-1", matchId = null, claimantId = by, status = status,
        controlAnswers = emptyList(), createdAt = 1_000, reviewedBy = null, reviewedAt = null,
        scheduledDeliveryAt = null, deliveredBy = null, deliveredAt = null
    )

private fun match(id: String, report: String) =
    MatchEntity(id = id, lostReportId = report, foundItemId = "fi-1", score = 80, status = MatchStatus.PROPUESTO, createdAt = 1_000)

private fun audit(actor: String, at: Long, detail: String = "Reclamo #10001") =
    AuditLogEntity(action = AuditAction.CLAIM_CREATED, actorId = actor, targetId = "cl-1", detail = detail, at = at)

private fun report(id: String, owner: String): LostReportEntity = lostReport(id = id).toEntity().copy(ownerId = owner)

private fun item(id: String, answers: List<String> = emptyList()): FoundItemEntity =
    foundItem(id = id).toEntity().copy(registeredBy = encargada.id, expectedAnswers = answers)

/** Tabla de auditoría: inserta (sin upsert por id), como el DAO append-only. */
private class FakeAuditTable {
    val rows = MutableStateFlow(emptyList<AuditLogEntity>())
    val table = LocalTable(rows) { incoming -> rows.value = rows.value + incoming }
}

class FirestoreActivitySyncTest {

    private val claims = FakeTable<ClaimEntity>(emptyList()) { it.id }
    private val matches = FakeTable<MatchEntity>(emptyList()) { it.id }
    private val reports = FakeTable<LostReportEntity>(emptyList()) { it.id }
    private val items = FakeTable<FoundItemEntity>(emptyList()) { it.id }
    private val auditTable = FakeAuditTable()
    private val auth = FakeRemoteAuth()
    private val remoteClaims = FakeRemote<ClaimDto>(fieldOf = { dto, f -> if (f == "claimantId") dto.claimantId else null })
    private val remoteMatches = FakeRemote<MatchDto>(fieldOf = { dto, f -> if (f == "ownerId") dto.ownerId else null })
    private val remoteAudit = FakeRemote<AuditLogDto>()
    private val remoteSecrets = FakeRemote<FoundItemSecretDto>()

    private fun sync(claimTable: LocalTable<ClaimEntity> = claims.table) = FirestoreActivitySync(
        claimTable = claimTable,
        matchTable = matches.table,
        lostReports = reports.rows,
        foundItemTable = items.table,
        auditTable = auditTable.table,
        remoteAuth = auth,
        claims = remoteClaims,
        matches = remoteMatches,
        auditLogs = remoteAudit,
        secrets = remoteSecrets
    )

    private fun TestScope.signIn(user: UserModel, claimTable: LocalTable<ClaimEntity> = claims.table) {
        auth.uid = user.id
        backgroundScope.launch { sync(claimTable).syncWhileSignedIn(user) }
        runCurrent()
    }

    // ---- Mappers ----

    @Test
    fun claimsMatchesAndAuditSurviveTheRoundTrip() {
        val c = claim("cl-1", alumno.id).copy(controlAnswers = listOf("Rojo"), failedAttempts = 1)
        assertEquals(c, c.toDto().toEntity("cl-1"))
        val m = match("m-1", "lr-1")
        assertEquals(m, m.toDto("uid-mateo").toEntity("m-1"))
        val a = audit(alumno.id, 5_000)
        assertEquals(a, a.toDto().toEntity())
        assertNull(c.toDto().copy(status = "OTRO").toEntity("cl-1"))
    }

    @Test
    fun theSameAuditActionHasTheSameKeyOnEveryPhone() {
        assertEquals(audit(alumno.id, 5_000).auditKey(), audit(alumno.id, 5_000).copy(id = 99).auditKey())
        assertFalse(audit(alumno.id, 5_000).auditKey() == audit(alumno.id, 5_000, detail = "otro").auditKey())
    }

    // ---- Reclamos ----

    @Test
    fun aStudentListensToAndUploadsOnlyTheirOwnClaims() = runTest {
        claims.upsert(listOf(claim("cl-1", alumno.id), claim("cl-2", otroAlumno.id, number = 10_002)))
        signIn(alumno)
        assertEquals("uid-mateo", remoteClaims.lastFilter?.value)
        assertEquals(listOf("cl-1"), remoteClaims.pushes)
    }

    @Test
    fun theClaimStatusChangedByStaffArrivesInRealTime() = runTest {
        claims.upsert(listOf(claim("cl-1", alumno.id)))
        signIn(alumno)
        remoteClaims.docs.value = mapOf("cl-1" to claim("cl-1", alumno.id, status = ClaimStatus.APROBADO).toDto())
        runCurrent()
        assertEquals(ClaimStatus.APROBADO, claims.byId("cl-1")?.status)
    }

    @Test
    fun aRepeatedClaimNumberDoesNotStopTheSync() = runTest {
        val failing = LocalTable(claims.rows) { rows ->
            if (rows.any { it.id == "cl-choca" }) error("UNIQUE constraint failed: claims.number")
            claims.upsert(rows)
        }
        signIn(encargada, failing)
        remoteClaims.docs.value = mapOf(
            "cl-choca" to claim("cl-choca", otroAlumno.id).toDto(),
            "cl-ok" to claim("cl-ok", alumno.id, number = 10_050).toDto()
        )
        runCurrent()
        assertNull(claims.byId("cl-choca"))
        assertEquals(alumno.id, claims.byId("cl-ok")?.claimantId)
    }

    // ---- Coincidencias ----

    @Test
    fun aMatchIsUploadedWithTheOwnerOfItsReport() = runTest {
        matches.upsert(listOf(match("m-1", "lr-1")))
        signIn(alumno)
        assertTrue(remoteMatches.pushes.isEmpty()) // todavía no se sabe de quién es el reporte
        reports.upsert(listOf(report("lr-1", alumno.id)))
        runCurrent()
        assertEquals(listOf("m-1"), remoteMatches.pushes)
        assertEquals(alumno.id, remoteMatches.docs.value["m-1"]?.ownerId)
        assertEquals("ownerId", remoteMatches.lastFilter?.field)
    }

    @Test
    fun aMatchFromAnotherPhoneIsSavedWithoutLooping() = runTest {
        reports.upsert(listOf(report("lr-1", alumno.id)))
        signIn(alumno)
        remoteMatches.docs.value = mapOf("m-1" to match("m-1", "lr-1").toDto(alumno.id))
        runCurrent()
        assertEquals(match("m-1", "lr-1"), matches.byId("m-1"))
        assertTrue(remoteMatches.pushes.isEmpty())
    }

    // ---- Auditoría ----

    @Test
    fun aStudentUploadsOnlyTheirActionsAndNeverReadsTheLog() = runTest {
        auditTable.rows.value = listOf(audit(alumno.id, 1), audit(encargada.id, 2), audit("u-demo", 3))
        signIn(alumno)
        assertFalse(remoteAudit.observing)
        assertEquals(listOf(audit(alumno.id, 1).auditKey()), remoteAudit.pushes)
    }

    @Test
    fun staffDownloadsActionsFromOtherPhonesOnceAndDoesNotReuploadThem() = runTest {
        val ajena = audit(alumno.id, 1)
        remoteAudit.docs.value = mapOf(ajena.auditKey() to ajena.toDto())
        auditTable.rows.value = listOf(audit(encargada.id, 2))
        signIn(encargada)
        assertEquals(2, auditTable.rows.value.size)
        assertEquals(listOf(audit(encargada.id, 2).auditKey()), remoteAudit.pushes)
        runCurrent()
        assertEquals(2, auditTable.rows.value.size)
    }

    // ---- Respuestas esperadas ----

    @Test
    fun staffUploadsAndReceivesTheExpectedAnswers() = runTest {
        items.upsert(listOf(item("fi-local", answers = listOf("Escudo")), item("fi-remoto")))
        remoteSecrets.docs.value = mapOf("fi-remoto" to FoundItemSecretDto(listOf("Rojo")))
        signIn(encargada)
        assertEquals(listOf("fi-local"), remoteSecrets.pushes)
        assertEquals(listOf("Rojo"), items.byId("fi-remoto")?.expectedAnswers)
    }

    @Test
    fun aStudentNeverReceivesTheExpectedAnswers() = runTest {
        items.upsert(listOf(item("fi-1")))
        remoteSecrets.docs.value = mapOf("fi-1" to FoundItemSecretDto(listOf("Rojo")))
        signIn(alumno)
        assertFalse(remoteSecrets.observing)
        assertEquals(emptyList(), items.byId("fi-1")?.expectedAnswers)
    }

    @Test
    fun anOpenClaimFromAnotherPhoneMarksTheItemAsClaimedOnTheStaffPhone() = runTest {
        items.upsert(listOf(item("fi-1"), item("fi-2")))
        signIn(encargada)
        remoteClaims.docs.value = mapOf(
            "cl-1" to claim("cl-1", alumno.id).toDto(),
            "cl-2" to claim("cl-2", otroAlumno.id, number = 10_003, status = ClaimStatus.RECHAZADO).toDto().copy(foundItemId = "fi-2")
        )
        runCurrent()
        assertEquals(ItemStatus.RECLAMADO, items.byId("fi-1")?.status)
        assertEquals(ItemStatus.DISPONIBLE, items.byId("fi-2")?.status)
    }

    @Test
    fun demoAccountsDoNotSync() = runTest {
        claims.upsert(listOf(claim("cl-1", "u-mateo")))
        signIn(mateo)
        assertFalse(remoteClaims.observing)
        assertTrue(remoteClaims.pushes.isEmpty())
    }
}
