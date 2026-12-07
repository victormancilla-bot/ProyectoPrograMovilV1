package bo.edu.ucb.encuentra.feature.foundcatalog.domain.model

import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.Category
import bo.edu.ucb.encuentra.core.domain.model.CustodyPlace
import bo.edu.ucb.encuentra.core.domain.model.GeoPoint
import bo.edu.ucb.encuentra.core.domain.model.Subcategory
import kotlin.time.Instant

/**
 * Un objeto del catálogo público (L07) con sus detalles de hallazgo, custodia y mapa del campus.
 */
data class CatalogItem(
    val id: String,
    val title: String = "",
    val category: Category,
    val subcategory: Subcategory,
    val description: String = "",
    val zone: CampusZone,
    val locationDetail: String? = null,
    val foundAt: Instant,
    val custodyPlace: CustodyPlace = CustodyPlace.OFICINA,
    val custodyDetail: String = "Bienestar Universitario",
    val photoUrl: String? = null,
    val location: GeoPoint? = null
)

/** Filtros del catálogo: null = todas. */
data class CatalogFilter(
    val category: Category? = null,
    val zone: CampusZone? = null
) {
    fun matches(item: CatalogItem): Boolean =
        (category == null || item.category == category) && (zone == null || item.zone == zone)
}
