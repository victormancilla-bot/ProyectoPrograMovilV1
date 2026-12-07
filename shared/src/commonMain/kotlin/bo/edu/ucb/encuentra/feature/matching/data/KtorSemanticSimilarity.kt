package bo.edu.ucb.encuentra.feature.matching.data

import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.matching.domain.engine.SemanticSimilarityProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * M03 · Cliente del proxy de embeddings (N03). Contrato:
 * `POST {url}` con `{"query": "...", "candidates": [{"id": "fi-1", "text": "..."}]}` →
 * `{"scores": {"fi-1": 0.83}}`. La API key del proveedor de embeddings está en el servidor, nunca en la app.
 */
class KtorSemanticSimilarity(
    private val client: HttpClient,
    private val url: String
) : SemanticSimilarityProvider {

    override suspend fun similarities(query: String, candidates: Map<ItemId, String>): Map<ItemId, Double> {
        val request = ProxyRequest(query, candidates.map { (id, text) -> ProxyCandidate(id.value, text) })
        val response = client.post(url) {
            setBody(TextContent(json.encodeToString(ProxyRequest.serializer(), request), ContentType.Application.Json))
        }
        check(response.status.isSuccess()) { "Proxy de similitud: HTTP ${response.status.value}" }
        val scores = json.decodeFromString(ProxyResponse.serializer(), response.bodyAsText()).scores
        return scores.mapKeys { ItemId(it.key) }.filterKeys { it in candidates }
    }

    @Serializable
    private data class ProxyCandidate(val id: String, val text: String)

    @Serializable
    private data class ProxyRequest(val query: String, val candidates: List<ProxyCandidate>)

    @Serializable
    private data class ProxyResponse(val scores: Map<String, Double> = emptyMap())

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
