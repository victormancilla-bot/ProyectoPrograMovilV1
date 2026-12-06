package bo.edu.ucb.encuentra.feature.dashboard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.presentation.ClickableField
import bo.edu.ucb.encuentra.core.presentation.PastDatePickerDialog
import bo.edu.ucb.encuentra.core.presentation.formatShort
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.CategoryRecovery
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.Metrics
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.MetricsPeriod
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.MetricsEffect
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.MetricsEvent
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.MetricsState
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.MetricsViewModel
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.cards.StatCard
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.header.HeaderAction
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.components.states.EmptyState
import edu.ucb.ds.components.states.ErrorState
import edu.ucb.ds.components.states.LoadingState
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt
import bo.edu.ucb.encuentra.core.presentation.tr

/**
 * D02 · Estadísticas (staff). Sin mockup en el PDF: cifras destacadas con StatCard y un gráfico de barras simple
 * (una sola serie: % devuelto por categoría, en el color primario, con el dato escrito en cada fila).
 */
@Composable
fun MetricsScreen(
    viewModel: MetricsViewModel = koinViewModel(),
    onOpenExport: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                MetricsEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = stringResource(Res.string.estadisticas),
                subtitle = stringResource(Res.string.objetos_encontrados_y_su_destino),
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = stringResource(Res.string.volver),
                onNavigationClick = { viewModel.handleEvent(MetricsEvent.OnBack) },
                // D03: exportar inventario o auditoría a CSV.
                actions = { HeaderAction(Icons.Outlined.FileDownload, stringResource(Res.string.exportar_a_csv), onClick = onOpenExport) }
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading -> LoadingState(message = stringResource(Res.string.calculando_estadisticas))
                    state.error != null -> ErrorState(message = state.error!!.tr())
                    else -> MetricsBody(state, viewModel::handleEvent)
                }
            }
        }
    }
}

@Composable
private fun MetricsBody(state: MetricsState, onEvent: (MetricsEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    val metrics = state.metrics
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.large)
    ) {
        PeriodFilter(state, onEvent)
        if (metrics.isEmpty) {
            EmptyState(
                title = stringResource(Res.string.sin_objetos_en_este_rango),
                message = stringResource(Res.string.no_se_registraron_objetos_encontrados_entre),
                icon = Icons.Outlined.CalendarMonth
            )
        } else {
            Headline(metrics)
            CategoryChart(metrics.byCategory)
            Destinations(metrics)
        }
    }
}

@Composable
private fun PeriodFilter(state: MetricsState, onEvent: (MetricsEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    var picking by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        AppOverline(stringResource(Res.string.encontrados_en))
        AppChipGroup(
            options = MetricsPeriod.entries.map { it.label.tr() },
            selected = state.period.label.tr(),
            onSelect = { label -> MetricsPeriod.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(MetricsEvent.OnPeriodSelected(it)) } }
        )
        if (state.period == MetricsPeriod.PERSONALIZADO) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                ClickableField(
                    value = state.custom.from?.formatShort() ?: stringResource(Res.string.elegir),
                    label = stringResource(Res.string.desde),
                    onClick = { picking = "from" },
                    icon = Icons.Outlined.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
                ClickableField(
                    value = state.custom.to?.formatShort() ?: stringResource(Res.string.elegir),
                    label = stringResource(Res.string.hasta),
                    onClick = { picking = "to" },
                    icon = Icons.Outlined.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            val range = state.range
            AppLabel(
                if (range.from == null) stringResource(Res.string.todos_los_registros) else stringResource(Res.string.del_al, range.from.formatShort(), range.to?.formatShort().orEmpty()),
                color = UcbEncuentraTheme.colors.onSurfaceVariant
            )
        }
    }
    when (picking) {
        "from" -> PastDatePickerDialog(state.custom.from, { onEvent(MetricsEvent.OnFromPicked(it)); picking = null }, { picking = null })
        "to" -> PastDatePickerDialog(state.custom.to, { onEvent(MetricsEvent.OnToPicked(it)); picking = null }, { picking = null })
    }
}

@Composable
private fun Headline(metrics: Metrics) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = metrics.found.toString(), label = stringResource(Res.string.objetos_encontrados), icon = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = metrics.recoveryPercent?.let { "$it %" } ?: "—",
                label = stringResource(Res.string.volvieron_a_su_dueno, metrics.returned), icon = Icons.Outlined.TaskAlt,
                valueColor = UcbEncuentraTheme.colors.success, modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = days(metrics.avgDaysToReturn).tr(), label = stringResource(Res.string.promedio_hasta_la_entrega), icon = Icons.Outlined.Timelapse,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = days(metrics.avgRetentionDays).tr(), label = stringResource(Res.string.retencion_promedio_salidos), icon = Icons.Outlined.Schedule,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Barras horizontales: un solo color (es una sola serie), extremos redondeados y el dato escrito en la fila. */
@Composable
private fun CategoryChart(rows: List<CategoryRecovery>) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            AppTitle(stringResource(Res.string.recuperacion_por_categoria))
            AppLabel(stringResource(Res.string.porcentaje_de_objetos_encontrados_que_volvieron), color = colors.onSurfaceVariant)
            rows.forEach { row ->
                val rowDescription = stringResource(Res.string.por_ciento_de_devueltos, row.category.label.tr(), row.percent, row.returned, row.found)
                Column(
                    Modifier.semantics {
                        contentDescription = rowDescription
                    },
                    verticalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppBody(row.category.label.tr(), color = colors.onSurface, modifier = Modifier.weight(1f))
                        AppLabel("${row.percent} %", color = colors.onSurface)
                    }
                    // Pista recesiva + barra en el color primario; el ancho es el porcentaje.
                    Box(Modifier.fillMaxWidth().height(BAR_HEIGHT).background(colors.surfaceContainer, BAR_SHAPE)) {
                        if (row.returned > 0) {
                            Box(Modifier.fillMaxWidth(row.rate.toFloat()).height(BAR_HEIGHT).background(colors.primary, BAR_SHAPE))
                        }
                    }
                    AppLabel(stringResource(Res.string.de_devueltos, row.returned, row.found), color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Destinations(metrics: Metrics) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
            AppTitle(stringResource(Res.string.destino_de_los_objetos))
            listOf(
                stringResource(Res.string.devueltos_a_su_dueno) to metrics.returned,
                stringResource(Res.string.donados) to metrics.donated,
                stringResource(Res.string.descartados) to metrics.discarded,
                stringResource(Res.string.siguen_en_custodia) to metrics.inCustody
            ).forEach { (label, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppBody(label, color = colors.onSurface, modifier = Modifier.weight(1f))
                    AppTitle(count.toString())
                }
            }
            metrics.avgDaysInCustodyNow?.let {
                AppLabel(stringResource(Res.string.los_que_siguen_en_custodia_llevan, days(it).tr()), color = colors.onSurfaceVariant)
            }
        }
    }
}

/** "3,5 días" (un decimal por debajo de 10; entero desde 10) o "—" si no hay datos. */
// i18n: devuelve el texto en español (lo prueban los tests); la pantalla lo traduce con tr().
internal fun days(value: Double?): String {
    if (value == null) return "—"  // i18n: tr
    val text = if (value < 10) ((value * 10).roundToInt() / 10.0).toString().replace('.', ',').removeSuffix(",0") else value.roundToInt().toString()  // i18n: tr
    return if (text == "1") "1 día" else "$text días"  // i18n: tr
}

private val BAR_HEIGHT = 12.dp
private val BAR_SHAPE = RoundedCornerShape(4.dp)
