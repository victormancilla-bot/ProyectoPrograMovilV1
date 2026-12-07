package bo.edu.ucb.encuentra.feature.dashboard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.presentation.formatRelative
import bo.edu.ucb.encuentra.core.presentation.icon
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.DashboardStats
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.PendingClaim
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.StatsSource
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.DashboardEffect
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.DashboardEvent
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.DashboardState
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.DashboardViewModel
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.StatTarget
import edu.ucb.ds.components.buttons.AppButtonSize
import edu.ucb.ds.components.buttons.PrimaryButton
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.TaskAlt
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.cards.StatCard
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
import kotlin.time.Instant
import bo.edu.ucb.encuentra.core.presentation.tr

/** Figma "Dashboard Admin" (D01): contadores en vivo, acción principal y últimos reclamos pendientes. */
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = koinViewModel(),
    onRegisterFound: () -> Unit,
    onOpenClaims: () -> Unit,
    onOpenClaim: (claimId: String) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenRetention: () -> Unit = {},
    onOpenAudit: () -> Unit = {},
    onOpenMetrics: () -> Unit = {},
    onOpenAlerts: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                DashboardEffect.NavigateToFoundForm -> onRegisterFound()
                DashboardEffect.NavigateToClaims -> onOpenClaims()
                DashboardEffect.NavigateToInventory -> onOpenInventory()
                DashboardEffect.NavigateToRetention -> onOpenRetention()
                DashboardEffect.NavigateToAudit -> onOpenAudit()
                DashboardEffect.NavigateToMetrics -> onOpenMetrics()
                DashboardEffect.NavigateToAlerts -> onOpenAlerts()
                is DashboardEffect.NavigateToClaimDetail -> onOpenClaim(effect.claimId)
            }
        }
    }

    DashboardContent(state, viewModel::handleEvent)
}

@Composable
private fun DashboardContent(state: DashboardState, onEvent: (DashboardEvent) -> Unit) {
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = if (state.campus.isEmpty()) stringResource(Res.string.panel) else stringResource(Res.string.panel_2, state.campus),
                subtitle = stringResource(Res.string.administracion),
                centerTitle = true
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val stats = state.stats
                when {
                    stats != null -> DashboardBody(stats, state, onEvent)
                    state.error != null -> ErrorState(message = state.error.tr(), onRetry = { onEvent(DashboardEvent.OnRetry) })
                    else -> LoadingState(message = stringResource(Res.string.cargando_panel))
                }
            }
        }
    }
}

