package bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.GetUpcomingHolidaysUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HolidaysState(
    val loading: Boolean = true,
    val holidays: List<Holiday> = emptyList(),
    val error: Boolean = false
)

sealed class HolidaysEvent {
    data object OnRetry : HolidaysEvent()
}

/** Próximos días sin atención en Objetos Perdidos (feriados nacionales, API REST con Ktor). */
class HolidaysViewModel(private val getUpcoming: GetUpcomingHolidaysUseCase) : ViewModel() {

    private val _state = MutableStateFlow(HolidaysState())
    val state: StateFlow<HolidaysState> = _state.asStateFlow()

    init {
        load()
    }

    fun handleEvent(event: HolidaysEvent) {
        when (event) {
            HolidaysEvent.OnRetry -> load()
        }
    }

    private fun load() {
        _state.value = HolidaysState(loading = true)
        viewModelScope.launch {
            _state.value = getUpcoming().fold(
                onSuccess = { HolidaysState(loading = false, holidays = it) },
                onFailure = { HolidaysState(loading = false, error = true) }
            )
        }
    }
}
