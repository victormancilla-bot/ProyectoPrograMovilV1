package bo.edu.ucb.encuentra.feature.audit

import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.AuditLog
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.audit.data.AuditLabels
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditEntry
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditFilter
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditTargetKind
import bo.edu.ucb.encuentra.feature.audit.domain.repository.AuditTrailRepository
import bo.edu.ucb.encuentra.feature.audit.domain.usecase.ObserveAuditTrailUseCase
import bo.edu.ucb.encuentra.feature.foundform.BoliviaTime
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.foundform.FixedClock
import bo.edu.ucb.encuentra.feature.foundform.demoUser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class AuditAuditabilityTest {

    private val now = FixedClock.now()

    @Test
    fun historicalRoleIsPreservedEvenIfUserRoleChanges() = runTest {
        val log = AuditLog(
            id = 1,
            action = AuditAction.ITEM_REGISTERED,
            actorId = "u-ana",
            targetId = "fi-1",
            detail = "Registrado",
            at = now - 1.hours,
            actorRole = "STAFF",
            campus = "LA_PAZ"
        )
        val entry = AuditLabels(
            users = mapOf("u-ana" to "Ana Staff"),
            items = emptyMap(),
            claims = emptyMap(),
            reports = emptyMap()
        ).entryFor(log)

        assertEquals("STAFF", entry.actorRole)
    }

    @Test
    fun oldRecordsWithoutNewFieldsAreQueryable() = runTest {
        val oldLog = AuditLog(
            id = 2,
            action = AuditAction.CLAIM_CREATED,
            actorId = "u-mateo",
            targetId = "c-1",
            detail = "Reclamo antiguo",
            at = now - 2.hours
        )
        val entry = AuditLabels(
            users = mapOf("u-mateo" to "Mateo"),
            items = emptyMap(),
            claims = emptyMap(),
            reports = emptyMap()
        ).entryFor(oldLog)

        assertEquals(null, entry.actorRole)
        assertEquals("Mateo", entry.actorName)
        assertEquals(AuditTargetKind.RECLAMO, entry.targetKind)
    }

    @Test
    fun combinedFiltersWorkCorrectly() = runTest {
        val entries = listOf(
            AuditEntry(1, AuditAction.ITEM_REGISTERED, now, "u-ana", "Ana", "fi-1", AuditTargetKind.OBJETO, "Objeto 1", null, "Detalle 1", "STAFF", "LA_PAZ", null, null),
            AuditEntry(2, AuditAction.CLAIM_CREATED, now, "u-mateo", "Mateo", "c-1", AuditTargetKind.RECLAMO, "Reclamo 1", null, "Detalle 2", "ESTUDIANTE", "COCHABAMBA", null, null)
        )
        val filtered = AuditFilter(actorRole = "STAFF", campus = "LA_PAZ").apply(entries, now, BoliviaTime)
        assertEquals(1, filtered.size)
        assertEquals(1L, filtered.first().id)
    }

    @Test
    fun adminCanObserveTrailWhileStudentCannot() = runTest {
        val repo = object : AuditTrailRepository {
            override fun observeEntries() = flowOf(listOf(
                AuditEntry(1, AuditAction.ITEM_REGISTERED, now, "u-ana", "Ana", "fi-1", AuditTargetKind.OBJETO, "Obj", null, "Detail", "STAFF", "LA_PAZ", null, null)
            ))
        }
        val adminSession = FakeSession(demoUser(Role.ADMIN))
        val studentSession = FakeSession(demoUser(Role.ESTUDIANTE))

        val adminObserve = ObserveAuditTrailUseCase(repo, GetCurrentUserUseCase(adminSession))
        val studentObserve = ObserveAuditTrailUseCase(repo, GetCurrentUserUseCase(studentSession))

        assertEquals(1, adminObserve().first().size)
        assertTrue(studentObserve().first().isEmpty())
    }
}
