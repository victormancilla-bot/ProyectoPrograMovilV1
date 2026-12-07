package bo.edu.ucb.encuentra.feature.claims.data

import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.local.dao.MatchDao
import bo.edu.ucb.encuentra.core.data.local.dao.UserDao
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toModel
import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.model.LostReport
import bo.edu.ucb.encuentra.core.domain.model.Match
import bo.edu.ucb.encuentra.core.domain.model.MatchStatus
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.claims.domain.model.ClaimWithItem
import bo.edu.ucb.encuentra.feature.claims.domain.repository.ClaimRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class ClaimRepositoryImpl(
    private val claimDao: ClaimDao,
    private val matchDao: MatchDao,
    private val lostReportDao: LostReportDao,
    private val foundItemDao: FoundItemDao,
    private val userDao: UserDao
) : ClaimRepository {

    override suspend fun getById(id: ItemId): Claim? = claimDao.getById(id.value)?.toModel()

    override suspend fun getByItem(itemId: ItemId): List<Claim> = claimDao.getByFoundItem(itemId.value).map { it.toModel() }

    override suspend fun getByClaimant(claimantId: String): List<Claim> = claimDao.getByClaimant(claimantId).map { it.toModel() }

    /**
     * L06b: cada teléfono numera sus reclamos y el estudiante solo ve los suyos, así que el siguiente número local
     * puede repetirse entre dos estudiantes. Se salta un tramo al azar para que choquen muy poco al juntarse en el
     * teléfono del staff (y si chocan, la sincronización salta esa fila en vez de detenerse).
     */
    override suspend fun nextNumber(): Int = maxOf(claimDao.nextNumber(), MIN_SYNCED_NUMBER) + Random.nextInt(NUMBER_GAP)


    override suspend fun insert(claim: Claim) = claimDao.insert(claim.toEntity())

    override suspend fun update(claim: Claim) = claimDao.upsertAll(listOf(claim.toEntity()))

    override suspend fun getMatch(id: ItemId): Match? = matchDao.getById(id.value)?.toModel()

    override suspend fun updateMatchStatus(id: ItemId, status: MatchStatus) = matchDao.updateStatus(id.value, status)

    override suspend fun getReport(id: ItemId): LostReport? = lostReportDao.getById(id.value)?.toModel()

    override suspend fun updateReportStatus(id: ItemId, status: ReportStatus) = lostReportDao.updateStatus(id.value, status)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeWithItem(claimId: ItemId): Flow<ClaimWithItem?> =
        claimDao.observeById(claimId.value).flatMapLatest { claim ->
            if (claim == null) {
                flowOf(null)
            } else {
                foundItemDao.observeById(claim.foundItemId).map { item ->
                    item?.let {
                        val match = claim.matchId?.let { id -> matchDao.getById(id) }
                        // El reporte solo si es de quien reclama (V02: un reclamo nunca muestra datos de otro).
                        val report = match?.let { m -> lostReportDao.getById(m.lostReportId) }
                            ?.takeIf { r -> r.ownerId == claim.claimantId }
                        ClaimWithItem(
                            claim = claim.toModel(),
                            item = it.toModel(),
                            claimantName = userDao.getById(claim.claimantId)?.fullName,
                            report = report?.toModel(),
                            matchScore = match?.takeIf { report != null }?.score,
                            reviewerName = claim.reviewedBy?.let { id -> userDao.getById(id)?.fullName }
                        )
                    }
                }
            }
        }

    override fun observeOpen(): Flow<List<ClaimWithItem>> =
        combine(claimDao.observeOpen(), foundItemDao.observeAll()) { claims, items ->
            val itemsById = items.associateBy { it.id }
            claims.mapNotNull { claim ->
                itemsById[claim.foundItemId]?.let {
                    ClaimWithItem(claim.toModel(), it.toModel(), userDao.getById(claim.claimantId)?.fullName)
                }
            }
        }

    private companion object {
        const val MIN_SYNCED_NUMBER = 10_000
        const val NUMBER_GAP = 500
    }
}
