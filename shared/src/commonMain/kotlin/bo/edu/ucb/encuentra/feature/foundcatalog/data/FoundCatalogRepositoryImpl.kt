package bo.edu.ucb.encuentra.feature.foundcatalog.data

import bo.edu.ucb.encuentra.core.data.local.dao.FoundItemDao
import bo.edu.ucb.encuentra.core.data.local.mapper.toModel
import bo.edu.ucb.encuentra.core.domain.model.FoundItem
import bo.edu.ucb.encuentra.core.domain.model.ItemStatus
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.model.CatalogItem
import bo.edu.ucb.encuentra.feature.foundcatalog.domain.repository.FoundCatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FoundCatalogRepositoryImpl(private val dao: FoundItemDao) : FoundCatalogRepository {
    override fun observeAvailable(): Flow<List<CatalogItem>> =
        dao.observeByStatus(ItemStatus.DISPONIBLE).map { list -> list.map { it.toModel().toCatalogItem() } }
}

/** Mapea el objeto encontrado al modelo del catálogo público con sus detalles y ubicación en mapa. */
internal fun FoundItem.toCatalogItem() = CatalogItem(
    id = id.value,
    title = title,
    category = category,
    subcategory = subcategory,
    description = description,
    zone = foundZone,
    locationDetail = foundDetail,
    foundAt = foundAt,
    custodyPlace = custodyPlace,
    custodyDetail = custodyDetail,
    photoUrl = photoUrls.firstOrNull(),
    location = location
)
