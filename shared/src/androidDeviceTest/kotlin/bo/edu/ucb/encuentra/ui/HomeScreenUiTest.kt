package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.data.local.seed.SeedData
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.home.domain.model.HomeActivity
import bo.edu.ucb.encuentra.feature.home.domain.repository.HomeActivityRepository
import bo.edu.ucb.encuentra.feature.home.domain.usecase.ObserveHomeActivityUseCase
import bo.edu.ucb.encuentra.feature.home.presentation.screen.HomeScreen
import bo.edu.ucb.encuentra.feature.home.presentation.viewmodel.HomeViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Q01 · Inicio del estudiante (F03): saludo, actividad en vivo y accesos. */
class HomeScreenUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val mateo = SeedData.users.first { it.id == "u-mateo" }
    private val activity = MutableStateFlow(HomeActivity(activeReports = 2, newMatches = 1))
    private var openedWizard = 0

    private fun showHome(language: String = "es") {
        val session = TestSession(mateo)
        val repository = object : HomeActivityRepository {
            override fun observe(userId: String) = activity
        }
        val viewModel = HomeViewModel(GetCurrentUserUseCase(session), ObserveHomeActivityUseCase(repository, session))
        rule.setScreen(language) {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToReportWizard = { openedWizard++ },
                onNavigateToMyReports = {},
                onNavigateToMatches = {},
                onNavigateToFoundCatalog = {},
                onNavigateToHowItWorks = {}
            )
        }
    }

    @Test
    fun greetsTheStudentAndShowsTheActivity() {
        showHome()
        rule.onNodeWithText("¡Hola, Mateo!").assertIsDisplayed()
        rule.onNodeWithText("2 reportes activos").assertIsDisplayed()
        rule.onNodeWithText("1 coincidencia nueva").assertIsDisplayed()
    }

    @Test
    fun theActivityUpdatesLive() {
        showHome()
        activity.value = HomeActivity(activeReports = 1, newMatches = 3)
        rule.onNodeWithText("1 reporte activo").assertIsDisplayed()
        rule.onNodeWithText("3 coincidencias nuevas").assertIsDisplayed()
    }

    @Test
    fun reportItemOpensTheWizard() {
        showHome()
        rule.onNodeWithText("Reportar objeto").performClick()
        assertEquals(1, openedWizard)
    }

    @Test
    fun domainTextsAreTranslatedToEnglish() {
        showHome(language = "en")
        rule.onNodeWithText("Hi, Mateo!").assertIsDisplayed()
        rule.onNodeWithText("2 active reports").assertIsDisplayed()
        rule.onNodeWithText("Report item").assertIsDisplayed()
    }
}
