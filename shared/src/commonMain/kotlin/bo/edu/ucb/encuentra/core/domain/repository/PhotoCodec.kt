package bo.edu.ucb.encuentra.core.domain.repository

/**
 * H06 · Lo que cada plataforma sabe hacer con imágenes: leer una foto local y devolverla como JPEG reducido.
 * Android usa BitmapFactory; en iOS todavía no se suben fotos (devuelve null y se quedan en el teléfono).
 */
interface PhotoCodec {
    /** Foto local (`file://` o `content://`) reducida al lado mayor [maxSide] en JPEG [quality]. null si no se pudo. */
    suspend fun encode(localUri: String, maxSide: Int, quality: Int): ByteArray?

    /** Carpeta privada donde se guardan las fotos descargadas (caché de Coil para las fotos remotas). */
    val cacheDir: String
}

/** Guarda y lee bytes de las fotos remotas en la caché local. */
interface PhotoFiles {
    fun pathFor(key: String): String
    fun exists(key: String): Boolean
    suspend fun read(key: String): ByteArray?
    suspend fun write(key: String, bytes: ByteArray)
}
