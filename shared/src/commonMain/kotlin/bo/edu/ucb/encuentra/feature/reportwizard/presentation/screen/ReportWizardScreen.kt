package bo.edu.ucb.encuentra.feature.reportwizard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportDraftState
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardEffect
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardEvent
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardViewModel
import edu.ucb.ds.components.buttons.AppButtonSize
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.progress.StepProgressBar
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.koin.compose.viewmodel.koinViewModel
import bo.edu.ucb.encuentra.core.presentation.tr

/**
 * Wizard "Reportar objeto" (L02-L04). El ViewModel queda ligado a la entrada del back stack del wizard:
 * [onCancel] la saca del back stack y con ella se descarta el borrador.
 */
@Composable
fun ReportWizardScreen(
    viewModel: ReportWizardViewModel = koinViewModel(),
    onCancel: () -> Unit,
    onGoToMyReports: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ReportWizardEffect.Cancel -> onCancel()
                ReportWizardEffect.GoToMyReports -> onGoToMyReports()
            }
        }
    }

    ReportWizardContent(state = state, onEvent = viewModel::handleEvent)
}

@Composable
private fun ReportWizardContent(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    val submitted = state.submitted
    if (submitted != null) {
        AppSurface(Modifier.fillMaxSize()) {
            ReportSuccessContent(
                report = submitted,
                onGoToMyReports = { onEvent(ReportWizardEvent.OnGoToMyReports) },
                onFinish = { onEvent(ReportWizardEvent.OnFinish) }
            )
        }
        return
    }
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            CurvedHeader(
                title = stringResource(Res.string.reportar_objeto),
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = if (state.step == 1) stringResource(Res.string.cancelar) else stringResource(Res.string.paso_anterior),
                onNavigationClick = { onEvent(ReportWizardEvent.OnBack) },
                centerTitle = true,
                bottomContent = {
                    StepProgressBar(
                        currentStep = state.step,
                        totalSteps = state.totalSteps,
                        stepName = state.stepName.tr(),
                        onDark = true,
                        progressText = stringResource(Res.string.paso_de, state.step, state.totalSteps)
                    )
                }
            )

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.large)
            ) {
                when (state.step) {
                    1 -> CategoryStep(state = state, onEvent = onEvent)
                    2 -> AttributesStep(state = state, onEvent = onEvent)
                    3 -> WhereWhenStep(state = state, onEvent = onEvent)
                    else -> ConfirmationStep(state = state, onEvent = onEvent)
                }
            }

            // Barra inferior fija del Figma: Siguiente deshabilitado (al 50 %) hasta que el paso sea válido;
            // en la confirmación pasa a "Enviar reporte".
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(4.dp)
                    .background(UcbEncuentraTheme.colors.background)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(spacing.screenPadding)
            ) {
                when {
                    state.isConfirmation -> PrimaryButton(
                        text = if (state.submitting) stringResource(Res.string.enviando) else stringResource(Res.string.enviar_reporte),
                        onClick = { onEvent(ReportWizardEvent.OnSubmit) },
                        enabled = !state.submitting,
                        size = AppButtonSize.Large,
                        leadingIcon = Icons.AutoMirrored.Filled.Send,
                        modifier = Modifier.fillMaxWidth()
                    )
                    else -> PrimaryButton(
                        text = if (state.editingFromSummary) stringResource(Res.string.volver_al_resumen) else stringResource(Res.string.siguiente),
                        onClick = { onEvent(ReportWizardEvent.OnNext) },
                        enabled = state.canContinue,
                        size = AppButtonSize.Large,
                        trailingIcon = DsIcons.ArrowForward,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
