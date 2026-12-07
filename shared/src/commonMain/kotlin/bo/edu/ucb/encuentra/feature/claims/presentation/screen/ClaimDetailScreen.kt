package bo.edu.ucb.encuentra.feature.claims.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.presentation.formatRelative
import bo.edu.ucb.encuentra.feature.claims.domain.model.AnswerReview
import bo.edu.ucb.encuentra.feature.claims.domain.model.AnswerVerdict
import bo.edu.ucb.encuentra.feature.claims.domain.model.ClaimReview
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimDecision
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimDetailEffect
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimDetailEvent
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimDetailState
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimDetailViewModel
import coil3.compose.AsyncImage
import edu.ucb.ds.components.badges.ScoreBadge
import edu.ucb.ds.components.badges.StatusChip
import edu.ucb.ds.components.badges.StatusTone
import edu.ucb.ds.components.buttons.AppButtonSize
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.label.AppTitle
import edu.ucb.ds.components.states.EmptyState
import edu.ucb.ds.components.states.ErrorState
import edu.ucb.ds.components.states.LoadingState
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.components.textfields.AppTextArea
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import bo.edu.ucb.encuentra.core.presentation.tr

/**
 * Detalle del reclamo para el staff (V03, no estaba en el PDF): quién reclama, fotos, reporte del estudiante vs
 * hallazgo, custodia, respuestas a las preguntas de control (V01) y la decisión con motivo obligatorio.
 */
@Composable
fun ClaimDetailScreen(
    claimId: String,
    viewModel: ClaimDetailViewModel = koinViewModel { parametersOf(claimId) },
    onNavigateBack: () -> Unit,
    onOpenDelivery: (claimId: String) -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ClaimDetailEffect.NavigateBack -> onNavigateBack()
                is ClaimDetailEffect.NavigateToDelivery -> onOpenDelivery(effect.claimId)
            }
        }
    }

    ClaimDetailContent(state, viewModel::handleEvent)
}

@Composable
private fun ClaimDetailContent(state: ClaimDetailState, onEvent: (ClaimDetailEvent) -> Unit) {
    val review = state.review
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = review?.let { stringResource(Res.string.reclamo, it.claim.number) } ?: stringResource(Res.string.detalle_de_reclamo),
                subtitle = review?.item?.title,
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = stringResource(Res.string.volver),
                onNavigationClick = { onEvent(ClaimDetailEvent.OnBack) },
                centerTitle = true
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    review != null -> ReviewBody(review, state, onEvent)
                    state.loading -> LoadingState(message = stringResource(Res.string.cargando_reclamo))
                    state.error != null -> ErrorState(message = state.error.tr(), onRetry = { onEvent(ClaimDetailEvent.OnRetry) })
                    else -> EmptyState(title = stringResource(Res.string.reclamo_no_disponible), message = stringResource(Res.string.no_existe_o_no_tienes_permiso))
                }
            }
        }
    }

    state.confirming?.let { decision -> DecisionDialog(decision, state, onEvent) }
}

@Composable
private fun ReviewBody(review: ClaimReview, state: ClaimDetailState, onEvent: (ClaimDetailEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.large)
    ) {
        ClaimantCard(review, state)
        PhotosCard(review)
        ComparisonCard(review)
        CustodyCard(review)
        AnswersCard(review)
        Decision(review, state, onEvent)
        Spacer(Modifier.height(spacing.medium))
    }
}

@Composable
private fun Section(title: String, icon: ImageVector? = null, content: @Composable ColumnScope.() -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.itemGap)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                icon?.let { Icon(it, contentDescription = null, tint = UcbEncuentraTheme.colors.primary, modifier = Modifier.size(18.dp)) }
                AppOverline(title, color = UcbEncuentraTheme.colors.primary)
            }
            content()
        }
    }
}

