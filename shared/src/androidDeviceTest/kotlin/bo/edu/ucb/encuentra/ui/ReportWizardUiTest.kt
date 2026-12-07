package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.InMemoryPreferences
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.repository.AuditRecorder
import bo.edu.ucb.encuentra.core.domain.usecase.GetContactPhoneUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.foundform.demoUser
import bo.edu.ucb.encuentra.feature.reportwizard.FakeLostReportRepository
import bo.edu.ucb.encuentra.feature.reportwizard.FakeMatchingTrigger
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.SubmitLostReportUseCase
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.ValidateReportStepUseCase
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.screen.ReportWizardScreen
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Q01 · Wizard de reporte (L02-L04): paso a paso, Siguiente se habilita solo con el paso completo. */
class ReportWizardUiTest {

    @get:Rule
    val rule = createComposeRule()

    private var cancelled = 0

    private fun showWizard() {
        val validate = ValidateReportStepUseCase(UiClock, UiTimeZone)
        val user = GetCurrentUserUseCase(FakeSession(demoUser(Role.ESTUDIANTE)))
        val viewModel = ReportWizardViewModel(
            validate,
            SubmitLostReportUseCase(validate, FakeLostReportRepository(), FakeMatchingTrigger(), user, object : AuditRecorder {
                override suspend fun record(action: AuditAction, actorId: String, targetId: String, detail: String) = Unit
            }, UiClock),
            user,
            GetContactPhoneUseCase(InMemoryPreferences(), user)
        )
        rule.setScreen { ReportWizardScreen(viewModel = viewModel, onCancel = { cancelled++ }, onGoToMyReports = {}) }
    }

    @Test
    fun startsOnTheCategoryStepWithNextDisabled() {
        showWizard()
        rule.onNodeWithText("Paso 1 de 4").assertIsDisplayed()
        rule.onNodeWithText("Electrónica").assertIsDisplayed()
        rule.onNode(hasText("Siguiente") and hasClickAction()).assertIsNotEnabled()
    }

    @Test
    fun cancelLeavesTheWizard() {
        showWizard()
        rule.onNodeWithContentDescription("Cancelar").performClick()
        assertEquals(1, cancelled)
    }
}
