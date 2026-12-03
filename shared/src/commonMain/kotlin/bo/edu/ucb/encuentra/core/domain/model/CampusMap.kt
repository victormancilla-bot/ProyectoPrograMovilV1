package bo.edu.ucb.encuentra.core.domain.model

import kotlin.math.cos
import kotlin.math.sqrt

/** Un punto del mapa (grados decimales). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * H04 · Zonas del campus de la UCB La Paz (Obrajes) con un punto aproximado de cada una. Al marcar en el mapa se
 * guarda el punto y la zona más cercana (la zona es la que usa el matching de M01).
 * Los puntos son aproximados: se ajustan con el plano oficial del campus cuando la oficina lo entregue.
 */
object CampusMap {
    val CENTER = GeoPoint(-16.52280, -68.11205)
    const val ZOOM = 17.5f

    val ZONES: Map<CampusZone, GeoPoint> = mapOf(
        CampusZone.BIBLIOTECA_CENTRAL to GeoPoint(-16.52250, -68.11230),
        CampusZone.BLOQUE_A to GeoPoint(-16.52215, -68.11185),
        CampusZone.BLOQUE_B to GeoPoint(-16.52235, -68.11150),
        CampusZone.BLOQUE_C to GeoPoint(-16.52270, -68.11140),
        CampusZone.BLOQUE_D to GeoPoint(-16.52305, -68.11165),
        CampusZone.CAFETERIA to GeoPoint(-16.52290, -68.11215),
        CampusZone.CANCHAS_DEPORTIVAS to GeoPoint(-16.52345, -68.11250),
        CampusZone.AUDITORIO to GeoPoint(-16.52200, -68.11240),
        CampusZone.LABORATORIOS to GeoPoint(-16.52325, -68.11195),
        CampusZone.PARQUEO to GeoPoint(-16.52370, -68.11160),
        CampusZone.ADMINISTRACION to GeoPoint(-16.52190, -68.11205)
    )

    /** Más lejos que esto de cualquier zona → "Otro lugar". */
    const val MAX_DISTANCE_METERS = 120.0

    fun nearestZone(point: GeoPoint): CampusZone {
        val (zone, distance) = ZONES.map { (zone, p) -> zone to distanceMeters(point, p) }.minBy { it.second }
        return if (distance <= MAX_DISTANCE_METERS) zone else CampusZone.OTRO
    }

    /** Aproximación equirectangular: suficiente para distancias de cientos de metros. */
    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val meanLat = toRadians((a.latitude + b.latitude) / 2)
        val dx = toRadians(b.longitude - a.longitude) * cos(meanLat) * EARTH_RADIUS
        val dy = toRadians(b.latitude - a.latitude) * EARTH_RADIUS
        return sqrt(dx * dx + dy * dy)
    }

    private fun toRadians(deg: Double) = deg * kotlin.math.PI / 180.0
    private const val EARTH_RADIUS = 6_371_000.0
}
