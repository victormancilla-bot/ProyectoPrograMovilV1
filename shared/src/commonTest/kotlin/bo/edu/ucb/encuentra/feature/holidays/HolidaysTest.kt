package bo.edu.ucb.encuentra.feature.holidays

import bo.edu.ucb.encuentra.feature.holidays.data.datasource.HolidayRemoteDataSource
import bo.edu.ucb.encuentra.feature.holidays.data.dto.HolidayDto
import bo.edu.ucb.encuentra.feature.holidays.data.repository.HolidayRepositoryImpl
import bo.edu.ucb.encuentra.feature.holidays.data.service.NagerDateApiService
import bo.edu.ucb.encuentra.feature.holidays.data.service.NagerDateApiService.Companion.configure
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.repository.HolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.FindHolidayUseCase
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.GetUpcomingHolidaysUseCase
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Conectividad (Ktor REST): feriados de Bolivia desde Nager.Date, de la API a la pantalla. */
@OptIn(ExperimentalCoroutinesApi::class)
class HolidaysTest {

    /** Respuesta real de la API (recortada), con campos que la app no usa. */
    private val json2026 = """
        [
          {"date":"2026-11-02","localName":"Día de Todos los Santos","name":"All Souls' Day","countryCode":"BO","fixed":false,"global":true,"counties":null,"launchYear":null,"types":["Public"]},
          {"date":"2026-11-10","localName":"Aniversario de Potosí","name":"Potosí Day","countryCode":"BO","fixed":true,"global":false,"counties":["BO-P"],"launchYear":null,"types":["Public"]},
          {"date":"2026-12-25","localName":"Navidad","name":"Christmas Day","countryCode":"BO","fixed":true,"global":true,"counties":null,"launchYear":null,"types":["Public"]}
        ]
    """.trimIndent()
    private val json2027 = """
        [{"date":"2027-01-01","localName":"Año Nuevo","name":"New Year's Day","countryCode":"BO","global":true,"counties":null,"types":["Public"]},
         {"date":"2027-01-22","localName":"Día del Estado Plurinacional","name":"Plurinational State Day","countryCode":"BO","global":true,"counties":null,"types":["Public"]}]
    """.trimIndent()

    private val requested = mutableListOf<String>()

    private fun apiService(failing: Boolean = false) = NagerDateApiService(
        HttpClient(
            MockEngine { request ->
                requested += request.url.toString()
                val body = if (request.url.encodedPath.contains("2027")) json2027 else json2026
                if (failing) respond("", HttpStatusCode.ServiceUnavailable)
                else respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        ) { configure() }
    )

    /** 6 de diciembre de 2026, 10:00 en Bolivia. */
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-06T14:00:00Z")
    }
    private val bolivia = TimeZone.of("America/La_Paz")

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun serviceCallsTheRestEndpointAndParsesTheJson() = runTest {
        val dtos = apiService().getPublicHolidays(2026, "BO")
        assertEquals(listOf("https://date.nager.at/api/v3/PublicHolidays/2026/BO"), requested)
        assertEquals(3, dtos.size)
        assertEquals(HolidayDto("2026-12-25", "Navidad", "Christmas Day", global = true, counties = null), dtos.last())
    }

    @Test
    fun repositoryKeepsNationalHolidaysMapsThemAndCachesTheYear() = runTest {
        val repository = HolidayRepositoryImpl(apiService())
        val first = repository.getHolidays(2026).getOrThrow()
        repository.getHolidays(2026)
        assertEquals(listOf(LocalDate(2026, 11, 2), LocalDate(2026, 12, 25)), first.map { it.date })
        assertEquals(Holiday(LocalDate(2026, 12, 25), "Navidad", "Christmas Day"), first.last())
        assertEquals(1, requested.size, "el año se pide una sola vez")
    }

    @Test
    fun withoutConnectionTheRepositoryFailsAndFindHolidayDoesNotBlock() = runTest {
        val repository = HolidayRepositoryImpl(apiService(failing = true))
        assertTrue(repository.getHolidays(2026).isFailure)
        assertNull(FindHolidayUseCase(repository)(LocalDate(2026, 12, 25)))
    }

    @Test
    fun upcomingHolidaysStartTodayAndCrossIntoNextYear() = runTest {
        val upcoming = GetUpcomingHolidaysUseCase(HolidayRepositoryImpl(apiService()), clock, bolivia)(limit = 2).getOrThrow()
        assertEquals(listOf("Navidad", "Año Nuevo"), upcoming.map { it.localName })
    }

    @Test
    fun findHolidayAnswersForAGivenDay() = runTest {
        val find = FindHolidayUseCase(HolidayRepositoryImpl(apiService()))
        assertEquals("Christmas Day", find(LocalDate(2026, 12, 25))?.englishName)
        assertNull(find(LocalDate(2026, 12, 24)))
    }

    @Test
    fun viewModelShowsTheHolidaysOrTheError() = runTest {
        val christmas = Holiday(LocalDate(2026, 12, 25), "Navidad", "Christmas Day")
        val ok = HolidaysViewModel(GetUpcomingHolidaysUseCase(FakeHolidayRepository(listOf(christmas)), clock, bolivia))
        assertFalse(ok.state.value.loading)
        assertEquals(listOf(christmas), ok.state.value.holidays)

        val offline = HolidaysViewModel(GetUpcomingHolidaysUseCase(FailingHolidayRepository, clock, bolivia))
        assertTrue(offline.state.value.error)
        assertTrue(offline.state.value.holidays.isEmpty())
    }
}

/** Repositorio en memoria para los tests de otras features (p. ej. la entrega). */
internal class FakeHolidayRepository(private val holidays: List<Holiday>) : HolidayRepository {
    override suspend fun getHolidays(year: Int): Result<List<Holiday>> = Result.success(holidays.filter { it.date.year == year })
}

/** Sin conexión: la API no responde. */
internal object FailingHolidayRepository : HolidayRepository {
    override suspend fun getHolidays(year: Int): Result<List<Holiday>> = Result.failure(IllegalStateException("sin conexión"))
}
