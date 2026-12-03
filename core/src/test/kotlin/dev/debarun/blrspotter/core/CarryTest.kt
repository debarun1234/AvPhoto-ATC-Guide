package dev.debarun.blrspotter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CarryTest {
    private val box = GeoBox(12.0, 77.0, 14.0, 78.0)
    private fun ac(hex: String, lat: Double = 13.0, lon: Double = 77.5, seen: Double? = 2.0) =
        Aircraft(hex, null, null, null, null, null, 5000, false, 200.0, 90.0, 0, LatLon(lat, lon), seen)

    @Test fun planeMissingFromOneResponseIsKeptAndAged() {
        val out = Carry.merge(listOf(ac("a"), ac("b")), 10.0, listOf(ac("a")), box)
        assertEquals(setOf("a", "b"), out.map { it.hex }.toSet())
        assertEquals(12.0, out.first { it.hex == "b" }.seenPosSec!!, 1e-9)
    }

    @Test fun freshResponseWinsOverOldCopy() {
        val out = Carry.merge(listOf(ac("a", lat = 13.0)), 5.0, listOf(ac("a", lat = 13.1)), box)
        assertEquals(1, out.size)
        assertEquals(13.1, out[0].pos!!.lat, 1e-9)
    }

    @Test fun droppedAfterOneMinuteOrWhenOutsideTheView() {
        assertTrue(Carry.merge(listOf(ac("old", seen = 55.0)), 10.0, listOf(ac("x")), box).none { it.hex == "old" })
        assertTrue(Carry.merge(listOf(ac("far", lat = 20.0)), 5.0, listOf(ac("x")), box).none { it.hex == "far" })
    }

    @Test fun emptyResponseKeepsTheMapFilledForAMoment() {
        assertEquals(1, Carry.merge(listOf(ac("a")), 8.0, emptyList(), box).size)
    }
}
