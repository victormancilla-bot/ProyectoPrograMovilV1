package bo.edu.ucb.encuentra.feature.holidays.domain.usecase

import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.repository.HolidayRepository
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Próximos feriados desde hoy (incluye los de enero del año siguiente cuando estamos en diciembre). */
class GetUpcomingHolidaysUseCase(
    private val repository: HolidayRepository,
    private val clock: Clock,
    private val timeZone: TimeZone
) {
    suspend operator fun invoke(limit: Int = DEFAULT_LIMIT): Result<List<Holiday>> {
        val today = clock.todayIn(timeZone)
        val years = listOf(today.year, today.year + 1).map { repository.getHolidays(it) }
        if (years.all { it.isFailure }) return Result.failure(years.first().exceptionOrNull()!!)
        return Result.success(
            years.flatMap { it.getOrDefault(emptyList()) }
                .filter { it.date >= today }
                .sortedBy { it.date }
                .take(limit)
        )
    }

    private companion object {
        const val DEFAULT_LIMIT = 4
    }
}

/** ¿Ese día es feriado? Sin conexión responde `null` (no se bloquea la entrega por no poder consultar). */
class FindHolidayUseCase(private val repository: HolidayRepository) {
    suspend operator fun invoke(date: LocalDate): Holiday? =
        repository.getHolidays(date.year).getOrNull()?.firstOrNull { it.date == date }
}
