package bo.edu.ucb.encuentra.feature.foundform.domain.model

import bo.edu.ucb.encuentra.core.domain.model.GeoPoint
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.AiSuggestion
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.CustodyPlace
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Borrador del formulario "Registrar Objeto" (H03), lo llena el staff.
 * [suggestedByAi] marca que categoría y color vinieron de la IA (H02): la IA sugiere, el staff confirma o corrige.
 */
data class FoundItemDraft(
    /** Fotos ya comprimidas (`file://...`) del paso 1, Captura (H01). Mínimo una. */
    val photos: List<String> = emptyList(),
    // Datos detectados (editables)
    val category: Category? = null,
    val subcategory: Subcategory? = null,
    val color: String? = null,
    val suggestedByAi: Boolean = false,
    /** H02: lo que sugirió la IA tal cual (para saber si el staff lo corrigió al registrar). */
    val aiSuggestion: AiSuggestion? = null,
    // Detalle
    val title: String = "",
    val brand: String = "",
    val features: String = "",
    // Dónde, cuándo y custodia
    val foundZone: CampusZone? = null,
    /** H04: punto marcado en el mapa (opcional). */
    val foundLocation: GeoPoint? = null,

    val custodyPlace: CustodyPlace? = null,
    val custodyDetail: String = "",
    val foundDate: LocalDate? = null,
    val foundTime: LocalTime? = null,
    /** 1-3 preguntas que solo el dueño puede responder (V01). */
    val controlQuestions: List<String> = listOf(""),
    /** Respuesta esperada de cada pregunta, en la misma posición. Privada: solo la ve el staff (V01). */
    val expectedAnswers: List<String> = listOf("")
) {
    /** H02: el staff cambió la categoría, la subcategoría o el color que sugirió la IA. */
    val aiCorrected: Boolean
        get() = aiSuggestion != null &&
            ((aiSuggestion.category != null && aiSuggestion.category != category) ||
                (aiSuggestion.subcategory != null && aiSuggestion.subcategory != subcategory) ||
                (aiSuggestion.color != null && aiSuggestion.color != color))

    /** Preguntas escritas con su respuesta esperada (las vacías se ignoran). */

    val questionsWithAnswers: List<Pair<String, String>>
        get() = controlQuestions.mapIndexed { i, q -> q.trim() to expectedAnswers.getOrElse(i) { "" }.trim() }
            .filter { it.first.isNotEmpty() }
}
