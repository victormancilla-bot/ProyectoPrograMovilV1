package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.matching.RecordingClaimRequester
import bo.edu.ucb.encuentra.feature.matching.SeedMatchRepository
import bo.edu.ucb.encuentra.feature.matching.domain.usecase.AnswerControlQuestionsUseCase
import bo.edu.ucb.encuentra.feature.matching.domain.usecase.ClaimMatchUseCase
import bo.edu.ucb.encuentra.feature.matching.domain.usecase.ObserveMatchDetailUseCase
import bo.edu.ucb.encuentra.feature.matching.domain.usecase.RejectMatchUseCase
import bo.edu.ucb.encuentra.feature.matching.presentation.screen.MatchDetailScreen
import bo.edu.ucb.encuentra.feature.matching.presentation.viewmodel.MatchDetailViewModel
import bo.edu.ucb.encuentra.feature.myreports.mateo
import bo.edu.ucb.encuentra.feature.reportwizard.FakeMatchingTrigger
import org.junit.Rule
import org.junit.Test

/** Q01 · Detalle de coincidencia (M05): el estudiante ve el puntaje y puede reclamar o descartar. */
class MatchDetailUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun showsTheScoreAndTheClaimActions() {
        val user = GetCurrentUserUseCase(TestSession(mateo))
        val repository = SeedMatchRepository()
        val requester = RecordingClaimRequester()
        val viewModel = MatchDetailViewModel(
            ItemId("m-calculadora"),
            ObserveMatchDetailUseCase(repository, user),
            ClaimMatchUseCase(requester, user),
            RejectMatchUseCase(repository, FakeMatchingTrigger()),
            AnswerControlQuestionsUseCase(requester)
        )
        rule.setScreen { MatchDetailScreen(matchId = "m-calculadora", viewModel = viewModel, onNavigateBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("92") }
        rule.onNodeWithText("92").assertIsDisplayed()
        rule.onNodeWithText("Esto es mío — verificar").scrollIfNeeded().assertIsDisplayed()
        rule.onNodeWithText("No es lo mío, seguir buscando").scrollIfNeeded().assertIsDisplayed()
    }
}
