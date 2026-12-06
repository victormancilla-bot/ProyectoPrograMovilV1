package bo.edu.ucb.encuentra.feature.holidays.domain.model

import kotlinx.datetime.LocalDate

/** Feriado nacional: ese día Objetos Perdidos no atiende. */
data class Holiday(
    val date: LocalDate,
    /** Nombre en español ("Navidad"). */
    val localName: String,
    /** Nombre en inglés ("Christmas Day"). */
    val englishName: String
)
