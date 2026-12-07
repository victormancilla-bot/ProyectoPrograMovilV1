package bo.edu.ucb.encuentra.feature.matching

import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.core.util.SensitiveText
import bo.edu.ucb.encuentra.feature.matching.domain.engine.FallbackSemanticSimilarity
import bo.edu.ucb.encuentra.feature.matching.domain.engine.MatchEngine
import bo.edu.ucb.encuentra.feature.matching.domain.engine.SemanticSimilarityProvider
import bo.edu.ucb.encuentra.feature.matching.domain.engine.TfIdfSimilarity
import bo.edu.ucb.encuentra.feature.matching.domain.model.MatchingConfig
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Proxy de prueba: guarda lo que recibió y responde lo que se le diga (o falla). */
private class FakeProxy(private val answer: Map<ItemId, Double>? = null) : SemanticSimilarityProvider {
    var received: String? = null
    override suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double> {
        received = query + " | " + candidates.values.joinToString(" | ")
        return answer ?: error("proxy caído")
    }
}

class SemanticMatchingTest {

    private val a = ItemId("fi-a")
    private val b = ItemId("fi-b")

    @Test
    fun aRareSharedDetailWeighsMoreThanCommonWords() = runTest {
        val scores = TfIdfSimilarity.similarities(
            "Calculadora negra con sticker de pikachu en la tapa",
            mapOf(a to "Calculadora negra, tapa con sticker de pikachu", b to "Calculadora negra con funda")
        )
        assertTrue(scores.getValue(a) > scores.getValue(b))
        assertTrue(scores.getValue(a) in 0.0..1.0)
    }

    @Test
    fun pluralsAndAccentsCountAsTheSameWord() = runTest {
        val scores = TfIdfSimilarity.similarities("audífonos inalámbricos", mapOf(a to "audifono inalambrico blanco"))
        assertTrue(scores.getValue(a) > 0.5)
    }

    @Test
    fun theSemanticScoreIsMixedWithTheM02Score() {
        assertEquals(70, MatchEngine.combine(70, null, 0.3))
        assertEquals(79, MatchEngine.combine(70, 1.0, 0.3)) // 0.7 * 70 + 0.3 * 100
        assertEquals(49, MatchEngine.combine(70, 0.0, 0.3))
        assertEquals(70, MatchEngine.combine(70, 1.0, 0.0))
    }

    @Test
    fun withSemanticTheDistinctiveItemRanksFirst() = runTest {
        // M06 (dataset chico): dos calculadoras iguales para M02; solo una comparte el detalle distintivo.
        val report = lostReport(description = "Tiene un sticker de pikachu atrás")
        val distinctive = foundItem(id = "fi-a", description = "Sticker de pikachu en la parte de atrás")
        val plain = foundItem(id = "fi-b", description = "Funda gris")
        val items = listOf(plain, distinctive)
        val config = MatchingConfig(semanticWeight = 0.5)
        val semantic = TfIdfSimilarity.similarities(
            MatchEngine.semanticText(report.title, report.description),
            items.associate { it.id to MatchEngine.semanticText(it.title, it.description) }
        )
        val ranked = MatchEngine.rank(report, items, config, semantic = semantic)
        assertEquals("fi-a", ranked.first().first.id.value)
    }

    @Test
    fun onlyTextWithoutPersonalDataGoesToTheProxy() = runTest {
        val proxy = FakeProxy(mapOf(a to 0.9))
        val scores = FallbackSemanticSimilarity(proxy).similarities(
            "Billetera con mi carnet 7654321 LP, nombre: Mateo Quispe, cel 71234567",
            mapOf(a to "Billetera café, tarjeta 4111 1111 1111 1111, correo mateo@ucb.edu.bo")
        )
        assertEquals(0.9, scores.getValue(a))
        val sent = proxy.received!!
        listOf("7654321", "Mateo Quispe", "71234567", "4111", "mateo@ucb.edu.bo").forEach { assertFalse(it in sent, it) }
        assertTrue("Billetera" in sent)
    }

    @Test
    fun ifTheProxyFailsTheLocalCalculationIsUsed() = runTest {
        val scores = FallbackSemanticSimilarity(FakeProxy(answer = null)).similarities("calculadora casio", mapOf(a to "calculadora casio"))
        assertTrue(scores.getValue(a) > 0.9)
    }

    @Test
    fun sensitiveDataIsDetected() {
        assertTrue(SensitiveText.containsSensitive("CI 4567890 LP"))
        assertTrue(SensitiveText.containsSensitive("4111-1111-1111-1111"))
        assertFalse(SensitiveText.containsSensitive("Calculadora Casio fx-991"))
    }
}
