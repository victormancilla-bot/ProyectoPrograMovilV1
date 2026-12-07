package bo.edu.ucb.encuentra.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewModelScope
import androidx.test.espresso.Espresso.closeSoftKeyboard
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditEntry
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditTargetKind
import bo.edu.ucb.encuentra.feature.audit.domain.repository.AuditTrailRepository
import bo.edu.ucb.encuentra.feature.audit.domain.usecase.ObserveAuditTrailUseCase
import bo.edu.ucb.encuentra.feature.audit.presentation.screen.AuditScreen
import bo.edu.ucb.encuentra.feature.audit.presentation.viewmodel.AuditViewModel
import bo.edu.ucb.encuentra.feature.claims.staff
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Instant

/** S05: contrato visual del visor de auditoría; sin repetir las reglas del dominio. */
class AuditScreenUiTest {
    @get:Rule
    val rule = createComposeRule()

    private var model: AuditViewModel? = null

    private val registered = AuditEntry(
        id = 1L,
        action = AuditAction.ITEM_REGISTERED,
        at = Instant.parse("2026-12-05T15:00:00Z"),
        actorId = "u-ui-ana",
        actorName = "Ana Staff",
        targetId = "fi-ui-termo",
        targetKind = AuditTargetKind.OBJETO,
        targetLabel = "Termo azul (#TERMO)",
        itemKey = "fi-ui-termo #TERMO",
        detail = "Registrado en recepción"
    )
    private val moved = registered.copy(
        id = 2L,
        action = AuditAction.CUSTODY_CHANGED,
        at = Instant.parse("2026-12-06T13:30:00Z"),
        detail = "Recepción → Locker 3"
    )
    private val approved = AuditEntry(
        id = 3L,
        action = AuditAction.CLAIM_APPROVED,
        at = Instant.parse("2026-12-06T13:45:00Z"),
        actorId = "u-ui-carlos",
        actorName = "Carlos Staff",
        targetId = "c-ui-1024",
        targetKind = AuditTargetKind.RECLAMO,
        targetLabel = "Reclamo #1024 · Billetera",
        itemKey = "fi-ui-billetera #BILLETERA",
        detail = "Identidad verificada"
    )
    private val entries = listOf(registered, moved, approved)

    @After
    fun tearDown() {
        model?.viewModelScope?.cancel()
    }

    private fun showScreen(source: Flow<List<AuditEntry>>, onBack: () -> Unit = {}) {
        val repository = object : AuditTrailRepository {
            override fun observeEntries() = source
        }
        val vm = AuditViewModel(
            ObserveAuditTrailUseCase(repository, GetCurrentUserUseCase(TestSession(staff))),
            UiClock,
            UiTimeZone
        )
        model = vm
        rule.setScreen { AuditScreen(viewModel = vm, onNavigateBack = onBack) }
    }

    private fun awaitList() {
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // LazyColumn: los registros fuera de la ventana no siempre están compuestos.
    private fun listNode(matcher: SemanticsMatcher) = rule.onNode(hasScrollToIndexAction()).let {
        it.performScrollToNode(matcher)
        rule.onNode(matcher)
    }

    private fun shown(text: String) = listNode(hasText(text)).assertIsDisplayed()
    private fun chip(text: String) = listNode(hasText(text) and hasClickAction()).performClick()

    @Test
    fun historyShowsActionTargetActorTimeAndDetails() {
        showScreen(flowOf(listOf(moved)))
        awaitList()
        rule.onNodeWithText("Auditoría").assertIsDisplayed()
        rule.onNodeWithText("Registro inalterable · 1 eventos").assertIsDisplayed()
        shown("6 DIC 2026")
        shown("Custodia cambiada")
        shown("Objeto: Termo azul (#TERMO)")
        shown("Por Ana Staff")
        shown("09:30") // 13:30 UTC en la zona horaria de Bolivia.
        shown("Recepción → Locker 3")
    }

    @Test
    fun emptyHistoryShowsItsOwnMessageWithoutClearFiltersAction() {
        showScreen(flowOf(emptyList()))
        awaitList()
        shown("Sin eventos")
        shown("Todavía no hay acciones registradas.")
        rule.onNodeWithText("Quitar filtros").assertDoesNotExist()
    }

    @Test
    fun searchWithoutResultsShowsExplanationAndClearingRestoresHistory() {
        showScreen(flowOf(entries))
        awaitList()
        listNode(hasSetTextAction()).performTextReplacement("codigo-inexistente-ui")
        closeSoftKeyboard()
        shown("0 eventos")
        shown("Sin eventos")
        shown("No hay eventos con esos filtros.")
        // El encabezado y el estado vacío ofrecen la misma acción. Volver al campo
        // garantiza que esté compuesto el botón del encabezado antes de pulsarlo.
        listNode(hasSetTextAction()).assertIsDisplayed()
        rule.onAllNodes(hasText("Quitar filtros") and hasClickAction()).onFirst().performClick()
        shown("3 eventos")
        shown("Reclamo aprobado")
        rule.onNodeWithText("Sin eventos").assertDoesNotExist()
    }

    @Test
    fun personAndDateChipsUpdateTheVisibleCountAndHistory() {
        showScreen(flowOf(entries))
        awaitList()
        chip("Ana Staff")
        shown("2 eventos")
        chip("Hoy")
        shown("1 evento")
        shown("Custodia cambiada")
        // El contador y la tarjeta validan el resultado sin depender de que una fila
        // ausente esté o no compuesta por la LazyColumn.
        chip("Todas")
        shown("2 eventos")
        shown("Reclamo aprobado")
    }

    @Test
    fun newAuditEventsRefreshTheScreenWithoutReopeningIt() {
        val source = MutableStateFlow(listOf(registered))
        showScreen(source)
        awaitList()
        shown("Objeto registrado")
        rule.runOnIdle { source.value = listOf(registered, moved) }
        rule.waitUntil(5_000) {
            rule.onAllNodes(hasText("Registro inalterable · 2 eventos")).fetchSemanticsNodes().isNotEmpty()
        }
        shown("2 eventos")
        shown("Custodia cambiada")
        shown("Recepción → Locker 3")
    }

    @Test
    fun loadingThenRepositoryErrorShowsFeedbackAndBackStillWorks() {
        val gate = CompletableDeferred<Unit>()
        val backs = AtomicInteger()
        val source = flow<List<AuditEntry>> {
            gate.await()
            error("Fallo de auditoría de prueba")
        }
        showScreen(source) { backs.incrementAndGet() }
        try {
            rule.onNodeWithText("Cargando auditoría...").assertIsDisplayed()
            rule.runOnIdle { gate.complete(Unit) }
            rule.waitUntil(5_000) {
                rule.onAllNodes(hasText("Fallo de auditoría de prueba")).fetchSemanticsNodes().isNotEmpty()
            }
            rule.onNodeWithText("Fallo de auditoría de prueba").assertIsDisplayed()
            rule.onNodeWithText("Cargando auditoría...").assertDoesNotExist()
            rule.onNode(hasSetTextAction()).assertDoesNotExist()
            rule.onNodeWithContentDescription("Volver").performClick()
            rule.waitUntil(5_000) { backs.get() == 1 }
            rule.runOnIdle { assertEquals(1, backs.get()) }
        } finally {
            gate.complete(Unit)
        }
    }
}
