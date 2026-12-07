package bo.edu.ucb.encuentra.feature.dashboard.domain.model

import bo.edu.ucb.encuentra.core.domain.model.AuditAction
import bo.edu.ucb.encuentra.core.domain.model.AuditLog
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.model.ClaimStatus
import bo.edu.ucb.encuentra.core.domain.model.FoundItem
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.core.domain.model.LostReport
import bo.edu.ucb.encuentra.core.domain.model.ReportStatus
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.DurationUnit
import kotlin.time.Instant

/** Un objeto encontrado y cuándo salió de custodia (entrega, donación o descarte); null si sigue en custodia. */
data class ItemOutcome(val item: FoundItem, val exitAt: Instant?)

/** Datos completos para el cálculo de estadísticas. */
data class MetricsData(
    val outcomes: List<ItemOutcome> = emptyList(),
    val users: List<UserModel> = emptyList(),
    val reports: List<LostReport> = emptyList(),
    val claims: List<Claim> = emptyList(),
    val logs: List<AuditLog> = emptyList()
)

/** Rango de fechas del filtro (por fecha en que se encontró el objeto o creó la acción). */
enum class MetricsPeriod(val label: String) {
    ULTIMOS_30("30 días"),
    ULTIMOS_90("90 días"),
    ESTE_ANIO("Este año"),
    TODO("Todo"),
    PERSONALIZADO("Rango")
}

/** Desde y hasta (inclusive); null = sin límite. */
data class DateRange(val from: LocalDate?, val to: LocalDate?) {
    companion object {
        fun of(period: MetricsPeriod, today: LocalDate, custom: DateRange): DateRange = when (period) {
            MetricsPeriod.ULTIMOS_30 -> DateRange(today.minus(DatePeriod(days = 29)), today)
            MetricsPeriod.ULTIMOS_90 -> DateRange(today.minus(DatePeriod(days = 89)), today)
            MetricsPeriod.ESTE_ANIO -> DateRange(LocalDate(today.year, 1, 1), today)
            MetricsPeriod.TODO -> DateRange(null, null)
            MetricsPeriod.PERSONALIZADO -> custom
        }
    }
}

/** Recuperación de una categoría: de los encontrados, cuántos volvieron a su dueño. */
data class CategoryRecovery(val category: Category, val found: Int, val returned: Int) {
    /** 0..1 */
    val rate: Double get() = if (found == 0) 0.0 else returned.toDouble() / found
    val percent: Int get() = (rate * 100).roundToInt()
}

/** 1. Categoría Usuarios */
data class UserMetrics(
    val totalUsers: Int = 0,
    val students: Int = 0,
    val staff: Int = 0,
    val admins: Int = 0
)

/** 2. Categoría Actividad del Staff */
data class StaffMemberActivity(
    val staffId: String,
    val staffName: String,
    val itemsRegistered: Int = 0,
    val claimsApproved: Int = 0,
    val claimsRejected: Int = 0,
    val deliveries: Int = 0,
    val custodyChanges: Int = 0
) {
    val totalActions: Int get() = itemsRegistered + claimsApproved + claimsRejected + deliveries + custodyChanges
}

data class StaffMetrics(
    val itemsRegistered: Int = 0,
    val claimsApproved: Int = 0,
    val claimsRejected: Int = 0,
    val deliveries: Int = 0,
    val custodyChanges: Int = 0,
    val byStaffMember: List<StaffMemberActivity> = emptyList()
)

/** 3. Categoría Actividad de Estudiantes */
data class StudentMetrics(
    val reportsCreated: Int = 0,
    val claimsCreated: Int = 0,
    val reportsClosed: Int = 0,
    val itemsRecovered: Int = 0
)

/** 4. Categoría Inventario */
data class InventoryMetrics(
    val total: Int = 0,
    val inCustody: Int = 0,
    val delivered: Int = 0,
    val inVerification: Int = 0,
    val expiringSoon: Int = 0,
    val expired: Int = 0,
    val recoveryRatePercent: Int? = null,
    val byCategory: List<CategoryRecovery> = emptyList()
)

