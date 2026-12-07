package bo.edu.ucb.encuentra.feature.holidays.domain.repository

import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday

interface HolidayRepository {
    /** Feriados nacionales del año, ordenados por fecha. Falla si no hay internet y el año no estaba en caché. */
    suspend fun getHolidays(year: Int): Result<List<Holiday>>
}
