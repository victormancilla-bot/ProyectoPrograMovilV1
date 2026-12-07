package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.FixedAppConfig
import bo.edu.ucb.encuentra.core.InMemoryPreferences
import bo.edu.ucb.encuentra.core.RecordingMessages
import bo.edu.ucb.encuentra.core.data.local.seed.SeedData
import bo.edu.ucb.encuentra.core.domain.repository.NoRemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.PushTokenRegistry
import bo.edu.ucb.encuentra.core.domain.usecase.GetAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveDevicePreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveUserPreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SaveContactPhoneUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetLanguageUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetNotificationPreferenceUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetThemeUseCase
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.usecase.GetHowItWorksUseCase
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.screen.HowItWorksScreen
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.HowItWorksViewModel
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.LogoutUseCase
import bo.edu.ucb.encuentra.feature.profile.presentation.screen.ProfileScreen
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileViewModel
import bo.edu.ucb.encuentra.feature.holidays.FakeHolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.FindHolidayUseCase
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

private class FakePushTokens : PushTokenRegistry {
    var unregistered = 0
    override suspend fun unregister() { unregistered++ }
}

class HowItWorksAndProfileUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUpKoin() {
        startKoin {
            modules(module {
                factory { HolidaysViewModel(FindHolidayUseCase(FakeHolidayRepository(emptyList()))) }
            })
        }
    }

    @After
    fun tearDownKoin() {
        stopKoin()
    }

    @Test
    fun howItWorksShowsStepsAndEmitsEvents() {
        var report = 0
        var back = 0
        val viewModel = HowItWorksViewModel(GetHowItWorksUseCase(GetAppConfigUseCase(FixedAppConfig())))
        
        rule.setScreen {
            HowItWorksScreen(
                viewModel = viewModel,
                onReport = { report++ },
                onNavigateBack = { back++ }
            )
        }
        
        rule.onNodeWithText("Reporta lo que perdiste").assertIsDisplayed()
        rule.onNodeWithText("Te avisamos si aparece").assertIsDisplayed()
        
        rule.onNodeWithText("Reportar objeto", substring = true).performClick()
        assertEquals(1, report)
    }

    @Test
    fun profileShowsUserDataAndAllowsLogout() {
        val mateo = SeedData.users.first { it.id == "u-mateo" }
        val session = TestSession(mateo)
        val user = GetCurrentUserUseCase(session)
        val prefs = InMemoryPreferences()
        val messages = RecordingMessages()
        val push = FakePushTokens()
        
        val viewModel = ProfileViewModel(
            LogoutUseCase(session, push, NoRemoteAuth),
            user,
            ObserveDevicePreferencesUseCase(prefs),
            ObserveUserPreferencesUseCase(prefs, user),
            SetThemeUseCase(prefs),
            SetLanguageUseCase(prefs),
            SetNotificationPreferenceUseCase(prefs, user),
            SaveContactPhoneUseCase(prefs, user),
            messages
        )

        var logoutClicked = 0
        rule.setScreen {
            ProfileScreen(
                viewModel = viewModel,
                onNavigateToLogin = { logoutClicked++ },
                onOpenDevMenu = {},
                onOpenUserRoles = {}
            )
        }
        
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Mateo Quispe") }
        
        rule.onNodeWithText("Mateo Quispe").assertIsDisplayed()
        rule.onNodeWithText("estudiante@ucb.edu.bo").assertIsDisplayed()
        
        rule.onNodeWithText("Cerrar sesión", substring = true).scrollIfNeeded().performClick()
        rule.onNodeWithText("¿Seguro que quieres cerrar sesión?", substring = true).assertIsDisplayed()
        
        rule.onNodeWithText("Cerrar sesión", substring = true).performClick() // El boton dentro del diálogo
        assertEquals(1, logoutClicked)
    }
}
