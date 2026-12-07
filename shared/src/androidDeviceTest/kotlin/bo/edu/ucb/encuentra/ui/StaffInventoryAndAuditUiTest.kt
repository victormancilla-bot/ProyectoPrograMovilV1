package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import bo.edu.ucb.encuentra.core.data.local.seed.SeedData
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.feature.inventory.domain.model.CustodyEntry
import bo.edu.ucb.encuentra.core.domain.model.CustodyEvent
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.repository.AuditRecorder
import bo.edu.ucb.encuentra.core.domain.repository.FoundItemLifecycleRepository
import bo.edu.ucb.encuentra.core.domain.repository.TransactionRunner
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.item.MoveCustodyUseCase
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditEntry
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditTargetKind
import bo.edu.ucb.encuentra.feature.audit.domain.repository.AuditTrailRepository
import bo.edu.ucb.encuentra.feature.audit.domain.usecase.ObserveAuditTrailUseCase
import bo.edu.ucb.encuentra.feature.audit.presentation.screen.AuditScreen
import bo.edu.ucb.encuentra.feature.audit.presentation.viewmodel.AuditViewModel
import bo.edu.ucb.encuentra.feature.claims.staff
import bo.edu.ucb.encuentra.feature.inventory.domain.repository.InventoryRepository
import bo.edu.ucb.encuentra.feature.inventory.domain.usecase.ObserveInventoryItemUseCase
import bo.edu.ucb.encuentra.feature.inventory.domain.usecase.ObserveInventoryUseCase
import bo.edu.ucb.encuentra.feature.inventory.presentation.screen.InventoryScreen
import bo.edu.ucb.encuentra.feature.inventory.presentation.viewmodel.InventoryViewModel
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private class FakeInventoryRepo : InventoryRepository {
    override fun observeAll() = flowOf(SeedData.foundItems)
    override fun observeItem(id: ItemId) = flowOf(SeedData.foundItems.firstOrNull { it.id == id })
    override fun observeHistory(id: ItemId) = flowOf(emptyList<CustodyEntry>())
    override suspend fun userName(userId: String) = SeedData.users.firstOrNull { it.id == userId }?.fullName
}

private class FakeLifecycleRepo : FoundItemLifecycleRepository {
    override suspend fun getById(id: ItemId) = SeedData.foundItems.firstOrNull { it.id == id }
    override suspend fun updateStatus(id: ItemId, status: ItemStatus) = Unit
    override suspend fun moveCustody(event: CustodyEvent) = Unit
    override fun observeCustodyHistory(id: ItemId) = flowOf(emptyList<CustodyEvent>())
}

private class FakeAudit : AuditRecorder {
    override suspend fun record(action: AuditAction, actorId: String, targetId: String, detail: String) = Unit
}

private object DirectRun : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}

private class FakeAuditRepo : AuditTrailRepository {
    override fun observeEntries() = flowOf(
        listOf(
            AuditEntry(1L, AuditAction.ITEM_REGISTERED, UiClock.now(), "u-ana-staff", "Ana Gomez", "fi-termo", AuditTargetKind.OBJETO, "Termo Azul", "fi-termo", "Registrado")
        )
    )
}

class StaffInventoryAndAuditUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun inventoryShowsFoundItemsAndAllowsRegistration() {
        var registerClicked = 0
        val staffUser = GetCurrentUserUseCase(TestSession(staff))
        val repo = FakeInventoryRepo()
        val moveCustody = MoveCustodyUseCase(FakeLifecycleRepo(), FakeAudit(), DirectRun, staffUser, UiClock)
        val viewModel = InventoryViewModel(
            ObserveInventoryUseCase(repo, UiClock),
            ObserveInventoryItemUseCase(repo, UiClock),
            moveCustody,
            staffUser
        )

        rule.setScreen {
            InventoryScreen(
                viewModel = viewModel,
                onRegisterFound = { registerClicked++ }
            )
        }

        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Llavero con 3 llaves") }

        rule.onNodeWithText("Llavero con 3 llaves").assertIsDisplayed()
        rule.onNodeWithText("Calculadora Científica Casio").assertIsDisplayed()
        
        rule.onNodeWithText("Registrar objeto").performClick()
        assertEquals(1, registerClicked)
    }

    @Test
    fun auditScreenShowsAuditLogEntries() {
        var backClicked = 0
        val staffUser = GetCurrentUserUseCase(TestSession(staff))
        val viewModel = AuditViewModel(ObserveAuditTrailUseCase(FakeAuditRepo(), staffUser), staffUser, UiClock, UiTimeZone)

        rule.setScreen {
            AuditScreen(
                viewModel = viewModel,
                onNavigateBack = { backClicked++ }
            )
        }

        rule.waitUntil(5_000) { rule.onAllNodesWithTagOrText("Termo Azul") }

        rule.onNodeWithText("Termo Azul").assertIsDisplayed()
        rule.onNodeWithText("Registrado").assertIsDisplayed()
        rule.onNodeWithText("Ana Gomez").assertIsDisplayed()
    }
}