@Composable
private fun DashboardBody(stats: DashboardStats, state: DashboardState, onEvent: (DashboardEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.large)
    ) {
        state.source?.let { LiveIndicator(it) }

        if (state.isAdmin) {
            // Sección Usuarios
            AppOverline(stringResource(Res.string.usuarios))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.totalUsers.toString(),
                    label = stringResource(Res.string.total_de_usuarios),
                    icon = Icons.Outlined.People,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = stats.staffCount.toString(),
                    label = stringResource(Res.string.staff),
                    icon = Icons.Outlined.Badge,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = stats.studentCount.toString(),
                    label = stringResource(Res.string.estudiantes),
                    icon = Icons.Outlined.School,
                    modifier = Modifier.weight(1f)
                )
            }

            // Sección Inventario y reportes
            AppOverline(stringResource(Res.string.inventario_y_reportes))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.reportsCreated.toString(),
                    label = stringResource(Res.string.reportes_registrados),
                    icon = Icons.Outlined.Assignment,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = stats.inCustody.toString(),
                    label = stringResource(Res.string.objetos_en_custodia),
                    icon = Icons.Outlined.Inventory2,
                    modifier = Modifier.weight(1f),
                    onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.INVENTORY)) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.deliveredCount.toString(),
                    label = stringResource(Res.string.objetos_entregados),
                    icon = Icons.Outlined.TaskAlt,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = stats.openClaimsCount.toString(),
                    label = stringResource(Res.string.reclamos_pendientes),
                    icon = Icons.Outlined.Gavel,
                    modifier = Modifier.weight(1f),
                    onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.CLAIMS)) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.inVerification.toString(),
                    label = stringResource(Res.string.en_verificacion),
                    icon = Icons.Outlined.FactCheck,
                    modifier = Modifier.weight(1f),
                    onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.CLAIMS)) }
                )
                StatCard(
                    value = stats.expiringSoon.toString(),
                    label = stringResource(Res.string.por_vencer),
                    icon = Icons.Outlined.EventBusy,
                    valueColor = colors.error,
                    modifier = Modifier.weight(1f),
                    onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.RETENTION)) }
                )
            }

            // Accesos
            AppOverline(stringResource(Res.string.acciones))
            SecondaryButton(
                text = stringResource(Res.string.registro_de_auditoria),
                onClick = { onEvent(DashboardEvent.OnOpenAudit) },
                leadingIcon = Icons.Outlined.History,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(Res.string.estadisticas),
                onClick = { onEvent(DashboardEvent.OnOpenMetrics) },
                leadingIcon = Icons.Outlined.BarChart,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(Res.string.alertas),
                onClick = { onEvent(DashboardEvent.OnOpenAlerts) },
                leadingIcon = Icons.Outlined.Notifications,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            // STAFF Dashboard
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.inCustody.toString(), label = stringResource(Res.string.objetos_en_custodia), icon = Icons.Outlined.Inventory2,
                    modifier = Modifier.weight(1f), onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.INVENTORY)) }
                )
                StatCard(
                    value = stats.pendingDelivery.toString(), label = stringResource(Res.string.pendientes_de_entrega), icon = Icons.Outlined.AssignmentTurnedIn,
                    modifier = Modifier.weight(1f), onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.CLAIMS)) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
                StatCard(
                    value = stats.inVerification.toString(), label = stringResource(Res.string.en_verificacion), icon = Icons.Outlined.FactCheck,
                    modifier = Modifier.weight(1f), onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.CLAIMS)) }
                )
                StatCard(
                    value = stats.expiringSoon.toString(), label = stringResource(Res.string.por_vencer), icon = Icons.Outlined.EventBusy,
                    valueColor = colors.error, modifier = Modifier.weight(1f),
                    onClick = { onEvent(DashboardEvent.OnStatClicked(StatTarget.RETENTION)) }
                )
            }

            AppOverline(stringResource(Res.string.acciones))
            PrimaryButton(
                text = stringResource(Res.string.registrar_objeto_encontrado),
                onClick = { onEvent(DashboardEvent.OnRegisterFound) },
                size = AppButtonSize.Large,
                leadingIcon = DsIcons.Add,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(Res.string.registro_de_auditoria),
                onClick = { onEvent(DashboardEvent.OnOpenAudit) },
                leadingIcon = Icons.Outlined.History,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(Res.string.estadisticas),
                onClick = { onEvent(DashboardEvent.OnOpenMetrics) },
                leadingIcon = Icons.Outlined.BarChart,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AppOverline(stringResource(Res.string.ultimos_reclamos_pendientes), modifier = Modifier.weight(1f))
            TextButton(onClick = { onEvent(DashboardEvent.OnSeeAllClaims) }) {
                AppLabel(stringResource(Res.string.ver_todos), color = colors.tertiary)
            }
        }
        if (state.latestClaims.isEmpty()) {
            AppBody(stringResource(Res.string.no_hay_reclamos_pendientes))
        } else {
            state.latestClaims.forEach { claim ->
                ClaimRow(claim, state.now, onClick = { onEvent(DashboardEvent.OnClaimClicked(claim.claimId.value)) })
            }
        }
        Spacer(Modifier.height(spacing.medium))
    }
}

/** Punto verde + de dónde vienen los números: deja claro en la demo que se actualizan solos. */
@Composable
private fun LiveIndicator(source: StatsSource) {
    val colors = UcbEncuentraTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(colors.success, CircleShape))
        AppLabel(
            when (source) {
                StatsSource.REALTIME_DATABASE -> stringResource(Res.string.en_vivo_firebase_realtime_database)
                StatsSource.LOCAL -> stringResource(Res.string.en_vivo_datos_del_dispositivo)
            }
        )
    }
}

@Composable
private fun ClaimRow(claim: PendingClaim, now: Instant?, onClick: () -> Unit) {
    val colors = UcbEncuentraTheme.colors
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.padding(UcbEncuentraTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)
        ) {
            Box(
                Modifier.size(48.dp).background(colors.surfaceVariant, UcbEncuentraTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Icon(claim.category.icon(), contentDescription = null, tint = colors.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                AppTitle(claim.itemTitle)
                val time = now?.let { " • ${formatRelative(claim.createdAt, it).tr()}" }.orEmpty()
                AppLabel(stringResource(Res.string.reclamo_reclamado_por, claim.number, claim.claimantName, time))
            }
        }
    }
}
