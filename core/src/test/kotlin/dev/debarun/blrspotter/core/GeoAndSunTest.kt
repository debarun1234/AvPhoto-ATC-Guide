package dev.debarun.blrspotter.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GeoAndSunTest {
    @Test fun runwaysAreFourKmAndRunEastWest() {
        for (r in Blr.runways) {
            assertTrue(abs(r.lengthM - 4000) < 40, "length ${r.lengthM}")
            assertTrue(abs(r.heading09 - 90.5) < 0.6, "heading ${r.heading09}")
        }
        val sep = Geo.distance(Blr.north.low.threshold, Blr.south.low.threshold)
        assertTrue(sep in 1800.0..2100.0, "runway separation $sep")
        assertTrue(Blr.north.low.threshold.lat > Blr.south.low.threshold.lat, "north must be north")
    }

    @Test fun bearingMath() {
        assertEquals(10.0, Geo.angDiff(355.0, 5.0), 1e-9)
        assertEquals(180.0, Geo.angDiff(0.0, 180.0), 1e-9)
        assertEquals(-10.0, Geo.signedDiff(355.0, 5.0), 1e-9)
        val p = Geo.destination(Blr.arp, 92.0, 3000.0)
        assertEquals(3000.0, Geo.distance(Blr.arp, p), 0.5)
        assertEquals(92.0, Geo.bearing(Blr.arp, p), 0.05)
    }

    @Test fun localPlaneRoundTrip() {
        val q = LatLon(13.21, 77.74)
        val back = Blr.local.toLatLon(Blr.local.toXy(q))
        assertEquals(q.lat, back.lat, 1e-9)
        assertEquals(q.lon, back.lon, 1e-9)
    }

    // Reference values: ephem (JPL-grade ephemeris), geometric elevation, no refraction.
    @Test fun sunPositionMatchesEphemeris() {
        val cases = listOf(
            Triple("2026-11-22T00:30:00Z", 109.340, -5.686),
            Triple("2026-11-22T01:00:00Z", 110.959, 1.167),
            Triple("2026-11-22T06:00:00Z", 165.275, 55.557),
            Triple("2026-11-22T11:30:00Z", 246.259, 10.253),
            Triple("2026-06-21T12:00:00Z", 290.861, 16.731),
            Triple("2026-03-20T00:15:00Z", 87.828, -10.218),
        )
        for ((t, az, el) in cases) {
            val p = Sun.position(Instant.parse(t), Blr.arp)
            assertTrue(Geo.angDiff(p.azimuth, az) < 0.3, "$t az ${p.azimuth} vs $az")
            assertTrue(abs(p.elevation - el) < 0.3, "$t el ${p.elevation} vs $el")
        }
    }

    @Test fun lightWindowsMatchEphemeris() {
        val d = Sun.day(LocalDate.of(2026, 11, 22), Blr.zone, Blr.arp)
        fun within(a: Instant?, ref: String) {
            assertNotNull(a)
            val diff = abs(Duration.between(a, Instant.parse(ref)).seconds)
            assertTrue(diff < 120, "$a vs $ref ($diff s)")
        }
        within(d.sunrise, "2026-11-22T00:51:13Z")
        within(d.sunset, "2026-11-22T12:19:09Z")
        val gm = d.window(Sun.Kind.GOLDEN_MORNING)!!
        within(gm.start, "2026-11-22T00:37:21Z"); within(gm.end, "2026-11-22T01:21:22Z")
        val ge = d.window(Sun.Kind.GOLDEN_EVENING)!!
        within(ge.start, "2026-11-22T11:48:59Z"); within(ge.end, "2026-11-22T12:33:01Z")
    }
}
