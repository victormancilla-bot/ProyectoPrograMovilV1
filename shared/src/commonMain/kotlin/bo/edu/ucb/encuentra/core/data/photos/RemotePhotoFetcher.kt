package bo.edu.ucb.encuentra.core.data.photos

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * H06 · Coil carga `fsphoto://colección/id`: la foto se baja una vez de Firestore y queda en la caché local; las
 * siguientes veces (y sin internet) se lee del disco. Las demás URLs (`file://`, `https://`) siguen igual.
 */
class RemotePhotoFetcher(
    private val ref: String,
    private val loader: RemotePhotoLoader,
    private val fileSystem: FileSystem
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val path = loader.localPath(ref) ?: error("No se pudo cargar la foto $ref")
        return SourceFetchResult(
            source = ImageSource(file = path.toPath(), fileSystem = fileSystem),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val loader: RemotePhotoLoader, private val fileSystem: FileSystem) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (data.scheme == PhotoRef.SCHEME) RemotePhotoFetcher(data.toString(), loader, fileSystem) else null
    }
}

/** Sistema de archivos de la plataforma (okio). */
expect fun platformFileSystem(): FileSystem

/** ImageLoader de la app con el fetcher de fotos remotas. Lo registra [bo.edu.ucb.encuentra.App] una vez. */
fun remotePhotosImageLoader(context: PlatformContext, loader: RemotePhotoLoader): ImageLoader =
    ImageLoader.Builder(context)
        .components { add(RemotePhotoFetcher.Factory(loader, platformFileSystem())) }
        .build()
