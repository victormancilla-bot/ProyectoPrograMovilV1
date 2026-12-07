package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewModelScope
import bo.edu.ucb.encuentra.core.InMemoryUsers
import bo.edu.ucb.encuentra.core.RecordingMessages
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.vo.Email
import bo.edu.ucb.encuentra.feature.claims.Direct
import bo.edu.ucb.encuentra.feature.myreports.RecordingAudit
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.AssignStaffByEmailUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ChangeUserRoleUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.ObserveUsersUseCase
import bo.edu.ucb.encuentra.feature.profile.presentation.screen.UserRolesScreen
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.UserRolesViewModel
import bo.edu.ucb.encuentra.feature.profile.seedUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** S03: verifica el contrato visual del panel, sin repetir las aserciones del dominio o ViewModel. */
class UserRolesScreenUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val admin = seedUser("u-admin")
    private val staff = seedUser("u-ana-staff")
    private val student = seedUser("u-ana-gomez")
    private var model: UserRolesViewModel? = null

    @After
    fun tearDown() {
        model?.viewModelScope?.cancel()
    }

    private fun showScreen(repository: InMemoryUsers = InMemoryUsers(listOf(admin, staff, student))) {
        val current = GetCurrentUserUseCase(TestSession(admin))
        val change = ChangeUserRoleUseCase(repository, RecordingAudit(), Direct, current)
        val viewModel = UserRolesViewModel(
            ObserveUsersUseCase(repository, current),
            AssignStaffByEmailUseCase(repository, change),
            change,
            current,
            RecordingMessages()
        )
        model = viewModel
        rule.setScreen { UserRolesScreen(viewModel = viewModel, onNavigateBack = {}) }
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasText("Asignar staff")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // La pantalla usa LazyColumn: un elemento fuera de la ventana puede no estar compuesto.
    private fun rowNode(matcher: SemanticsMatcher) = rule.onNode(hasScrollToIndexAction()).let {
        it.performScrollToNode(matcher)
        rule.onNode(matcher)
    }

    private fun filter(label: String) = rowNode(hasText(label) and hasClickAction()).performClick()

    @Test
    fun emptyFilterShowsTheEmptyStateAndCanBeChanged() {
        showScreen(InMemoryUsers(listOf(admin)))
        filter("Staff (0)")
        rowNode(hasText("Sin cuentas")).assertIsDisplayed()
        rowNode(hasText("No hay cuentas con ese rol.")).assertIsDisplayed()
        filter("Admin (1)")
        rowNode(hasText("Admin UCB (tú)")).assertIsDisplayed()
        rule.onNodeWithText("Sin cuentas").assertDoesNotExist()
    }

    @Test
    fun protectedAdministratorRowsShowTheReasonAndNoRoleActions() {
        val otherAdmin: UserModel = admin.copy(
            id = "ui-other-admin", fullName = "Otro administrador", email = Email("otro.admin@ucb.edu.bo")
        )
        showScreen(InMemoryUsers(listOf(admin, otherAdmin)))
        filter("Admin (2)")
        for (reason in listOf(
            "No puedes cambiar tu propio rol.",
            "Las cuentas de administrador no se cambian aquí."
        )) {
            rowNode(hasText(reason)).assertIsDisplayed()
            rule.onNode(hasText("Hacer staff") and hasClickAction()).assertDoesNotExist()
            rule.onNode(hasText("Quitar staff") and hasClickAction()).assertDoesNotExist()
        }
    }

    @Test
    fun invalidFormDisplaysItsErrorAndEditingRemovesItFromTheScreen() {
        showScreen()
        rowNode(hasText("Asignar staff") and hasClickAction()).performClick()
        val error = "Ingresa el correo institucional."
        rowNode(hasText(error)).assertIsDisplayed()
        rowNode(hasSetTextAction()).performTextReplacement(student.email.value)
        rule.onNodeWithText(error).assertDoesNotExist()
    }

    @Test
    fun removalDialogExplainsTheConsequencesAndAllowsCancellationAndConfirmation() {
        showScreen()
        filter("Staff (1)")
        rowNode(hasText("Quitar staff") and hasClickAction()).performClick()
        rule.onNodeWithText("¿Quitar staff?").assertIsDisplayed()
        rule.onNodeWithText("Ana Staff pasará a Estudiante", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Se registra en la auditoría.", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Cancelar").performClick()
        rule.onNode(isDialog()).assertDoesNotExist()
        rowNode(hasText("Quitar staff") and hasClickAction()).performClick()
        rule.onNode(hasText("Quitar staff") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        rule.onNode(isDialog()).assertDoesNotExist()
        rowNode(hasText("Staff (0)")).assertIsDisplayed()
        rowNode(hasText("Sin cuentas")).assertIsDisplayed()
    }

    @Test
    fun assignButtonIsDisabledDuringAWriteAndEnabledAfterItFinishes() {
        val gate = CompletableDeferred<Unit>()
        val repository = object : InMemoryUsers(listOf(admin, staff, student)) {
            override suspend fun updateRole(id: String, role: Role) {
                gate.await()
                super.updateRole(id, role)
            }
        }
        showScreen(repository)
        try {
            rowNode(hasSetTextAction()).performTextReplacement(student.email.value)
            val button = hasText("Asignar staff")
            rowNode(button).assertIsEnabled().performClick()
            rowNode(button).assertIsNotEnabled()
            gate.complete(Unit)
            rule.waitUntil(5_000) { model?.state?.value?.working == false }
            rowNode(button).assertIsEnabled()
        } finally {
            gate.complete(Unit)
        }
    }
}
