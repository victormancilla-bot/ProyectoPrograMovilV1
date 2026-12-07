package bo.edu.ucb.encuentra.feature.holidays.data.repository

import bo.edu.ucb.encuentra.feature.holidays.data.datasource.HolidayRemoteDataSource
import bo.edu.ucb.encuentra.feature.holidays.data.mapper.toDomain
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.repository.HolidayRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Feriados nacionales (los departamentales no cierran Objetos Perdidos de la sede). Se piden una vez por año y quedan
 * en memoria mientras la app está abierta.
 */
class HolidayRepositoryImpl(
    private val dataSource: HolidayRemoteDataSource,
    private val countryCode: String = BOLIVIA
) : HolidayRepository {

    private val cache = mutableMapOf<Int, List<Holiday>>()
    private val mutex = Mutex()

    override suspend fun getHolidays(year: Int): Result<List<Holiday>> = runCatching {
        mutex.withLock {
            cache[year] ?: dataSource.getPublicHolidays(year, countryCode)
                .filter { it.global }
                .map { it.toDomain() }
                .sortedBy { it.date }
                .also { cache[year] = it }
        }
    }

    private companion object {
        const val BOLIVIA = "BO"
    }
}
