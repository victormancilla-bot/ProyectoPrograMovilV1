package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import bo.edu.ucb.encuentra.core.domain.model.CampusMap
import bo.edu.ucb.encuentra.core.domain.model.GeoPoint
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.theme.UcbEncuentraTheme

/** H04 · ¿Hay mapa en esta plataforma/build? (Android con MAPS_API_KEY). Si no, se elige la zona de la lista. */
expect val mapsAvailable: Boolean

/**
 * H04 · Mapa del campus con las zonas marcadas y un pin que se mueve tocando el mapa (o con "Mi ubicación").
 * Android: Google Maps Compose. iOS: no hay mapa (fallback a la lista de zonas).
 */
@Composable
expect fun CampusMapPicker(selected: GeoPoint?, onPick: (GeoPoint) -> Unit, modifier: Modifier = Modifier)

/** Botón "Marcar en el mapa" que abre el mapa debajo de la lista de zonas (la lista sigue siendo el fallback). */
@Composable
fun CampusMapSection(selected: GeoPoint?, onPick: (GeoPoint) -> Unit) {
    if (!mapsAvailable) return
    var open by rememberSaveable { mutableStateOf(selected != null) }
    Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.small)) {
        SecondaryButton(
            text = if (open) "Ocultar mapa" else "Marcar en el mapa",
            onClick = { open = !open }
        )
        if (open) {
            CampusMapPicker(selected, onPick)
            AppBody(
                selected?.let { "Zona más cercana: ${CampusMap.nearestZone(it).label}" }
                    ?: "Toca el mapa donde fue, o usa \"Mi ubicación\"."
            )
        }
    }
}
