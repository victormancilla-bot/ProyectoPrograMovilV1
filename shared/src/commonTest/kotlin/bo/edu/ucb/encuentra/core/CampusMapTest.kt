package bo.edu.ucb.encuentra.core

import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toModel
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.data.remote.dto.toPublicDto
import bo.edu.ucb.encuentra.core.domain.model.CampusMap
import bo.edu.ucb.encuentra.core.domain.model.CampusZone
import bo.edu.ucb.encuentra.core.domain.model.GeoPoint
import bo.edu.ucb.encuentra.feature.matching.foundItem
import bo.edu.ucb.encuentra.feature.matching.lostReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampusMapTest {

    @Test
    fun aPointNextToAZonePicksThatZone() {
        val library = CampusMap.ZONES.getValue(CampusZone.BIBLIOTECA_CENTRAL)
        assertEquals(CampusZone.BIBLIOTECA_CENTRAL, CampusMap.nearestZone(library.copy(latitude = library.latitude + 0.00005)))
        assertEquals(CampusZone.PARQUEO, CampusMap.nearestZone(CampusMap.ZONES.getValue(CampusZone.PARQUEO)))
    }

    @Test
    fun aPointFarFromTheCampusIsOtherPlace() {
        assertEquals(CampusZone.OTRO, CampusMap.nearestZone(GeoPoint(-16.5000, -68.1500)))
    }

    @Test
    fun distancesAreRealisticMeters() {
        val d = CampusMap.distanceMeters(GeoPoint(-16.5228, -68.1120), GeoPoint(-16.5237, -68.1120))
        assertTrue(d in 95.0..105.0, "≈100 m, fue $d")
    }

    @Test
    fun theMapPointSurvivesRoomAndFirestoreButIsNotPublic() {
        val point = GeoPoint(-16.5225, -68.1123)
        val report = lostReport().copy(location = point)
        assertEquals(point, report.toEntity().toModel().location)
        assertEquals(point, report.toEntity().toDto().toEntity("lr-1")?.toModel()?.location)

        val item = foundItem().copy(location = point)
        assertEquals(point, item.toEntity().toModel().location)
        assertFalse("-16.5225" in item.toEntity().toPublicDto().toString())
        assertNull(lostReport().toEntity().toModel().location)
    }
}
