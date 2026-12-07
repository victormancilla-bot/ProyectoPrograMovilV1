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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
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
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.StaffMetrics
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.StudentMetrics
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.UserMetrics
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
 * D02 Â· EstadÃ­sticas (staff/admin). Cifras destacadas por categorÃ­a (Usuarios, Staff, Estudiantes e Inventario)
 * con StatCard, desglose por funcionario y grÃ¡fico de barras por categorÃ­a.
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
                // D03: exportar inventario o auditorÃ­a a CSV.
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
            // 1. Usuarios
            UserSection(metrics.userMetrics)

            // 2. Actividad Staff
            StaffSection(metrics.staffMetrics)

            // 3. Actividad Estudiantes
            StudentSection(metrics.studentMetrics)

            // 4. Inventario y Destinos
            Headline(metrics)
            CategoryChart(metrics.byCategory)
            Destinations(metrics)
        }
    }
}

@Composable
private fun UserSection(userMetrics: UserMetrics) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
        AppOverline(stringResource(Res.string.usuarios))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = userMetrics.totalUsers.toString(),
                label = stringResource(Res.string.total_de_usuarios),
                icon = Icons.Outlined.People,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = userMetrics.students.toString(),
                label = stringResource(Res.string.estudiantes),
                icon = Icons.Outlined.School,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = userMetrics.staff.toString(),
                label = stringResource(Res.string.staff),
                icon = Icons.Outlined.Badge,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = userMetrics.admins.toString(),
                label = stringResource(Res.string.administradores),
                icon = Icons.Outlined.AdminPanelSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StaffSection(staffMetrics: StaffMetrics) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
        AppOverline(stringResource(Res.string.actividad_del_staff))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = staffMetrics.itemsRegistered.toString(),
                label = stringResource(Res.string.objeto_registrado),
                icon = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = staffMetrics.deliveries.toString(),
                label = stringResource(Res.string.objetos_entregados),
                icon = Icons.Outlined.TaskAlt,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = staffMetrics.claimsApproved.toString(),
                label = stringResource(Res.string.reclamo_aprobado),
                icon = Icons.Outlined.CheckCircle,
                valueColor = colors.success,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = staffMetrics.claimsRejected.toString(),
                label = stringResource(Res.string.reclamo_rechazado),
                icon = Icons.Outlined.Cancel,
                valueColor = colors.error,
                modifier = Modifier.weight(1f)
            )
        }

        if (staffMetrics.byStaffMember.isNotEmpty()) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                    AppTitle(stringResource(Res.string.actividad_por_funcionario))
                    staffMetrics.byStaffMember.forEach { member ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppBody(member.staffName, color = colors.onSurface, modifier = Modifier.weight(1f))
                                AppTitle(member.totalActions.toString())
                            }
                            val details = listOfNotNull(
                                if (member.itemsRegistered > 0) "${member.itemsRegistered} reg." else null,
                                if (member.claimsApproved > 0) "${member.claimsApproved} aprob." else null,
                                if (member.claimsRejected > 0) "${member.claimsRejected} rech." else null,
                                if (member.deliveries > 0) "${member.deliveries} ent." else null,
                                if (member.custodyChanges > 0) "${member.custodyChanges} cust." else null
                            ).joinToString(" â€¢ ")
                            if (details.isNotBlank()) {
                                AppLabel(details, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentSection(studentMetrics: StudentMetrics) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
        AppOverline(stringResource(Res.string.actividad_de_estudiantes))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = studentMetrics.reportsCreated.toString(),
                label = stringResource(Res.string.reportes_registrados),
                icon = Icons.Outlined.Assignment,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = studentMetrics.claimsCreated.toString(),
                label = stringResource(Res.string.reclamos_pendientes),
                icon = Icons.Outlined.Gavel,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = studentMetrics.reportsClosed.toString(),
                label = stringResource(Res.string.reportes_cerrados),
                icon = Icons.Outlined.AssignmentReturn,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = studentMetrics.itemsRecovered.toString(),
                label = stringResource(Res.string.objetos_recuperados),
                icon = Icons.Outlined.TaskAlt,
                valueColor = UcbEncuentraTheme.colors.success,
                modifier = Modifier.weight(1f)
            )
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
        AppOverline(stringResource(Res.string.inventario))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            StatCard(
                value = metrics.found.toString(), label = stringResource(Res.string.objetos_encontrados), icon = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = metrics.recoveryPercent?.let { "$it %" } ?: "â€”",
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
        Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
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
        Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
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

/** "3,5 dÃ­as" (un decimal por debajo de 10; entero desde 10) o "â€”" si no hay datos. */
internal fun days(value: Double?): String {
    if (value == null) return "â€”"  // i18n: tr
    val text = if (value < 10) ((value * 10).roundToInt() / 10.0).toString().replace('.', ',').removeSuffix(",0") else value.roundToInt().toString()  // i18n: tr
    return if (text == "1") "1 dÃ­a" else "$text dÃ­as"  // i18n: tr
}

private val BAR_HEIGHT = 12.dp
private val BAR_SHAPE = RoundedCornerShape(4.dp)
