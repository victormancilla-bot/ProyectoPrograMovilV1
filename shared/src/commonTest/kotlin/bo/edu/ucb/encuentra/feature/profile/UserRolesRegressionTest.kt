package bo.edu.ucb.encuentra.feature.profile

import androidx.lifecycle.viewModelScope
import bo.edu.ucb.encuentra.core.InMemoryUsers
import bo.edu.ucb.encuentra.core.RecordingMessages
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.presentation.MessageKind
import bo.edu.ucb.encuentra.feature.claims.Direct
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.myreports.RecordingAudit
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.AssignStaffByEmailUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ChangeUserRoleUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ObserveUsersUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.RoleErrors
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.RoleFilter
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.UserRolesEffect
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.UserRolesEvent
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.UserRolesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UserRolesRegressionTest {
    private val dispatcher = StandardTestDispatcher()
    private val users = InMemoryUsers()
    private val messages = RecordingMessages()
    private val audit = RecordingAudit()
    private val models = mutableListOf<UserRolesViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() {
        models.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: InMemoryUsers = users): UserRolesViewModel {
        val current = GetCurrentUserUseCase(FakeSession(seedUser("u-admin")))
        val change = ChangeUserRoleUseCase(repository, audit, Direct, current)
        return UserRolesViewModel(
            ObserveUsersUseCase(repository, current), AssignStaffByEmailUseCase(repository, change),
            change, current, messages
        ).also { models += it }
    }

    @Test
    fun cancellingRemovalDoesNotChangeRole() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val staff = seedUser("u-ana-staff")
        vm.handleEvent(UserRolesEvent.OnRequestChange(staff, Role.ESTUDIANTE))
        assertNotNull(vm.state.value.pending)
        vm.handleEvent(UserRolesEvent.OnDismissChange)
        vm.handleEvent(UserRolesEvent.OnConfirmChange)
        advanceUntilIdle()
        assertNull(vm.state.value.pending)
        assertEquals(Role.STAFF, users.findById(staff.id)?.role)
        assertTrue(audit.actions.isEmpty())
    }

    @Test
    fun editingEmailClearsPreviousError() = runTest(dispatcher) {
        val vm = viewModel()
        vm.handleEvent(UserRolesEvent.OnEmailChanged(""))
        vm.handleEvent(UserRolesEvent.OnAssignStaff)
        advanceUntilIdle()
        assertEquals(RoleErrors.EMAIL_EMPTY, vm.state.value.emailError)
        vm.handleEvent(UserRolesEvent.OnEmailChanged("ana.gomez@ucb.edu.bo"))
        assertNull(vm.state.value.emailError)
        assertEquals("ana.gomez@ucb.edu.bo", vm.state.value.email)
        assertFalse(vm.state.value.working)
    }

    @Test
    fun roleFiltersAndCountersMatchLoadedAccounts() = runTest(dispatcher) {
        val vm = viewModel()
        assertTrue(vm.state.value.loading)
        advanceUntilIdle()
        assertFalse(vm.state.value.loading)
        for (filter in RoleFilter.entries) {
            vm.handleEvent(UserRolesEvent.OnFilterChanged(filter))
            val expected = users.users.value.filter { filter.role == null || it.role == filter.role }
            assertEquals(expected, vm.state.value.visibleUsers)
        }
        for (role in Role.entries) {
            assertEquals(users.users.value.count { it.role == role }, vm.state.value.countOf(role))
        }
    }

    @Test
    fun doubleSubmitOnlyChangesRoleOnce() = runTest(dispatcher) {
        val vm = viewModel()
        vm.handleEvent(UserRolesEvent.OnEmailChanged("ana.gomez@ucb.edu.bo"))
        vm.handleEvent(UserRolesEvent.OnAssignStaff)
        assertTrue(vm.state.value.working)
        vm.handleEvent(UserRolesEvent.OnAssignStaff)
        advanceUntilIdle()
        assertFalse(vm.state.value.working)
        assertEquals(Role.STAFF, users.findById("u-ana-gomez")?.role)
        assertEquals(1, audit.actions.size)
        assertEquals(1, messages.shown.size)
        assertEquals(MessageKind.SUCCESS, messages.last?.kind)
    }

    @Test
    fun failedAccountLoadStopsLoadingAndExposesError() = runTest(dispatcher) {
        val broken = object : InMemoryUsers() {
            override fun observeAll(): Flow<List<UserModel>> = flow { error("load failed") }
        }
        val vm = viewModel(broken)
        advanceUntilIdle()
        assertFalse(vm.state.value.loading)
        assertEquals("load failed", vm.state.value.error)
        assertTrue(vm.state.value.users.isEmpty())
    }

    @Test
    fun failedRoleWriteReportsErrorAndReleasesWorkingState() = runTest(dispatcher) {
        val broken = object : InMemoryUsers() {
            override suspend fun updateRole(id: String, role: Role) { error("write failed") }
        }
        val vm = viewModel(broken)
        advanceUntilIdle()
        val student = seedUser("u-mateo")
        vm.handleEvent(UserRolesEvent.OnRequestChange(student, Role.STAFF))
        advanceUntilIdle()
        assertFalse(vm.state.value.working)
        assertEquals(Role.ESTUDIANTE, broken.findById(student.id)?.role)
        assertEquals(MessageKind.ERROR, messages.last?.kind)
        assertEquals("write failed", messages.last?.text)
        assertTrue(audit.actions.isEmpty())
    }

    @Test
    fun backEventEmitsNavigationEffect() = runTest(dispatcher) {
        val vm = viewModel()
        val effect = async { vm.effects.first() }
        runCurrent()
        vm.handleEvent(UserRolesEvent.OnBack)
        assertEquals(UserRolesEffect.NavigateBack, effect.await())
    }
}
