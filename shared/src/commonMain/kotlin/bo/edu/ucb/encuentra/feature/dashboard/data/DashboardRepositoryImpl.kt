package bo.edu.ucb.encuentra.feature.dashboard.data

import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.local.dao.UserDao
import bo.edu.ucb.encuentra.core.data.local.mapper.toModel
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.DashboardStats
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.PendingClaim
import bo.edu.ucb.encuentra.feature.dashboard.domain.repository.DashboardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Instant
import kotlin.time.Duration.Companion.days

class DashboardRepositoryImpl(
    private val realtime: RealtimeStatsDataSource,
    private val foundItemDao: FoundItemDao,
    private val claimDao: ClaimDao,
    private val userDao: UserDao,
    private val lostReportDao: LostReportDao
) : DashboardRepository {

    override fun observeRealtimeStats(): Flow<DashboardStats?> = realtime.observe()

    /** Consultas de Room combinadas: cualquier cambio en objetos, reclamos, usuarios o reportes actualiza el panel. */
    override fun observeLocalStats(expiringBefore: Instant): Flow<DashboardStats> = combine(
        foundItemDao.observeAll(),
        claimDao.observeAll(),
        userDao.observeAll(),
        lostReportDao.observeAll()
    ) { items, claims, users, reports ->
        val itemModels = items.map { it.toModel() }
        val claimModels = claims.map { it.toModel() }
        val userModels = users.map { it.toModel() }

        val inCustody = itemModels.count { it.status == ItemStatus.DISPONIBLE || it.status == ItemStatus.RECLAMADO }
        val deliveredCount = itemModels.count { it.status == ItemStatus.ENTREGADO }
        val now = expiringBefore - DashboardStats.EXPIRING_WINDOW_DAYS.days
        val expiring = itemModels.count { it.status == ItemStatus.DISPONIBLE && it.retentionUntil != null && it.retentionUntil >= now && it.retentionUntil < expiringBefore }

        val pendingDelivery = claimModels.count { it.status == ClaimStatus.APROBADO }
        val inVerification = claimModels.count { it.status == ClaimStatus.EN_VERIFICACION }
        val openClaimsCount = claimModels.count { it.status == ClaimStatus.PENDIENTE }

        val totalUsers = userModels.size
        val staffCount = userModels.count { it.role == Role.STAFF }
        val studentCount = userModels.count { it.role == Role.ESTUDIANTE }

        val reportsCreated = reports.size

        DashboardStats(
            inCustody = inCustody,
            pendingDelivery = pendingDelivery,
            inVerification = inVerification,
            expiringSoon = expiring,
            totalUsers = totalUsers,
            staffCount = staffCount,
            studentCount = studentCount,
            reportsCreated = reportsCreated,
            deliveredCount = deliveredCount,
            openClaimsCount = openClaimsCount
        )
    }

    override fun observeLatestPendingClaims(limit: Int): Flow<List<PendingClaim>> =
        combine(claimDao.observeLatestOpen(limit), foundItemDao.observeAll()) { claims, items ->
            val itemsById = items.associateBy { it.id }
            claims.mapNotNull { claim ->
                itemsById[claim.foundItemId]?.let { item ->
                    PendingClaim(
                        claimId = ItemId(claim.id),
                        number = claim.number,
                        itemTitle = item.title,
                        category = item.category,
                        claimantName = userDao.getById(claim.claimantId)?.fullName ?: claim.claimantId,
                        status = claim.status,
                        createdAt = Instant.fromEpochMilliseconds(claim.createdAt)
                    )
                }
            }
        }
}
