package bo.edu.ucb.encuentra.core.data.remote.dto

import bo.edu.ucb.encuentra.core.data.local.entity.AppNotificationEntity
import bo.edu.ucb.encuentra.core.data.local.entity.AuditLogEntity
import bo.edu.ucb.encuentra.core.data.local.entity.ClaimEntity
import bo.edu.ucb.encuentra.core.data.local.entity.MatchEntity
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.MatchStatus
import bo.edu.ucb.encuentra.core.domain.model.NotificationType

import kotlinx.serialization.Serializable

// L06b · Documentos de Firestore de reclamos, coincidencias, auditoría y respuestas esperadas.
// Mismas convenciones que SyncDtos.kt (L06): id del documento = id de Room, fechas en epoch millis, enums por nombre.

/** `claims/{id}`: lo ven el reclamante y el staff (S04). */
@Serializable
data class ClaimDto(
    val number: Int = 0,
    val foundItemId: String = "",
    val matchId: String? = null,
    val claimantId: String = "",
    val status: String = "",
    val controlAnswers: List<String> = emptyList(),
    val createdAt: Long = 0,
    val reviewedBy: String? = null,
    val reviewedAt: Long? = null,
    val scheduledDeliveryAt: Long? = null,
    val deliveredBy: String? = null,
    val deliveredAt: Long? = null,
    val failedAttempts: Int = 0
)

/**
 * `matches/{id}`. Lleva el [ownerId] del reporte (no está en Room) para que las reglas y el listener del estudiante
 * filtren sus coincidencias sin leer el reporte.
 */
@Serializable
data class MatchDto(
    val ownerId: String = "",
    val lostReportId: String = "",
    val foundItemId: String = "",
    val score: Int = 0,
    val status: String = "",
    val createdAt: Long = 0
)

/** `audit_logs/{clave}`: append-only (S05). La clave sale del contenido ([auditKey]), igual en todos los teléfonos. */
@Serializable
data class AuditLogDto(
    val action: String = "",
    val actorId: String = "",
    val targetId: String = "",
    val detail: String = "",
    val at: Long = 0,
    val actorRole: String? = null,
    val campus: String? = null,
    val previousState: String? = null,
    val newState: String? = null
)

/** `found_item_secrets/{itemId}`: respuestas esperadas de las preguntas de control. Solo el staff (V01/V03). */
@Serializable
data class FoundItemSecretDto(val expectedAnswers: List<String> = emptyList())

fun ClaimEntity.toDto() = ClaimDto(
    number = number,
    foundItemId = foundItemId,
    matchId = matchId,
    claimantId = claimantId,
    status = status.name,
    controlAnswers = controlAnswers,
    createdAt = createdAt,
    reviewedBy = reviewedBy,
    reviewedAt = reviewedAt,
    scheduledDeliveryAt = scheduledDeliveryAt,
    deliveredBy = deliveredBy,
    deliveredAt = deliveredAt,
    failedAttempts = failedAttempts
)

fun ClaimDto.toEntity(id: String): ClaimEntity? = parsingEnum {
    ClaimEntity(
        id = id,
        number = number,
        foundItemId = foundItemId.ifBlank { return null },
        matchId = matchId,
        claimantId = claimantId.ifBlank { return null },
        status = ClaimStatus.valueOf(status),
        controlAnswers = controlAnswers,
        createdAt = createdAt,
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        scheduledDeliveryAt = scheduledDeliveryAt,
        deliveredBy = deliveredBy,
        deliveredAt = deliveredAt,
        failedAttempts = failedAttempts
    )
}

fun MatchEntity.toDto(ownerId: String) = MatchDto(
    ownerId = ownerId,
    lostReportId = lostReportId,
    foundItemId = foundItemId,
    score = score,
    status = status.name,
    createdAt = createdAt
)

fun MatchDto.toEntity(id: String): MatchEntity? = parsingEnum {
    MatchEntity(
        id = id,
        lostReportId = lostReportId.ifBlank { return null },
        foundItemId = foundItemId.ifBlank { return null },
        score = score,
        status = MatchStatus.valueOf(status),
        createdAt = createdAt
    )
}

fun AuditLogEntity.toDto() = AuditLogDto(
    action = action.name,
    actorId = actorId,
    targetId = targetId,
    detail = detail,
    at = at,
    actorRole = actorRole,
    campus = campus,
    previousState = previousState,
    newState = newState
)

/** El id local (autoincremental) no viaja: cada teléfono numera sus filas. */
fun AuditLogDto.toEntity(): AuditLogEntity? = parsingEnum {
    AuditLogEntity(
        action = AuditAction.valueOf(action),
        actorId = actorId.ifBlank { return null },
        targetId = targetId,
        detail = detail,
        at = at,
        actorRole = actorRole,
        campus = campus,
        previousState = previousState,
        newState = newState
    )
}

/**
 * Id del documento de una acción de auditoría: hora + actor + resumen del resto. Como sale del contenido, la misma
 * acción vista en dos teléfonos tiene la misma clave y no se duplica (ni en Firestore ni al bajarla a Room).
 */
fun AuditLogDto.auditKey(): String {
    val digest = "$action|$targetId|$detail".hashCode().toUInt().toString(HEX)
    return "$at-$actorId-$digest"
}

fun AuditLogEntity.auditKey(): String = toDto().auditKey()

private const val HEX = 16

private inline fun <T> parsingEnum(block: () -> T): T? =
    try {
        block()
    } catch (_: IllegalArgumentException) {
        null
    }

/** N03 · `notifications/{id}`: avisos entre teléfonos (Plan B sin servidor de push). Solo los lee el destinatario. */
@Serializable
data class NotificationDto(
    val userId: String = "",
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val deepLink: String? = null,
    val read: Boolean = false,
    val createdAt: Long = 0
)

fun AppNotificationEntity.toDto() = NotificationDto(
    userId = userId,
    type = type.name,
    title = title,
    body = body,
    deepLink = deepLink,
    read = read,
    createdAt = createdAt
)

/**
 * null si es inválido, o si ya está leída y el teléfono no la tiene: "Limpiar" (N04) borra las leídas solo en Room y
 * no deben volver.
 */
fun NotificationDto.toEntity(id: String, local: AppNotificationEntity?): AppNotificationEntity? {
    if (read && local == null) return null
    return parsingNotification {
        AppNotificationEntity(
            id = id,
            userId = userId.ifBlank { return null },
            type = NotificationType.valueOf(type),
            title = title,
            body = body,
            deepLink = deepLink,
            read = read || local?.read == true,
            createdAt = createdAt
        )
    }
}

private inline fun <T> parsingNotification(block: () -> T): T? =
    try {
        block()
    } catch (_: IllegalArgumentException) {
        null
    }
