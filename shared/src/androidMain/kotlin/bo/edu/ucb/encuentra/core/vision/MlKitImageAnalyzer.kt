package bo.edu.ucb.encuentra.core.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageAnalyzer
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageLabel
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * H02 · ML Kit Image Labeling (modelo incluido en el APK: funciona sin internet) + píxeles reducidos para el color.
 * Las fotos ya vienen comprimidas y derechas desde H01.
 */
class MlKitImageAnalyzer(private val context: Context) : ImageAnalyzer {

    private val labeler by lazy {
        ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(MIN_CONFIDENCE).build())
    }

    override suspend fun labels(photoUri: String): List<ImageLabel> = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, Uri.parse(photoUri))
        labeler.process(image).await().map { ImageLabel(it.text, it.confidence) }
    }

    override suspend fun pixels(photoUri: String, size: Int): IntArray? = withContext(Dispatchers.IO) {
        decodeSmall(context, photoUri, size)?.let { bitmap ->
            // Solo el centro (60 %): el fondo de la mesa o el piso no debería decidir el color del objeto.
            val crop = (size * CENTER).toInt().coerceAtLeast(1)
            val start = (size - crop) / 2
            IntArray(crop * crop).also { bitmap.getPixels(it, 0, crop, start, start, crop, crop) }
                .also { bitmap.recycle() }
        }
    }

    private companion object {
        const val MIN_CONFIDENCE = 0.5f
        const val CENTER = 0.6
    }
}

/** Foto reducida a [size]x[size] (sin cargarla entera en memoria). */
internal fun decodeSmall(context: Context, uri: String, size: Int): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= size) sample *= 2
    val decoded = resolver.openInputStream(Uri.parse(uri))?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null
    Bitmap.createScaledBitmap(decoded, size, size, true).also { if (it != decoded) decoded.recycle() }
}.getOrNull()

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
