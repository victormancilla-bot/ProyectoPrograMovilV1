package bo.edu.ucb.encuentra.core.data.photos

import bo.edu.ucb.encuentra.core.domain.repository.PhotoFiles
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.serialization.Serializable
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.io.encoding.Base64

/**
 * H06 · Plan B de Storage (proyecto en plan Spark): cada foto es un documento de Firestore con el JPEG reducido en
 * base64 (< 1 MB por documento). En Room y en los documentos se guarda una referencia `fsphoto://colección/id` que
 * Coil sabe cargar ([RemotePhotoFetcher]).
 *
 * - `found_item_photos/{itemId}-{n}`: originales, solo staff (S04).
 * - `found_item_thumbs/{itemId}`: miniatura de la primera foto, la ve toda cuenta UCB (catálogo).
 * - `report_photos/{reportId}`: foto de referencia del estudiante, la ven el dueño y el staff.
 */
object PhotoRef {
    const val SCHEME = "fsphoto"
    const val FOUND_ITEM_PHOTOS = "found_item_photos"
    const val FOUND_ITEM_THUMBS = "found_item_thumbs"
    const val REPORT_PHOTOS = "report_photos"

    fun of(collection: String, docId: String) = "$SCHEME://$collection/$docId"

    /** (colección, id) de una referencia, o null si no es una foto remota. */
    fun parse(ref: String): Pair<String, String>? {
        if (!ref.startsWith("$SCHEME://")) return null
        val rest = ref.removePrefix("$SCHEME://")
        val slash = rest.indexOf('/')
        if (slash <= 0 || slash == rest.lastIndex) return null
        return rest.substring(0, slash) to rest.substring(slash + 1)
    }

    fun isLocal(url: String) = url.startsWith("file:") || url.startsWith("content:")

    fun isRemote(url: String) = url.startsWith("$SCHEME://")

    /** Clave de la caché local: misma para quien la sube y para quien la descarga. */
    fun cacheKey(collection: String, docId: String) = "${collection}_$docId"
}

/** Documento de una foto. [ownerId] (reportes) o [itemId] (objetos) los usan las reglas. */
@Serializable
data class PhotoDto(
    val data: String = "",
    val ownerId: String? = null,
    val itemId: String? = null
)

fun ByteArray.toPhotoData(): String = Base64.encode(this)

fun PhotoDto.bytes(): ByteArray? = safeCall { Base64.decode(data) }.getOrNull()?.takeIf { it.isNotEmpty() }

/** Caché en disco con okio (Android e iOS). */
class OkioPhotoFiles(private val fileSystem: FileSystem, private val dir: String) : PhotoFiles {
    private val root = dir.toPath()

    override fun pathFor(key: String): String = root.resolve("$key.jpg").toString()

    override fun exists(key: String): Boolean = fileSystem.exists(pathFor(key).toPath())

    override suspend fun read(key: String): ByteArray? =
        safeCall { fileSystem.read(pathFor(key).toPath()) { readByteArray() } }.getOrNull()

    override suspend fun write(key: String, bytes: ByteArray) {
        fileSystem.createDirectories(root)
        fileSystem.write(pathFor(key).toPath()) { write(bytes) }
    }
}
