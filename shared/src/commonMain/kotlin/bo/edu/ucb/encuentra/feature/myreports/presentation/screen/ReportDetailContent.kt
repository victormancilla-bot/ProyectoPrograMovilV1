package bo.edu.ucb.encuentra.feature.myreports.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.MatchStatus
import bo.edu.ucb.encuentra.core.presentation.formatDateRange
import bo.edu.ucb.encuentra.core.presentation.formatShort
import bo.edu.ucb.encuentra.core.presentation.toLocalDate
import bo.edu.ucb.encuentra.feature.myreports.domain.model.CloseReason
import bo.edu.ucb.encuentra.feature.myreports.domain.model.ReportDetail
import bo.edu.ucb.encuentra.feature.myreports.presentation.viewmodel.MyReportsEvent
import bo.edu.ucb.encuentra.feature.myreports.presentation.viewmodel.MyReportsState
import coil3.compose.AsyncImage
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.cards.AppCardVariant
import edu.ucb.ds.components.cards.ItemCard
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.components.states.LoadingState
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import bo.edu.ucb.encuentra.core.presentation.tr

/** Detalle de un reporte (L05): sus datos, sus coincidencias con su % y "Cerrar reporte" si sigue buscando. */
@Composable
internal fun ReportDetailContent(state: MyReportsState, onEvent: (MyReportsEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = stringResource(Res.string.detalle_del_reporte),
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = stringResource(Res.string.volver_a_mis_reportes),
                onNavigationClick = { onEvent(MyReportsEvent.OnBackFromDetail) },
                centerTitle = true
            )
            val detail = state.detail
            if (detail == null) {
                LoadingState()
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.screenPadding, vertical = spacing.large),
                    verticalArrangement = Arrangement.spacedBy(spacing.large)
                ) {
                    ReportSummary(detail)
                    ReportMatches(detail, onEvent)
                    if (state.canClose) {
                        SecondaryButton(
                            text = if (state.closing) stringResource(Res.string.cerrando) else stringResource(Res.string.cerrar_reporte),
                            onClick = { onEvent(MyReportsEvent.OnCloseReportClicked) },
                            enabled = !state.closing,
                            color = UcbEncuentraTheme.colors.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    state.closeError?.let { AppLabel(it, color = UcbEncuentraTheme.colors.error) }
                }
            }
        }
    }

    if (state.showCloseDialog) CloseReportDialog(onEvent)
}

@Composable
private fun ReportSummary(detail: ReportDetail) {
    val report = detail.report
    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.small)) {
                AppOverline("${report.category.label.tr()} / ${report.subcategory.label.tr()}")
                AppTitle(report.title)
            }
            report.status.statusChip()?.invoke()
        }

        StatusExplanationBanner(report.status)

        DetailRow(
            icon = Icons.Filled.Palette,
            label = stringResource(Res.string.color_y_marca),
            value = listOfNotNull(report.color, report.brand).joinToString(" · ").ifEmpty { stringResource(Res.string.sin_datos) }
        )
        if (report.description.isNotBlank()) DetailRow(Icons.Filled.Description, stringResource(Res.string.caracteristicas), report.description)
        DetailRow(
            icon = DsIcons.Calendar,
            label = stringResource(Res.string.cuando),
            value = formatDateRange(report.lostFrom.toLocalDate(), report.lostTo.toLocalDate())
        )
        DetailRow(DsIcons.Location, stringResource(Res.string.donde), report.locationText)
        report.contactPhone?.let { DetailRow(Icons.Filled.Phone, stringResource(Res.string.telefono_de_contacto), it) }
        report.photoUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = stringResource(Res.string.foto_de_referencia),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(UcbEncuentraTheme.shapes.medium)
            )
        }
        AppLabel(stringResource(Res.string.reportado_el, report.createdAt.toLocalDate().formatShort()))
    }
}

@Composable
private fun StatusExplanationBanner(status: ReportStatus) {
    val colors = UcbEncuentraTheme.colors
    val (text, tone) = when (status) {
        ReportStatus.BUSCANDO ->
            stringResource(Res.string.buscando_coincidencias_banner) to colors.primary
        ReportStatus.EN_VERIFICACION ->
            stringResource(Res.string.reclamo_en_revision_banner) to colors.tertiary
        ReportStatus.MATCH_CONFIRMADO ->
            stringResource(Res.string.match_confirmado_banner) to colors.primary
        ReportStatus.RECUPERADO ->
            stringResource(Res.string.objeto_recuperado_banner) to colors.secondary
        ReportStatus.CERRADO ->
            stringResource(Res.string.reporte_cerrado_banner) to colors.onSurfaceVariant
        ReportStatus.VENCIDO ->
            stringResource(Res.string.reporte_vencido_banner) to colors.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(tone.copy(alpha = 0.10f), UcbEncuentraTheme.shapes.medium)
            .padding(UcbEncuentraTheme.spacing.medium)
    ) {
        AppBody(text = text, color = colors.onSurface)
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)) {
        Icon(icon, contentDescription = null, tint = UcbEncuentraTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column {
            AppLabel(label)
            AppBody(value, color = UcbEncuentraTheme.colors.onSurface)
        }
    }
}

@Composable
private fun ReportMatches(detail: ReportDetail, onEvent: (MyReportsEvent) -> Unit) {
    val matches = detail.matches
    Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.large)) {
        AppOverline(stringResource(Res.string.coincidencias, matches.size), color = UcbEncuentraTheme.colors.onSurface)
        if (matches.isEmpty()) {
            AppBody(stringResource(Res.string.todavia_no_hay_objetos_parecidos_te))
        }
        matches.forEachIndexed { index, match ->
            ItemCard(
                category = "#${index + 1} · ${match.itemCategory.label.tr()}",
                title = match.itemTitle,
                date = stringResource(Res.string.encontrado_2, match.foundAt.toLocalDate().formatShort()) +
                    if (match.status == MatchStatus.CONFIRMADO) " " + stringResource(Res.string.confirmado) else "",
                score = match.score,
                variant = AppCardVariant.Filled,
                onClick = { onEvent(MyReportsEvent.OnMatchClicked(match.matchId)) }
            )
        }
        if (matches.isNotEmpty()) {
            SecondaryButton(
                text = stringResource(Res.string.ver_en_posibles_coincidencias),
                onClick = { onEvent(MyReportsEvent.OnSeeAllMatches) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Confirmación con el motivo: "lo encontré" (RECUPERADO) o "ya no lo busco" (CERRADO). */
@Composable
private fun CloseReportDialog(onEvent: (MyReportsEvent) -> Unit) {
    val colors = UcbEncuentraTheme.colors
    AlertDialog(
        onDismissRequest = { onEvent(MyReportsEvent.OnDismissClose) },
        title = { AppTitle(stringResource(Res.string.cerrar_este_reporte)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.medium)) {
                AppBody(stringResource(Res.string.dejaremos_de_buscar_coincidencias_para_este))
                CloseReason.entries.forEach { reason ->
                    Box(Modifier.fillMaxWidth()) {
                        TextButton(onClick = { onEvent(MyReportsEvent.OnConfirmClose(reason)) }) {
                            AppLabel(reason.label.tr(), color = if (reason == CloseReason.FOUND_IT) colors.success else colors.error)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { onEvent(MyReportsEvent.OnDismissClose) }) {
                AppLabel(stringResource(Res.string.cancelar), color = colors.primary)
            }
        }
    )
}
