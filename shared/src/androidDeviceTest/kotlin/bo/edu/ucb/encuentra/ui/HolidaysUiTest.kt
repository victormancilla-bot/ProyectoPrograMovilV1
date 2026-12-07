package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import bo.edu.ucb.encuentra.feature.holidays.FailingHolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.FakeHolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.GetUpcomingHolidaysUseCase
import bo.edu.ucb.encuentra.feature.holidays.presentation.screen.UpcomingHolidaysCard
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysViewModel
import bo.edu.ucb.encuentra.feature.holidays.domain.repository.HolidayRepository
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test

/** Q01 · Días sin atención (Ktor REST): la tarjeta muestra los feriados o el error sin conexión. */
class HolidaysUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val christmas = Holiday(LocalDate(2026, 12, 25), "Navidad", "Christmas Day")

    private fun showCard(repository: HolidayRepository, language: String = "es") {
        val viewModel = HolidaysViewModel(GetUpcomingHolidaysUseCase(repository, UiClock, UiTimeZone))
        rule.setScreen(language) { UpcomingHolidaysCard(viewModel = viewModel) }
    }

    @Test
    fun showsTheUpcomingHolidays() {
        showCard(FakeHolidayRepository(listOf(christmas)))
        rule.onNodeWithText("Días sin atención").assertIsDisplayed()
        rule.onNodeWithText("Navidad").assertIsDisplayed()
        rule.onNodeWithText("25 de diciembre de 2026").assertIsDisplayed()
    }

    @Test
    fun showsTheHolidayNameInEnglish() {
        showCard(FakeHolidayRepository(listOf(christmas)), language = "en")
        rule.onNodeWithText("Christmas Day").assertIsDisplayed()
        rule.onNodeWithText("December 25, 2026").assertIsDisplayed()
    }

    @Test
    fun withoutConnectionShowsTheErrorAndRetry() {
        showCard(FailingHolidayRepository)
        rule.onNodeWithText("No se pudieron cargar los feriados (sin conexión).").assertIsDisplayed()
        rule.onNodeWithText("Reintentar").assertIsDisplayed()
    }
}
