package bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase

import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.LostReport
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.repository.AuditRecorder
import bo.edu.ucb.encuentra.core.domain.repository.MatchingTrigger
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.reportwizard.domain.model.ReportDraft
import bo.edu.ucb.encuentra.feature.reportwizard.domain.repository.LostReportRepository
import kotlin.time.Clock

/**
 * Envío del wizard (L04): revisa los 3 pasos, guarda el reporte como BUSCANDO y dispara el matching (M01).
 * Si el matching falla, el reporte igual queda guardado (se puede volver a comparar después).
 */
class SubmitLostReportUseCase(
    private val validate: ValidateReportStepUseCase,
    private val repository: LostReportRepository,
    private val matching: MatchingTrigger,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val audit: AuditRecorder,
    private val clock: Clock
) {
    suspend operator fun invoke(draft: ReportDraft): Result<LostReport> = runCatching {
        val user = getCurrentUser() ?: throw IllegalStateException(NO_SESSION)
        if (user.role == Role.ADMIN) throw IllegalStateException(ADMIN_CANNOT_REPORT)
        val errors = validate.upTo(ValidateReportStepUseCase.STEP_WHERE_WHEN, draft)
        if (errors.isNotEmpty()) throw IllegalArgumentException(errors.first().message)
        val (lostFrom, lostTo) = requireNotNull(validate.lostRange(draft))

        val report = LostReport(
            id = ItemId.generate(),
            ownerId = user.id,
            title = draft.title.trim(),
            category = requireNotNull(draft.category),
            subcategory = requireNotNull(draft.subcategory),
            color = draft.color,
            brand = draft.brand.trim().ifEmpty { null },
            description = draft.features.trim(),
            campus = user.campus,
            zone = requireNotNull(draft.zone),
            locationDetail = draft.locationDetail.trim().ifEmpty { null },
            location = draft.location,

            lostFrom = lostFrom,
            lostTo = lostTo,
            photoUrl = draft.photoUri,
            contactPhone = draft.contactPhone.filterNot { it == ' ' || it == '-' }.ifEmpty { null },
            status = ReportStatus.BUSCANDO,
            createdAt = clock.now()
        )
        repository.save(report)
        audit.record(
            action = AuditAction.REPORT_CREATED,
            actorId = user.id,
            targetId = report.id.value,
            detail = "Reporte: ${report.title}",
            actorRole = user.role.name,
            campus = report.campus.name,
            previousState = null,
            newState = report.status.name
        )
        runCatching { matching.onReportCreated(report) }
        report
    }

    companion object {
        const val NO_SESSION = "Tu sesión expiró, vuelve a ingresar"
        const val ADMIN_CANNOT_REPORT = "Un administrador no registra reportes."
    }
}
