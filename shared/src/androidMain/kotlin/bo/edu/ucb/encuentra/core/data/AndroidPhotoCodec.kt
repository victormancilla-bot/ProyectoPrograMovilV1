package bo.edu.ucb.encuentra.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.util.PhotoCompression
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * H06 · Reduce una foto local (ya comprimida y derecha por H01) al tamaño de subida. Las fotos de H01 ya vienen
 * giradas según el EXIF, así que aquí solo se escala.
 */
class AndroidPhotoCodec(private val context: Context) : PhotoCodec {

    override val cacheDir: String = File(context.cacheDir, "remote_photos").absolutePath

    override suspend fun encode(localUri: String, maxSide: Int, quality: Int): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(localUri)
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("No es una imagen válida: $localUri")
            val options = BitmapFactory.Options().apply {
                inSampleSize = PhotoCompression.sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: error("No se pudo decodificar $localUri")
            val (width, height) = PhotoCompression.targetSize(decoded.width, decoded.height, maxSide)
            val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
            listOf(decoded, scaled).distinct().forEach { it.recycle() }
            bytes
        }.onFailure { Log.w(TAG, "No se pudo preparar la foto $localUri para subirla", it) }.getOrNull()
    }

    private companion object {
        const val TAG = "UcbPhotos"
    }
}
