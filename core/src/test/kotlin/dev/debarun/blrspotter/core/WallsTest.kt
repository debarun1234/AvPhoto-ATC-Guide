package dev.debarun.blrspotter.core

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WallsTest {
    private fun ll(x: Double, y: Double) = Blr.local.toLatLon(Xy(x, y))
    // rectangle fence 6 km x 2 km around the airport centre
    private val ring = listOf(ll(-3000.0, -1000.0), ll(3000.0, -1000.0), ll(3000.0, 1000.0), ll(-3000.0, 1000.0), ll(-3000.0, -1000.0))
    private val wall = Walls(listOf(ring), 4.0)
    private val spec = AircraftDb.narrow

    @Test fun groundAircraftBehindTallWallIsHidden() {
        val v = wall.visibleFraction(ll(-3100.0, 0.0), EYE_HEIGHT_M, ll(-2300.0, 0.0), 0.0, spec.heightM)
        assertEquals(0.0, v, 1e-9)
    }

    @Test fun climbingAircraftClearsTheWallFromFarEnough() {
        // viewer 100 m outside, aircraft 800 m away and 30..42 m up: grazing line is ~21 m there
        val v = wall.visibleFraction(ll(-3100.0, 0.0), EYE_HEIGHT_M, ll(-2300.0, 0.0), 30.0, 42.0)
        assertEquals(1.0, v, 1e-9)
    }

    @Test fun partlyVisibleWhenTheTopPokesAbove() {
        // grazing height 20.8 m; aircraft spans 15..27 m, so (27 - 20.8) / 12 is visible
        val v = wall.visibleFraction(ll(-3100.0, 0.0), EYE_HEIGHT_M, ll(-2300.0, 0.0), 15.0, 27.0)
        assertEquals((27.0 - 20.8) / 12.0, v, 0.01)
    }

    @Test fun standingOnAFlyoverClearsTheWall() {
        val v = wall.visibleFraction(ll(-3010.0, 0.0), EYE_HEIGHT_M + ELEVATED_DECK_M, ll(-2300.0, 0.0), 0.0, spec.heightM)
        assertEquals(1.0, v, 1e-9)
    }

    @Test fun noCrossingMeansNoWall() {
        val v = wall.visibleFraction(ll(-5000.0, 3000.0), EYE_HEIGHT_M, ll(-5000.0, 2000.0), 0.0, spec.heightM)
        assertEquals(1.0, v, 1e-9)
    }

    @Test fun zeroHeightDisablesTheCheck() {
        val w = Walls(listOf(ring), 0.0)
        assertEquals(1.0, w.visibleFraction(ll(-3100.0, 0.0), EYE_HEIGHT_M, ll(-2300.0, 0.0), 0.0, 12.0), 1e-9)
    }

    @Test fun blockedOverrideDropsASpotAndConfirmedIgnoresTheWall() {
        val t = Instant.parse("2026-11-22T12:05:00Z")
        val req = ShotRequest(Flow.WEST, setOf(Side.NORTH, Side.SOUTH), Shot.TOUCHDOWN, LightPref.FRONT, Lens.default, spec, listOf(t), walls = wall)
        val here = ll(-3500.0, -1500.0)
        assertNull(SpotEngine.evaluate(Candidate(here, viewOverride = false), req))
        val plain = SpotEngine.evaluate(Candidate(here), req.copy(walls = null))
        val confirmed = SpotEngine.evaluate(Candidate(here, viewOverride = true), req)
        assertTrue(confirmed?.viewConfirmed == true)
        assertEquals(plain?.score, confirmed?.score)
    }

    @Test fun wallLowersOrRemovesSpotsNeverRaisesThem() {
        val t = Instant.parse("2026-11-22T12:05:00Z")
        val base = ShotRequest(Flow.WEST, setOf(Side.NORTH, Side.SOUTH), Shot.ROTATION, LightPref.SIDE, Lens.default, spec, listOf(t))
        val withWall = base.copy(walls = Walls(listOf(ring), 4.0))
        val grid = SpotEngine.gridCandidates(radiusM = 6000.0, stepM = 250.0)
        var checked = 0
        for (c in grid) {
            val a = SpotEngine.evaluate(c, base) ?: continue
            val b = SpotEngine.evaluate(c, withWall)
            if (b != null) assertTrue(b.score <= a.score, "${b.score} > ${a.score}")
            checked++
        }
        assertTrue(checked > 100)
    }

    @Test fun lowFinalSubjectsSitAroundOneHundredFeet() {
        for (flow in Flow.entries) for (side in Side.entries) {
            val subs = Shot.LOW_FINAL.subjects(Blr.runway(side), flow)
            assertTrue(subs.all { it.alongM < 0 }, "all before the threshold")
            assertTrue(subs.all { it.heightM * 3.28084 in 80.0..140.0 }, subs.map { it.heightM * 3.28084 }.toString())
        }
    }

    @Test fun lowFinalSpotLiesNearTheExtendedCentreline() {
        val t = Instant.parse("2026-11-22T00:45:00Z")
        val req = ShotRequest(Flow.EAST, setOf(Side.NORTH, Side.SOUTH), Shot.LOW_FINAL, LightPref.FRONT, Lens.default, spec, listOf(t))
        val best = assertNotNull(SpotEngine.rank(SpotEngine.gridCandidates(radiusM = 4000.0, stepM = 100.0, keepOutM = 150.0), req, 1).firstOrNull())
        assertTrue(best.subjectDistM < 900, "close to the aircraft: ${best.subjectDistM}")
        assertTrue(best.score > 30, "score ${best.score}")
    }
}
