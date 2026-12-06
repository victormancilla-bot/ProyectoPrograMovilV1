package bo.edu.ucb.encuentra.i18n

import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.Campus
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.CustodyPlace
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.model.MatchStatus
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import bo.edu.ucb.encuentra.core.domain.model.RetentionState
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import bo.edu.ucb.encuentra.core.domain.model.ThemeMode
import bo.edu.ucb.encuentra.core.presentation.hasTranslation
import bo.edu.ucb.encuentra.core.presentation.loadTranslationsForTest
import bo.edu.ucb.encuentra.core.presentation.tr
import bo.edu.ucb.encuentra.resources.Res
import bo.edu.ucb.encuentra.resources.hola
import bo.edu.ucb.encuentra.resources.inicio
import bo.edu.ucb.encuentra.resources.reportes_activos
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditPeriod
import bo.edu.ucb.encuentra.feature.audit.domain.model.AuditTargetKind
import bo.edu.ucb.encuentra.feature.claims.domain.model.AnswerVerdict
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.ExportKind
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.MetricsPeriod
import bo.edu.ucb.encuentra.feature.foundform.domain.usecase.FoundFieldError
import bo.edu.ucb.encuentra.feature.inventory.domain.model.InventoryFilter
import bo.edu.ucb.encuentra.feature.inventory.domain.model.RetentionAction
import bo.edu.ucb.encuentra.feature.myreports.domain.model.CloseReason
import bo.edu.ucb.encuentra.feature.myreports.domain.model.ReportFilter
import bo.edu.ucb.encuentra.feature.profile.domain.usecase.label
import bo.edu.ucb.encuentra.feature.reportwizard.domain.model.TimeSlot
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.ReportFieldError
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * F09 · Ninguna pantalla tiene texto escrito a mano (todo sale de composeResources, sincronizado con Localise.biz) y
 * cada etiqueta o mensaje que nace en el dominio tiene traducción en el catálogo de `tr()`.
 */
class HardcodedTextTest {

    private val code = File("src/commonMain/kotlin/bo/edu/ucb/encuentra")
    private val literal = Regex(""""((?:[^"\\$]|\\.|\$\{(?:[^{}]|\{[^}]*\})*\}|\$\w+)*)"""")
    private val interpolation = Regex("""\$\{(?:[^{}]|\{[^}]*\})*\}|\$\w+""")

    /** Pantallas de prueba/demo y nombres de colores (son datos: se guardan y los compara el matching). */
    private val allowedFiles = listOf("designsystem/", "DevMenu", "Tr.kt", "ItemVisuals", "VerifyScreen", "FeatureStub", "RoleTabs")
    private val ignoredLines = Regex("""^\s*(//|\*|/\*|import |package )|AppLogger|testTag|Regex\(|const val|messages\.|Exception\(|i18n: tr""")

    private fun looksLikeUserText(text: String): Boolean {
        val bare = text.replace(interpolation, "").trim()
        if (!Regex("[a-záéíóúñ]{3,}", RegexOption.IGNORE_CASE).containsMatchIn(bare)) return false
        return Regex("[áéíóúñ¿¡]").containsMatchIn(bare) ||
            Regex("[A-Za-z]{2,} [A-Za-z]{2,}").containsMatchIn(bare) ||
            Regex("[A-ZÁÉÍÓÚ][a-záéíóúñ]{2,}").matches(bare)
    }

    @Test
    fun screensHaveNoHardcodedText() {
        val offenders = code.walkTopDown()
            .filter { it.extension == "kt" }
            .map { it.relativeTo(code).invariantSeparatorsPath to it }
            .filter { (path, _) -> Regex("/presentation/screen/|^core/presentation/|^navigation/").containsMatchIn(path) }
            .filter { (path, _) -> allowedFiles.none { path.contains(it) } }
            .flatMap { (path, file) ->
                file.readLines().withIndex()
                    .filterNot { ignoredLines.containsMatchIn(it.value) }
                    .flatMap { (i, line) ->
                        literal.findAll(line).map { it.groupValues[1] }.filter(::looksLikeUserText).map { "$path:${i + 1}: $it" }
                    }
            }
            .filterNot { it.contains("RemotePhotoFetcher") }
            .toList()
        assertEquals(emptyList(), offenders)
    }

    @Test
    fun everyDomainLabelHasATranslation() {
        val labels = ItemStatus.entries.map { it.label } + ReportStatus.entries.map { it.label } +
            ClaimStatus.entries.map { it.label } + MatchStatus.entries.map { it.label } +
            CustodyPlace.entries.map { it.label } + AuditAction.entries.map { it.label } +
            NotificationType.entries.map { it.label } + Category.entries.map { it.label } +
            Subcategory.entries.map { it.label } + CampusZone.entries.map { it.label } + Campus.entries.map { it.label } +
            ThemeMode.entries.map { it.label } + RetentionState.entries.map { it.label } + Role.entries.map { it.label } +
            AuditTargetKind.entries.map { it.label } + AuditPeriod.entries.map { it.label } +
            AnswerVerdict.entries.map { it.label } + ExportKind.entries.map { it.label } +
            MetricsPeriod.entries.map { it.label } + InventoryFilter.entries.map { it.label } +
            RetentionAction.entries.flatMap { listOf(it.label, it.pastLabel) } + ReportFilter.entries.map { it.label } +
            CloseReason.entries.map { it.label } + TimeSlot.entries.map { it.label } +
            ReportFieldError.entries.map { it.message } + FoundFieldError.entries.map { it.message }
        assertEquals(emptyList(), labels.filterNot(::hasTranslation))
    }

    @Test
    fun messagesWithDataAreRecognized() {
        listOf("¡Hola, Mateo!", "3 reportes activos", "Se avisó a 2 del staff: 1 objeto vencido y 2 por vencer.", "Ana Gómez ahora es Staff.")
            .forEach { assertEquals(true, hasTranslation(it), it) }
    }

    @Test
    fun trUsesTheLoadedLanguage() {
        loadTranslationsForTest(
            mapOf(Res.string.inicio to "Home", Res.string.hola to "Hi, %1\$s!", Res.string.reportes_activos to "%1\$s active reports")
        )
        assertEquals("Home", "Inicio".tr())
        assertEquals("Hi, Mateo!", "¡Hola, Mateo!".tr())
        assertEquals("3 active reports", "3 reportes activos".tr())
        assertEquals("Calculadora Casio", "Calculadora Casio".tr()) // dato del usuario: queda igual
        loadTranslationsForTest(emptyMap())
    }
}