@Composable
private fun ClaimantCard(review: ClaimReview, state: ClaimDetailState) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(UcbEncuentraTheme.spacing.large),
            horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppOverline(stringResource(Res.string.reclamado_por))
                AppTitle(review.claimantName ?: review.claim.claimantId)
                StatusChip(review.claim.status.label.tr(), review.claim.status.tone())
                state.now?.let { ElapsedChip(formatRelative(review.claim.createdAt, it).tr()) }
                if (review.claim.failedAttempts > 0) {
                    AppLabel(stringResource(Res.string.intentos_fallidos_de, review.claim.failedAttempts, Claim.MAX_ANSWER_ATTEMPTS))
                }
            }
            // % de parecido de la coincidencia (M02), solo si el reclamo viene de su propio reporte.
            review.matchScore?.let { ScoreBadge(score = it, contentDescription = stringResource(Res.string.coincidencia_por_ciento, it), size = 56.dp) }
        }
    }
}

@Composable
private fun PhotosCard(review: ClaimReview) {
    val photos = review.item.photoUrls.map { it to stringResource(Res.string.hallazgo) } + listOfNotNull(review.report?.photoUrl?.let { it to stringResource(Res.string.reporte) })
    Section(stringResource(Res.string.fotos), Icons.Outlined.PhotoLibrary) {
        if (photos.isEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap), verticalAlignment = Alignment.CenterVertically) {
                ItemThumbnail(review, size = 72)
                AppBody(stringResource(Res.string.sin_fotos_registradas_compara_con_la), modifier = Modifier.weight(1f))
            }
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)) {
                photos.forEach { (url, label) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AsyncImage(
                            model = url,
                            contentDescription = stringResource(Res.string.foto_del, label),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(120.dp).clip(UcbEncuentraTheme.shapes.medium)
                        )
                        AppLabel(label)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonCard(review: ClaimReview) {
    val report = review.report
    Section(stringResource(Res.string.reporte_del_estudiante_vs_hallazgo)) {
        if (report == null) {
            AppBody(stringResource(Res.string.este_reclamo_no_viene_de_un))
            return@Section
        }
        Row {
            AppLabel(stringResource(Res.string.reporto), Modifier.weight(1f))
            Spacer(Modifier.width(28.dp))
            AppLabel(stringResource(Res.string.se_encontro), Modifier.weight(1f), textAlign = TextAlign.End)
        }
        comparisonLines(report, review.item).forEach { line -> ComparisonRow(line) }
    }
}

@Composable
private fun ComparisonRow(line: ComparisonLine) {
    val colors = UcbEncuentraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AppOverline(line.label.tr())
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppBody(line.reported.tr(), Modifier.weight(1f), color = colors.onSurface)
            Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                when (line.matches) {
                    true -> Icon(Icons.Filled.CheckCircle, contentDescription = stringResource(Res.string.coincide), tint = colors.success, modifier = Modifier.size(20.dp))
                    false -> Icon(Icons.Filled.Cancel, contentDescription = stringResource(Res.string.no_coincide), tint = colors.error, modifier = Modifier.size(20.dp))
                    null -> Unit
                }
            }
            AppBody(line.found.tr(), Modifier.weight(1f), color = colors.onSurface, textAlign = TextAlign.End)
        }
    }
}

/** Datos privados del hallazgo que el estudiante no ve (M05): dónde está guardado. */
@Composable
private fun CustodyCard(review: ClaimReview) {
    Section(stringResource(Res.string.custodia_privado), Icons.Outlined.Inventory2) {
        AppBody(
            stringResource(Res.string.guardado_en, review.item.custodyPlace.label.tr()) + review.item.custodyDetail.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
            color = UcbEncuentraTheme.colors.onSurface
        )
        AppBody(stringResource(Res.string.estado_del_objeto, review.item.status.label.tr()))
    }
}

@Composable
private fun AnswersCard(review: ClaimReview) {
    Section(stringResource(Res.string.preguntas_de_control_privado), Icons.Outlined.Lock) {
        review.answers.forEachIndexed { index, answer -> AnswerRow(index + 1, answer) }
        AppLabel(
            stringResource(Res.string.la_sugerencia_compara_palabras_clave_con) + " " +
                stringResource(Res.string.si_tienes_dudas_pide_al_estudiante)
        )
    }
}

