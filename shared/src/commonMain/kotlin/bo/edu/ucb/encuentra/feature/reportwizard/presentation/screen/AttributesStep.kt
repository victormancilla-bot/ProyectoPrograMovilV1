package bo.edu.ucb.encuentra.feature.reportwizard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.runtime.Composable
import bo.edu.ucb.encuentra.core.presentation.AllItemColors
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.ReportFieldError
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportDraftState
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardEvent
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.label.AppHeading
import edu.ucb.ds.components.selection.ColorSwatchPicker
import edu.ucb.ds.components.selection.DefaultItemColors
import edu.ucb.ds.components.textfields.AppTextArea
import edu.ucb.ds.components.textfields.AppTextField
import bo.edu.ucb.encuentra.core.presentation.tr

/** Paso 2 (Figma "Reportar - Atributos"): nombre del objeto, color, marca opcional y características. */
@Composable
internal fun AttributesStep(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val draft = state.draft
    AppCard {
        AppHeading(stringResource(Res.string.que_detalles_tiene))

        AppTextField(
            value = draft.title,
            onValueChange = { onEvent(ReportWizardEvent.OnTitleChanged(it)) },
            label = stringResource(Res.string.que_es),
            placeholder = stringResource(Res.string.ej_laptop_dell_xps),
            // "Muy corto" solo si ya empezó a escribir: el botón deshabilitado basta para el campo vacío.
            errorMessage = state.visibleError(
                ReportFieldError.TITLE_TOO_LONG,
                ReportFieldError.TITLE_TOO_SHORT.takeIf { draft.title.isNotBlank() }
            )
        )

        ColorSwatchPicker(
            addColorDescription = stringResource(Res.string.agregar_color),
            selected = draft.color,
            onSelect = { onEvent(ReportWizardEvent.OnColorSelected(it.name)) },
            options = if (state.showAllColors) AllItemColors else DefaultItemColors,
            label = stringResource(Res.string.color_principal),
            onAddClick = if (state.showAllColors) null else ({ onEvent(ReportWizardEvent.OnShowAllColors) })
        )

        AppTextField(
            value = draft.brand,
            onValueChange = { onEvent(ReportWizardEvent.OnBrandChanged(it)) },
            label = stringResource(Res.string.marca_opcional),
            placeholder = stringResource(Res.string.ej_apple_stanley),
            errorMessage = state.visibleError(ReportFieldError.BRAND_TOO_LONG)
        )

        AppTextArea(
            value = draft.features,
            onValueChange = { onEvent(ReportWizardEvent.OnFeaturesChanged(it)) },
            label = stringResource(Res.string.caracteristicas_distintivas),
            placeholder = stringResource(Res.string.ej_sticker_roto_en_la_esquina),
            errorMessage = state.visibleError(ReportFieldError.FEATURES_TOO_LONG)
        )
    }
}

/** El primer error de [candidates] que el paso tiene ahora, o null. */
@Composable
private fun ReportDraftState.visibleError(vararg candidates: ReportFieldError?): String? =
    candidates.firstOrNull { it != null && it in errors }?.message?.tr()
