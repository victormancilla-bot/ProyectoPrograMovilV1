package bo.edu.ucb.encuentra.i18n

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** F09 · Español (base) e inglés tienen las mismas claves, ningún texto vacío y todo lo que usa el código existe. */
class StringsResourcesTest {

    private val resources = File("src/commonMain/composeResources")

    private fun keys(folder: String): Map<String, String> =
        Regex("""<string name="([^"]+)">(.*?)</string>""")
            .findAll(resources.resolve("$folder/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun spanishAndEnglishHaveTheSameKeysAndNoEmptyText() {
        val es = keys("values")
        val en = keys("values-en")
        assertEquals(es.keys, en.keys)
        assertTrue(es.values.none { it.isBlank() } && en.values.none { it.isBlank() })
    }

    /** Compose Multiplatform no interpreta \' ni \" (se verían con la barra): se escribe ' y " directo. */
    @Test
    fun noBackslashEscapedQuotes() {
        val escaped = (keys("values") + keys("values-en").mapKeys { "en:${it.key}" })
            .filterValues { it.contains("\\'") || it.contains("\\\"") }.keys
        assertEquals(emptySet(), escaped)
    }

    @Test
    fun everyStringUsedInTheCodeExists() {
        val defined = keys("values").keys
        val used = File("src/commonMain/kotlin").walkTopDown().filter { it.extension == "kt" }
            .flatMap { Regex("""Res\.string\.(\w+)""").findAll(it.readText()).map { m -> m.groupValues[1] } }
            .toSet()
        assertTrue(used.isNotEmpty())
        assertEquals(emptySet(), used - defined)
    }
}
