package bo.edu.ucb.encuentra.feature.foundcapture.data

import bo.edu.ucb.encuentra.core.domain.repository.CapturedPhotosStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** H01 · Fotos del registro en curso, en memoria (NavRoute.FoundForm no lleva datos: el formulario las lee de aquí). */
class InMemoryCapturedPhotosStore : CapturedPhotosStore {
    private val state = MutableStateFlow<List<String>>(emptyList())
    override val photos: StateFlow<List<String>> = state.asStateFlow()

    override fun add(path: String) {
        if (path !in state.value) state.value = state.value + path
    }

    override fun remove(path: String) {
        state.value = state.value - path
    }

    override fun clear() {
        state.value = emptyList()
    }
}
