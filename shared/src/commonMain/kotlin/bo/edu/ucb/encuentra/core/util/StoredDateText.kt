package bo.edu.ucb.encuentra.core.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number

/**
 * Fechas para los textos que se GUARDAN (notificaciones, auditoría): siempre en español, como el resto de esos datos.
 * La capa de datos no usa los formatos de la UI (core/presentation), que se traducen al idioma elegido.
 */
private val SHORT_MONTHS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** "5 nov 2026". */
fun LocalDate.storedShort(): String = "$day ${SHORT_MONTHS[month.number - 1]} $year"

/** "09:30". */
fun LocalTime.storedHm(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
