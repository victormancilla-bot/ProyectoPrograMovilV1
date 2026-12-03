package bo.edu.ucb.encuentra.core.domain.model

import kotlin.math.cos
import kotlin.math.sqrt

/** Un punto del mapa (grados decimales). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * H04 · Zonas del Campus Tupuraya de la UCB Cochabamba (calle M. Márquez esq. Parque Jorge Trigo Andia) con un
 * punto aproximado de cada una. Al marcar en el mapa se
 * guarda el punto y la zona más cercana (la zona es la que usa el matching de M01).
 * Los puntos son aproximados: se ajustan con el plano oficial del campus cuando la oficina lo entregue.
 */
object CampusMap {
    val CENTER = GeoPoint(-17.38030, -66.14170)
    const val ZOOM = 17.5f

    // Puntos repartidos alrededor del centro del campus: ajustarlos con el plano real (README, H04).
    val ZONES: Map<CampusZone, GeoPoint> = mapOf(
        CampusZone.BIBLIOTECA_CENTRAL to GeoPoint(-17.38000, -66.14195),
        CampusZone.BLOQUE_A to GeoPoint(-17.37965, -66.14150),
        CampusZone.BLOQUE_B to GeoPoint(-17.37985, -66.14115),
        CampusZone.BLOQUE_C to GeoPoint(-17.38020, -66.14105),
        CampusZone.BLOQUE_D to GeoPoint(-17.38055, -66.14130),
        CampusZone.CAFETERIA to GeoPoint(-17.38040, -66.14180),
        CampusZone.CANCHAS_DEPORTIVAS to GeoPoint(-17.38095, -66.14215),
        CampusZone.AUDITORIO to GeoPoint(-17.37950, -66.14205),
        CampusZone.LABORATORIOS to GeoPoint(-17.38075, -66.14160),
        CampusZone.PARQUEO to GeoPoint(-17.38120, -66.14125),
        CampusZone.ADMINISTRACION to GeoPoint(-17.37940, -66.14170)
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
