package bo.edu.ucb.encuentra.feature.profile

import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.repository.PushTokenRegistry
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAccount
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.SessionRepository
import bo.edu.ucb.encuentra.core.presentation.AppPermission
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.LogoutUseCase
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileSessionRegressionTest {
    private val admin = seedUser("u-admin")

    @Test
    fun adminProfileOffersRolesAndStaffPermissions() {
        val state = ProfileState(user = admin)
        assertTrue(state.canManageRoles)
        assertEquals(listOf(NotificationType.RETENTION), state.notificationTypes)
        assertEquals(listOf(AppPermission.NOTIFICATIONS, AppPermission.CAMERA, AppPermission.LOCATION), state.permissions)
    }

    @Test
    fun staffAndStudentProfilesDoNotOfferRoleAdministration() {
        val staff = ProfileState(user = seedUser("u-ana-staff"))
        val student = ProfileState(user = seedUser("u-mateo"))
        assertFalse(staff.canManageRoles)
        assertFalse(student.canManageRoles)
        assertTrue(AppPermission.CAMERA in staff.permissions)
        assertFalse(AppPermission.CAMERA in student.permissions)
        assertEquals(listOf(NotificationType.NEW_MATCH, NotificationType.CLAIM_UPDATE), student.notificationTypes)
    }

    @Test
    fun logoutClearsLocalSessionEvenWhenRemoteOperationsFail() = runTest {
        val calls = mutableListOf<String>()
        val local = FakeSession(admin)
        val session = object : SessionRepository by local {
            override suspend fun clearSession() {
                calls += "local"
                local.clearSession()
            }
        }
        val tokens = object : PushTokenRegistry {
            override suspend fun unregister() { calls += "push"; error("push unavailable") }
        }
        val auth = object : RemoteAuth {
            override suspend fun signInWithGoogle(idToken: String): RemoteAccount = error("not used")
            override fun currentUid() = admin.id
            override suspend fun signOut() { calls += "remote"; error("remote unavailable") }
        }
        LogoutUseCase(session, tokens, auth)()
        assertEquals(listOf("push", "remote", "local"), calls)
        assertNull(local.getCurrentUser())
    }
}
