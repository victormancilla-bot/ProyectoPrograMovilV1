package bo.edu.ucb.encuentra.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Clean Architecture: cada feature tiene sus 3 capas (data, domain, presentation) y las dependencias solo apuntan
 * hacia el dominio. Revisa los imports de todo el código común; si alguien rompe una regla, el test dice dónde.
 *
 *   presentation ──▶ domain ◀── data        (di y App.kt arman todo: pueden importar cualquier capa)
 */
class LayeredArchitectureTest {

    private val root = File("src/commonMain/kotlin/bo/edu/ucb/encuentra")
    private val ownPackage = "bo.edu.ucb.encuentra."

    private data class Source(val path: String, val layer: String?, val imports: List<String>)

    private val sources: List<Source> by lazy {
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.map { file ->
            val path = file.relativeTo(root).invariantSeparatorsPath
            val layer = path.split('/').firstOrNull { it in LAYERS }
            val imports = file.readLines().mapNotNull { Regex("""^import\s+(\S+)""").find(it)?.groupValues?.get(1) }
            Source(path, layer, imports)
        }.toList()
    }

    private fun ownLayersOf(import: String): Set<String> =
        if (import.startsWith(ownPackage)) import.removePrefix(ownPackage).split('.').filter { it in LAYERS + "di" }.toSet()
        else emptySet()

    private fun violations(layer: String, forbidden: (String) -> Boolean): List<String> =
        sources.filter { it.layer == layer }.flatMap { s -> s.imports.filter(forbidden).map { "${s.path} importa $it" } }

    @Test
    fun everyFeatureHasTheThreeLayers() {
        val features = root.resolve("feature").listFiles { f -> f.isDirectory }!!.sortedBy { it.name }
        assertTrue(features.size >= 10, "no se encontraron las features")
        val missing = features.flatMap { feature ->
            LAYERS.filter { layer ->
                feature.resolve(layer).walkTopDown().none { it.isFile && it.extension == "kt" }
            }.map { "${feature.name}/$it" }
        }
        assertEquals(emptyList(), missing, "features sin alguna capa (o con la capa vacía)")
    }

    @Test
    fun domainDependsOnNothingElse() {
        val frameworks = listOf("androidx.", "android.", "org.jetbrains.compose", "org.koin", "io.ktor", "dev.gitlive", "coil3")
        val found = violations("domain") { imp ->
            ownLayersOf(imp).any { it != "domain" } || frameworks.any { imp.startsWith(it) }
        }
        assertEquals(emptyList(), found, "el dominio solo puede usar el dominio (sin datos, UI, DI ni frameworks)")
    }

    @Test
    fun dataDoesNotKnowThePresentation() {
        val found = violations("data") { imp -> "presentation" in ownLayersOf(imp) || imp.startsWith("androidx.compose") }
        assertEquals(emptyList(), found, "la capa de datos no puede usar la de presentación")
    }

    @Test
    fun presentationDoesNotKnowTheData() {
        val found = violations("presentation") { imp -> "data" in ownLayersOf(imp) }
        assertEquals(emptyList(), found, "la presentación habla con el dominio (casos de uso), no con la capa de datos")
    }

    @Test
    fun viewModelsLiveInPresentation() {
        val misplaced = sources.filter { Regex("""ViewModel\.kt$""").containsMatchIn(it.path) && it.layer != "presentation" }
        assertEquals(emptyList(), misplaced.map { it.path })
    }

    private companion object {
        val LAYERS = setOf("data", "domain", "presentation")
    }
}
