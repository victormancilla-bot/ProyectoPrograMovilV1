package bo.edu.ucb.encuentra.feature.foundcatalog

import bo.edu.ucb.encuentra.feature.foundcatalog.domain.usecase.GetHowItWorksUseCase
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.HowItWorksEffect
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.HowItWorksEvent
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.HowItWorksViewModel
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
import bo.edu.ucb.encuentra.core.FixedAppConfig
import bo.edu.ucb.encuentra.core.domain.usecase.GetAppConfigUseCase
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class HowItWorksViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun initialStateHasFourSteps() {
        val viewModel = HowItWorksViewModel(GetHowItWorksUseCase(GetAppConfigUseCase(FixedAppConfig())))
        assertEquals(3, viewModel.state.value.steps.size)
    }

    @Test
    fun onReportEmitsNavigateToReport() = runTest {
        val viewModel = HowItWorksViewModel(GetHowItWorksUseCase(GetAppConfigUseCase(FixedAppConfig())))
        val effect = async { viewModel.effects.first() }
        viewModel.handleEvent(HowItWorksEvent.OnReport)
        advanceUntilIdle()
        assertEquals(HowItWorksEffect.NavigateToReport, effect.await())
    }

    @Test
    fun onBackEmitsNavigateBack() = runTest {
        val viewModel = HowItWorksViewModel(GetHowItWorksUseCase(GetAppConfigUseCase(FixedAppConfig())))
        val effect = async { viewModel.effects.first() }
        viewModel.handleEvent(HowItWorksEvent.OnBack)
        advanceUntilIdle()
        assertEquals(HowItWorksEffect.NavigateBack, effect.await())
    }
}
