package bo.edu.ucb.encuentra.feature.foundform.domain.ai

import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import bo.edu.ucb.encuentra.core.domain.repository.AppConfigRepository
import bo.edu.ucb.encuentra.core.util.safeCall

/** Una etiqueta que la visión por computadora ve en la foto (ML Kit: "Mobile phone", 0.91). */
data class ImageLabel(val text: String, val confidence: Float)

/**
 * H02 · Lo que la plataforma sabe de una foto. Android: ML Kit Image Labeling + píxeles reducidos.
 * iOS: sin etiquetas (fallback manual), así que no sugiere nada.
 */
interface ImageAnalyzer {
    suspend fun labels(photoUri: String): List<ImageLabel>

    /** Píxeles ARGB de la foto reducida a [size]x[size] (para el color dominante). null si no se pudo leer. */
    suspend fun pixels(photoUri: String, size: Int = DominantColor.SAMPLE_SIDE): IntArray?
}

object NoImageAnalyzer : ImageAnalyzer {
    override suspend fun labels(photoUri: String) = emptyList<ImageLabel>()
    override suspend fun pixels(photoUri: String, size: Int): IntArray? = null
}

/** H02 · Sugerencia de la IA. NUNCA se guarda sola: el staff la ve, la corrige si hace falta y registra. */
data class AiSuggestion(
    val category: Category?,
    val subcategory: Subcategory?,
    val color: String?,
    /** Confianza de la etiqueta que decidió la categoría (0–1). */
    val confidence: Float
) {
    val isEmpty get() = category == null && color == null
}

/**
 * H02 · Etiquetas de ML Kit (en inglés, vocabulario de ~400 conceptos) → nuestras categorías. Gana la etiqueta
 * conocida con más confianza; debajo de [MIN_CONFIDENCE] no se sugiere nada.
 */
object LabelMapper {
    const val MIN_CONFIDENCE = 0.6f

    private val bySubcategory: Map<Subcategory, Set<String>> = mapOf(
        Subcategory.LAPTOP to setOf("laptop", "computer", "netbook", "keyboard"),
        Subcategory.CELULAR to setOf("mobile phone", "cell phone", "smartphone", "phone"),
        Subcategory.CALCULADORA to setOf("calculator"),
        Subcategory.AUDIFONOS to setOf("headphones", "earphones", "headset", "earbuds"),
        Subcategory.CARGADOR to setOf("cable", "charger", "adapter", "power bank"),
        Subcategory.TABLET to setOf("tablet computer", "tablet", "ipad"),
        Subcategory.MOCHILA to setOf("backpack", "bag", "handbag", "luggage"),
        Subcategory.CHAMARRA to setOf("jacket", "coat", "jersey", "sweater", "hoodie", "outerwear"),
        Subcategory.LENTES to setOf("glasses", "sunglasses", "eyewear", "goggles"),
        Subcategory.BILLETERA to setOf("wallet", "purse"),
        Subcategory.TERMO to setOf("bottle", "water bottle", "flask", "tumbler", "thermos", "cup"),
        Subcategory.GORRA to setOf("cap", "hat", "beanie"),
        Subcategory.CARNET_UNIVERSITARIO to setOf("id card", "badge", "card"),
        Subcategory.LIBRO to setOf("book", "novel", "publication"),
        Subcategory.CUADERNO to setOf("notebook", "paper", "notepad", "diary", "spiral notebook", "binder", "folder", "stationery"),
        Subcategory.LLAVES_CASA to setOf("key", "keys", "keychain", "lock")
    )

    fun map(labels: List<ImageLabel>): Pair<Subcategory, Float>? =
        labels.asSequence()
            .filter { it.confidence >= MIN_CONFIDENCE }
            .sortedByDescending { it.confidence }
            .mapNotNull { label ->
                val text = label.text.trim().lowercase()
                bySubcategory.entries.firstOrNull { (_, words) -> text in words }?.let { it.key to label.confidence }
            }
            .firstOrNull()
}

/**
 * H02 · Color dominante en código común: histograma sobre la foto reducida, ignorando los píxeles casi
 * transparentes. Cada píxel vota por el color más cercano de la paleta de la app (los nombres que guarda `color`).
 */
object DominantColor {
    const val SAMPLE_SIDE = 48

    /** Paleta = nombres de AllItemColors (DS + extras), con su RGB. */
    val PALETTE: Map<String, Int> = mapOf(
        "Negro" to 0x000000, "Blanco" to 0xFFFFFF, "Rojo" to 0xDC2626, "Azul" to 0x2563EB, "Gris" to 0x9CA3AF,
        "Plateado" to 0xC0C0C0, "Dorado" to 0xD4AF37, "Verde" to 0x16A34A, "Amarillo" to 0xEAB308,
        "Naranja" to 0xEA580C, "Rosado" to 0xEC4899, "Morado" to 0x7C3AED, "Café" to 0x78350F,
        "Celeste" to 0x38BDF8, "Beige" to 0xF59E0B, "Vino" to 0x881337
    )

    fun of(pixels: IntArray): String? {
        val votes = mutableMapOf<String, Int>()
        pixels.forEach { argb ->
            if ((argb ushr 24) and 0xFF < OPAQUE) return@forEach
            val name = nearest(argb and 0xFFFFFF)
            votes[name] = (votes[name] ?: 0) + 1
        }
        return votes.maxByOrNull { it.value }?.key
    }

    internal fun nearest(rgb: Int): String = PALETTE.minBy { (_, p) -> distance(rgb, p) }.key

    /** Distancia "redmean": aproxima mejor la percepción humana que la euclidiana simple. */
    private fun distance(a: Int, b: Int): Double {
        val r1 = (a shr 16) and 0xFF; val g1 = (a shr 8) and 0xFF; val b1 = a and 0xFF
        val r2 = (b shr 16) and 0xFF; val g2 = (b shr 8) and 0xFF; val b2 = b and 0xFF
        val rm = (r1 + r2) / 2.0
        val dr = (r1 - r2).toDouble(); val dg = (g1 - g2).toDouble(); val db = (b1 - b2).toDouble()
        return (2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db
    }

    private const val OPAQUE = 128
}

/**
 * H02 · La IA SUGIERE, el humano confirma. Usa la primera foto. Apagado con el flag `ai_suggestions_enabled` (F08).
 */
class SuggestAttributesUseCase(
    private val analyzer: ImageAnalyzer,
    private val config: AppConfigRepository
) {
    suspend operator fun invoke(photos: List<String>): AiSuggestion? {
        val photo = photos.firstOrNull() ?: return null
        if (!config.config.value.aiSuggestionsEnabled) return null
        val mapped = safeCall { LabelMapper.map(analyzer.labels(photo)) }.getOrNull()
        val color = safeCall { analyzer.pixels(photo)?.let(DominantColor::of) }.getOrNull()
        return AiSuggestion(
            category = mapped?.first?.category,
            subcategory = mapped?.first,
            color = color,
            confidence = mapped?.second ?: 0f
        ).takeUnless { it.isEmpty }
    }
}
