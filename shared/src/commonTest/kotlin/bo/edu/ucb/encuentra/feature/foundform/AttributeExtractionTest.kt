package bo.edu.ucb.encuentra.feature.foundform

import bo.edu.ucb.encuentra.core.FixedAppConfig
import bo.edu.ucb.encuentra.core.domain.model.AppConfig
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import bo.edu.ucb.encuentra.core.domain.repository.CapturedPhotosStore
import bo.edu.ucb.encuentra.core.domain.usecase.GetAppConfigUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.DominantColor
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageAnalyzer
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.ImageLabel
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.LabelMapper
import bo.edu.ucb.encuentra.feature.foundform.domain.ai.SuggestAttributesUseCase
import bo.edu.ucb.encuentra.feature.foundform.domain.usecase.RegisterFoundItemUseCase
import bo.edu.ucb.encuentra.feature.foundform.domain.usecase.ValidateFoundItemUseCase
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormEvent
import bo.edu.ucb.encuentra.feature.foundform.presentation.viewmodel.FoundFormViewModel
import bo.edu.ucb.encuentra.feature.reportwizard.FakeMatchingTrigger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import bo.edu.ucb.encuentra.feature.foundcapture.data.InMemoryCapturedPhotosStore

/** Analizador de prueba: devuelve las etiquetas y el color (un píxel repetido) que se le den. */
private class FakeAnalyzer(private val labels: List<ImageLabel>, private val argb: Int? = 0xFF2563EB.toInt()) : ImageAnalyzer {
    override suspend fun labels(photoUri: String) = labels
    override suspend fun pixels(photoUri: String, size: Int): IntArray? = argb?.let { c -> IntArray(size * size) { c } }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AttributeExtractionTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    // ---- Mapeo de etiquetas ----

    @Test
    fun mlKitLabelsAreMappedToOurCategories() {
        assertEquals(Subcategory.CELULAR to 0.91f, LabelMapper.map(listOf(ImageLabel("Mobile phone", 0.91f))))
        assertEquals(Subcategory.LENTES, LabelMapper.map(listOf(ImageLabel("Sunglasses", 0.8f)))?.first)
        assertEquals(Subcategory.MOCHILA, LabelMapper.map(listOf(ImageLabel("Backpack", 0.75f)))?.first)
        assertEquals(Subcategory.CUADERNO, LabelMapper.map(listOf(ImageLabel("spiral notebook", 0.8f)))?.first)
        assertEquals(Subcategory.CUADERNO, LabelMapper.map(listOf(ImageLabel("folder", 0.85f)))?.first)
    }

    @Test
    fun theMostConfidentKnownLabelWinsAndWeakOnesAreIgnored() {
        val labels = listOf(ImageLabel("Table", 0.95f), ImageLabel("Calculator", 0.7f), ImageLabel("Laptop", 0.65f))
        assertEquals(Subcategory.CALCULADORA, LabelMapper.map(labels)?.first)
        assertNull(LabelMapper.map(listOf(ImageLabel("Laptop", 0.4f))))
        assertNull(LabelMapper.map(listOf(ImageLabel("Sky", 0.99f))))
    }

    // ---- Color dominante ----

    @Test
    fun theDominantColorIsTheMostVotedPaletteColor() {
        val pixels = IntArray(60) { 0xFFDC2626.toInt() } + IntArray(40) { 0xFF000000.toInt() }
        assertEquals("Rojo", DominantColor.of(pixels))
        assertEquals("Azul", DominantColor.of(IntArray(10) { 0xFF1E40AF.toInt() })) // azul más oscuro
        assertEquals("Blanco", DominantColor.of(IntArray(10) { 0xFFF5F5F5.toInt() }))
    }

    @Test
    fun transparentPixelsDoNotVote() {
        val pixels = IntArray(80) { 0x00FFFFFF } + IntArray(20) { 0xFF16A34A.toInt() }
        assertEquals("Verde", DominantColor.of(pixels))
        assertNull(DominantColor.of(IntArray(5) { 0x00000000 }))
    }

    // ---- La IA sugiere, el humano confirma ----

    @Test
    fun withTheFlagOffNothingIsSuggested() = runTest {
        val off = SuggestAttributesUseCase(FakeAnalyzer(listOf(ImageLabel("Laptop", 0.9f))), FixedAppConfig(AppConfig(aiSuggestionsEnabled = false)))
        assertNull(off(listOf("file:///a.jpg")))
        val on = SuggestAttributesUseCase(FakeAnalyzer(listOf(ImageLabel("Laptop", 0.9f))), FixedAppConfig(AppConfig(aiSuggestionsEnabled = true)))
        assertEquals(Category.ELECTRONICA, on(listOf("file:///a.jpg"))?.category)
        assertNull(on(emptyList()))
    }

    @Test
    fun theFormIsPrefilledAndRegistersConfidenceAndCorrection() = runTest(dispatcher) {
        val repository = FakeFoundItemRepository()
        val validate = ValidateFoundItemUseCase(FixedClock, BoliviaTime)
        val register = RegisterFoundItemUseCase(
            validate, repository, FakeMatchingTrigger(), GetCurrentUserUseCase(FakeSession(demoUser(Role.STAFF))), FixedClock,
            GetAppConfigUseCase(FixedAppConfig())
        )
        val photos = InMemoryCapturedPhotosStore().apply { add("file:///data/found_photos/1.jpg") }
        val suggest = SuggestAttributesUseCase(FakeAnalyzer(listOf(ImageLabel("Calculator", 0.87f))), FixedAppConfig())
        val vm = FoundFormViewModel(validate, register, FixedClock, BoliviaTime, photos, suggest)
        advanceUntilIdle()

        val draft = vm.state.value.draft
        assertTrue(draft.suggestedByAi)
        assertEquals(Subcategory.CALCULADORA, draft.subcategory)
        assertEquals("Azul", draft.color)
        assertFalse(draft.aiCorrected)

        // El staff corrige el color: queda marcado como corregido.
        vm.handleEvent(FoundFormEvent.OnColorSelected("Negro"))
        assertTrue(vm.state.value.draft.aiCorrected)
    }
}
