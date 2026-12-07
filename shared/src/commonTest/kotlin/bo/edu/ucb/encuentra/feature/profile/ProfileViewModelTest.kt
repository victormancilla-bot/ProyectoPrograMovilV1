package bo.edu.ucb.encuentra.feature.profile

import bo.edu.ucb.encuentra.core.InMemoryPreferences
import bo.edu.ucb.encuentra.core.RecordingMessages
import bo.edu.ucb.encuentra.core.domain.model.AppLanguage
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.ThemeMode
import bo.edu.ucb.encuentra.core.domain.repository.NoRemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.PushTokenRegistry
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveDevicePreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.ObserveUserPreferencesUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SaveContactPhoneUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetLanguageUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetNotificationPreferenceUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.SetThemeUseCase
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.myreports.mateo
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.LogoutUseCase
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileEffect
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileEvent
import bo.edu.ucb.encuentra.feature.profile.presentation.viewmodel.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakePushTokens : PushTokenRegistry {
    var unregistered = 0
    override suspend fun unregister() { unregistered++ }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val prefs = InMemoryPreferences()
    private val messages = RecordingMessages()
    private val session = FakeSession(mateo)
    private val user = GetCurrentUserUseCase(session)
    private val push = FakePushTokens()
    
    private lateinit var viewModel: ProfileViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = ProfileViewModel(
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
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsUserAndPreferences() = runTest {
        advanceUntilIdle()
        assertEquals(mateo.id, viewModel.state.value.user?.id)
        assertEquals(ThemeMode.SISTEMA, viewModel.state.value.device.theme)
        assertTrue(viewModel.state.value.prefs.disabledNotifications.isEmpty())
    }

    @Test
    fun changeThemeAndLanguage() = runTest {
        viewModel.handleEvent(ProfileEvent.OnThemeSelected(ThemeMode.OSCURO))
        viewModel.handleEvent(ProfileEvent.OnLanguageSelected(AppLanguage.EN))
        advanceUntilIdle()
        
        assertEquals(ThemeMode.OSCURO, viewModel.state.value.device.theme)
        assertEquals(AppLanguage.EN, viewModel.state.value.device.language)
    }

    @Test
    fun toggleNotificationPreference() = runTest {
        viewModel.handleEvent(ProfileEvent.OnNotificationToggled(NotificationType.NEW_MATCH, false))
        advanceUntilIdle()
        
        assertTrue(NotificationType.NEW_MATCH in viewModel.state.value.prefs.disabledNotifications)
    }

    @Test
    fun saveContactPhoneShowsSuccessMessage() = runTest {
        viewModel.handleEvent(ProfileEvent.OnPhoneChanged("71234567"))
        viewModel.handleEvent(ProfileEvent.OnSavePhone)
        advanceUntilIdle()
        
        assertEquals("71234567", viewModel.state.value.phone)
        assertTrue(messages.shown.isNotEmpty())
    }

    @Test
    fun requestLogoutAndConfirmEmitsNavigateToLogin() = runTest {
        viewModel.handleEvent(ProfileEvent.OnRequestLogout)
        assertTrue(viewModel.state.value.confirmLogout)
        
        val effect = async { viewModel.effects.first() }
        viewModel.handleEvent(ProfileEvent.OnLogout)
        advanceUntilIdle()
        
        assertEquals(ProfileEffect.NavigateToLogin, effect.await())
        assertNull(session.getCurrentUser())
        assertEquals(1, push.unregistered)
    }
}
