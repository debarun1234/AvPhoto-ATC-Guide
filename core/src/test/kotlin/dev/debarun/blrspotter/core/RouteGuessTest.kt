package dev.debarun.blrspotter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteGuessTest {
    private val blr = AirportRef("BLR", "VOBL", "Kempegowda", "Bengaluru", null, 13.1979, 77.7063)
    private val amd = AirportRef("AMD", "VAAH", "Sardar Vallabh Patel", "Ahmedabad", null, 23.0772, 72.6347)
    private val airports = listOf(blr, amd)

    private fun ac(lat: Double, lon: Double, alt: Int, vs: Int, trk: Double, ground: Boolean = false) =
        Aircraft("abc123", "IGO82RC", "VT-IUZ", "A321", null, "A3", alt, ground, 270.0, trk, vs, LatLon(lat, lon), 0.5)

    @Test fun descendingNearAnAirportIsArrivingThere() {
        // north-west of Bengaluru at 11,525 ft, 1,472 fpm down, heading south-west: the screenshot case
        val r = RouteGuess.infer(ac(13.37, 77.48, 11_525, -1472, 235.0), emptyList(), airports)!!
        assertEquals("BLR", r.destination?.code)
        assertNull(r.origin)
        assertTrue(r.estimated)
    }

    @Test fun climbingAwayFromAnAirportJustLeftIt() {
        val r = RouteGuess.infer(ac(23.3, 72.9, 9_000, 2500, 160.0), emptyList(), airports)!!
        assertEquals("AMD", r.origin?.code)
        assertNull(r.destination)
    }

    @Test fun cruiseSaysNothing() {
        assertNull(RouteGuess.infer(ac(15.0, 76.7, 35_000, 0, 320.0), emptyList(), airports))
    }

    @Test fun descendingFarFromEveryAirportSaysNothing() {
        assertNull(RouteGuess.infer(ac(18.0, 75.0, 12_000, -1500, 200.0), emptyList(), airports))
    }

    @Test fun flyingAwayWhileDescendingIsNotArriving() {
        // south-east of Bengaluru heading away from it
        assertNull(RouteGuess.infer(ac(12.9, 78.1, 10_000, -1200, 130.0), emptyList(), airports))
    }

    @Test fun aTrackThatStartsLowBesideAnAirportGivesTheOrigin() {
        val trail = listOf(TrailPoint(LatLon(23.07, 72.64), 0.0, true), TrailPoint(LatLon(23.0, 72.7), 1_000.0, false), TrailPoint(LatLon(20.0, 73.0), 30_000.0, false))
        val r = RouteGuess.infer(ac(13.37, 77.48, 11_525, -1472, 235.0), trail, airports)!!
        assertEquals("AMD", r.origin?.code)
        assertEquals("BLR", r.destination?.code)
    }

    @Test fun aTrackThatStartsMidAirGivesNoOrigin() {
        val trail = listOf(TrailPoint(LatLon(26.7, 80.9), 33_000.0, false), TrailPoint(LatLon(20.0, 73.0), 33_000.0, false))
        assertNull(RouteGuess.infer(ac(15.0, 76.7, 35_000, 0, 320.0), trail, airports))
    }

    @Test fun aircraftOnTheGroundSaysNothing() {
        assertNull(RouteGuess.infer(ac(13.1979, 77.7063, 3_000, 0, 90.0, ground = true), emptyList(), airports))
    }

    @Test fun parsesTheAirportList() {
        val list = Airports.parse("BLR\tVOBL\tKempegowda International Airport Bengaluru\tBengaluru\t13.1979\t77.7063\nbad line\n")
        assertEquals(1, list.size)
        assertEquals("BLR", list[0].code)
        assertEquals(77.7063, list[0].lon!!, 1e-9)
    }
}
