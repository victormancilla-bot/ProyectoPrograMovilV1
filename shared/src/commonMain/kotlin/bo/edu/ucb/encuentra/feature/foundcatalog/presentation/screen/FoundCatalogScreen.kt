package bo.edu.ucb.encuentra.feature.foundcatalog.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import bo.edu.ucb.encuentra.core.domain.model.CampusMap
import bo.edu.ucb.encuentra.core.presentation.CampusMapPicker
import bo.edu.ucb.encuentra.core.presentation.tr
import bo.edu.ucb.encuentra.core.presentation.formatShort
import bo.edu.ucb.encuentra.core.presentation.icon
import bo.edu.ucb.encuentra.core.presentation.toLocalDate
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.model.CatalogItem
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogEffect
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogEvent
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogState
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogViewModel
import coil3.compose.AsyncImage
import edu.ucb.ds.components.buttons.SecondaryButton
import edu.ucb.ds.components.cards.AppCard
import edu.ucb.ds.components.cards.AppCardVariant
import edu.ucb.ds.components.cards.ItemCard
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.header.CurvedHeader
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
import bo.edu.ucb.encuentra.core.presentation.tr

private val ALL: String get() = "Todas".tr()  // i18n: tr

/**
 * L07 · Objetos encontrados (pestaña Buscar del estudiante).
 * Al tocar una tarjeta se abren los detalles y el mapa de la universidad.
 */
@Composable
fun FoundCatalogScreen(
    viewModel: FoundCatalogViewModel = koinViewModel(),
    onReport: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                FoundCatalogEffect.NavigateToReport -> onReport()
            }
        }
    }

    AppSurface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            CurvedHeader(
                title = stringResource(Res.string.objetos_encontrados),
                subtitle = when (state.items.size) {
                    0 -> stringResource(Res.string.en_objetos_perdidos)
                    1 -> stringResource(Res.string.n1_objeto_en_objetos_perdidos)
                    else -> stringResource(Res.string.objetos_en_objetos_perdidos, state.items.size)
                }
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading -> LoadingState()
                    state.error != null -> ErrorState(message = state.error!!)
                    else -> CatalogList(state, viewModel::handleEvent)
                }
            }
        }
    }

    state.selectedItem?.let { item ->
        ItemDetailSheet(
            item = item,
            onDismiss = { viewModel.handleEvent(FoundCatalogEvent.OnDismissDetail) }
        )
    }
}

@Composable
private fun CatalogList(state: FoundCatalogState, onEvent: (FoundCatalogEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        item { PrivacyNote() }
        if (state.items.isNotEmpty()) {
            item { Filters(state, onEvent) }
        }
        when {
            state.items.isEmpty() -> item {
                EmptyState(
                    title = stringResource(Res.string.no_hay_objetos_por_ahora),
                    message = stringResource(Res.string.cuando_objetos_perdidos_registre_algo_aparecera),
                    actionText = stringResource(Res.string.reportar_objeto),
                    onAction = { onEvent(FoundCatalogEvent.OnReport) }
                )
            }
            state.visible.isEmpty() -> item {
                EmptyState(
                    title = stringResource(Res.string.sin_resultados),
                    message = stringResource(Res.string.no_hay_objetos_con_esos_filtros),
                    icon = Icons.Outlined.SearchOff,
                    actionText = stringResource(Res.string.quitar_filtros),
                    onAction = { onEvent(FoundCatalogEvent.OnClearFilters) }
                )
            }
            else -> items(state.visible, key = { it.id }) { CatalogCard(it, onEvent) }
        }
    }
}

@Composable
private fun PrivacyNote() {
    val spacing = UcbEncuentraTheme.spacing
    AppCard(Modifier.fillMaxWidth(), variant = AppCardVariant.Filled) {
        Row(
            Modifier.padding(spacing.large),
            horizontalArrangement = Arrangement.spacedBy(spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = UcbEncuentraTheme.colors.primary)
            AppBody(
                stringResource(Res.string.para_proteger_a_los_duenos_solo)
            )
        }
    }
}