@Composable
private fun AnswerRow(position: Int, answer: AnswerReview) {
    val colors = UcbEncuentraTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.surfaceVariant, UcbEncuentraTheme.shapes.medium).padding(UcbEncuentraTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppLabel("$position. ${answer.question}", color = colors.onSurface, modifier = Modifier.weight(1f))
            answer.verdict?.let { StatusChip(it.label.tr(), it.tone()) }
        }
        AppBody(
            stringResource(Res.string.respondio, answer.answer ?: stringResource(Res.string.aun_no_responde)),
            color = colors.onSurface
        )
        AppBody(stringResource(Res.string.esperada, answer.expected?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.no_se_registro)))
    }
}

@Composable
private fun Decision(review: ClaimReview, state: ClaimDetailState, onEvent: (ClaimDetailEvent) -> Unit) {
    if (state.isAdmin) {
        AppBody(stringResource(Res.string.solo_el_staff_puede_decidir_sobre))
        return
    }
    if (review.claim.status == ClaimStatus.APROBADO) {
        // V04: verificación física con carnet y entrega programada.
        PrimaryButton(
            text = stringResource(Res.string.confirmar_entrega),
            onClick = { onEvent(ClaimDetailEvent.OnOpenDelivery) },
            size = AppButtonSize.Large,
            modifier = Modifier.fillMaxWidth()
        )
        return
    }
    if (!review.canApprove && !review.canReject) {
        AppBody(stringResource(Res.string.este_reclamo_ya_esta_no_hay, review.claim.status.label.tr().lowercase()))
        return
    }
    if (review.canApprove) {
        PrimaryButton(
            text = stringResource(Res.string.aprobar_reclamo),
            onClick = { onEvent(ClaimDetailEvent.OnDecide(ClaimDecision.APPROVE)) },
            enabled = !state.working,
            size = AppButtonSize.Large,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        AppLabel(stringResource(Res.string.se_podra_aprobar_cuando_el_estudiante))
    }
    SecondaryButton(
        text = stringResource(Res.string.rechazar_reclamo),
        onClick = { onEvent(ClaimDetailEvent.OnDecide(ClaimDecision.REJECT)) },
        enabled = !state.working,
        size = AppButtonSize.Large,
        color = UcbEncuentraTheme.colors.error,
        modifier = Modifier.fillMaxWidth()
    )
    state.actionError?.let { AppLabel(it, color = UcbEncuentraTheme.colors.error) }
}

@Composable
private fun DecisionDialog(decision: ClaimDecision, state: ClaimDetailState, onEvent: (ClaimDetailEvent) -> Unit) {
    val approve = decision == ClaimDecision.APPROVE
    val colors = UcbEncuentraTheme.colors
    AlertDialog(
        onDismissRequest = { onEvent(ClaimDetailEvent.OnDismiss) },
        title = { AppTitle(if (approve) stringResource(Res.string.aprobar_el_reclamo) else stringResource(Res.string.rechazar_el_reclamo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.medium)) {
                AppBody(
                    if (approve) {
                        stringResource(Res.string.el_objeto_quedara_reservado_para_este)
                    } else {
                        stringResource(Res.string.la_coincidencia_se_descarta_y_el)
                    }
                )
                AppTextArea(
                    value = state.note,
                    onValueChange = { onEvent(ClaimDetailEvent.OnNoteChanged(it)) },
                    label = stringResource(Res.string.motivo_obligatorio),
                    placeholder = if (approve) stringResource(Res.string.ej_describio_el_interior_y_mostro) else stringResource(Res.string.ej_no_supo_describir_el_colgante),
                    errorMessage = if (state.reasonMissing) stringResource(Res.string.escribe_el_motivo_queda_en_la) else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(ClaimDetailEvent.OnConfirm) }, enabled = state.canConfirm) {
                AppLabel(
                    if (approve) stringResource(Res.string.aprobar) else stringResource(Res.string.rechazar),
                    color = when {
                        !state.canConfirm -> colors.outline
                        approve -> colors.primary
                        else -> colors.error
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ClaimDetailEvent.OnDismiss) }) {
                AppLabel(stringResource(Res.string.cancelar), color = colors.primary)
            }
        }
    )
}

private fun AnswerVerdict.tone(): StatusTone = when (this) {
    AnswerVerdict.COINCIDE -> StatusTone.Success
    AnswerVerdict.NO_COINCIDE -> StatusTone.Error
    AnswerVerdict.SIN_REFERENCIA -> StatusTone.Neutral
}
