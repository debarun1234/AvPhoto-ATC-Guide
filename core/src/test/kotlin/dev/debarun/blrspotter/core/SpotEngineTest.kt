package dev.debarun.blrspotter.core

import java.time.Instant
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SpotEngineTest {
    private val morning = Instant.parse("2026-11-22T00:45:00Z")   // 06:15 IST  sun ~ 110 deg, low
    private val evening = Instant.parse("2026-11-22T12:05:00Z")   // 17:35 IST  sun ~ 252 deg, low
    private val grid = SpotEngine.gridCandidates(radiusM = 7000.0, stepM = 200.0)

    private fun req(flow: Flow, shot: Shot, t: Instant, light: LightPref = LightPref.FRONT, lens: Lens = Lens.default) =
        ShotRequest(flow, setOf(Side.NORTH, Side.SOUTH), shot, light, lens, AircraftDb.narrow, listOf(t))

    @Test fun headOnApproachFavoursLightFromTheFlowDirection() {
        val eastMorning = SpotEngine.rank(grid, req(Flow.EAST, Shot.HEAD_ON_APPROACH, morning), 1).first()
        val eastEvening = SpotEngine.rank(grid, req(Flow.EAST, Shot.HEAD_ON_APPROACH, evening), 1).first()
        val westEvening = SpotEngine.rank(grid, req(Flow.WEST, Shot.HEAD_ON_APPROACH, evening), 1).first()
        val westMorning = SpotEngine.rank(grid, req(Flow.WEST, Shot.HEAD_ON_APPROACH, morning), 1).first()
        // nose-on needs the sun behind you, i.e. the sun in the direction the aircraft is heading
        assertTrue(eastMorning.lightScore > eastEvening.lightScore, "${eastMorning.lightScore} vs ${eastEvening.lightScore}")
        assertTrue(westEvening.lightScore > westMorning.lightScore, "${westEvening.lightScore} vs ${westMorning.lightScore}")
        assertTrue(eastMorning.lightScore >= 85, "light ${eastMorning.lightScore}")
        // east flow: aircraft come from the west, so the camera stands west of the 09 thresholds, looking west
        assertTrue(eastMorning.pos.lon < Blr.north.low.threshold.lon, "lon ${eastMorning.pos.lon}")
        assertTrue(Geo.angDiff(eastMorning.lookBearing, 272.0) < 25, "look ${eastMorning.lookBearing}")
        // west flow: camera east of the 27 thresholds, looking east
        assertTrue(westEvening.pos.lon > Blr.north.high.threshold.lon, "lon ${westEvening.pos.lon}")
        assertTrue(Geo.angDiff(westEvening.lookBearing, 92.0) < 25, "look ${westEvening.lookBearing}")
    }

    @Test fun climbOutStandsBeyondTheFarEnd() {
        val r = SpotEngine.rank(grid, req(Flow.EAST, Shot.CLIMB_OUT, morning), 1).first()
        assertTrue(r.pos.lon > Blr.north.high.threshold.lon, "east of the 27 thresholds: ${r.pos.lon}")
        assertTrue(r.score > 40)
    }

    @Test fun backAndSideLightBehaveDifferently() {
        val look = 272.0
        assertTrue(SpotEngine.lightScore(look, 92.0, LightPref.FRONT) > 0.95)   // sun behind the camera
        assertTrue(SpotEngine.lightScore(look, 272.0, LightPref.FRONT) < 0.05)  // straight into the sun
        assertTrue(SpotEngine.lightScore(look, 272.0, LightPref.BACK) > 0.95)
        assertTrue(SpotEngine.lightScore(look, 182.0, LightPref.SIDE) > 0.95)
        assertTrue(SpotEngine.lightScore(look, 92.0, LightPref.SIDE) < 0.05)
    }

    @Test fun framingMathMatchesAFullFrameCamera() {
        // 200 mm on full frame (36 mm wide) covers 108 m at 600 m; an A320 nose-on fills about 30 %
        val cov = Lens.default.coverageM(600.0)
        assertEquals(108.0, cov, 1.0)
        val fill = SpotEngine.apparentExtent(AircraftDb.narrow, 0.0) / cov
        assertTrue(fill in 0.25..0.35, "fill $fill")
        assertTrue(SpotEngine.sizeScore(0.02) == 0.0)
        assertTrue(SpotEngine.sizeScore(0.5) == 1.0)
        assertTrue(SpotEngine.sizeScore(1.5) == 0.0)
        assertTrue(Lens.default.hfovDeg in 9.8..10.8, "hfov ${Lens.default.hfovDeg}")
    }

    @Test fun rankingKeepsSpotsApart() {
        val l = SpotEngine.rank(grid, req(Flow.EAST, Shot.TOUCHDOWN, morning, LightPref.SIDE), 6, 450.0)
        assertEquals(6, l.size)
        for (i in l.indices) for (j in i + 1 until l.size) {
            assertTrue(Geo.distance(l[i].pos, l[j].pos) >= 450.0)
        }
        assertTrue(l.zipWithNext().all { (a, b) -> a.score >= b.score })
        assertNotNull(l.first().runwayIdent)
        assertTrue(abs(l.first().sunAzimuth - 110.0) < 6.0)
    }
}
