package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.claims.Audit
import bo.edu.ucb.encuentra.feature.claims.Direct
import bo.edu.ucb.encuentra.feature.claims.ItemsOf
import bo.edu.ucb.encuentra.feature.claims.SeedClaimStore
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.ApproveClaimUseCase
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.ChangeClaimStatusUseCase
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.DeliverClaimUseCase
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.ObserveClaimReviewUseCase
import bo.edu.ucb.encuentra.feature.claims.domain.usecase.ObserveOpenClaimsUseCase
import bo.edu.ucb.encuentra.feature.claims.presentation.screen.ClaimsScreen
import bo.edu.ucb.encuentra.feature.claims.presentation.viewmodel.ClaimsViewModel
import bo.edu.ucb.encuentra.feature.claims.staff
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.DashboardStats
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.PendingClaim
import bo.edu.ucb.encuentra.feature.dashboard.domain.repository.DashboardRepository
import bo.edu.ucb.encuentra.feature.dashboard.domain.usecase.ObserveDashboardStatsUseCase
import bo.edu.ucb.encuentra.feature.dashboard.domain.usecase.ObserveLatestPendingClaimsUseCase
import bo.edu.ucb.encuentra.feature.dashboard.presentation.screen.DashboardScreen
import bo.edu.ucb.encuentra.feature.dashboard.presentation.viewmodel.DashboardViewModel
import bo.edu.ucb.encuentra.feature.delivery.DeliveryNotifier
import bo.edu.ucb.encuentra.feature.delivery.data.ClaimDeliveryRepository
import bo.edu.ucb.encuentra.feature.delivery.domain.usecase.ConfirmDeliveryUseCase
import bo.edu.ucb.encuentra.feature.delivery.domain.usecase.ScheduleDeliveryUseCase
import bo.edu.ucb.encuentra.feature.delivery.presentation.screen.DeliveryScreen
import bo.edu.ucb.encuentra.feature.delivery.presentation.viewmodel.DeliveryEvent
import bo.edu.ucb.encuentra.feature.delivery.presentation.viewmodel.DeliveryViewModel
import bo.edu.ucb.encuentra.feature.holidays.FakeHolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.domain.model.Holiday
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.FindHolidayUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Q01 · Pantallas del staff: Panel (F04), Verificación de reclamos (V03) y Confirmación de entrega (V04). */
class StaffScreensUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val staffUser = GetCurrentUserUseCase(TestSession(staff))

    // ---------- Panel ----------

    private class PanelRepository : DashboardRepository {
        /** Sin Firebase: el panel usa los datos del teléfono (Room). */
        override fun observeRealtimeStats(): Flow<DashboardStats?> = flow { error("Firebase no inicializado") }
        override fun observeLocalStats(expiringBefore: Instant): Flow<DashboardStats> =
            MutableStateFlow(DashboardStats(inCustody = 6, pendingDelivery = 2, inVerification = 1, expiringSoon = 3))
        override fun observeLatestPendingClaims(limit: Int): Flow<List<PendingClaim>> = MutableStateFlow(
            listOf(
                PendingClaim(
                    ItemId("c-1027"), 1027, "Llavero con 3 llaves", Category.LLAVES, "Mateo Quispe", ClaimStatus.PENDIENTE,
                    UiClock.now() - 2.hours
                )
            )
        )
    }

    @Test
    fun dashboardShowsTheCountersAndTheLatestClaims() {
        var registered = 0
        val repository = PanelRepository()
        val viewModel = DashboardViewModel(
            ObserveDashboardStatsUseCase(repository, flowOf(UiClock.now())),
            ObserveLatestPendingClaimsUseCase(repository),
            staffUser,
            UiClock
        )
        rule.setScreen {
            DashboardScreen(viewModel = viewModel, onRegisterFound = { registered++ }, onOpenClaims = {}, onOpenClaim = {}, onOpenInventory = {})
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Objetos en custodia") }
        rule.onNodeWithText("Objetos en custodia").assertIsDisplayed()
        rule.onNodeWithText("6").assertIsDisplayed()
        rule.onNodeWithText("Pendientes de entrega").assertIsDisplayed()
        rule.onNodeWithText("Registrar objeto encontrado").scrollIfNeeded().performClick()
        assertEquals(1, registered)
        rule.onNodeWithText("Llavero con 3 llaves", substring = true).scrollIfNeeded().assertIsDisplayed()
    }

    // ---------- Verificación de reclamos ----------

    @Test
    fun claimsListShowsTheOpenClaimsAndTheirSummary() {
        val viewModel = ClaimsViewModel(ObserveOpenClaimsUseCase(SeedClaimStore(), staffUser), UiClock)
        rule.setScreen { ClaimsScreen(viewModel = viewModel, onOpenClaim = {}) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Billetera Negra de Cuero") }
        rule.onNodeWithText("Verificación de Reclamos").assertIsDisplayed()
        rule.onNodeWithText("Billetera Negra de Cuero").assertIsDisplayed()
        rule.onAllNodesWithContentDescription("Ver resumen").onFirst().performClick()
        rule.onNodeWithContentDescription("Ocultar resumen").assertIsDisplayed()
    }

    // ---------- Confirmación de entrega ----------

    private val christmas = Holiday(LocalDate(2026, 12, 25), "Navidad", "Christmas Day")

    private fun deliveryViewModel(): DeliveryViewModel {
        val store = SeedClaimStore()
        val notifier = DeliveryNotifier()
        val change = ChangeClaimStatusUseCase(store, ItemsOf(store), Audit(), Direct, staffUser, UiClock, notifier)
        // #1024 (seed, en verificación) queda aprobado: listo para entregar.
        runBlocking { ApproveClaimUseCase(change)(ItemId("c-1024"), "Describió el interior").getOrThrow() }
        return DeliveryViewModel(
            ItemId("c-1024"),
            ObserveClaimReviewUseCase(store, staffUser),
            ScheduleDeliveryUseCase(ClaimDeliveryRepository(store, ItemsOf(store)), Audit(), Direct, staffUser, UiClock, UiTimeZone, notifier),
            ConfirmDeliveryUseCase(DeliverClaimUseCase(change)),
            UiTimeZone,
            FindHolidayUseCase(FakeHolidayRepository(listOf(christmas)))
        )
    }

    @Test
    fun deliveryNeedsThePhysicalChecksBeforeConfirming() {
        val viewModel = deliveryViewModel()
        rule.setScreen { DeliveryScreen(claimId = "c-1024", viewModel = viewModel, onNavigateBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Listo para entrega") }
        rule.onNodeWithText("Listo para entrega").assertIsDisplayed()
        rule.onNodeWithText("Billetera Negra de Cuero").assertIsDisplayed()
        rule.onNode(hasText("Confirmar entrega") and hasClickAction()).scrollIfNeeded().assertIsNotEnabled()
    }

    @Test
    fun pickingAHolidayWarnsThatLostAndFoundIsClosed() {
        val viewModel = deliveryViewModel()
        rule.setScreen { DeliveryScreen(claimId = "c-1024", viewModel = viewModel, onNavigateBack = {}) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Listo para entrega") }
        viewModel.handleEvent(DeliveryEvent.OnDatePicked(LocalDate(2026, 12, 25)))
        rule.waitUntil(5_000) { rule.onAllNodesWithTag("holiday_warning").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("holiday_warning").scrollIfNeeded().assertIsDisplayed()
        rule.onNodeWithText("El 25 de diciembre de 2026 es feriado (Navidad)", substring = true).assertIsDisplayed()
    }
}
