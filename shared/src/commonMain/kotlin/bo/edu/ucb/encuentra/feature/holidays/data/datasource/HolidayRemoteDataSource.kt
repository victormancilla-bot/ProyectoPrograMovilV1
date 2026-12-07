package bo.edu.ucb.encuentra.feature.holidays.data.datasource

import bo.edu.ucb.encuentra.feature.holidays.data.dto.HolidayDto

/** Origen remoto de los feriados (la implementación con Ktor es [bo.edu.ucb.encuentra.feature.holidays.data.service.NagerDateApiService]). */
interface HolidayRemoteDataSource {
    suspend fun getPublicHolidays(year: Int, countryCode: String): List<HolidayDto>
}
