package dev.debarun.blrspotter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailTest {
    private val sample = """{"icao24":"800756","path":[[1796311563,13.2095,77.7299,914,66,false],[1796311570,13.2123,77.735,null,60,false],[1796311589,null,null,1219,59,false],[1796311604,13.2291,77.7639,0,59,true]]}"""

    @Test fun parsesRowsAndDropsMissingPositions() {
        val t = Trail.parse(sample)
        assertEquals(3, t.size)
        assertEquals(13.2095, t[0].pos.lat, 1e-9)
        assertEquals(914 * 3.28084, t[0].altFt!!, 1e-6)
        assertNull(t[1].altFt)
        assertTrue(t[2].onGround)
    }

    @Test fun badOrEmptyJsonGivesNoTrail() {
        assertTrue(Trail.parse("""{"path":null}""").isEmpty())
        assertTrue(Trail.parse("""{}""").isEmpty())
    }

    @Test fun colourRunsFromGreenToPurpleAndIsSmooth() {
        assertEquals(0xFF4FD1A5.toInt(), Trail.color(0.0))
        assertEquals(0xFFB69CFF.toInt(), Trail.color(60_000.0))
        assertEquals(0xFF8A94A6.toInt(), Trail.color(null))
        val mid = Trail.color(5_000.0)
        assertTrue(mid != Trail.color(0.0) && mid != Trail.color(10_000.0))
    }

    private fun pt(lat: Double, lon: Double, alt: Double?, ground: Boolean = false) = TrailPoint(LatLon(lat, lon), alt, ground)

    @Test fun cutsAtTheLastTakeOffWhenTheGroundIsMarked() {
        val t = listOf(pt(26.7, 80.9, 30_000.0), pt(23.07, 72.63, 0.0, true), pt(23.07, 72.64, 0.0, true), pt(23.0, 72.7, 800.0), pt(20.0, 73.0, 20_000.0))
        val c = Trail.currentFlight(t, null)
        assertEquals(3, c.size)
        assertTrue(c.first().onGround)
    }

    @Test fun cutsNearTheOriginWhenNothingMarksTheGround() {
        val amd = LatLon(23.0772, 72.6347)
        val t = listOf(pt(26.7, 80.9, 33_000.0), pt(26.0, 78.0, 33_000.0), pt(23.1, 72.7, 3_000.0), pt(23.0, 72.5, 4_000.0), pt(20.0, 73.0, 30_000.0))
        val c = Trail.currentFlight(t, amd)
        assertEquals(listOf(23.0, 20.0), c.map { it.pos.lat })
    }

    @Test fun overflyingTheOriginHighUpDoesNotCut() {
        val o = LatLon(23.0772, 72.6347)
        val t = listOf(pt(26.0, 78.0, 33_000.0), pt(23.1, 72.7, 35_000.0), pt(20.0, 73.0, 35_000.0))
        assertEquals(t, Trail.currentFlight(t, o))
    }

    @Test fun leavesTheTrackAloneWithoutAnyClue() {
        val t = listOf(pt(13.0, 77.0, 1_000.0), pt(13.1, 77.1, 2_000.0))
        assertEquals(t, Trail.currentFlight(t, null))
        assertEquals(t, Trail.currentFlight(t, LatLon(28.5, 77.1)))
    }
}
