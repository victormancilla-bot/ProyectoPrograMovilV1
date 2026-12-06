package bo.edu.ucb.encuentra.core.domain.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Fotos del objeto encontrado que se está registrando (H01 → H03). Paso 1 (Captura) las agrega y el formulario
 * (Detalles y Ubicación) las guarda con el objeto. La implementación vive en `feature/foundcapture/data`
 * (en memoria mientras dura el registro: volver atrás desde el formulario no pierde las fotos).
 */
interface CapturedPhotosStore {
    val photos: StateFlow<List<String>>

    fun add(path: String)

    fun remove(path: String)

    /** Registro terminado o descartado. */
    fun clear()
}
