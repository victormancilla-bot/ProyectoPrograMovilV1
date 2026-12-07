package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import bo.edu.ucb.encuentra.core.domain.model.GeoPoint

/** H04 · iOS: sin mapa por ahora (MapKit desde una Mac, Q07): la zona se elige de la lista. */
actual val mapsAvailable: Boolean = false

@Composable
actual fun CampusMapPicker(selected: GeoPoint?, onPick: (GeoPoint) -> Unit, modifier: Modifier) = Unit
