package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewModelScope
import androidx.test.espresso.Espresso.closeSoftKeyboard
import bo.edu.ucb.encuentra.core.InMemoryPreferences
import bo.edu.ucb.encuentra.core.RecordingMessages
import bo.edu.ucb.encuentra.core.domain.repository.NoPushToken
import bo.edu.ucb.encuentra.core.domain.repository.NoRemoteAuth
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveDevicePreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveUserPreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SaveContactPhoneUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetLanguageUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetNotificationPreferenceUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetThemeUseCase
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.LogoutUseCase
import bo.edu.ucb.encuentra.feature.profile.presentation.screen.ProfileScreen
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileViewModel
import bo.edu.ucb.encuentra.feature.profile.seedUser
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** S07: contrato visual del perfil; las reglas de negocio se prueban en commonTest. */
class ProfileScreenUiTest {
    @get:Rule
    val rule = createComposeRule()

    private var model: ProfileViewModel? = null
    private lateinit var session: TestSession
    private var rolesOpened = 0
    private var loginOpened = 0

    @After
    fun tearDown() {
        model?.viewModelScope?.cancel()
    }

    private fun showProfile(userId: String) {
        val user = seedUser(userId)
        session = TestSession(user)
        val current = GetCurrentUserUseCase(session)
        val prefs = InMemoryPreferences()
        val vm = ProfileViewModel(
            LogoutUseCase(session, NoPushToken, NoRemoteAuth),
            current,
            ObserveDevicePreferencesUseCase(prefs),
            ObserveUserPreferencesUseCase(prefs, current),
            SetThemeUseCase(prefs),
            SetLanguageUseCase(prefs),
            SetNotificationPreferenceUseCase(prefs, current),
            SaveContactPhoneUseCase(prefs, current),
            RecordingMessages()
        )
        model = vm
        rule.setScreen {
            ProfileScreen(
                viewModel = vm,
                onNavigateToLogin = { loginOpened++ },
                onOpenDevMenu = {},
                onOpenUserRoles = { rolesOpened++ }
            )
        }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(user.fullName)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun button(label: String) = rule.onNode(hasText(label) and hasClickAction())

    private fun showLogoutDialog() {
        button("Cerrar sesión").performScrollTo().performClick()
        rule.onNodeWithText("¿Cerrar sesión?").assertIsDisplayed()
    }

    @Test
    fun administratorCanOpenRoleManagementFromProfile() {
        showProfile("u-admin")
        button("Roles y permisos").performScrollTo().assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(1, rolesOpened) }
    }

    @Test
    fun staffProfileShowsCameraButNotRoleManagement() {
        showProfile("u-ana-staff")
        rule.onNodeWithText("Cámara").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Roles y permisos").assertDoesNotExist()
    }

    @Test
    fun studentProfileShowsLocationButNotCameraOrRoleManagement() {
        showProfile("u-mateo")
        rule.onNodeWithText("Ubicación").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Cámara").assertDoesNotExist()
        rule.onNodeWithText("Roles y permisos").assertDoesNotExist()
    }

    @Test
    fun cancellingLogoutClosesDialogAndKeepsProfileOpen() {
        showProfile("u-admin")
        showLogoutDialog()
        button("Cancelar").performClick()
        rule.onNode(isDialog()).assertDoesNotExist()
        button("Cerrar sesión").performScrollTo().assertIsEnabled()
        rule.runOnIdle {
            assertEquals(0, loginOpened)
            assertEquals("u-admin", session.getCurrentUser()?.id)
        }
    }

    @Test
    fun confirmingLogoutNavigatesToLoginFromTheDialog() {
        showProfile("u-admin")
        showLogoutDialog()
        rule.onNode(hasText("Cerrar sesión") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()
        rule.waitUntil(5_000) { loginOpened == 1 }
        rule.onNode(isDialog()).assertDoesNotExist()
        rule.runOnIdle { assertNull(session.getCurrentUser()) }
    }

    @Test
    fun contactSaveButtonAndErrorFollowTheEditedPhone() {
        showProfile("u-mateo")
        button("Guardar WhatsApp").performScrollTo().assertIsNotEnabled()
        val field = rule.onNode(hasSetTextAction())
        field.performScrollTo().performTextReplacement("123")
        closeSoftKeyboard()
        button("Guardar WhatsApp").performScrollTo().assertIsEnabled().performClick()
        rule.onNodeWithText(SaveContactPhoneUseCase.INVALID).performScrollTo().assertIsDisplayed()
        field.performScrollTo().performTextReplacement("71234567")
        closeSoftKeyboard()
        rule.onNodeWithText(SaveContactPhoneUseCase.INVALID).assertDoesNotExist()
        button("Guardar WhatsApp").performScrollTo().performClick()
        rule.waitUntil(5_000) { model?.state?.value?.prefs?.contactPhone == "71234567" }
        button("Guardar WhatsApp").performScrollTo().assertIsNotEnabled()
    }
}
