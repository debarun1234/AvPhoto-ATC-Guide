package dev.debarun.blrspotter.core

import java.io.File
import java.time.ZonedDateTime
import java.util.zip.GZIPInputStream
import kotlin.test.Test
import kotlin.test.assertTrue

/** Runs the planner on the OpenStreetMap snapshot that ships in the app and checks every pick is near the runways. */
class NearAirportTest {
    private val dir = listOf(File("../app/src/main/assets/osm"), File("app/src/main/assets/osm")).firstOrNull { it.isDirectory }

    private fun snapshot(): OsmSnapshot? {
        val d = dir ?: return null
        val parts = listOf("airfield.json.gz", "places.json.gz", "roads.json.gz").map { n ->
            GZIPInputStream(File(d, n).inputStream()).bufferedReader().use { it.readText() }
        }
        return Osm.parse(*parts.toTypedArray())
    }

    @Test fun everyShotStaysAroundTheAirfield() {
        val snap = snapshot() ?: return
        val zone = 1000.0
        val cands = Osm.candidates(snap, 9000.0, 300.0, 80.0, zoneM = zone)
        assertTrue(cands.size > 100, "only ${cands.size} places near the runways")
        assertTrue(cands.all { RunwayZone.distToRunways(Blr.local.toXy(it.pos)) <= zone + 1.0 })
        val t0 = ZonedDateTime.of(2026, 11, 24, 6, 10, 0, 0, Blr.zone).toInstant()
        val suns = listOf(t0, t0.plusSeconds(1200), t0.plusSeconds(2400))
        for (flow in Flow.values()) for (shot in Shot.values()) for (light in LightPref.values()) {
            val req = ShotRequest(flow, setOf(Side.NORTH, Side.SOUTH), shot, light, Lens.default, AircraftDb.representative(AircraftClass.NARROWBODY), suns, walls = Walls(snap.aerodrome, 13 * 0.3048))
            val spots = SpotEngine.rank(cands, req, 8)
            println("${flow.name} ${shot.name} ${light.name}: " + spots.take(3).joinToString { "${it.score}@${it.subjectDistM.toInt()}m ${it.roadName ?: "-"}" })
            for (s in spots) assertTrue(RunwayZone.distToRunways(Blr.local.toXy(s.pos)) <= zone + 1.0)
        }
    }
}
