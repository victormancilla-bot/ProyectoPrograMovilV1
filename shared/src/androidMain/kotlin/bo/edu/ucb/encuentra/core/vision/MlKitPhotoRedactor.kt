package bo.edu.ucb.encuentra.core.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import bo.edu.ucb.encuentra.core.domain.repository.PhotoRedactor
import bo.edu.ucb.encuentra.core.domain.repository.RedactedPhoto
import bo.edu.ucb.encuentra.core.domain.repository.SensitiveRegions
import bo.edu.ucb.encuentra.core.domain.repository.TextRegion
import bo.edu.ucb.encuentra.core.util.PhotoCompression
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * S06 · ML Kit Text Recognition (en el teléfono, sin internet): lee el texto de la foto a buena resolución, tapa
 * con un pixelado fuerte las líneas con datos sensibles y recién después la reduce al tamaño público.
 */
class MlKitPhotoRedactor(private val context: Context) : PhotoRedactor {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun redact(localUri: String, maxSide: Int, quality: Int): RedactedPhoto? {
        val full = withContext(Dispatchers.IO) { decodeLongSide(localUri, DETECT_SIDE) } ?: return null
        val text = recognizer.process(InputImage.fromBitmap(full, 0)).await()
        val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            line.boundingBox?.let { TextRegion(line.text, it.left, it.top, it.right, it.bottom) }
        }
        val regions = SensitiveRegions.select(lines)
        return withContext(Dispatchers.Default) {
            val mutable = full.copy(Bitmap.Config.ARGB_8888, true)
            regions.forEach { pixelate(mutable, it) }
            val (w, h) = PhotoCompression.targetSize(mutable.width, mutable.height, maxSide)
            val small = Bitmap.createScaledBitmap(mutable, w, h, true)
            val jpeg = ByteArrayOutputStream().use { out ->
                small.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            listOf(full, mutable, small).distinct().forEach { it.recycle() }
            RedactedPhoto(jpeg, regions.size)
        }
    }

    /** Lado mayor ≈ [side] (manteniendo la proporción) para que el OCR lea bien. */
    private fun decodeLongSide(uri: String, side: Int): Bitmap? = runCatching {
        val resolver = context.contentResolver
        val parsed = android.net.Uri.parse(uri)
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(parsed)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        val options = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = PhotoCompression.sampleSize(bounds.outWidth, bounds.outHeight, side)
        }
        val decoded = resolver.openInputStream(parsed)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        val (w, h) = PhotoCompression.targetSize(decoded.width, decoded.height, side)
        Bitmap.createScaledBitmap(decoded, w, h, true).also { if (it != decoded) decoded.recycle() }
    }.getOrNull()


    /** Pixelado de bloques grandes: irreversible (a diferencia de un desenfoque suave). */
    private fun pixelate(bitmap: Bitmap, region: TextRegion) {
        val rect = Rect(region.left, region.top, region.right, region.bottom)
        if (!rect.intersect(0, 0, bitmap.width, bitmap.height) || rect.isEmpty) return
        val tiny = Bitmap.createScaledBitmap(
            Bitmap.createBitmap(bitmap, rect.left, rect.top, rect.width(), rect.height()),
            (rect.width() / BLOCK).coerceAtLeast(1), (rect.height() / BLOCK).coerceAtLeast(1), false
        )
        val blocky = Bitmap.createScaledBitmap(tiny, rect.width(), rect.height(), false)
        Canvas(bitmap).drawBitmap(blocky, rect.left.toFloat(), rect.top.toFloat(), null)
        tiny.recycle()
        blocky.recycle()
    }

    private companion object {
        const val DETECT_SIDE = 1280
        const val BLOCK = 16
    }
}