/**
 * D02 · Métricas para la oficina de Objetos Perdidos sobre los objetos encontrados y la actividad en el rango.
 */
data class Metrics(
    val found: Int,
    val returned: Int,
    val donated: Int,
    val discarded: Int,
    val inCustody: Int,
    val avgDaysToReturn: Double?,
    val avgRetentionDays: Double?,
    val avgDaysInCustodyNow: Double?,
    val byCategory: List<CategoryRecovery>,
    val userMetrics: UserMetrics = UserMetrics(),
    val staffMetrics: StaffMetrics = StaffMetrics(),
    val studentMetrics: StudentMetrics = StudentMetrics(),
    val inventoryMetrics: InventoryMetrics = InventoryMetrics()
) {
    val recoveryPercent: Int? get() = if (found == 0) null else (returned * 100.0 / found).roundToInt()
    val isEmpty: Boolean get() = found == 0 && userMetrics.totalUsers == 0 && studentMetrics.reportsCreated == 0
}

object MetricsCalculator {

    fun compute(data: MetricsData, range: DateRange, now: Instant, timeZone: TimeZone): Metrics {
        val outcomes = data.outcomes
        val start = range.from?.atStartOfDayIn(timeZone)
        val endExclusive = range.to?.plus(DatePeriod(days = 1))?.atStartOfDayIn(timeZone)

        fun inRange(at: Instant): Boolean =
            (start == null || at >= start) && (endExclusive == null || at < endExclusive)

        val inRangeOutcomes = outcomes.filter { (item) -> inRange(item.foundAt) }
        val returned = inRangeOutcomes.filter { it.item.status == ItemStatus.ENTREGADO }
        val left = inRangeOutcomes.filter { it.item.status in EXITS && it.exitAt != null }
        val custody = inRangeOutcomes.filter { it.item.status in IN_CUSTODY }

        val categoryRows = inRangeOutcomes.groupBy { it.item.category }
            .map { (category, items) -> CategoryRecovery(category, items.size, items.count { it.item.status == ItemStatus.ENTREGADO }) }
            .sortedWith(compareByDescending<CategoryRecovery> { it.rate }.thenByDescending { it.found })

        // 1. Usuarios
        val totalUsers = data.users.size
        val studentsCount = data.users.count { it.role == Role.ESTUDIANTE }
        val staffCount = data.users.count { it.role == Role.STAFF }
        val adminCount = data.users.count { it.role == Role.ADMIN }
        val userMetrics = UserMetrics(totalUsers, studentsCount, staffCount, adminCount)

        // 2. Actividad Staff (filtra por actorRole == "STAFF")
        val inRangeLogs = data.logs.filter { inRange(it.at) }
        val staffLogs = inRangeLogs.filter { it.actorRole == "STAFF" }

        val itemsReg = staffLogs.count { it.action == AuditAction.ITEM_REGISTERED }
        val claimsApp = staffLogs.count { it.action == AuditAction.CLAIM_APPROVED }
        val claimsRej = staffLogs.count { it.action == AuditAction.CLAIM_REJECTED }
        val deliveries = staffLogs.count { it.action == AuditAction.ITEM_DELIVERED }
        val custodyChanges = staffLogs.count { it.action == AuditAction.CUSTODY_CHANGED }

        val userNames = data.users.associate { it.id to it.fullName }
        val staffMemberActivities = staffLogs.groupBy { it.actorId }.map { (actorId, memberLogs) ->
            StaffMemberActivity(
                staffId = actorId,
                staffName = userNames[actorId] ?: actorId,
                itemsRegistered = memberLogs.count { it.action == AuditAction.ITEM_REGISTERED },
                claimsApproved = memberLogs.count { it.action == AuditAction.CLAIM_APPROVED },
                claimsRejected = memberLogs.count { it.action == AuditAction.CLAIM_REJECTED },
                deliveries = memberLogs.count { it.action == AuditAction.ITEM_DELIVERED },
                custodyChanges = memberLogs.count { it.action == AuditAction.CUSTODY_CHANGED }
            )
        }.sortedByDescending { it.totalActions }

        val staffMetrics = StaffMetrics(itemsReg, claimsApp, claimsRej, deliveries, custodyChanges, staffMemberActivities)

        // 3. Actividad Estudiantes
        val reportsInRange = data.reports.filter { inRange(it.createdAt) }
        val claimsInRange = data.claims.filter { inRange(it.createdAt) }
        val reportsClosedCount = inRangeLogs.count { it.action == AuditAction.REPORT_CLOSED }
        val itemsRecoveredCount = reportsInRange.count { it.status == ReportStatus.RECUPERADO } +
            claimsInRange.count { it.status == ClaimStatus.ENTREGADO }

        val studentMetrics = StudentMetrics(
            reportsCreated = reportsInRange.size,
            claimsCreated = claimsInRange.size,
            reportsClosed = reportsClosedCount,
            itemsRecovered = itemsRecoveredCount
        )

        // 4. Inventario
        val invTotal = inRangeOutcomes.size
        val invInCustody = custody.size
        val invDelivered = returned.size
        val invInVerification = inRangeOutcomes.count { it.item.status == ItemStatus.RECLAMADO }
        val expiringSoonCount = inRangeOutcomes.count {
            it.item.status == ItemStatus.DISPONIBLE && it.item.retentionUntil != null &&
                it.item.retentionUntil >= now && (it.item.retentionUntil - now) <= 7.days
        }
        val expiredCount = inRangeOutcomes.count {
            it.item.status == ItemStatus.DISPONIBLE && it.item.retentionUntil != null && it.item.retentionUntil < now
        }
        val ratePercent = if (invTotal == 0) null else (invDelivered * 100.0 / invTotal).roundToInt()

        val inventoryMetrics = InventoryMetrics(
            total = invTotal,
            inCustody = invInCustody,
            delivered = invDelivered,
            inVerification = invInVerification,
            expiringSoon = expiringSoonCount,
            expired = expiredCount,
            recoveryRatePercent = ratePercent,
            byCategory = categoryRows
        )

        return Metrics(
            found = inRangeOutcomes.size,
            returned = returned.size,
            donated = inRangeOutcomes.count { it.item.status == ItemStatus.DONADO },
            discarded = inRangeOutcomes.count { it.item.status == ItemStatus.DESCARTADO },
            inCustody = custody.size,
            avgDaysToReturn = returned.mapNotNull { o -> o.exitAt?.let { days(it - o.item.foundAt) } }.averageOrNull(),
            avgRetentionDays = left.map { days(it.exitAt!! - it.item.foundAt) }.averageOrNull(),
            avgDaysInCustodyNow = custody.map { days(now - it.item.foundAt) }.averageOrNull(),
            byCategory = categoryRows,
            userMetrics = userMetrics,
            staffMetrics = staffMetrics,
            studentMetrics = studentMetrics,
            inventoryMetrics = inventoryMetrics
        )
    }

    fun compute(outcomes: List<ItemOutcome>, range: DateRange, now: Instant, timeZone: TimeZone): Metrics =
        compute(MetricsData(outcomes = outcomes), range, now, timeZone)

    /** "Hoy" en la zona del teléfono, para armar los rangos. */
    fun today(now: Instant, timeZone: TimeZone): LocalDate = now.toLocalDateTime(timeZone).date

    private fun days(duration: Duration): Double = duration.toDouble(DurationUnit.DAYS).coerceAtLeast(0.0)

    private fun List<Double>.averageOrNull(): Double? = if (isEmpty()) null else average()

    private val EXITS = setOf(ItemStatus.ENTREGADO, ItemStatus.DONADO, ItemStatus.DESCARTADO)
    private val IN_CUSTODY = setOf(ItemStatus.DISPONIBLE, ItemStatus.RECLAMADO)
}
