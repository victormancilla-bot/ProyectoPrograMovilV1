package bo.edu.ucb.encuentra.feature.profile

import bo.edu.ucb.encuentra.core.InMemoryUsers
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.repository.AuditRecorder
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.claims.Direct
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ChangeUserRoleUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ObserveUsersUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.RoleErrors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoleAdminEdgeCasesTest {
    private data class AuditEntry(val action: AuditAction, val actor: String, val target: String, val detail: String)

    private class AuditSpy : AuditRecorder {
        val entries = mutableListOf<AuditEntry>()
        override suspend fun record(action: AuditAction, actorId: String, targetId: String, detail: String) {
            entries += AuditEntry(action, actorId, targetId, detail)
        }
    }

    private val admin = seedUser("u-admin")
    private val student = seedUser("u-mateo")
    private val users = InMemoryUsers()
    private val session = FakeSession(admin)
    private val audit = AuditSpy()
    private val current = GetCurrentUserUseCase(session)
    private val change = ChangeUserRoleUseCase(users, audit, Direct, current)

    @Test
    fun anonymousUserCannotChangeRolesOrListAccounts() = runTest {
        session.clearSession()
        val before = users.users.value
        assertEquals(RoleErrors.ONLY_ADMIN, change(student.id, Role.STAFF).exceptionOrNull()?.message)
        assertTrue(ObserveUsersUseCase(users, current)().first().isEmpty())
        assertEquals(before, users.users.value)
        assertTrue(audit.entries.isEmpty())
    }

    @Test
    fun unknownUserDoesNotModifyAccountsOrAudit() = runTest {
        val before = users.users.value
        assertEquals(RoleErrors.NOT_FOUND, change("missing-user", Role.STAFF).exceptionOrNull()?.message)
        assertEquals(before, users.users.value)
        assertTrue(audit.entries.isEmpty())
    }

    @Test
    fun repeatedRoleChangeDoesNotCreateDuplicateAudit() = runTest {
        val updated = change(student.id, Role.STAFF).getOrThrow()
        assertEquals(Role.STAFF, updated.role)
        val result = change(student.id, Role.STAFF)
        assertEquals(RoleErrors.alreadyHas(updated), result.exceptionOrNull()?.message)
        assertEquals(1, audit.entries.size)
    }

    @Test
    fun auditIdentifiesActorTargetAndTransition() = runTest {
        change(student.id, Role.STAFF).getOrThrow()
        assertEquals(
            listOf(AuditEntry(AuditAction.ROLE_CHANGED, admin.id, student.id, "Estudiante → Staff")),
            audit.entries
        )
        assertEquals(student.copy(role = Role.STAFF), users.findById(student.id))
    }

    @Test
    fun failedRepositoryWriteDoesNotRecordSuccessfulAudit() = runTest {
        val failingUsers = object : InMemoryUsers() {
            override suspend fun updateRole(id: String, role: Role) { error("write failed") }
        }
        val useCase = ChangeUserRoleUseCase(failingUsers, audit, Direct, current)
        assertEquals("write failed", useCase(student.id, Role.STAFF).exceptionOrNull()?.message)
        assertEquals(student, failingUsers.findById(student.id))
        assertTrue(audit.entries.isEmpty())
    }
}
