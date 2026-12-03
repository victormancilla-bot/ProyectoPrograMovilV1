package bo.edu.ucb.encuentra.core.data.sync

import bo.edu.ucb.encuentra.core.data.local.dao.AuditLogDao
import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.local.dao.MatchDao
import bo.edu.ucb.encuentra.core.data.remote.FirestoreCollection
import bo.edu.ucb.encuentra.core.data.remote.dto.AuditLogDto
import bo.edu.ucb.encuentra.core.data.remote.dto.ClaimDto
import bo.edu.ucb.encuentra.core.data.remote.dto.FoundItemDto
import bo.edu.ucb.encuentra.core.data.remote.dto.LostReportDto
import bo.edu.ucb.encuentra.core.data.remote.dto.MatchDto
import bo.edu.ucb.encuentra.core.data.remote.dto.PublicFoundItemDto
import bo.edu.ucb.encuentra.core.data.remote.dto.auditKey
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toPublicDto
import kotlinx.coroutines.flow.first

/**
 * W01 · Cómo sube el worker cada colección: lee la fila ACTUAL de Room (la última versión) y la escribe en Firestore.
 * `set` termina cuando el servidor confirma, así que si no hay red falla y el worker reintenta.
 */
class FirestoreUploaders(
    private val lostReportDao: LostReportDao,
    private val foundItemDao: FoundItemDao,
    private val claimDao: ClaimDao,
    private val matchDao: MatchDao,
    private val auditLogDao: AuditLogDao
) {
    fun all(): Map<String, PendingUploader> = mapOf(
        FirestoreCollection.LOST_REPORTS to upload(lostReports) { lostReportDao.getById(it)?.toDto() },
        FirestoreCollection.FOUND_ITEMS to upload(foundItems) { foundItemDao.getById(it)?.toDto() },
        FirestoreCollection.FOUND_ITEMS_PUBLIC to upload(publicItems) { foundItemDao.getById(it)?.toPublicDto() },
        FirestoreCollection.CLAIMS to upload(claims) { claimDao.getById(it)?.toDto() },
        FirestoreCollection.MATCHES to upload(matches) { id ->
            matchDao.getById(id)?.let { match ->
                lostReportDao.getById(match.lostReportId)?.let { report -> match.toDto(report.ownerId) }
            }
        },
        FirestoreCollection.AUDIT_LOGS to upload(auditLogs) { key ->
            auditLogDao.observeAll().first().firstOrNull { it.auditKey() == key }?.toDto()
        }
    )

    private fun <D : Any> upload(remote: RemoteCollection<D>, load: suspend (String) -> D?): PendingUploader = { id ->
        val dto = load(id)
        if (dto != null) remote.push(id, dto)
        dto != null
    }

    private val lostReports = FirestoreCollection(FirestoreCollection.LOST_REPORTS, LostReportDto.serializer())
    private val foundItems = FirestoreCollection(FirestoreCollection.FOUND_ITEMS, FoundItemDto.serializer())
    private val publicItems = FirestoreCollection(FirestoreCollection.FOUND_ITEMS_PUBLIC, PublicFoundItemDto.serializer())
    private val claims = FirestoreCollection(FirestoreCollection.CLAIMS, ClaimDto.serializer())
    private val matches = FirestoreCollection(FirestoreCollection.MATCHES, MatchDto.serializer())
    private val auditLogs = FirestoreCollection(FirestoreCollection.AUDIT_LOGS, AuditLogDto.serializer())
}
