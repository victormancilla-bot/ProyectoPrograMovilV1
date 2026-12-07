package bo.edu.ucb.encuentra.feature.foundcatalog

import bo.edu.ucb.encuentra.core.data.local.seed.SeedData
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.feature.foundcatalog.data.toCatalogItem
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.repository.FoundCatalogRepository
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.usecase.ObserveFoundCatalogUseCase
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogEvent
import bo.edu.ucb.encuentra.feature.foundcatalog.presentation.viewmodel.FoundCatalogViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class FakeCatalog : FoundCatalogRepository {
    override fun observeAvailable() =
        flowOf(SeedData.foundItems.filter { it.status == ItemStatus.DISPONIBLE }.map { it.toCatalogItem() })
}

@OptIn(ExperimentalCoroutinesApi::class)
class FoundCatalogViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsAvailableItemsAndDismissesLoading() = runTest {
        val viewModel = FoundCatalogViewModel(ObserveFoundCatalogUseCase(FakeCatalog()))
        advanceUntilIdle()
        
        val state = viewModel.state.value
        assertEquals(false, state.loading)
        assertNull(state.error)
        assertEquals(5, state.items.size)
    }

    @Test
    fun filteringByCategoryOrZoneUpdatesVisibleItems() = runTest {
        val viewModel = FoundCatalogViewModel(ObserveFoundCatalogUseCase(FakeCatalog()))
        advanceUntilIdle()
        
        viewModel.handleEvent(FoundCatalogEvent.OnCategorySelected(Category.ELECTRONICA))
        assertEquals(0, viewModel.state.value.visible.size)
        
        viewModel.handleEvent(FoundCatalogEvent.OnCategorySelected(Category.ROPA_ACCESORIOS))
        assertEquals(2, viewModel.state.value.visible.size)
        
        viewModel.handleEvent(FoundCatalogEvent.OnClearFilters)
        
        viewModel.handleEvent(FoundCatalogEvent.OnZoneSelected(CampusZone.PARQUEO))
        assertEquals(1, viewModel.state.value.visible.size)
        
        viewModel.handleEvent(FoundCatalogEvent.OnClearFilters)
        assertEquals(5, viewModel.state.value.visible.size)
    }

    @Test
    fun selectItemAndDismissDetail() = runTest {
        val viewModel = FoundCatalogViewModel(ObserveFoundCatalogUseCase(FakeCatalog()))
        advanceUntilIdle()
        
        val item = viewModel.state.value.items.first()
        viewModel.handleEvent(FoundCatalogEvent.OnItemClicked(item))
        assertEquals(item, viewModel.state.value.selectedItem)
        
        viewModel.handleEvent(FoundCatalogEvent.OnDismissDetail)
        assertNull(viewModel.state.value.selectedItem)
    }
}
