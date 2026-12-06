package bo.edu.ucb.encuentra.feature.reportwizard.presentation.screen

import bo.edu.ucb.encuentra.core.presentation.CampusMapSection
import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.presentation.ClickableField
import bo.edu.ucb.encuentra.core.presentation.PastDatePickerDialog
import bo.edu.ucb.encuentra.core.presentation.formatDmy
import bo.edu.ucb.encuentra.core.presentation.rememberPhotoPicker
import bo.edu.ucb.encuentra.feature.reportwizard.domain.model.TimeSlot
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.ReportFieldError
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportDraftState
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardEvent
import coil3.compose.AsyncImage
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppHeading
import edu.ucb.ds.components.label.AppLabel
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.textfields.AppTextField
import edu.ucb.ds.components.textfields.SelectField
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import bo.edu.ucb.encuentra.core.presentation.tr

/**
 * Paso 3 (Figma "Reportar - Ubicación y Foto") con las correcciones de L03: rango de fechas dd/mm/aaaa
 * en vez de una sola fecha mm/dd/yyyy, franja horaria y contacto (la confirmación lo muestra pero el mockup no lo pide).
 */
@Composable
internal fun WhereWhenStep(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.large)) {
        AppHeading(stringResource(Res.string.donde_y_cuando))
        WhereWhenCard(state, onEvent)
        ReferencePhoto(state.draft.photoUri, onEvent)
        ContactCard(state, onEvent)
    }
}

@Composable
private fun WhereWhenCard(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val draft = state.draft
    var picker by remember { mutableStateOf<String?>(null) }

    AppCard {
        SelectField(
            options = CampusZone.entries.map { it.label.tr() },
            selected = draft.zone?.label,
            onSelect = { label ->
                CampusZone.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ReportWizardEvent.OnZoneSelected(it)) }
            },
            label = stringResource(Res.string.donde_lo_perdiste),
            placeholder = stringResource(Res.string.selecciona_una_ubicacion)
        )
        // H04: o marcarlo en el mapa (elige la zona más cercana).
        CampusMapSection(draft.location) { onEvent(ReportWizardEvent.OnMapPointPicked(it)) }

        AppTextField(
            value = draft.locationDetail,
            onValueChange = { onEvent(ReportWizardEvent.OnLocationDetailChanged(it)) },
            label = stringResource(Res.string.detalle_adicional_aula_piso_etc),
            placeholder = stringResource(Res.string.ej_aula_a_203_cerca_de),
            errorMessage = state.errorIfAny(ReportFieldError.DETAIL_TOO_LONG)
        )

        AppOverline(stringResource(Res.string.cuando_2), color = UcbEncuentraTheme.colors.onSurface)
        AppBody(stringResource(Res.string.si_no_estas_seguro_del_dia))
        Row(horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)) {
            ClickableField(
                value = draft.lostFrom?.formatDmy().orEmpty(),
                label = stringResource(Res.string.desde),
                icon = DsIcons.Calendar,
                onClick = { picker = "from" },
                modifier = Modifier.weight(1f)
            )
            ClickableField(
                value = draft.lostTo?.formatDmy().orEmpty(),
                label = stringResource(Res.string.hasta),
                icon = DsIcons.Calendar,
                onClick = { picker = "to" },
                modifier = Modifier.weight(1f)
            )
        }
        state.errorIfAny(
            ReportFieldError.DATE_RANGE_INVERTED,
            ReportFieldError.DATE_IN_FUTURE,
            ReportFieldError.DATE_RANGE_TOO_WIDE
        )?.let { AppLabel(it, color = UcbEncuentraTheme.colors.error) }

        AppLabel(stringResource(Res.string.franja_horaria))
        AppChipGroup(
            options = TimeSlot.entries.map { it.label.tr() },
            selected = draft.timeSlot?.label.orEmpty(),
            onSelect = { label ->
                TimeSlot.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(ReportWizardEvent.OnTimeSlotSelected(it)) }
            }
        )
    }

    when (picker) {
        "from" -> PastDatePickerDialog(
            initial = draft.lostFrom,
            onPick = { onEvent(ReportWizardEvent.OnLostFromSelected(it)) },
            onDismiss = { picker = null }
        )
        "to" -> PastDatePickerDialog(
            initial = draft.lostTo,
            onPick = { onEvent(ReportWizardEvent.OnLostToSelected(it)) },
            onDismiss = { picker = null }
        )
    }
}

/** Caja punteada del mockup: foto similar al objeto, opcional. Solo galería por ahora; la cámara llega con H01. */
@Composable
private fun ReferencePhoto(photoUri: String?, onEvent: (ReportWizardEvent) -> Unit) {
    val colors = UcbEncuentraTheme.colors
    val shape = UcbEncuentraTheme.shapes.extraLarge
    val picker = rememberPhotoPicker { onEvent(ReportWizardEvent.OnPhotoPicked(it)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = colors.outline,
                    cornerRadius = CornerRadius(24.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )
            }
            .padding(UcbEncuentraTheme.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)
    ) {
        if (photoUri != null) {
            AsyncImage(
                model = photoUri,
                contentDescription = stringResource(Res.string.foto_de_referencia),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(shape)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap)) {
                if (picker.isAvailable) {
                    SecondaryButton(text = stringResource(Res.string.cambiar), onClick = picker::launch, modifier = Modifier.weight(1f))
                }
                SecondaryButton(
                    text = stringResource(Res.string.quitar),
                    onClick = { onEvent(ReportWizardEvent.OnPhotoRemoved) },
                    color = colors.error,
                    modifier = Modifier.weight(1f)
                )
            }
        } else if (picker.isAvailable) {
            SecondaryButton(
                text = stringResource(Res.string.agregar_foto_de_referencia_opcional),
                onClick = picker::launch,
                leadingIcon = Icons.Filled.AddAPhoto,
                modifier = Modifier.fillMaxWidth()
            )
            AppBody(
                stringResource(Res.string.sube_una_foto_similar_al_objeto),
                textAlign = TextAlign.Center
            )
        } else {
            AppBody(stringResource(Res.string.la_foto_de_referencia_todavia_no), textAlign = TextAlign.Center)
        }
    }
}

/** Contacto: el correo sale del perfil (no se edita); el teléfono es opcional. */
@Composable
private fun ContactCard(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val draft = state.draft
    AppCard {
        AppOverline(stringResource(Res.string.contacto), color = UcbEncuentraTheme.colors.onSurface)
        AppBody(stringResource(Res.string.te_avisaremos_por_aqui_si_aparece))
        AppTextField(
            value = draft.contactEmail,
            onValueChange = {},
            label = stringResource(Res.string.correo_de_tu_perfil),
            leadingIcon = Icons.Filled.Email,
            enabled = false
        )
        AppTextField(
            value = draft.contactPhone,
            onValueChange = { onEvent(ReportWizardEvent.OnPhoneChanged(it)) },
            label = stringResource(Res.string.telefono_whatsapp_opcional),
            placeholder = stringResource(Res.string.ej_71234567),
            leadingIcon = Icons.Filled.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            errorMessage = state.errorIfAny(ReportFieldError.PHONE_INVALID)
        )
    }
}

/**
 * Errores que se muestran apenas aparecen (los provoca lo que el usuario eligió o escribió).
 * Lo que falta elegir (zona, franja) no se marca: basta con Siguiente deshabilitado.
 */
@Composable
private fun ReportDraftState.errorIfAny(vararg candidates: ReportFieldError): String? =
    candidates.firstOrNull { it in errors }?.message?.tr()
