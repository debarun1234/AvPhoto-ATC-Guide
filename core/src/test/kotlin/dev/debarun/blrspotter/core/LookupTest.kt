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
}
