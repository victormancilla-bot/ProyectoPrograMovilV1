package bo.edu.ucb.encuentra.feature.holidays.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Feriado como lo devuelve la API REST de Nager.Date (`GET /api/v3/PublicHolidays/{año}/{país}`). */
@Serializable
data class HolidayDto(
    val date: String,
    @SerialName("localName")
    val localName: String,
    val name: String,
    /** `true` = feriado nacional; `false` = solo en algunos departamentos (`counties`). */
    val global: Boolean = true,
    val counties: List<String>? = null
)
