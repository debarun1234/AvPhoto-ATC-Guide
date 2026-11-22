package dev.debarun.blrspotter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LookupTest {
    // trimmed from real api.adsbdb.com responses
    private val route = """{"response":{"flightroute":{"callsign":"AXB1066","callsign_icao":"AXB1066","callsign_iata":"IX1066","airline":{"name":"Air India Express","icao":"AXB"},"origin":{"country_name":"India","iata_code":"GOI","icao_code":"VOGO","municipality":"Vasco da Gama","name":"Dabolim Airport"},"destination":{"country_name":"India","iata_code":"BLR","icao_code":"VOBL","municipality":"Bangalore","name":"Kempegowda International Airport"}}}}"""
    private val aircraft = """{"response":{"aircraft":{"type":"737-8 MAX","icao_type":"B38M","manufacturer":"Boeing","mode_s":"801607","registration":"VT-BXD","registered_owner_country_name":"India","registered_owner":"Air India Express","url_photo":null}}}"""

    @Test fun parsesRoute() {
        val r = assertNotNull(Lookup.parseRoute(route))
        assertEquals("AXB1066", r.callsign)
        assertEquals("Air India Express", r.airline)
        assertEquals("GOI", r.origin?.code)
        assertEquals("BLR", r.destination?.code)
        assertEquals("Bangalore", r.destination?.city)
    }

    @Test fun unknownCallsignOrAircraftIsNull() {
        assertNull(Lookup.parseRoute("""{"response":"unknown callsign"}"""))
        assertNull(Lookup.parseAircraft("""{"response":"unknown aircraft"}"""))
    }

    @Test fun parsesAircraftInfo() {
        val a = assertNotNull(Lookup.parseAircraft(aircraft))
        assertEquals("VT-BXD", a.registration)
        assertEquals("737-8 MAX", a.typeName)
        assertEquals("B38M", a.icaoType)
        assertEquals("Air India Express", a.owner)
    }

    @Test fun classifiesSearchText() {
        assertEquals(listOf(QueryKind.REGISTRATION), Lookup.queryKinds("vt-bxd"))
        assertEquals(listOf(QueryKind.HEX, QueryKind.CALLSIGN, QueryKind.REGISTRATION), Lookup.queryKinds("801607"))
        assertEquals(listOf(QueryKind.CALLSIGN, QueryKind.REGISTRATION), Lookup.queryKinds("AXB1066"))
        assertTrue(Lookup.queryKinds("a").isEmpty())
        assertTrue(Lookup.queryKinds("a b c!").isEmpty())
    }

    @Test fun radiusIsClampedToWhatTheFeedAllows() {
        assertEquals(250, Lookup.radiusNm(2_000_000.0))
        assertEquals(10, Lookup.radiusNm(500.0))
        assertEquals(54, Lookup.radiusNm(100_000.0))
    }

    @Test fun deadReckoningMovesAlongTrack() {
        val ac = Aircraft("x", "T1", null, null, null, null, 30000, false, 360.0, 90.0, 0, LatLon(13.0, 77.0), 0.0)
        val p = assertNotNull(Lookup.deadReckon(ac, 10.0))
        assertTrue(p.lon > 77.0 && kotlin.math.abs(p.lat - 13.0) < 1e-4)
        assertEquals(1852.0, Geo.distance(ac.pos!!, p), 40.0)   // 360 kt for 10 s is about 1 nm
        assertEquals(ac.pos, Lookup.deadReckon(ac.copy(onGround = true), 10.0))
    }

    @Test fun parsesAdsbFiStyleBodies() {
        val body = """{"now":1.0,"aircraft":[{"hex":"801607","flight":"AXB1066 ","r":"VT-BXD","t":"B38M","desc":"BOEING 737 MAX 8","alt_baro":16350,"gs":348.0,"track":133.6,"lat":13.5,"lon":77.1}],"resultCount":1}"""
        val l = Adsb.parse(body)
        assertEquals(1, l.size)
        assertEquals("AXB1066", l[0].callsign)
        assertEquals("BOEING 737 MAX 8", l[0].desc)
    }

    // real files from vrs-standing-data.adsb.lol and api.adsbdb.com, trimmed
    private fun standing(cs: String, a: String, b: String, c: String? = null): String {
        val ap = mapOf(
            "PNQ" to ("Pune Airport" to (18.5821 to 73.919701)), "BLR" to ("Bengaluru International Airport" to (13.1979 to 77.706299)),
            "HYD" to ("Rajiv Gandhi International Airport" to (17.231318 to 78.429855)), "PAT" to ("Patna" to (25.5913 to 85.088)),
        )
        fun j(code: String) = ap.getValue(code).let { (n, ll) -> """{"name":"$n","icao":"X","iata":"$code","location":"$n","countryiso2":"IN","lat":${ll.first},"lon":${ll.second}}""" }
        return """{"callsign":"$cs","airport_codes":"x","_airports":[${listOfNotNull(a, b, c).joinToString(",") { j(it) }}]}"""
    }

    private fun plane(from: LatLon, brgFromBlr: Double, km: Double, track: Double, alt: Int, vs: Int) = Aircraft(
        hex = "800000", callsign = "X", reg = null, type = "B38M", desc = null, category = null,
        altFt = alt, onGround = false, gsKt = 176.0, track = track, vsFpm = vs,
        pos = Geo.destination(from, brgFromBlr, km * 1000.0), seenPosSec = 1.0,
    )

    @Test fun standingRouteKeepsOrder() {
        val r = assertNotNull(Lookup.parseStandingRoute(standing("AXB2840", "PNQ", "BLR")))
        assertEquals("PNQ", r.origin?.code)
        assertEquals("BLR", r.destination?.code)
    }

    @Test fun arrivalIntoBlrRejectsReversedRoute() {
        // AXB2840 on final into BLR, 19 km west, descending
        val ac = plane(Blr.arp, 270.0, 19.0, track = 89.0, alt = 5725, vs = -700)
        assertNotNull(Lookup.legFor(Lookup.parseStandingRoute(standing("AXB2840", "PNQ", "BLR"))!!, ac))
        assertNull(Lookup.legFor(Lookup.parseStandingRoute(standing("AXB2840", "BLR", "PAT"))!!, ac))
    }

    @Test fun departureFromBlrRejectsReversedRoute() {
        val ac = plane(Blr.arp, 60.0, 12.0, track = 40.0, alt = 6500, vs = 2500)
        assertNotNull(Lookup.legFor(Lookup.parseStandingRoute(standing("AXB2841", "BLR", "HYD"))!!, ac))
        assertNull(Lookup.legFor(Lookup.parseStandingRoute(standing("AXB2841", "HYD", "BLR"))!!, ac))
    }

    @Test fun cruisingFlyingAwayFromDestinationIsRejected() {
        val mid = Geo.destination(Blr.arp, 0.0, 200_000.0)
        val away = Aircraft("1", "X", null, null, null, null, 36000, false, 450.0, 180.0, 0, mid, 1.0)
        val r = Lookup.parseStandingRoute(standing("A", "BLR", "PAT"))!!
        // heading south, back towards BLR: the schedule is listed the other way round, so the direction is flipped and flagged
        val flipped = assertNotNull(Lookup.legFor(r, away))
        assertEquals("PAT", flipped.origin?.code)
        assertEquals("BLR", flipped.destination?.code)
        assertTrue(flipped.inferred)
        val ok = assertNotNull(Lookup.legFor(r, away.copy(track = 10.0)))
        assertEquals("BLR", ok.origin?.code)
        assertTrue(!ok.inferred)
    }

    @Test fun multiStopPicksTheMatchingLeg() {
        val ac = plane(Blr.arp, 270.0, 19.0, track = 89.0, alt = 5725, vs = -700)
        val leg = assertNotNull(Lookup.legFor(Lookup.parseStandingRoute(standing("A", "PAT", "PNQ", "BLR"))!!, ac))
        assertEquals("PNQ", leg.origin?.code)
        assertEquals("BLR", leg.destination?.code)
    }

    @Test fun parsesOpenSkyStates() {
        // real row from opensky-network.org/api/states/all, trimmed
        val body = """{"time":1795363209,"states":[["801643","AXB1235 ","India",1795363205,1795363209,76.9923,28.5785,1089.66,false,135.76,242.46,12.03,null,1112.52,"0515",false,0],["801657","AIC8TV  ","India",1795362953,1795362995,null,null,3787.14,false,1.8,247.5,null,null,null,"0506",false,0]]}"""
        val l = Adsb.parseOpenSky(body)
        assertEquals(1, l.size) // the row without a position is dropped
        val a = l.single()
        assertEquals("AXB1235", a.callsign)
        assertEquals(3650, a.altFt) // geometric altitude 1112.52 m
        assertEquals(264.0, a.gsKt!!, 1.0)
        assertEquals(2368, a.vsFpm)
        assertEquals(4.0, a.seenPosSec!!, 0.01)
        assertNull(a.type)
    }

    @Test fun viewRadiusIsNotCapped() {
        assertEquals(1350, Lookup.viewRadiusNm(1350 * 1852.0))
        assertEquals(250, Lookup.radiusNm(1350 * 1852.0))
    }

    @Test fun rejectsStaleScheduleForCochinToAhmedabadFlight() {
        // IGO673W: schedule data says BLR to Varanasi (Patna stands in for it here), but FR24 had it as COK-AMD, over the Kerala coast at FL327 heading 335
        val ac = Aircraft("8018e0", "IGO673W", "VT-NOG", "A21N", null, null, 32725, false, 454.0, 335.0, 0, LatLon(12.197, 75.244), 1.0)
        val sched = Lookup.parseStandingRoute(standing("IGO673W", "BLR", "PAT"))!!
        assertNull(Lookup.legFor(sched, ac))
        assertNull(Lookup.legFor(sched.copy(stops = emptyList()), ac))
    }
}
