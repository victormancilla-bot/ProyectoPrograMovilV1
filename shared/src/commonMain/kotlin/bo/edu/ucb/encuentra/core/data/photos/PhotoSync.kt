package bo.edu.ucb.encuentra.core.data.photos

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.sync.LocalTable
import bo.edu.ucb.encuentra.core.data.sync.NoPendingQueue
import bo.edu.ucb.encuentra.core.data.sync.PendingQueue
import bo.edu.ucb.encuentra.core.data.sync.RemoteCollection
import bo.edu.ucb.encuentra.core.data.sync.canSync
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.PhotoCodec
import bo.edu.ucb.encuentra.core.domain.repository.PhotoFiles
import bo.edu.ucb.encuentra.core.domain.repository.PhotoRedactor
import bo.edu.ucb.encuentra.core.domain.model.Category

import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.usecase.RestoreSessionUseCase.Companion.DEMO_ID_PREFIX
import bo.edu.ucb.encuentra.core.util.safeCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * H06 · Sube las fotos locales (`file://`) a Firestore y cambia la fila de Room por referencias `fsphoto://`.
 *
 * - El staff sube las fotos de los objetos que registra: original (1024 px) solo para staff y una miniatura
 *   (320 px) de la primera foto para el catálogo del estudiante.
 * - El estudiante sube la foto de referencia de SUS reportes.
 * - La foto queda primero en la caché local (este teléfono la sigue viendo sin internet) y la escritura entra a la
 *   cola de W01: si la app se cierra antes de que el servidor confirme, la sube el worker.
 * - La fila de Room se actualiza enseguida; L06 sube el documento ya con las referencias.
 */
class PhotoUploadSync(
    private val foundItemTable: LocalTable<FoundItemEntity>,
    private val lostReportTable: LocalTable<LostReportEntity>,
    private val codec: PhotoCodec,
    private val files: PhotoFiles,
    private val remoteAuth: RemoteAuth,
    private val originals: RemoteCollection<PhotoDto>,
    private val thumbs: RemoteCollection<PhotoDto>,
    private val reportPhotos: RemoteCollection<PhotoDto>,
    private val pending: PendingQueue = NoPendingQueue,
    /** S06: la miniatura pública se difumina donde hay datos sensibles. */
    private val redactor: PhotoRedactor? = null
) : RemoteSync {

    /** Fotos que no se pudieron leer: no se reintentan en cada cambio de la tabla. */
    private val unreadable = mutableSetOf<String>()

    override suspend fun syncWhileSignedIn(user: UserModel?) {
        if (!remoteAuth.canSync(user)) return
        val signedIn = user ?: return
        coroutineScope {
            if (signedIn.role.isStaff) {
                launch {
                    foundItemTable.rows.collect { rows ->
                        val updated = rows.filter { it.registeredBy == signedIn.id && it.photoUrls.any(::uploadable) }
                            .map { uploadItemPhotos(it) }
                        if (updated.isNotEmpty()) foundItemTable.upsertAll(updated)
                    }
                }
            }
            launch {
                lostReportTable.rows.collect { rows ->
                    val updated = rows.filter { it.ownerId == signedIn.id && it.photoUrl?.let(::uploadable) == true }
                        .mapNotNull { uploadReportPhoto(it) }
                    if (updated.isNotEmpty()) lostReportTable.upsertAll(updated)
                }
            }
        }
    }

    private fun uploadable(url: String) = PhotoRef.isLocal(url) && url !in unreadable

    internal suspend fun CoroutineScope.uploadItemPhotos(item: FoundItemEntity): FoundItemEntity {
        if (item.registeredBy.startsWith(DEMO_ID_PREFIX)) return item
        val refs = item.photoUrls.mapIndexed { index, url ->
            if (!uploadable(url)) return@mapIndexed url
            val docId = "${item.id}-$index"
            val bytes = codec.encode(url, ORIGINAL_SIDE, ORIGINAL_QUALITY) ?: return@mapIndexed url.also { unreadable += it }
            save(originals, PhotoRef.FOUND_ITEM_PHOTOS, docId, bytes, PhotoDto(bytes.toPhotoData(), itemId = item.id))
            // S06: los documentos (carnet, cédula, tarjetas) NO tienen miniatura pública; el resto, difuminada.
            if (index == 0 && item.category != Category.DOCUMENTOS) {
                publicThumbnail(url)?.let { thumb ->
                    save(thumbs, PhotoRef.FOUND_ITEM_THUMBS, item.id, thumb, PhotoDto(thumb.toPhotoData(), itemId = item.id))
                }
            }
            PhotoRef.of(PhotoRef.FOUND_ITEM_PHOTOS, docId)
        }
        return item.copy(photoUrls = refs)
    }

    /** S06: la miniatura difuminada; si el detector no está o falla, NO se publica una sin revisar. */
    private suspend fun publicThumbnail(url: String): ByteArray? =
        if (redactor == null) {
            codec.encode(url, THUMB_SIDE, THUMB_QUALITY)
        } else {
            safeCall { redactor.redact(url, THUMB_SIDE, THUMB_QUALITY)?.jpeg }.getOrNull()
        }

    internal suspend fun CoroutineScope.uploadReportPhoto(report: LostReportEntity): LostReportEntity? {
        val url = report.photoUrl ?: return null
        val bytes = codec.encode(url, ORIGINAL_SIDE, ORIGINAL_QUALITY) ?: return null.also { unreadable += url }
        save(reportPhotos, PhotoRef.REPORT_PHOTOS, report.id, bytes, PhotoDto(bytes.toPhotoData(), ownerId = report.ownerId))
        return report.copy(photoUrl = PhotoRef.of(PhotoRef.REPORT_PHOTOS, report.id))
    }

    private suspend fun CoroutineScope.save(
        remote: RemoteCollection<PhotoDto>,
        collection: String,
        docId: String,
        bytes: ByteArray,
        dto: PhotoDto
    ) {
        files.write(PhotoRef.cacheKey(collection, docId), bytes)
        pending.add(collection, docId)
        launch {
            safeCall { remote.push(docId, dto) }
                .onSuccess { pending.remove(collection, docId) }
                .onFailure { println("UcbPhotos: no se pudo subir $collection/$docId: ${it.message}") }
        }
    }

    companion object {
        const val ORIGINAL_SIDE = 1024
        const val ORIGINAL_QUALITY = 75
        const val THUMB_SIDE = 320
        const val THUMB_QUALITY = 60
    }
}

/**
 * H06 · Devuelve la ruta local de una foto remota: de la caché si ya está; si no, la baja de Firestore y la guarda.
 * Sin internet y sin caché devuelve null (Coil muestra el placeholder).
 */
class RemotePhotoLoader(
    private val files: PhotoFiles,
    private val collections: Map<String, RemoteCollection<PhotoDto>>
) {
    suspend fun localPath(ref: String): String? {
        val (collection, docId) = PhotoRef.parse(ref) ?: return null
        val key = PhotoRef.cacheKey(collection, docId)
        if (files.exists(key)) return files.pathFor(key)
        val remote = collections[collection] ?: return null
        val bytes = safeCall { remote.fetch(docId) }.getOrNull()?.bytes() ?: return null
        files.write(key, bytes)
        return files.pathFor(key)
    }
}
