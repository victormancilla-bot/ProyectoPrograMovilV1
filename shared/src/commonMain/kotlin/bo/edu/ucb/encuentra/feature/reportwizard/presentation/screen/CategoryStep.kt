package bo.edu.ucb.encuentra.feature.reportwizard.presentation.screen

import org.jetbrains.compose.resources.stringResource
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.presentation.icon
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportDraftState
import bo.edu.ucb.encuentra.feature.reportwizard.presentation.viewmodel.ReportWizardEvent
import edu.ucb.ds.components.cards.CategoryGrid
import edu.ucb.ds.components.cards.CategoryOption
import edu.ucb.ds.components.chips.AppChipGroup
import edu.ucb.ds.components.label.AppBody
import edu.ucb.ds.components.label.AppHeading
import edu.ucb.ds.components.label.AppOverline
import edu.ucb.ds.theme.UcbEncuentraTheme
import bo.edu.ucb.encuentra.core.presentation.tr

/** Paso 1: grilla de categorías y, al elegir una, sus subcategorías (la confirmación muestra "Electrónica / Laptops"). */
@Composable
internal fun CategoryStep(state: ReportDraftState, onEvent: (ReportWizardEvent) -> Unit) {
    val spacing = UcbEncuentraTheme.spacing
    val draft = state.draft
    Column(verticalArrangement = Arrangement.spacedBy(spacing.large)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            AppHeading(stringResource(Res.string.que_perdiste), textAlign = TextAlign.Center)
            AppBody(
                stringResource(Res.string.selecciona_la_categoria_que_mejor_describe),
                textAlign = TextAlign.Center
            )
        }

        CategoryGrid(
            options = Category.entries.map { CategoryOption(it.name, it.label.tr(), it.icon()) },
            selectedId = draft.category?.name,
            onSelect = { option -> onEvent(ReportWizardEvent.OnCategorySelected(Category.valueOf(option.id))) }
        )

        val category = draft.category
        if (category != null) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                AppOverline(stringResource(Res.string.que_tipo_de, category.label.tr().lowercase()))
                val subcategories = category.subcategories
                AppChipGroup(
                    options = subcategories.map { it.label.tr() },
                    selected = draft.subcategory?.label.orEmpty(),
                    onSelect = { label ->
                        subcategories.firstOrNull { it.label.tr() == label }
                            ?.let { onEvent(ReportWizardEvent.OnSubcategorySelected(it)) }
                    }
                )
            }
        }
    }
}
