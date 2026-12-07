package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import platform.Foundation.NSTemporaryDirectory

/** H06 · iOS: todavía no sube fotos (la cámara de iOS está pendiente, Q07). Sí puede mostrar las de Firestore. */
class IosPhotoCodec : PhotoCodec {
    override val cacheDir: String = NSTemporaryDirectory() + "remote_photos"
    override suspend fun encode(localUri: String, maxSide: Int, quality: Int): ByteArray? = null
}
