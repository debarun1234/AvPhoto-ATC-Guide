package dev.debarun.blrspotter.core

import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SpotBriefTest {
    private val snap = Osm.parse(
        """{"elements":[
          {"type":"node","id":1,"lat":13.1860,"lon":77.6900,"tags":{"name":"Sadahalli","place":"village"}},
          {"type":"node","id":2,"lat":13.2500,"lon":77.7100,"tags":{"name":"Devanahalli","place":"town"}},
          {"type":"way","id":10,"tags":{"highway":"tertiary","name":"Sadahalli Main Road"},"geometry":[{"lat":13.1858,"lon":77.6940},{"lat":13.1858,"lon":77.6950}]},
          {"type":"way","id":11,"tags":{"highway":"residential"},"geometry":[{"lat":13.1857,"lon":77.6941},{"lat":13.1857,"lon":77.6948}]}
        ]}""",
    )

    private fun req(shot: Shot): ShotRequest {
        val t0 = ZonedDateTime.of(2026, 11, 23, 6, 10, 0, 0, Blr.zone).toInstant()
        return ShotRequest(Flow.EAST, setOf(Side.SOUTH), shot, LightPref.FRONT, Lens("5x", 111.0), AircraftDb.representative(AircraftClass.NARROWBODY), listOf(t0, t0.plusSeconds(1200), t0.plusSeconds(2400)))
    }

    @Test fun placesAreParsedAndFound() {
        assertEquals(2, snap.places.size)
        val (p, d) = assertNotNull(snap.nearestPlace(LatLon(13.1857, 77.6941)))
        assertEquals("Sadahalli", p.name)
        assertTrue(d < 500)
    }

    @Test fun unnamedLaneIsNamedAfterTheRoadBesideIt() {
        val r = req(Shot.TOUCHDOWN)
        val c = Candidate(LatLon(13.1857, 77.6944), roadName = null, highway = "residential")
        val spot = assertNotNull(SpotEngine.evaluate(c, r))
        val b = SpotBrief.of(spot, r, snap)
        assertEquals("Lane next to Sadahalli Main Road", b.title)
        assertTrue(b.coords.startsWith("13.18570°N"), b.coords)
    }

    @Test fun describesPositionDirectionAndFrame() {
        val r = req(Shot.TOUCHDOWN)
        val c = Candidate(LatLon(13.18579, 77.69410), roadName = "Sadahalli Main Road", highway = "tertiary")
        val spot = assertNotNull(SpotEngine.evaluate(c, r))
        val b = SpotBrief.of(spot, r, snap, wallM = 13 * 0.3048)
        println(b)
        assertTrue(b.where.contains("south of RWY 09R"), b.where)       // the south runway, spot is south of it
        assertTrue(b.where.contains("(near Sadahalli)"), b.where)
        assertTrue(b.look.startsWith("Face "), b.look)
        assertTrue(b.frame.contains("A320") || b.frame.contains("narrow", true) || b.frame.contains("fills about"), b.frame)
        assertTrue(b.view.contains("13 ft"), b.view)
    }
}
