package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/** One point of where an aircraft has been. */
data class TrailPoint(val pos: LatLon, val altFt: Double?, val onGround: Boolean)

/** The path an aircraft has flown on its current flight, from OpenSky's free track endpoint. */
object Trail {
    fun url(hex: String) = "https://opensky-network.org/api/tracks/all?icao24=${hex.lowercase()}&time=0"

    /** OpenSky rows are [time, lat, lon, baro altitude m, track, on ground]. Rows without a position are dropped. */
    fun parse(json: String): List<TrailPoint> {
        val path = (Json.parseToJsonElement(json) as? JsonObject)?.get("path") as? JsonArray ?: return emptyList()
        return path.mapNotNull { row ->
            val a = (row as? JsonArray) ?: return@mapNotNull null
            val lat = (a.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val lon = (a.getOrNull(2) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val altM = (a.getOrNull(3) as? JsonPrimitive)?.doubleOrNull
            val ground = (a.getOrNull(5) as? JsonPrimitive)?.content == "true"
            TrailPoint(LatLon(lat, lon), altM?.let { it * 3.28084 }, ground)
        }
    }

    /**
     * OpenSky can hand back the previous leg joined onto this one when the aircraft turned round quickly (a track that
     * starts in Lucknow for an Ahmedabad to Bengaluru flight). Keep only the current flight: start at the last take-off
     * if the data marks the ground, otherwise at the last time the aircraft was low and close to the scheduled origin.
     * With neither, or if cutting would leave less than two points, the track is returned as it came.
     */
    fun currentFlight(points: List<TrailPoint>, origin: LatLon?): List<TrailPoint> {
        val lift = points.indices.lastOrNull { i -> i + 1 < points.size && points[i].onGround && !points[i + 1].onGround }
        val start = lift ?: origin?.let { o ->
            points.indices.lastOrNull { i ->
                val p = points[i]
                Geo.distance(p.pos, o) <= ORIGIN_RADIUS_M && (p.altFt == null || p.altFt < ORIGIN_MAX_ALT_FT)
            }
        } ?: return points
        val kept = points.drop(start)
        return if (kept.size >= 2) kept else points
    }

    private const val ORIGIN_RADIUS_M = 20_000.0
    private const val ORIGIN_MAX_ALT_FT = 10_000.0

    /** Altitude stops of the gradient, in feet, with the colour at each (ARGB). Matches the aircraft colours on the map. */
    val stops: List<Pair<Double, Int>> = listOf(
        0.0 to 0xFF4FD1A5.toInt(),
        10_000.0 to 0xFFFFB547.toInt(),
        25_000.0 to 0xFF5AB0FF.toInt(),
        40_000.0 to 0xFFB69CFF.toInt(),
    )

    /** Smooth colour for an altitude; unknown altitude is grey. */
    fun color(altFt: Double?): Int {
        if (altFt == null) return 0xFF8A94A6.toInt()
        val a = altFt.coerceIn(stops.first().first, stops.last().first)
        val i = stops.indexOfLast { it.first <= a }.coerceAtMost(stops.size - 2)
        val (a0, c0) = stops[i]; val (a1, c1) = stops[i + 1]
        val t = ((a - a0) / (a1 - a0)).coerceIn(0.0, 1.0)
        fun ch(shift: Int): Int = (((c0 shr shift) and 0xFF) + ((((c1 shr shift) and 0xFF) - ((c0 shr shift) and 0xFF)) * t)).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
