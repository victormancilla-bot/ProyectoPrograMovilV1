package bo.edu.ucb.encuentra.core.domain.repository

import bo.edu.ucb.encuentra.core.util.SensitiveText

/** Una línea de texto encontrada en la foto y su rectángulo (en píxeles de la imagen analizada). */
data class TextRegion(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Resultado de preparar la foto pública: JPEG ya difuminado y cuántas zonas se taparon. */
class RedactedPhoto(val jpeg: ByteArray, val blurredRegions: Int)

/**
 * S06 · Antes de publicar una foto (miniatura del catálogo) se busca texto con datos sensibles (CI, tarjeta,
 * teléfono, correo, "nombre: …") y se difumina esa zona. Android: ML Kit Text Recognition; iOS: sin detección
 * (fallback manual: no se sube foto desde iOS, H06).
 */
interface PhotoRedactor {
    suspend fun redact(localUri: String, maxSide: Int, quality: Int): RedactedPhoto?
}

/** S06 · Qué líneas se tapan. Se agranda un poco el rectángulo para que no se lean los bordes. */
object SensitiveRegions {
    const val MARGIN = 6

    fun select(lines: List<TextRegion>): List<TextRegion> =
        lines.filter { SensitiveText.containsSensitive(it.text) || looksLikeIdDocument(it.text) }
            .map { it.copy(left = it.left - MARGIN, top = it.top - MARGIN, right = it.right + MARGIN, bottom = it.bottom + MARGIN) }

    /** Encabezados típicos de carnets y tarjetas: si aparecen, el nombre que los acompaña suele estar cerca. */
    private fun looksLikeIdDocument(text: String): Boolean {
        val t = text.lowercase()
        return ID_WORDS.any { it in t }
    }

    private val ID_WORDS = listOf("cédula", "cedula", "identidad", "carnet", "valid thru", "titular", "matrícula", "matricula")
}
