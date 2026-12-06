package bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase

import bo.edu.ucb.encuentra.core.domain.repository.CapturedPhotosStore
import kotlinx.coroutines.flow.StateFlow

/** H01 · Reglas de la captura de fotos del objeto encontrado. */
object CapturePhotoRules {
    /** Fotos por objeto. */
    const val MAX_PHOTOS = 6
}

/** Fotos del registro en curso. */
class ObserveCapturedPhotosUseCase(private val store: CapturedPhotosStore) {
    operator fun invoke(): StateFlow<List<String>> = store.photos
}

/** Agrega una foto si no se llegó al máximo. Devuelve si se agregó. */
class AddCapturedPhotoUseCase(private val store: CapturedPhotosStore) {
    operator fun invoke(path: String): Boolean {
        if (store.photos.value.size >= CapturePhotoRules.MAX_PHOTOS) return false
        store.add(path)
        return true
    }
}

class RemoveCapturedPhotoUseCase(private val store: CapturedPhotosStore) {
    operator fun invoke(path: String) = store.remove(path)
}

/** Cancelar el registro: se descartan las fotos tomadas. */
class DiscardCapturedPhotosUseCase(private val store: CapturedPhotosStore) {
    operator fun invoke() = store.clear()
}
