package bo.edu.ucb.encuentra.core.data.remote.dto

import bo.edu.ucb.encuentra.core.data.local.entity.FoundItemEntity
import bo.edu.ucb.encuentra.core.data.local.entity.LostReportEntity
import bo.edu.ucb.encuentra.core.data.photos.PhotoRef

import bo.edu.ucb.encuentra.core.domain.model.Campus
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.CustodyPlace
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import kotlinx.serialization.Serializable

// L06 · Documentos de Firestore (DTO) ↔ tablas de Room (Entity).
// - El id del documento es el mismo id de Room (no va dentro del documento).
// - Fechas en epoch millis y enums por nombre, igual que en Room: así un documento escrito por otra versión de la
//   app con un valor que esta no conoce se ignora (toEntity devuelve null) en vez de cerrar la app.

/** `lost_reports/{id}`. */
@Serializable
data class LostReportDto(
    val ownerId: String = "",
    val title: String = "",
    val category: String = "",
    val subcategory: String = "",
    val color: String? = null,
    val brand: String? = null,
    val description: String = "",
    val campus: String = "",
    val zone: String = "",
    val locationDetail: String? = null,
    val lostFrom: Long = 0,
    val lostTo: Long = 0,
    val photoUrl: String? = null,
    val contactPhone: String? = null,
    val status: String = "",
    val createdAt: Long = 0,
    // H04: punto en el mapa (opcional).
    val latitude: Double? = null,
    val longitude: Double? = null
)

/**
 * `found_items/{id}`. Sin `expectedAnswers`: las respuestas esperadas de las preguntas de control son privadas del
 * staff y el estudiante puede leer este documento (catálogo y matching). Se quedan solo en el teléfono que las
 * registró (L06b decide dónde se verifican).
 */
@Serializable
data class FoundItemDto(
    val title: String = "",
    val category: String = "",
    val subcategory: String = "",
    val color: String? = null,
    val brand: String? = null,
    val description: String = "",
    val campus: String = "",
    val foundZone: String = "",
    val foundDetail: String? = null,
    val foundAt: Long = 0,
    val custodyPlace: String = "",
    val custodyDetail: String = "",
    val status: String = "",
    val photoUrls: List<String> = emptyList(),
    val controlQuestions: List<String> = emptyList(),
    val registeredBy: String = "",
    val retentionUntil: Long = 0,
    val createdAt: Long = 0,
    // H02: sugerencia de la IA (solo staff).
    val aiSuggested: Boolean = false,
    val aiConfidence: Float? = null,
    val aiCorrected: Boolean = false,
    // H04: punto del hallazgo (solo staff; no va a found_items_public).
    val latitude: Double? = null,
    val longitude: Double? = null
)

fun LostReportEntity.toDto() = LostReportDto(
    ownerId = ownerId,
    title = title,
    category = category.name,
    subcategory = subcategory.name,
    color = color,
    brand = brand,
    description = description,
    campus = campus.name,
    zone = zone.name,
    locationDetail = locationDetail,
    lostFrom = lostFrom,
    lostTo = lostTo,
    photoUrl = photoUrl,
    contactPhone = contactPhone,
    status = status.name,
    createdAt = createdAt,
    latitude = latitude,
    longitude = longitude
)

/** null si el documento está incompleto o trae un valor que esta versión no conoce. */
fun LostReportDto.toEntity(id: String): LostReportEntity? = parsing {
    LostReportEntity(
        id = id,
        ownerId = ownerId.ifBlank { return null },
        title = title,
        category = Category.valueOf(category),
        subcategory = Subcategory.valueOf(subcategory),
        color = color,
        brand = brand,
        description = description,
        campus = Campus.valueOf(campus),
        zone = CampusZone.valueOf(zone),
        locationDetail = locationDetail,
        lostFrom = lostFrom,
        lostTo = lostTo,
        photoUrl = photoUrl,
        contactPhone = contactPhone,
        status = ReportStatus.valueOf(status),
        createdAt = createdAt,
        latitude = latitude,
        longitude = longitude
    )
}

fun FoundItemEntity.toDto() = FoundItemDto(
    title = title,
    category = category.name,
    subcategory = subcategory.name,
    color = color,
    brand = brand,
    description = description,
    campus = campus.name,
    foundZone = foundZone.name,
    foundDetail = foundDetail,
    foundAt = foundAt,
    custodyPlace = custodyPlace.name,
    custodyDetail = custodyDetail,
    status = status.name,
    photoUrls = photoUrls,
    controlQuestions = controlQuestions,
    registeredBy = registeredBy,
    retentionUntil = retentionUntil,
    createdAt = createdAt,
    aiSuggested = aiSuggested,
    aiConfidence = aiConfidence,
    aiCorrected = aiCorrected,
    latitude = latitude,
    longitude = longitude
)

