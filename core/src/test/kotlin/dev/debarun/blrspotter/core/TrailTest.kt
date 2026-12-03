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
}
