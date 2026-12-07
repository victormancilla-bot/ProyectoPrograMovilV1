package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import bo.edu.ucb.encuentra.core.FixedAppConfig
import bo.edu.ucb.encuentra.core.InMemoryUsers
import bo.edu.ucb.encuentra.core.domain.usecase.GetAppConfigUseCase
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.login.FakeRemoteUsers
import bo.edu.ucb.encuentra.feature.login.domain.usecase.AuthenticateUseCase
import bo.edu.ucb.encuentra.feature.login.domain.usecase.SignInWithGoogleUseCase
import bo.edu.ucb.encuentra.feature.login.domain.usecase.ValidateInstitutionalEmailUseCase
import bo.edu.ucb.encuentra.feature.login.presentation.screen.LoginScreen
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Q01 · Login (S01/S02): correo institucional, contraseña de las cuentas demo e idioma. */
class LoginScreenUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val session = TestSession(null)
    private var wentHome = 0

    private fun showLogin(language: String = "es") {
        val users = InMemoryUsers()
        val viewModel = LoginViewModel(
            ValidateInstitutionalEmailUseCase(),
            AuthenticateUseCase(users, session),
            GetAppConfigUseCase(FixedAppConfig()),
            SignInWithGoogleUseCase(FakeRemoteAuth(), FakeRemoteUsers(), users, session)
        )
        rule.setScreen(language) { LoginScreen(viewModel = viewModel, onNavigateToHome = { wentHome++ }, onOpenSupport = {}) }
    }

    private fun tapContinue(label: String = "Continuar") =
        rule.onNode(hasText(label) and hasClickAction()).performClick()

    @Test
    fun showsTheInstitutionalSignIn() {
        showLogin()
        rule.onNodeWithText("Iniciar Sesión").assertIsDisplayed()
        rule.onNodeWithText("Continuar con Google").assertIsDisplayed()
    }

    @Test
    fun anEmailOutsideTheUcbShowsAnError() {
        showLogin()
        rule.onNode(hasSetTextAction()).performTextInput("juan@gmail.com")
        tapContinue()
        rule.onAllNodesWithText("@ucb.edu.bo", substring = true).onFirst().assertIsDisplayed()
        rule.onNodeWithText("Usa tu correo institucional @ucb.edu.bo").assertIsDisplayed()
        assertEquals(0, wentHome)
    }

    @Test
    fun theDemoAccountSignsInAndGoesHome() {
        showLogin()
        rule.onNode(hasSetTextAction()).performTextInput("staff@ucb.edu.bo")
        tapContinue()
        rule.onNodeWithText("Contraseña").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput(AuthenticateUseCase.DEMO_PASSWORD)
        tapContinue()
        rule.waitUntil(5_000) { wentHome == 1 }
        assertEquals("u-ana-staff", session.getCurrentUser()?.id)
    }

    @Test
    fun theScreenFollowsTheAppLanguage() {
        showLogin(language = "en")
        rule.onNodeWithText("Sign in").assertIsDisplayed()
        rule.onNodeWithText("Continue with Google").assertIsDisplayed()
    }
}
