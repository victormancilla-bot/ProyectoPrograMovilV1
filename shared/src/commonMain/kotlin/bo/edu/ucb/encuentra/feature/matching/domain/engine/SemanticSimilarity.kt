package bo.edu.ucb.encuentra.feature.matching.domain.engine

import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.core.util.SensitiveText
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * M03 · Similitud semántica entre la descripción del reporte y la de cada candidato (0–1). Corre SOLO sobre los
 * candidatos que ya pasaron el filtro duro de M01 (pocos), nunca sobre todo el inventario.
 */
interface SemanticSimilarityProvider {
    suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double>
}

/**
 * M03 · Fallback local: TF-IDF + coseno. Las palabras raras ("pikachu", "xps") pesan más que las comunes
 * ("negro", "funda"), así dos descripciones que comparten un detalle distintivo se parecen mucho.
 */
object TfIdfSimilarity : SemanticSimilarityProvider {

    override suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double> {
        if (candidates.isEmpty()) return emptyMap()
        val docs = candidates.mapValues { (_, text) -> terms(text) }
        val queryTerms = terms(query)
        if (queryTerms.isEmpty()) return emptyMap()
        val all = docs.values + listOf(queryTerms)
        val idf = all.flatMap { it.keys }.toSet().associateWith { term ->
            ln((1.0 + all.size) / (1.0 + all.count { term in it })) + 1.0
        }
        val queryVector = queryTerms.weighted(idf)
        return docs.mapValues { (_, d) -> cosine(queryVector, d.weighted(idf)) }
    }

    /** Frecuencia de cada palabra útil (mismas reglas que M02 + plural simple: "audífonos" = "audífono"). */
    internal fun terms(text: String): Map<String, Int> =
        MatchEngine.keywords(text).map(::stem).groupingBy { it }.eachCount()

    internal fun stem(word: String): String = when {
        word.length > 5 && word.endsWith("es") -> word.dropLast(2)
        word.length > 4 && word.endsWith("s") -> word.dropLast(1)
        else -> word
    }

    private fun Map<String, Int>.weighted(idf: Map<String, Double>) = mapValues { (t, n) -> n * (idf[t] ?: 1.0) }

    private fun cosine(a: Map<String, Double>, b: Map<String, Double>): Double {
        val dot = a.entries.sumOf { (t, w) -> w * (b[t] ?: 0.0) }
        val norm = sqrt(a.values.sumOf { it * it }) * sqrt(b.values.sumOf { it * it })
        return if (norm == 0.0) 0.0 else (dot / norm).coerceIn(0.0, 1.0)
    }
}

/**
 * M03 · Intenta el proxy remoto (N03: la API key de embeddings vive en el servidor, nunca en la app) y, si no hay
 * proxy o falla, usa el cálculo local. Al proxy solo viaja texto sin datos personales ([SensitiveText.redact]).
 */
class FallbackSemanticSimilarity(
    private val remote: SemanticSimilarityProvider?,
    private val local: SemanticSimilarityProvider = TfIdfSimilarity
) : SemanticSimilarityProvider {
    override suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double> {
        val safeQuery = SensitiveText.redact(query)
        val safeCandidates = candidates.mapValues { (_, text) -> SensitiveText.redact(text) }
        remote?.let { proxy ->
            safeCall { proxy.similarities(safeQuery, safeCandidates) }.getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it.mapValues { (_, s) -> s.coerceIn(0.0, 1.0) } }
        }
        return local.similarities(safeQuery, safeCandidates)
    }
}

/** Sin similitud semántica: el score queda igual al de M02 (tests de M01/M02 y matching sin M03). */
object NoSemanticSimilarity : SemanticSimilarityProvider {
    override suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double> = emptyMap()
}
