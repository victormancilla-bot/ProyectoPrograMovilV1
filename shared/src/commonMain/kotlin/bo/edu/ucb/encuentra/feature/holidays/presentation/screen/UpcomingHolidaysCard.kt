package bo.edu.ucb.encuentra.feature.holidays.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.presentation.LocalAppLocale
import bo.edu.ucb.encuentra.core.presentation.formatLong
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysEvent
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysViewModel
import bo.edu.ucb.encuentra.resources.*
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Nombre del feriado en el idioma de la app (la API trae español e inglés). */
@Composable
fun Holiday.displayName(): String = if (LocalAppLocale.current.startsWith("en")) englishName else localName

/** "Días sin atención": próximos feriados nacionales, cuando Objetos Perdidos está cerrado (Ktor REST). */
@Composable
fun UpcomingHolidaysCard(modifier: Modifier = Modifier, viewModel: HolidaysViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    AppCard(modifier.fillMaxWidth().testTag("upcoming_holidays")) {
        Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.EventBusy, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                AppTitle(stringResource(Res.string.feriados_titulo))
            }
            AppBody(stringResource(Res.string.feriados_subtitulo), color = colors.onSurfaceVariant)
            when {
                state.loading -> AppLabel(stringResource(Res.string.feriados_cargando), color = colors.onSurfaceVariant)
                state.error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLabel(stringResource(Res.string.feriados_error), color = colors.error, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.handleEvent(HolidaysEvent.OnRetry) }) {
                        AppLabel(stringResource(Res.string.reintentar), color = colors.primary)
                    }
                }
                state.holidays.isEmpty() -> AppLabel(stringResource(Res.string.feriados_vacio), color = colors.onSurfaceVariant)
                else -> state.holidays.forEach { holiday ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AppBody(holiday.displayName(), color = colors.onSurface, modifier = Modifier.weight(1f))
                        AppLabel(holiday.date.formatLong(), color = colors.tertiary)
                    }
                }
            }
            AppLabel(stringResource(Res.string.feriados_fuente), color = colors.onSurfaceVariant)
        }
    }
}
