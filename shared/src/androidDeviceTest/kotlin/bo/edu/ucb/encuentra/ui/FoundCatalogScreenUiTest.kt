package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.data.local.seed.SeedData
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.feature.foundcatalog.data.toCatalogItem
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.repository.FoundCatalogRepository
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.usecase.ObserveFoundCatalogUseCase
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.screen.FoundCatalogScreen
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogViewModel
import bo.edu.ucb.encuentra.ui.onAllNodesWithTagOrText
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FoundCatalogScreenUiTest {

    @get:Rule
    val rule = createComposeRule()

    private class FakeCatalog : FoundCatalogRepository {
        override fun observeAvailable() =
            flowOf(SeedData.foundItems.filter { it.status == ItemStatus.DISPONIBLE }.map { it.toCatalogItem() })
    }

    @Test
    fun catalogShowsAvailableItemsAndAllowsReporting() {
        var reportClicked = 0
        val viewModel = FoundCatalogViewModel(ObserveFoundCatalogUseCase(FakeCatalog()))
        
        rule.setScreen {
            FoundCatalogScreen(
                viewModel = viewModel,
                onReport = { reportClicked++ }
            )
        }
        
        // Esperamos a que cargue
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Termo Azul Oscuro") }
        
        // Verifica que se muestre el ítem en la lista
        rule.onNodeWithText("Termo Azul Oscuro").assertIsDisplayed()
        rule.onNodeWithText("Llavero con 3 llaves").assertIsDisplayed()
        
        // Al tocar uno se abre su detalle
        rule.onNodeWithText("Termo Azul Oscuro").performClick()
        rule.onNodeWithText("Termo azul oscuro de 1 litro.").assertIsDisplayed() // Detalle
        
        // Verificar el botón de reportar
        rule.onNodeWithText("Reportar objeto", substring = true).performClick()
        assertEquals(1, reportClicked)
    }
}
