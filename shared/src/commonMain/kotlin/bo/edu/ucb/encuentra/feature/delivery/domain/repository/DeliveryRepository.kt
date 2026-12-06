package bo.edu.ucb.encuentra.feature.delivery.domain.repository

import bo.edu.ucb.encuentra.core.domain.model.Claim
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import kotlin.time.Instant

/** V04 · Lo que la entrega necesita guardar y leer (la implementación está en `delivery/data`). */
interface DeliveryRepository {
    suspend fun getClaim(id: ItemId): Claim?

    /** Guarda la fecha y hora de entrega del reclamo y lo devuelve actualizado. */
    suspend fun saveSchedule(claim: Claim, at: Instant): Claim

    /** Nombre del objeto para el aviso al estudiante. */
    suspend fun itemTitle(itemId: ItemId): String?
}