@Composable
private fun Filters(state: FoundCatalogState, onEvent: (FoundCatalogEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppOverline(stringResource(Res.string.categoria), modifier = Modifier.weight(1f))
            if (state.hasFilters) {
                TextButton(onClick = { onEvent(FoundCatalogEvent.OnClearFilters) }) {
                    AppLabel(stringResource(Res.string.quitar_filtros), color = UcbEncuentraTheme.colors.primary)
                }
            }
        }
        AppChipGroup(
            options = listOf(ALL) + state.categories.map { it.label.tr() },
            selected = state.filter.category?.label?.tr() ?: ALL,
            onSelect = { label -> onEvent(FoundCatalogEvent.OnCategorySelected(state.categories.firstOrNull { it.label.tr() == label })) }
        )
        AppOverline(stringResource(Res.string.zona))
        AppChipGroup(
            options = listOf(ALL) + state.zones.map { it.label.tr() },
            selected = state.filter.zone?.label?.tr() ?: ALL,
            onSelect = { label -> onEvent(FoundCatalogEvent.OnZoneSelected(state.zones.firstOrNull { it.label.tr() == label })) }
        )
    }
}

@Composable
private fun CatalogCard(item: CatalogItem, onEvent: (FoundCatalogEvent) -> Unit) {
    ItemCard(
        category = item.category.label.tr(),
        title = item.title.ifEmpty { item.subcategory.label.tr() },
        date = "${stringResource(Res.string.encontrado)}: ${item.foundAt.toLocalDate().formatShort()}",
        location = listOfNotNull(item.zone.label.tr(), item.locationDetail?.takeIf { it.isNotBlank() }).joinToString(" · "),
        image = { BlurredPhoto(item) },
        onClick = { onEvent(FoundCatalogEvent.OnItemClicked(item)) },
        variant = AppCardVariant.Filled
    )
}

/**
 * Detalle del objeto en el catálogo con datos de custodia y mapa del campus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailSheet(item: CatalogItem, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val spacing = UcbEncuentraTheme.spacing
    val colors = UcbEncuentraTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppOverline("${item.category.label.tr()} / ${item.subcategory.label.tr()}")
                    AppTitle(item.title.ifEmpty { item.subcategory.label.tr() })
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.cerrar))
                }
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                DetailRow(
                    icon = DsIcons.Calendar,
                    label = stringResource(Res.string.fecha_de_hallazgo),
                    value = item.foundAt.toLocalDate().formatShort()
                )
                DetailRow(
                    icon = DsIcons.Location,
                    label = stringResource(Res.string.ubicacion_en_el_campus),
                    value = listOfNotNull(item.zone.label.tr(), item.locationDetail?.takeIf { it.isNotBlank() }).joinToString(" · ")
                )
                DetailRow(
                    icon = Icons.Outlined.Inventory2,
                    label = stringResource(Res.string.custodia_en_bienestar),
                    value = "${item.custodyPlace.label.tr()} (${item.custodyDetail.ifEmpty { stringResource(Res.string.oficina_bienestar_universitario) }})"
                )
                if (item.description.isNotBlank()) {
                    DetailRow(
                        icon = Icons.Filled.Description,
                        label = stringResource(Res.string.descripcion),
                        value = item.description
                    )
                }
            }

            AppOverline(stringResource(Res.string.ubicacion_aproximada_en_el_mapa))
            AppCard(modifier = Modifier.fillMaxWidth()) {
                val point = item.location ?: CampusMap.ZONES[item.zone] ?: CampusMap.CENTER
                CampusMapPicker(
                    selected = point,
                    onPick = {},
                    modifier = Modifier.fillMaxWidth().height(240.dp)
                )
            }

            SecondaryButton(
                text = stringResource(Res.string.cerrar),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(UcbEncuentraTheme.spacing.itemGap),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = UcbEncuentraTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column {
            AppLabel(label)
            AppBody(value, color = UcbEncuentraTheme.colors.onSurface)
        }
    }
}

/**
 * La foto va difuminada para resguardar la privacidad.
 */
@Composable
private fun BlurredPhoto(item: CatalogItem) {
    val colors = UcbEncuentraTheme.colors
    Box(Modifier.fillMaxSize().background(colors.surfaceVariant), contentAlignment = Alignment.Center) {
        if (item.photoUrl != null) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = stringResource(Res.string.foto_difuminada_de, item.subcategory.label.tr()),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(16.dp)
            )
        } else {
            Icon(item.category.icon(), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(28.dp))
        }
    }
}
