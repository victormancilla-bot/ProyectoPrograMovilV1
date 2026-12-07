package bo.edu.ucb.encuentra.feature.dashboard.data

import bo.edu.ucb.encuentra.core.data.local.dao.AuditLogDao
import bo.edu.ucb.encuentra.core.data.local.dao.ClaimDao
import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.dao.LostReportDao
import bo.edu.ucb.encuentra.core.data.local.dao.UserDao
import bo.edu.ucb.encuentra.core.data.local.mapper.toModel
import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.AuditLog
import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.model.FoundItem
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.ItemOutcome
import bo.edu.ucb.encuentra.feature.dashboard.domain.model.MetricsData
import bo.edu.ucb.encuentra.feature.dashboard.domain.repository.MetricsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** Objetos con su salida de custodia y datos para métricas. */
class MetricsRepositoryImpl(
    private val foundItemDao: FoundItemDao,
    private val claimDao: ClaimDao,
    private val auditLogDao: AuditLogDao,
    private val userDao: UserDao,
    private val lostReportDao: LostReportDao
) : MetricsRepository {

    override fun observeOutcomes(): Flow<List<ItemOutcome>> = observeMetricsData().map { it.outcomes }

    override fun observeMetricsData(): Flow<MetricsData> = combine(
        foundItemDao.observeAll(),
        claimDao.observeAll(),
        auditLogDao.observeAll(),
        userDao.observeAll(),
        lostReportDao.observeAll()
    ) { items, claims, logs, users, reports ->
        val itemModels = items.map { it.toModel() }
        val claimModels = claims.map { it.toModel() }
        val logModels = logs.map { it.toModel() }
        val userModels = users.map { it.toModel() }
        val reportModels = reports.map { it.toModel() }

        val outcomes = outcomesOf(itemModels, claimModels, logModels)
        MetricsData(
            outcomes = outcomes,
            users = userModels,
            reports = reportModels,
            claims = claimModels,
            logs = logModels
        )
    }
}

internal fun outcomesOf(items: List<FoundItem>, claims: List<Claim>, logs: List<AuditLog>): List<ItemOutcome> {
    val deliveredAt: Map<String, Instant> = claims.mapNotNull { c -> c.deliveredAt?.let { c.foundItemId.value to it } }
        .groupBy({ it.first }, { it.second }).mapValues { (_, dates) -> dates.max() }
    val exitLogs: Map<String, Instant> = logs.filter { it.action in EXIT_ACTIONS }
        .groupBy { it.targetId }.mapValues { (_, list) -> list.maxOf { it.at } }
    return items.map { item ->
        val id = item.id.value
        val exit = when (item.status) {
            ItemStatus.ENTREGADO -> deliveredAt[id] ?: exitLogs[id]
            ItemStatus.DONADO, ItemStatus.DESCARTADO -> exitLogs[id]
            else -> null
        }
        ItemOutcome(item, exit)
    }
}

private val EXIT_ACTIONS = setOf(AuditAction.ITEM_DELIVERED, AuditAction.ITEM_DONATED, AuditAction.ITEM_DISCARDED)