/**
 * null si el documento está incompleto o trae un valor desconocido. [local] es la fila actual en Room: de ella se
 * conservan las respuestas esperadas, que no viajan a Firestore.
 */
fun FoundItemDto.toEntity(id: String, local: FoundItemEntity? = null): FoundItemEntity? = parsing {
    FoundItemEntity(
        id = id,
        title = title,
        category = Category.valueOf(category),
        subcategory = Subcategory.valueOf(subcategory),
        color = color,
        brand = brand,
        description = description,
        campus = Campus.valueOf(campus),
        foundZone = CampusZone.valueOf(foundZone),
        foundDetail = foundDetail,
        foundAt = foundAt,
        custodyPlace = CustodyPlace.valueOf(custodyPlace),
        custodyDetail = custodyDetail,
        status = ItemStatus.valueOf(status),
        photoUrls = photoUrls,
        controlQuestions = controlQuestions,
        registeredBy = registeredBy.ifBlank { return null },
        retentionUntil = retentionUntil,
        createdAt = createdAt,
        expectedAnswers = local?.expectedAnswers.orEmpty(),
        aiSuggested = aiSuggested,
        aiConfidence = aiConfidence,
        aiCorrected = aiCorrected,
        latitude = latitude,
        longitude = longitude
    )
}

/**
 * S04 · `found_items_public/{id}`
: lo que un estudiante puede ver de un objeto encontrado. Sin descripción, color,
 * marca, detalle del lugar ni custodia: así nadie arma un reclamo falso copiando la descripción. Las preguntas de
 * control sí van (el estudiante las responde al reclamar); las respuestas nunca.
 */
@Serializable
data class PublicFoundItemDto(
    val title: String = "",
    val category: String = "",
    val subcategory: String = "",
    val campus: String = "",
    val foundZone: String = "",
    val foundAt: Long = 0,
    val status: String = "",
    val controlQuestions: List<String> = emptyList(),
    val retentionUntil: Long = 0,
    val createdAt: Long = 0,
    /** H06: referencia a la miniatura pública (`found_item_thumbs/{id}`), si el objeto tiene fotos subidas. */
    val thumbnail: String? = null
)

fun FoundItemEntity.toPublicDto() = PublicFoundItemDto(
    title = title,
    category = category.name,
    subcategory = subcategory.name,
    campus = campus.name,
    foundZone = foundZone.name,
    foundAt = foundAt,
    status = status.name,
    controlQuestions = controlQuestions,
    retentionUntil = retentionUntil,
    createdAt = createdAt,
    thumbnail = if (photoUrls.any(PhotoRef::isRemote)) PhotoRef.of(PhotoRef.FOUND_ITEM_THUMBS, id) else null
)

/** Objeto visto por un estudiante: los campos privados quedan vacíos (o los que ya tenía la fila local). */
fun PublicFoundItemDto.toEntity(id: String, local: FoundItemEntity? = null): FoundItemEntity? = parsing {
    FoundItemEntity(
        id = id,
        title = title,
        category = Category.valueOf(category),
        subcategory = Subcategory.valueOf(subcategory),
        color = local?.color,
        brand = local?.brand,
        description = local?.description.orEmpty(),
        campus = Campus.valueOf(campus),
        foundZone = CampusZone.valueOf(foundZone),
        foundDetail = local?.foundDetail,
        foundAt = foundAt,
        custodyPlace = local?.custodyPlace ?: CustodyPlace.OFICINA,
        custodyDetail = local?.custodyDetail.orEmpty(),
        status = ItemStatus.valueOf(status),
        photoUrls = local?.photoUrls?.takeIf { it.isNotEmpty() } ?: listOfNotNull(thumbnail),
        controlQuestions = controlQuestions,
        registeredBy = local?.registeredBy ?: PUBLIC_REGISTRAR,
        retentionUntil = retentionUntil,
        createdAt = createdAt,
        expectedAnswers = local?.expectedAnswers.orEmpty()
    )
}

/** Quien registró un objeto no es público: el estudiante ve solo que lo registró el staff. */
const val PUBLIC_REGISTRAR = "staff"

/** `valueOf` lanza IllegalArgumentException con un nombre desconocido: ese documento se ignora. */

private inline fun <T> parsing(block: () -> T): T? =
    try {
        block()
    } catch (_: IllegalArgumentException) {
        null
    }
