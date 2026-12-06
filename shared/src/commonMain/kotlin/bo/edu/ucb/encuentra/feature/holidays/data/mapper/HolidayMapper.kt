package bo.edu.ucb.encuentra.feature.holidays.data.mapper

import bo.edu.ucb.encuentra.feature.holidays.data.dto.HolidayDto
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import kotlinx.datetime.LocalDate

fun HolidayDto.toDomain(): Holiday = Holiday(
    date = LocalDate.parse(date),
    localName = localName,
    englishName = name
)
