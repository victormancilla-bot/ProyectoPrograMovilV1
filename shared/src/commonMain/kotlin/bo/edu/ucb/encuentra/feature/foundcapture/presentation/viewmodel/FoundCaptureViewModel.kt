package bo.edu.ucb.encuentra.feature.foundcapture.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.AddCapturedPhotoUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.DiscardCapturedPhotosUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.ObserveCapturedPhotosUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.RemoveCapturedPhotoUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Captura de fotos (H01). Las fotos viven en el registro en curso (casos de uso de captura) para que el formulario (pasos 2 y 3) las reciba y
 * para no perderlas al volver atrás desde el formulario. Abrir la cámara y pedir el permiso es de la pantalla
 * (`rememberCamera`); aquí solo se refleja el resultado.
 */
class FoundCaptureViewModel(
    observePhotos: ObserveCapturedPhotosUseCase,
    private val addPhoto: AddCapturedPhotoUseCase,
    private val removePhoto: RemoveCapturedPhotoUseCase,
    private val discardPhotos: DiscardCapturedPhotosUseCase
) : ViewModel() {

    private val photos = observePhotos()

    private val _state = MutableStateFlow(FoundCaptureState(photos = photos.value))
    val state: StateFlow<FoundCaptureState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<FoundCaptureEffect>()
    val effects: SharedFlow<FoundCaptureEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch { photos.collect { _state.value = state.value.copy(photos = it) } }
    }

    fun handleEvent(event: FoundCaptureEvent) {
        when (event) {
            // El límite lo controla el caso de uso sobre el borrador (el estado de la pantalla llega con retraso).
            is FoundCaptureEvent.OnPhotoAdded -> addPhoto(event.path)
            is FoundCaptureEvent.OnRemovePhoto -> removePhoto(event.path)
            is FoundCaptureEvent.OnPermissionResult -> _state.value = state.value.copy(permission = event.result)
            FoundCaptureEvent.OnDismissPermission -> _state.value = state.value.copy(permission = null)
            FoundCaptureEvent.OnContinue -> if (state.value.canContinue) emit(FoundCaptureEffect.NavigateToForm)
            FoundCaptureEvent.OnCancel -> {
                discardPhotos()
                emit(FoundCaptureEffect.NavigateBack)
            }
        }
    }

    private fun emit(effect: FoundCaptureEffect) {
        viewModelScope.launch { _effects.emit(effect) }
    }
}
