package bo.edu.ucb.encuentra.feature.dashboard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.presentation.ClickableField
import bo.edu.ucb.encuentra.core.presentation.PastDatePickerDialog
import bo.edu.ucb.encuentra.core.presentation.formatShort
import bo.edu.ucb.encuentra.core.presentation.rememberFileSharer
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.ExportKind
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.MetricsPeriod
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.ExportEffect
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.ExportEvent
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.ExportState
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.ExportViewModel
import edu.ucb.ds.components.buttons.AppButtonSize
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.components.states.ErrorState
import edu.ucb.ds.components.states.LoadingState
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.koin.compose.viewmodel.koinViewModel
import bo.edu.ucb.encuentra.core.presentation.tr

private val ALL: String get() = "Todos".tr()  // i18n: tr
private const val CSV_MIME = "text/csv"

/** D03 · Exportar a CSV (staff). Sin mockup: filtros con chips del DS y un botón que abre "Compartir". */
@Composable
fun ExportScreen(
    viewModel: ExportViewModel = koinViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val sharer = rememberFileSharer()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExportEffect.Share -> viewModel.onShared(sharer.share(effect.file.name, CSV_MIME, effect.file.content), effect.file)
                ExportEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = stringResource(Res.string.exportar_datos),
                subtitle = stringResource(Res.string.csv_para_excel_o_google_sheets),
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = stringResource(Res.string.volver),
                onNavigationClick = { viewModel.handleEvent(ExportEvent.OnBack) }
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading -> LoadingState(message = stringResource(Res.string.cargando_datos))
                    state.error != null -> ErrorState(message = state.error!!.tr())
                    else -> ExportBody(state, viewModel::handleEvent)
                }
            }
        }
    }
}

@Composable
private fun ExportBody(state: ExportState, onEvent: (ExportEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    var picking by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            AppOverline(stringResource(Res.string.que_exportar))
            AppChipGroup(
                options = ExportKind.entries.map { it.label.tr() },
                selected = state.kind.label.tr(),
                onSelect = { label -> ExportKind.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ExportEvent.OnKindSelected(it)) } }
            )
            AppLabel(
                if (state.kind == ExportKind.INVENTARIO) stringResource(Res.string.objetos_encontrados_con_estado_retencion_y)
                else stringResource(Res.string.quien_hizo_que_y_cuando_registro),
                color = colors.onSurfaceVariant
            )

            AppOverline(if (state.kind == ExportKind.INVENTARIO) stringResource(Res.string.encontrados_en) else stringResource(Res.string.fecha), modifier = Modifier.padding(top = spacing.medium))
            AppChipGroup(
                options = MetricsPeriod.entries.map { it.label.tr() },
                selected = state.period.label.tr(),
                onSelect = { label -> MetricsPeriod.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ExportEvent.OnPeriodSelected(it)) } }
            )
            if (state.period == MetricsPeriod.PERSONALIZADO) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                    ClickableField(state.custom.from?.formatShort() ?: stringResource(Res.string.elegir), stringResource(Res.string.desde), { picking = "from" }, Modifier.weight(1f), Icons.Outlined.CalendarMonth)
                    ClickableField(state.custom.to?.formatShort() ?: stringResource(Res.string.elegir), stringResource(Res.string.hasta), { picking = "to" }, Modifier.weight(1f), Icons.Outlined.CalendarMonth)
                }
            } else {
                val range = state.range
                AppLabel(
                    if (range.from == null) stringResource(Res.string.todos_los_registros) else stringResource(Res.string.del_al, range.from.formatShort(), range.to?.formatShort().orEmpty()),
                    color = colors.onSurfaceVariant
                )
            }

            if (state.kind == ExportKind.INVENTARIO) {
                AppOverline(stringResource(Res.string.estado), modifier = Modifier.padding(top = spacing.medium))
                AppChipGroup(
                    options = listOf(ALL) + ItemStatus.entries.map { it.label.tr() },
                    selected = state.status?.label ?: ALL,
                    onSelect = { label -> onEvent(ExportEvent.OnStatusSelected(ItemStatus.entries.firstOrNull { it.label.tr() == label })) }
                )
            }

            AppCard(Modifier.fillMaxWidth().padding(top = spacing.medium)) {
                Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    AppTitle(if (state.rows == 1) stringResource(Res.string.n1_fila) else "${state.rows} filas")
                    AppBody(stringResource(Res.string.separado_por_punto_y_coma_y))
                }
            }
        }
        Box(Modifier.padding(spacing.screenPadding)) {
            PrimaryButton(
                text = stringResource(Res.string.exportar_y_compartir),
                onClick = { onEvent(ExportEvent.OnExport) },
                enabled = !state.working && state.rows > 0,
                size = AppButtonSize.Large,
                leadingIcon = Icons.Outlined.Share,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    when (picking) {
        "from" -> PastDatePickerDialog(state.custom.from, { onEvent(ExportEvent.OnFromPicked(it)); picking = null }, { picking = null })
        "to" -> PastDatePickerDialog(state.custom.to, { onEvent(ExportEvent.OnToPicked(it)); picking = null }, { picking = null })
    }
}
