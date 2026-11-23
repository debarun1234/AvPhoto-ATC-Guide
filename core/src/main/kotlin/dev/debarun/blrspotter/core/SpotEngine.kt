package dev.debarun.blrspotter.core

import java.time.Instant
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class LightPref(val label: String, val blurb: String) {
    FRONT("Front light", "Sun behind you"),
    SIDE("Side light", "Dramatic relief"),
    BACK("Backlit", "Silhouette or rim light"),
}

/** A place a photographer could stand. */
data class Candidate(
    val pos: LatLon,
    val roadName: String? = null,
    val highway: String? = null,
    val publicRoad: Boolean = true,
    /** Height of the standing surface above the ground beside it (flyover or bridge deck), metres. */
    val elevatedM: Double = 0.0,
    /** On-site check by the photographer: true = view confirmed, false = view blocked, null = not checked. */
    val viewOverride: Boolean? = null,
)

data class ShotRequest(
    val flow: Flow,
    val sides: Set<Side>,
    val shot: Shot,
    val light: LightPref,
    val lens: Lens,
    val aircraft: AircraftSpec,
    /** Instants over which the light is averaged (start, middle, end of the chosen slot). */
    val sunTimes: List<Instant>,
    /** Closest allowed distance to the subject, metres. */
    val minSubjectDistM: Double = 150.0,
    /** Boundary wall used for the sight-line check; null skips the check. */
    val walls: Walls? = null,
)

data class ScoredSpot(
    val pos: LatLon,
    val roadName: String?,
    val highway: String?,
    val publicRoad: Boolean,
    val score: Int,
    val lightScore: Int,
    val angleScore: Int,
    val sizeScore: Int,
    val side: Side,
    val runwayIdent: String,
    val subjectDistM: Double,
    val lookBearing: Double,
    val aspectDeg: Double,
    val fillPct: Int,
    val subjectAlongM: Double,
    val elevationDeg: Double,
    val sunAzimuth: Double,
    val sunElevation: Double,
    /** Unrounded blend of the factors, used only to order spots whose rounded scores tie. */
    val raw: Double = 0.0,
    /** Share of the aircraft's height visible over the boundary wall, percent. */
    val viewPct: Int = 100,
    val viewConfirmed: Boolean = false,
    /** Plain-language directions for this spot. Filled in after ranking, once place names are known. */
    val brief: SpotBrief? = null,
)

object SpotEngine {
    /** Below this share of the aircraft visible over the wall, a position is treated as blocked. */
    const val MIN_VISIBLE = 0.3

    private fun gauss(dx: Double, sigma: Double) = exp(-(dx * dx) / (2 * sigma * sigma))

    internal fun lightScore(look: Double, sunAz: Double, pref: LightPref): Double {
        val phi = Geo.angDiff(look, sunAz)  // 180 = sun directly behind the camera
        val r = Geo.rad(phi)
        return when (pref) {
            LightPref.FRONT -> ((1 - cos(r)) / 2).pow(1.5)
            LightPref.BACK -> ((1 + cos(r)) / 2).pow(1.5)
            LightPref.SIDE -> (1 + cos(2 * (r - Math.PI / 2))) / 2
        }
    }

    /** Projected width of the airframe as seen from [aspect] degrees off the nose. */
    internal fun apparentExtent(spec: AircraftSpec, aspect: Double): Double {
        val a = Geo.rad(aspect)
        return abs(spec.lengthM * sin(a)) + abs(spec.spanM * cos(a)) * 0.9
    }

    internal fun sizeScore(fill: Double): Double = when {
        fill < 0.04 -> 0.0
        fill < 0.20 -> (fill - 0.04) / 0.16
        fill <= 0.75 -> 1.0
        fill <= 1.0 -> 1.0 - (fill - 0.75) / 0.25 * 0.6
        fill <= 1.2 -> 0.4 * (1.2 - fill) / 0.2
        else -> 0.0
    }

    private fun comfortScore(elevDeg: Double) = when {
        elevDeg <= 30 -> 1.0
        elevDeg >= 70 -> 0.2
        else -> 1.0 - (elevDeg - 30) / 40.0 * 0.8
    }

