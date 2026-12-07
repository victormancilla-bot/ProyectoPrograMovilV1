package bo.edu.ucb.encuentra.feature.claims

import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.ObserveOpenClaimsUseCase
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimsEffect
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimsEvent
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimsViewModel
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.foundform.FixedClock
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClaimsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsOpenClaimsInitially() = runTest {
        val store = SeedClaimStore()
        val observeOpen = ObserveOpenClaimsUseCase(store, GetCurrentUserUseCase(FakeSession(staff)))
        val viewModel = ClaimsViewModel(observeOpen, FixedClock)
        advanceUntilIdle()
        
        val state = viewModel.state.value
        assertFalse(state.loading)
        assertTrue(state.claims.isNotEmpty())
    }

    @Test
    fun toggleExpandsAndCollapsesClaimSummary() = runTest {
        val store = SeedClaimStore()
        val observeOpen = ObserveOpenClaimsUseCase(store, GetCurrentUserUseCase(FakeSession(staff)))
        val viewModel = ClaimsViewModel(observeOpen, FixedClock)
        advanceUntilIdle()
        
        val claimId = "c-1025"
        
        viewModel.handleEvent(ClaimsEvent.OnToggle(claimId))
        assertTrue(claimId in viewModel.state.value.expanded)
        
        viewModel.handleEvent(ClaimsEvent.OnToggle(claimId))
        assertFalse(claimId in viewModel.state.value.expanded)
    }

    @Test
    fun clickingAClaimNavigatesToItsDetail() = runTest {
        val store = SeedClaimStore()
        val observeOpen = ObserveOpenClaimsUseCase(store, GetCurrentUserUseCase(FakeSession(staff)))
        val viewModel = ClaimsViewModel(observeOpen, FixedClock)
        
        val claimId = "c-1025"
        val effect = async { viewModel.effects.first() }
        viewModel.handleEvent(ClaimsEvent.OnClaimClicked(claimId))
        advanceUntilIdle()
        
        assertEquals(ClaimsEffect.NavigateToDetail(claimId), effect.await())
    }
}
