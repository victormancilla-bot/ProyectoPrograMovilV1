package bo.edu.ucb.encuentra.feature.foundform.presentation.screen

import bo.edu.ucb.encuentra.core.presentation.CampusMapSection
import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.presentation.RegisterStepper
import bo.edu.ucb.encuentra.core.domain.model.CustodyPlace
import bo.edu.ucb.encuentra.feature.foundform.domain.usecase.FoundFieldError
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormEffect
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormEvent
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormState
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormViewModel
import coil3.compose.AsyncImage
import edu.ucb.ds.components.buttons.AppButtonSize
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.components.buttons.PrimaryButton
import edu.ucb.ds.components.header.CurvedHeader
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.surfaces.AppSurface
import edu.ucb.ds.components.textfields.AppTextField
import edu.ucb.ds.components.textfields.SelectField
import edu.ucb.ds.icons.DsIcons
import edu.ucb.ds.theme.UcbEncuentraTheme
import org.koin.compose.viewmodel.koinViewModel
import bo.edu.ucb.encuentra.core.presentation.tr

/** "Registrar - Formulario de Objeto" (H03): el staff registra un objeto encontrado, queda DISPONIBLE. */
@Composable
fun FoundFormScreen(
    viewModel: FoundFormViewModel = koinViewModel(),
    onNavigateBack: () -> Unit,
    onRegistered: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FoundFormEffect.Registered -> onRegistered()
            }
        }
    }

    FoundFormContent(state = state, onEvent = viewModel::handleEvent, onNavigateBack = onNavigateBack)
}

@Composable
private fun FoundFormContent(
    state: FoundFormState,
    onEvent: (FoundFormEvent) -> Unit,
    onNavigateBack: () -> Unit
) {
    val spacing = UcbEncuentraTheme.spacing
    val draft = state.draft
    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            CurvedHeader(
                title = stringResource(Res.string.registrar_objeto),
                navigationIcon = DsIcons.ArrowBack,
                navigationContentDescription = stringResource(Res.string.volver),
                onNavigationClick = onNavigateBack,
                centerTitle = true
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.large),
                verticalArrangement = Arrangement.spacedBy(spacing.large)
            ) {
                RegisterStepper(activeSteps = setOf(2, 3))
                AppBody(stringResource(Res.string.ingresa_los_detalles_del_hallazgo))
                CapturedPhotosRow(state.draft.photos, state.errorFor(FoundFieldError.PHOTO_REQUIRED))

                DetectedDataCard(state = state, onEvent = onEvent)

                AppTextField(
                    value = draft.title,
                    onValueChange = { onEvent(FoundFormEvent.OnTitleChanged(it)) },
                    label = stringResource(Res.string.que_es),
                    placeholder = stringResource(Res.string.ej_smartphone_negro),
                    errorMessage = state.errorFor(FoundFieldError.TITLE_TOO_SHORT, FoundFieldError.TITLE_TOO_LONG)
                )
                AppTextField(
                    value = draft.brand,
                    onValueChange = { onEvent(FoundFormEvent.OnBrandChanged(it)) },
                    label = stringResource(Res.string.marca_opcional),
                    placeholder = stringResource(Res.string.ej_apple_samsung_lenovo),
                    errorMessage = state.errorFor(FoundFieldError.BRAND_TOO_LONG)
                )
                AppTextField(
                    value = draft.features,
                    onValueChange = { onEvent(FoundFormEvent.OnFeaturesChanged(it)) },
                    label = stringResource(Res.string.caracteristicas_distintivas),
                    placeholder = stringResource(Res.string.funda_de_silicona_pantalla_rota),
                    errorMessage = state.errorFor(FoundFieldError.FEATURES_TOO_LONG)
                )

                SelectField(
                    options = CampusZone.entries.map { it.label.tr() },
                    selected = draft.foundZone?.label,
                    onSelect = { label ->
                        CampusZone.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(FoundFormEvent.OnFoundZoneSelected(it)) }
                    },
                    label = stringResource(Res.string.ubicacion_del_hallazgo),
                    placeholder = stringResource(Res.string.selecciona_un_area_del_campus),
                    errorMessage = state.errorFor(FoundFieldError.FOUND_ZONE_REQUIRED)
                )
                // H04: o marcarlo en el mapa (elige la zona más cercana).
                CampusMapSection(draft.foundLocation) { onEvent(FoundFormEvent.OnMapPointPicked(it)) }

                SelectField(
                    options = CustodyPlace.entries.map { it.label.tr() },
                    selected = draft.custodyPlace?.label,
                    onSelect = { label ->
                        CustodyPlace.entries.firstOrNull { it.label.tr() == label }?.let { onEvent(FoundFormEvent.OnCustodySelected(it)) }
                    },
                    label = stringResource(Res.string.ubicacion_de_custodia_actual),
                    placeholder = stringResource(Res.string.donde_se_encuentra_el_objeto_ahora),
                    errorMessage = state.errorFor(FoundFieldError.CUSTODY_REQUIRED)
                )
                if (draft.custodyPlace != null) {
                    AppTextField(
                        value = draft.custodyDetail,
                        onValueChange = { onEvent(FoundFormEvent.OnCustodyDetailChanged(it)) },
                        label = stringResource(Res.string.detalle_de_custodia_opcional),
                        placeholder = stringResource(Res.string.ej_locker_12_estante_b)
                    )
                }

                FoundDateTimeFields(state = state, onEvent = onEvent)

                ControlQuestions(state = state, onEvent = onEvent)
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .shadow(4.dp)
                    .background(UcbEncuentraTheme.colors.background)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                FieldError(
                    state.error?.tr() ?: if (state.showErrors && state.errors.isNotEmpty()) stringResource(Res.string.revisa_los_campos_marcados) else null
                )
                PrimaryButton(
                    text = if (state.saving) stringResource(Res.string.registrando) else stringResource(Res.string.registrar_en_base_de_datos),
                    onClick = { onEvent(FoundFormEvent.OnSubmit) },
                    enabled = !state.saving,
                    size = AppButtonSize.Large,
                    leadingIcon = Icons.Filled.AddCircle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Fotos del paso 1 (H01). Para cambiarlas se vuelve atrás: la captura conserva las fotos. */
@Composable
private fun CapturedPhotosRow(photos: List<String>, error: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.medium)) {
        AppOverline(stringResource(Res.string.fotos_2, photos.size), color = UcbEncuentraTheme.colors.onSurface)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.medium)) {
            photos.forEach { photo ->
                AsyncImage(
                    model = photo,
                    contentDescription = stringResource(Res.string.foto_del_objeto),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(UcbEncuentraTheme.shapes.small)
                )
            }
        }
        if (photos.isEmpty()) AppBody(stringResource(Res.string.vuelve_al_paso_1_para_tomar))
        FieldError(error)
    }
}