    /** Best result for a single standing position, or null if nothing workable. */
    fun evaluate(c: Candidate, req: ShotRequest): ScoredSpot? {
        if (c.viewOverride == false) return null
        val suns = req.sunTimes.map { Sun.position(it, Blr.arp) }
        var best: ScoredSpot? = null
        var bestRaw = -1.0
        for (side in req.sides) {
            val rwy = Blr.runway(side)
            for (s in req.shot.subjects(rwy, req.flow)) {
                val d = Geo.distance(c.pos, s.pos)
                if (d < req.minSubjectDistM || d > 9000) continue
                val look = Geo.bearing(c.pos, s.pos)
                val aspect = Geo.angDiff(Geo.bearing(s.pos, c.pos), s.headingDeg)
                val angle = gauss(aspect - req.shot.targetAspect, req.shot.sigma)
                val ext = apparentExtent(req.aircraft, aspect)
                val fill = ext / req.lens.coverageM(d)
                val size = sizeScore(fill)
                val light = suns.map { lightScore(look, it.azimuth, req.light) }.average()
                val elev = Geo.deg(atan(s.heightM / d))
                val comfort = comfortScore(elev)
                val base = exp(
                    0.40 * ln(light + 0.02) + 0.30 * ln(angle + 0.02) +
                        0.22 * ln(size + 0.02) + 0.08 * ln(comfort + 0.02)
                )
                if (base <= bestRaw) continue   // the wall can only lower a score, so skip the sight-line maths
                var vis = 1.0
                val walls = req.walls
                if (walls != null && c.viewOverride != true) {
                    vis = walls.visibleFraction(c.pos, EYE_HEIGHT_M + c.elevatedM, s.pos, s.heightM, s.heightM + req.aircraft.heightM)
                    if (vis < MIN_VISIBLE) continue
                }
                val raw = base * vis.pow(1.5)
                if (raw > bestRaw) {
                    bestRaw = raw
                    val mid = suns[suns.size / 2]
                    best = ScoredSpot(
                        pos = c.pos, roadName = c.roadName, highway = c.highway, publicRoad = c.publicRoad,
                        score = (raw * 100).roundToInt().coerceIn(0, 100),
                        lightScore = (light * 100).roundToInt(),
                        angleScore = (angle * 100).roundToInt(),
                        sizeScore = (size * 100).roundToInt(),
                        side = side, runwayIdent = rwy.identOf(req.flow),
                        subjectDistM = d, lookBearing = look, aspectDeg = aspect,
                        fillPct = (fill * 100).roundToInt(), subjectAlongM = s.alongM,
                        elevationDeg = elev, sunAzimuth = mid.azimuth, sunElevation = mid.elevation,
                        raw = raw, viewPct = (vis * 100).roundToInt(), viewConfirmed = c.viewOverride == true,
                    )
                }
            }
        }
        return best
    }

    /** Score every candidate, then keep the best [n] that are at least [minSepM] apart. */
    fun rank(cands: List<Candidate>, req: ShotRequest, n: Int = 8, minSepM: Double = 450.0): List<ScoredSpot> =
        select(cands.mapNotNull { evaluate(it, req) }, n, minSepM)

    /** Best [n] of already scored spots, at least [minSepM] apart. */
    fun select(scored: List<ScoredSpot>, n: Int = 8, minSepM: Double = 450.0): List<ScoredSpot> {
        val ordered = scored.sortedWith(compareByDescending<ScoredSpot> { it.score }.thenByDescending { it.raw })
        val out = ArrayList<ScoredSpot>()
        for (s in ordered) {
            if (out.size >= n) break
            if (out.none { Geo.distance(it.pos, s.pos) < minSepM }) out.add(s)
        }
        return out
    }

    /** Evenly spaced positions on a ring-free grid around the airport, for use when no road data exists. */
    fun gridCandidates(radiusM: Double = 6000.0, stepM: Double = 150.0, keepOutM: Double = 300.0): List<Candidate> {
        val out = ArrayList<Candidate>()
        var x = -radiusM
        while (x <= radiusM) {
            var y = -radiusM
            while (y <= radiusM) {
                val p = Xy(x, y)
                if (kotlin.math.hypot(x, y) <= radiusM && RunwayZone.distToRunways(p) >= keepOutM) {
                    out.add(Candidate(Blr.local.toLatLon(p), publicRoad = false))
                }
                y += stepM
            }
            x += stepM
        }
        return out
    }
}

object RunwayZone {
    private val segs: List<Pair<Xy, Xy>> = Blr.runways.map {
        Blr.local.toXy(it.low.threshold) to Blr.local.toXy(it.high.threshold)
    }

    fun distToRunways(p: Xy): Double = segs.minOf { Geo.distToSegment(p, it.first, it.second) }
}
