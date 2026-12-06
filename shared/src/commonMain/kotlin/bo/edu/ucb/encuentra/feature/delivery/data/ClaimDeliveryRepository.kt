package bo.edu.ucb.encuentra.feature.delivery.data

import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.repository.FoundItemLifecycleRepository
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.claims.domain.repository.ClaimRepository
import bo.edu.ucb.encuentra.feature.delivery.domain.repository.DeliveryRepository
import kotlin.time.Instant

/** V04 · La entrega se guarda en el reclamo (Room + sincronización de reclamos) y lee el objeto en custodia. */
class ClaimDeliveryRepository(
    private val claims: ClaimRepository,
    private val items: FoundItemLifecycleRepository
) : DeliveryRepository {

    override suspend fun getClaim(id: ItemId): Claim? = claims.getById(id)

    override suspend fun saveSchedule(claim: Claim, at: Instant): Claim {
        val scheduled = claim.copy(scheduledDeliveryAt = at)
        claims.update(scheduled)
        return scheduled
    }

    override suspend fun itemTitle(itemId: ItemId): String? = items.getById(itemId)?.title
}
