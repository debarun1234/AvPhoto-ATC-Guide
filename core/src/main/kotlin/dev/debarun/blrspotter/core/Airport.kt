package dev.debarun.blrspotter.core

import java.time.ZoneId
import kotlin.math.tan

/** Which way aircraft are moving: EAST = runway 09 in use, WEST = runway 27 in use. */
enum class Flow(val runwayNumber: String, val label: String) {
    EAST("09", "East flow · RWY 09"),
    WEST("27", "West flow · RWY 27");

    val opposite get() = if (this == EAST) WEST else EAST
}

enum class Side(val label: String) { NORTH("North runway"), SOUTH("South runway") }

data class RunwayEnd(val ident: String, val threshold: LatLon)

class Runway(val side: Side, val low: RunwayEnd, val high: RunwayEnd) {
    /** True bearing from the 09 end to the 27 end: about 090.5 deg true (the "092" in the runway name is magnetic). */
    val heading09: Double = Geo.bearing(low.threshold, high.threshold)
    val lengthM: Double = Geo.distance(low.threshold, high.threshold)

    fun headingOf(flow: Flow): Double =
        if (flow == Flow.EAST) heading09 else Geo.norm360(heading09 + 180.0)

    /** Threshold where aircraft touch down (and begin their take-off roll) for [flow]. */
    fun nearEnd(flow: Flow): RunwayEnd = if (flow == Flow.EAST) low else high
    fun farEnd(flow: Flow): RunwayEnd = if (flow == Flow.EAST) high else low
    fun identOf(flow: Flow): String = nearEnd(flow).ident
}

/**
 * Kempegowda International Airport, Bengaluru (VOBL / BLR).
 * Threshold coordinates from published airport data (AIP-derived); both runways are 4,000 m
 * and parallel, aligned 092/272 magnetic (about 090.5/270.5 true). 09L/27R is the north runway, 09R/27L the south.
 */
object Blr {
    val arp = LatLon(13.1979, 77.7063)
    val zone: ZoneId = ZoneId.of("Asia/Kolkata")
    const val ELEVATION_FT = 3000.0
    const val ELEVATION_M = 914.4

    val north = Runway(
        Side.NORTH,
        RunwayEnd("09L", LatLon(13.207164, 77.686073)),
        RunwayEnd("27R", LatLon(13.206847, 77.722969)),
    )
    val south = Runway(
        Side.SOUTH,
        RunwayEnd("09R", LatLon(13.189734, 77.689980)),
        RunwayEnd("27L", LatLon(13.189414, 77.726875)),
    )
    val runways = listOf(north, south)
    fun runway(side: Side) = if (side == Side.NORTH) north else south

    val local = Geo.Local(arp)
}

/** A point on an aircraft's path that a photographer could be aiming at. */
data class Subject(
    val pos: LatLon,
    val heightM: Double,
    val headingDeg: Double,
    /** Metres from the landing/take-off threshold along the runway direction (negative = before it). */
    val alongM: Double,
)

enum class MovementKind { ARRIVAL, DEPARTURE }

/**
 * The four moments worth planning for. [targetAspect] is the ideal angle between the aircraft's
 * heading and the line from the aircraft to the camera: 0 = nose-on, 90 = broadside.
 */
enum class Shot(
    val label: String,
    val blurb: String,
    val kind: MovementKind,
    val targetAspect: Double,
    val sigma: Double,
) {
    HEAD_ON_APPROACH("Head-on approach", "Arrivals, nose-on down the glide path", MovementKind.ARRIVAL, 8.0, 30.0),
    LOW_FINAL("Low final (~100 ft)", "Arrivals about 100 ft up, 200 to 500 m before the threshold", MovementKind.ARRIVAL, 25.0, 35.0),
    TOUCHDOWN("Touchdown", "Arrivals, three-quarter front at the threshold", MovementKind.ARRIVAL, 35.0, 28.0),
    ROTATION("Rotation", "Departures, three-quarter side as the nose lifts", MovementKind.DEPARTURE, 60.0, 30.0),
    CLIMB_OUT("Climb-out", "Departures, nose-on beyond the runway end", MovementKind.DEPARTURE, 12.0, 30.0);

    fun subjects(rwy: Runway, flow: Flow): List<Subject> {
        val thr = rwy.nearEnd(flow).threshold
        val hdg = rwy.headingOf(flow)
        val glide = tan(Geo.rad(3.0))
        fun at(s: Double, h: Double) = Subject(Geo.destination(thr, hdg, s), h, hdg, s)
        return when (this) {
            HEAD_ON_APPROACH -> (1000..6000 step 250).map { d -> at(-d.toDouble(), 15.0 + d * glide) }
            // 3 degree glide path crossing the threshold at 15 m (50 ft): 100 ft (30 m) is about 290 m out
            LOW_FINAL -> (200..500 step 50).map { d -> at(-d.toDouble(), 15.0 + d * glide) }
            TOUCHDOWN -> (-100..700 step 100).map { s ->
                at(s.toDouble(), if (s < 0) 15.0 + (-s) * glide else 0.0)
            }
            ROTATION -> (1500..3000 step 250).map { s -> at(s.toDouble(), maxOf(0.0, (s - 2800) * 0.06)) }
            CLIMB_OUT -> (3600..8500 step 300).map { s -> at(s.toDouble(), maxOf(0.0, (s - 2900) * 0.09)) }
        }
    }
}
