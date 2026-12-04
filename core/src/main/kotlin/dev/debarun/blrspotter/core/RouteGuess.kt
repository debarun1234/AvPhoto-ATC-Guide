package dev.debarun.blrspotter.core

import kotlin.math.abs

/** Airports the app knows, loaded from the bundled list (iata, icao, name, city, lat, lon; tab separated). */
object Airports {
    fun parse(tsv: String): List<AirportRef> = tsv.lineSequence().mapNotNull { line ->
        val f = line.split('\t')
        if (f.size < 6) return@mapNotNull null
        val lat = f[4].toDoubleOrNull() ?: return@mapNotNull null
        val lon = f[5].toDoubleOrNull() ?: return@mapNotNull null
        AirportRef(f[0].ifBlank { null }, f[1].ifBlank { null }, f[2].ifBlank { null }, f[3].ifBlank { null }, null, lat, lon)
    }.toList()
}

/**
 * Best guess at a flight's airports when no schedule exists for its callsign (special or alphanumeric callsigns are
 * often missing from schedule data). Only what the aircraft itself shows is used: a descent close to an airport means
 * it is arriving there, a climb away from one means it just left, and a track that begins low next to an airport
 * began there. Anything else is left unknown rather than guessed.
 */
object RouteGuess {
    private const val DESCENT_FPM = -300
    private const val CLIMB_FPM = 500
    private const val MAX_ALT_FT = 15_000
    /** Distance flown per foot of height at a gentle 3 degree profile, in metres, with margin for vectoring. */
    private const val REACH_M_PER_FT = 5.82 * 1.6
    private const val MIN_REACH_M = 25_000.0
    private const val MAX_REACH_M = 80_000.0
    /** On the airfield: the runway ends are about 2 km from the airport reference point at the biggest airports. */
    private const val FIELD_M = 4_500.0
    private const val ROLL_KT = 50.0
    private const val SPEED_TREND_KT = 2.0
    private const val TRACK_START_M = 20_000.0
    private const val TRACK_START_MAX_ALT_FT = 8_000

    /** [previous] is the aircraft's report from the refresh before this one, used to tell a take-off roll from a landing roll. */
    fun infer(ac: Aircraft, trail: List<TrailPoint>, airports: List<AirportRef>, previous: Aircraft? = null): RouteInfo? {
        val pos = ac.pos ?: return null
        if (airports.isEmpty()) return null
        var origin: AirportRef? = null
        var destination: AirportRef? = null

        // rolling on the airfield: speeding up is a take-off, slowing down is a landing; taxiing says nothing
        val gs = ac.gsKt
        val field = nearest(pos, airports)?.takeIf { it.second <= FIELD_M }
        if (field != null && gs != null && gs >= ROLL_KT) {
            val vs = ac.vsFpm ?: 0
            val dGs = previous?.takeIf { it.hex == ac.hex }?.gsKt?.let { gs - it }
            val leaving = vs >= CLIMB_FPM || (dGs != null && dGs >= SPEED_TREND_KT)
            val arriving = vs <= DESCENT_FPM || (dGs != null && dGs <= -SPEED_TREND_KT)
            if (leaving && !arriving) origin = field.first
            if (arriving && !leaving) destination = field.first
        }
        if (ac.onGround && origin == null && destination == null) return null

        val alt = ac.altFt
        val vs = ac.vsFpm
        val trk = ac.track
        if (!ac.onGround && origin == null && destination == null && alt != null && vs != null && alt <= MAX_ALT_FT) {
            val near = nearest(pos, airports)
            if (near != null) {
                val (apt, dist) = near
                val reach = (alt * REACH_M_PER_FT).coerceIn(MIN_REACH_M, MAX_REACH_M)
                // 0 = heading straight at the airport, 180 = straight away from it
                val off = trk?.let { abs(((Geo.bearing(pos, apt.pos!!) - it + 540.0) % 360.0) - 180.0) }
                if (dist <= reach && vs <= DESCENT_FPM && (off == null || off <= 135.0)) destination = apt
                if (dist <= reach && vs >= CLIMB_FPM && (off == null || off >= 45.0)) origin = apt
            }
        }

        // a track that starts low beside an airport started there; one that starts mid-air says nothing
        val first = Trail.currentFlight(trail, null).firstOrNull()
        if (!ac.onGround && origin == null && first != null && (first.onGround || (first.altFt ?: Double.MAX_VALUE) < TRACK_START_MAX_ALT_FT)) {
            nearest(first.pos, airports)?.takeIf { it.second <= TRACK_START_M }?.let { origin = it.first }
        }

        if (origin == null && destination == null) return null
        if (origin != null && origin?.code == destination?.code) return null
        return RouteInfo(ac.callsign ?: "", null, origin, destination, emptyList(), estimated = true)
    }

    private fun nearest(p: LatLon, airports: List<AirportRef>): Pair<AirportRef, Double>? =
        airports.mapNotNull { a -> a.pos?.let { a to Geo.distance(p, it) } }.minByOrNull { it.second }
}
