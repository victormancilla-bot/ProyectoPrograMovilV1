package bo.edu.ucb.encuentra.feature.holidays.data.service

import bo.edu.ucb.encuentra.feature.holidays.data.datasource.HolidayRemoteDataSource
import bo.edu.ucb.encuentra.feature.holidays.data.dto.HolidayDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Conectividad (Ktor REST): feriados de Bolivia desde la API pública Nager.Date (sin clave).
 * `GET https://date.nager.at/api/v3/PublicHolidays/2026/BO` → lista JSON de [HolidayDto].
 * El cliente se recibe por parámetro para poder probarlo con `MockEngine`.
 */
class NagerDateApiService(private val client: HttpClient = createClient()) : HolidayRemoteDataSource {

    override suspend fun getPublicHolidays(year: Int, countryCode: String): List<HolidayDto> =
        client.get("$BASE_URL/PublicHolidays/$year/$countryCode").body()

    companion object {
        const val BASE_URL = "https://date.nager.at/api/v3"

        /** Cliente Ktor con JSON (ContentNegotiation) y errores HTTP como excepción (`expectSuccess`). */
        fun createClient(): HttpClient = HttpClient { configure() }

        fun io.ktor.client.HttpClientConfig<*>.configure() {
            expectSuccess = true
            install(ContentNegotiation) {
                json(
                    Json {
                        prettyPrint = true
                        isLenient = true
                        ignoreUnknownKeys = true
                    }
                )
            }
        }
    }
}
