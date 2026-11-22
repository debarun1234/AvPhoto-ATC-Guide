package dev.debarun.blrspotter.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WeatherOsmTest {
    @Test fun parsesLiveMetarShape() {
        val body = """[{"icaoId":"VOBL","reportTime":"2026-11-22T10:00:00.000Z","temp":28,"dewp":10,"wdir":60,"wspd":5,
            "visib":"6+","rawOb":"METAR VOBL 221000Z 06005KT 8000 NSC 28/10 Q1017 NOSIG","cover":"CLR"}]"""
        val m = assertNotNull(Weather.parseMetar(body))
        assertEquals(60, m.windDir); assertEquals(5, m.windKt); assertEquals(6.0, m.visKm)
        assertEquals(Instant.parse("2026-11-22T10:00:00Z"), m.time)
        val vrb = Weather.parseMetar("""[{"rawOb":"METAR VOBL","wdir":"VRB","wspd":3}]""")!!
        assertEquals(null, vrb.windDir)
    }

    @Test fun parsesForecast() {
        val body = """{"hourly":{"time":["2026-11-22T00:00","2026-11-22T01:00"],"wind_speed_10m":[4.0,6.5],
            "wind_direction_10m":[70,80],"cloud_cover":[10,40],"cloud_cover_low":[0,20]}}"""
        val l = Weather.parseForecast(body)
        assertEquals(2, l.size)
        assertEquals(Instant.parse("2026-11-21T18:30:00Z"), l[0].time)   // IST is UTC+5:30
        assertEquals(Instant.parse("2026-11-21T19:30:00Z"), Weather.nearest(l, Instant.parse("2026-11-21T19:20:00Z"))!!.time)
    }

    private val overpass = """{"elements":[
      {"type":"way","id":1,"tags":{"highway":"tertiary","name":"Approach Rd"},"geometry":[
        {"lat":13.1900,"lon":77.640},{"lat":13.1900,"lon":77.650}]},
      {"type":"way","id":2,"tags":{"highway":"service","access":"private"},"geometry":[
        {"lat":13.1900,"lon":77.650},{"lat":13.1900,"lon":77.655}]},
      {"type":"way","id":3,"tags":{"highway":"residential"},"geometry":[
        {"lat":13.1905,"lon":77.700},{"lat":13.1905,"lon":77.702}]},
      {"type":"way","id":4,"tags":{"aeroway":"aerodrome"},"geometry":[
        {"lat":13.18,"lon":77.68},{"lat":13.18,"lon":77.74},{"lat":13.22,"lon":77.74},{"lat":13.22,"lon":77.68},{"lat":13.18,"lon":77.68}]}
    ]}"""

    @Test fun roadsOutsideTheFenceAreKept() {
        val snap = Osm.parse(overpass)
        assertEquals(3, snap.roads.size)
        assertEquals(1, snap.aerodrome.size)
        val c = Osm.candidates(snap, radiusM = 9000.0, keepOutM = 300.0, stepM = 100.0)
        assertTrue(c.isNotEmpty())
        assertTrue(c.all { it.roadName == "Approach Rd" }, "private service road and in-fence road must be dropped")
        assertTrue(c.all { it.pos.lon < 77.68 }, "nothing inside the aerodrome polygon")
    }
}
