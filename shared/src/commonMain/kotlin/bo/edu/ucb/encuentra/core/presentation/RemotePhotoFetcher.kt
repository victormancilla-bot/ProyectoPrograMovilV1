package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import bo.edu.ucb.encuentra.core.data.photos.PhotoRef
import bo.edu.ucb.encuentra.core.data.photos.RemotePhotoLoader
import coil3.ImageLoader
import coil3.Uri
import coil3.compose.setSingletonImageLoaderFactory
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.compose.koinInject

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

/** Registra el ImageLoader de la app con el fetcher de fotos remotas. Va una vez, en [bo.edu.ucb.encuentra.App]. */
@Composable
fun RemotePhotosImageLoader(loader: RemotePhotoLoader = koinInject()) {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components { add(RemotePhotoFetcher.Factory(loader, platformFileSystem())) }
            .build()
    }
}
