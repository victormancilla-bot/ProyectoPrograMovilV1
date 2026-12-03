package bo.edu.ucb.encuentra.feature.matching

import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.FoundItem
import bo.edu.ucb.encuentra.core.domain.model.LostReport
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import bo.edu.ucb.encuentra.feature.matching.domain.engine.MatchEngine
import bo.edu.ucb.encuentra.feature.matching.domain.engine.TfIdfSimilarity
import bo.edu.ucb.encuentra.feature.matching.domain.model.MatchingConfig
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

/**
 * M06 · Dataset de casos reales del campus: cada caso es un reporte, los objetos que había en custodia ese día y cuál
 * era el correcto (o ninguno). Mide el matching completo (M01 + M02 + M03) como lo corre la app.
 */
private data class Case(val name: String, val report: LostReport, val items: List<FoundItem>, val expected: String?)

/** Igual que en MatchEngineTest: fin del rango de pérdida de los reportes de prueba. */
private val LOST_TO = kotlin.time.Instant.parse("2026-11-01T12:00:00-04:00")

private val config = MatchingConfig() // valores por defecto de Remote Config (umbral 30, semántica 0.3)

private val cases = listOf(
    Case(
        "Calculadora con sticker distintivo entre dos casi iguales",
        lostReport(description = "Casio fx-991 con sticker de pikachu atrás"),
        listOf(
            foundItem(id = "fi-ok", title = "Calculadora Casio", description = "Tiene un sticker de pikachu en la tapa"),
            foundItem(id = "fi-otra", title = "Calculadora Casio", description = "Sin funda, pantalla rayada")
        ),
        "fi-ok"
    ),
    Case(
        "Mismo objeto encontrado en otra zona pero misma descripción",
        lostReport(zone = CampusZone.BIBLIOTECA_CENTRAL, description = "calculadora negra nombre Mateo en cinta"),
        listOf(
            foundItem(id = "fi-ok", zone = CampusZone.CAFETERIA, description = "Calculadora negra con cinta que dice Mateo"),
            foundItem(id = "fi-otra", zone = CampusZone.BLOQUE_A, color = "Azul", brand = "Texas Instruments", description = "Graficadora")
        ),
        "fi-ok"
    ),
    Case(
        "El dueño no recuerda la marca",
        lostReport(brand = null, description = "negra, botón ON gastado"),
        listOf(
            foundItem(id = "fi-ok", description = "Botón ON muy gastado"),
            foundItem(id = "fi-otra", color = "Blanco", description = "Nueva, con protector")
        ),
        "fi-ok"
    ),
    Case(
        "Encontrada días después del rango de pérdida",
        lostReport(description = "Casio negra"),
        listOf(
            foundItem(id = "fi-ok", foundAt = LOST_TO + 5.days, description = "Casio negra encontrada en el aula"),
            foundItem(id = "fi-otra", foundAt = LOST_TO + 25.days, color = "Gris", description = "Calculadora gris")
        ),
        "fi-ok"
    ),
    Case(
        "Laptop: la subcategoría manda (un celular no compite)",
        lostReport(subcategory = Subcategory.LAPTOP, title = "Laptop Dell", brand = "Dell", color = "Gris", description = "Dell XPS con sticker UCB"),
        listOf(
            foundItem(id = "fi-ok", subcategory = Subcategory.LAPTOP, title = "Laptop", brand = "Dell", color = "Gris", description = "XPS 13 con sticker de la UCB"),
            foundItem(id = "fi-cel", subcategory = Subcategory.CELULAR, title = "Celular Dell", brand = "Dell", color = "Gris", description = "sticker UCB")
        ),
        "fi-ok"
    ),
    Case(
        "Sin el objeto correcto en custodia: nada pasa el umbral",
        lostReport(color = "Rojo", brand = "HP", zone = CampusZone.PARQUEO, description = "Calculadora roja HP"),
        listOf(
            foundItem(id = "fi-1", color = "Blanco", brand = "Casio", zone = CampusZone.BLOQUE_D, foundAt = LOST_TO + 28.days, description = "Casio blanca con funda")
        ),
        null
    ),
    Case(
        "Objeto de otra sede no aparece",
        lostReport(campus = bo.edu.ucb.encuentra.core.domain.model.Campus.COCHABAMBA, description = "Casio negra"),
        listOf(foundItem(id = "fi-otra-sede", campus = bo.edu.ucb.encuentra.core.domain.model.Campus.LA_PAZ, description = "Casio negra")),
        null
    ),
    Case(
        "Objeto ya entregado no se propone",
        lostReport(description = "Casio negra"),
        listOf(foundItem(id = "fi-entregado", status = bo.edu.ucb.encuentra.core.domain.model.ItemStatus.ENTREGADO, description = "Casio negra")),
        null
    )
)

class MatchingDatasetTest {

    private suspend fun topFor(case: Case): String? {
        val candidates = MatchEngine.candidates(case.report, case.items, config)
        val semantic = TfIdfSimilarity.similarities(
            MatchEngine.semanticText(case.report.title, case.report.description),
            candidates.associate { it.id to MatchEngine.semanticText(it.title, it.description) }
        )
        return MatchEngine.rank(case.report, case.items, config, semantic = semantic).firstOrNull()?.first?.id?.value
    }

    @Test
    fun everyCaseOfTheDatasetGetsTheExpectedTopMatch() = runTest {
        val failures = cases.mapNotNull { case ->
            val top = topFor(case)
            if (top == case.expected) null else "${case.name}: esperado ${case.expected}, salió $top"
        }
        assertEquals(emptyList(), failures)
    }

    @Test
    fun precisionAtOneOverTheDatasetIsAtLeastNinetyPercent() = runTest {
        val withAnswer = cases.filter { it.expected != null }
        val hits = withAnswer.count { topFor(it) == it.expected }
        val precision = hits.toDouble() / withAnswer.size
        assertTrue(precision >= 0.9, "precisión@1 = $precision")
    }
}
