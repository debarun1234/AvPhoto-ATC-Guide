package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class Aircraft(
    val hex: String,
    val callsign: String?,
    val reg: String?,
    val type: String?,
    val desc: String?,
    val category: String?,
    val altFt: Int?,
    val onGround: Boolean,
    val gsKt: Double?,
    val track: Double?,
    val vsFpm: Int?,
    val pos: LatLon?,
    val seenPosSec: Double?,
)

data class Movement(
    val ac: Aircraft,
    val kind: MovementKind,
    val side: Side,
    val flow: Flow,
    val runwayIdent: String,
    /** Metres along the runway axis from the near threshold; negative = still before it. */
    val alongM: Double,
    val crossM: Double,
    val etaSec: Int?,
    val altAglFt: Int?,
    val cls: AircraftClass,
)

data class FlowEstimate(val flow: Flow, val confidence: Confidence, val count: Int)

object Adsb {
    private fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull
    private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Parses an OpenSky Network `/states/all` response. It carries no type or registration, only
     * identity, position, altitude, speed, track and vertical rate, but it can cover a whole region in one call.
     */
    fun parseOpenSky(body: String): List<Aircraft> {
        val root = Json.parseToJsonElement(body).jsonObject
        val now = (root["time"] as? JsonPrimitive)?.doubleOrNull
        val arr = root["states"] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val s = el as? JsonArray ?: return@mapNotNull null
            fun d(i: Int) = (s.getOrNull(i) as? JsonPrimitive)?.doubleOrNull
            fun t(i: Int) = (s.getOrNull(i) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
            val lon = d(5)
            val lat = d(6)
            if (lat == null || lon == null) return@mapNotNull null
            val ground = (s.getOrNull(8) as? JsonPrimitive)?.contentOrNull == "true"
            val alt = (d(13) ?: d(7))?.times(3.28084)?.roundToInt()
            val tp = d(3)
            Aircraft(
                hex = t(0) ?: return@mapNotNull null,
                callsign = t(1), reg = null, type = null, desc = null, category = null,
                altFt = if (ground) 0 else alt,
                onGround = ground,
                gsKt = d(9)?.times(1.943844),
                track = d(10),
                vsFpm = d(11)?.times(196.8504)?.roundToInt(),
                pos = LatLon(lat, lon),
                seenPosSec = if (now != null && tp != null) (now - tp).coerceAtLeast(0.0) else null,
            )
        }
    }

    /** Parses the readsb-style JSON used by adsb.lol (`{"ac":[...]}`). */
    fun parse(body: String): List<Aircraft> {
        val root = Json.parseToJsonElement(body).jsonObject
        val arr = (root["ac"] ?: root["aircraft"]) as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val lat = o.num("lat")
            val lon = o.num("lon")
            val altRaw = o["alt_baro"] as? JsonPrimitive
            val ground = altRaw?.contentOrNull == "ground"
            Aircraft(
                hex = o.str("hex") ?: return@mapNotNull null,
                callsign = o.str("flight"),
                reg = o.str("r"),
                type = o.str("t"),
                desc = o.str("desc"),
                category = o.str("category"),
                altFt = if (ground) 0 else altRaw?.doubleOrNull?.roundToInt(),
                onGround = ground,
                gsKt = o.num("gs"),
                track = o.num("track"),
                vsFpm = (o.num("baro_rate") ?: o.num("geom_rate"))?.roundToInt(),
                pos = if (lat != null && lon != null) LatLon(lat, lon) else null,
                seenPosSec = o.num("seen_pos"),
            )
        }
    }
}

object Traffic {
    private class Axis(val side: Side, val flow: Flow, val rwy: Runway) {
        val origin = Blr.local.toXy(rwy.nearEnd(flow).threshold)
        val hdg = rwy.headingOf(flow)
        val ux = sin(Geo.rad(hdg))
        val uy = cos(Geo.rad(hdg))
        fun along(p: Xy) = (p.x - origin.x) * ux + (p.y - origin.y) * uy
        fun cross(p: Xy) = (p.x - origin.x) * uy - (p.y - origin.y) * ux
    }

    private val axes = Blr.runways.flatMap { r -> Flow.entries.map { Axis(r.side, it, r) } }

    /** Airborne aircraft that are plainly lined up for, or climbing away from, a BLR runway. */
    fun classify(list: List<Aircraft>): List<Movement> {
        val out = ArrayList<Movement>()
        for (ac in list) {
            val pos = ac.pos ?: continue
            val trk = ac.track ?: continue
            if (ac.onGround) continue
            if ((ac.seenPosSec ?: 0.0) > 30.0) continue
            val gs = ac.gsKt ?: continue
            val agl = ac.altFt?.let { it - Blr.ELEVATION_FT.toInt() }
            val vs = ac.vsFpm
            val xy = Blr.local.toXy(pos)
            var best: Movement? = null
            var bestCross = Double.MAX_VALUE
            for (a in axes) {
                if (Geo.angDiff(trk, a.hdg) > 20.0) continue
                val s = a.along(xy)
                val x = a.cross(xy)
                val kind: MovementKind? = when {
                    // arrival: before the threshold, on the extended centreline, not climbing
                    s in -28_000.0..800.0 && abs(x) <= (if (s > -2000) 450.0 else 1600.0) &&
                        (agl == null || agl in -200..7000) && (vs == null || vs < 200) && gs in 90.0..230.0 &&
                        Geo.angDiff(trk, a.hdg) <= 15.0 -> MovementKind.ARRIVAL
                    // departure: past the rotation area, near the centreline, climbing
                    s in 1_500.0..30_000.0 && abs(x) <= (if (s < 8000) 1200.0 else 3500.0) &&
                        (agl == null || agl in 0..9000) && (vs == null || vs > 300) && gs in 120.0..330.0 -> MovementKind.DEPARTURE
                    else -> null
                }
                if (kind != null && abs(x) < bestCross) {
                    bestCross = abs(x)
                    val eta = if (kind == MovementKind.ARRIVAL && s < 0) (-s / (gs * 0.514444)).roundToInt() else null
                    best = Movement(
                        ac, kind, a.side, a.flow, a.rwy.identOf(a.flow), s, x, eta, agl,
                        AircraftDb.classOf(ac.type, ac.category),
                    )
                }
            }
            best?.let(out::add)
        }
        return out
    }

    /** Which way the airport is running right now, judged only from aircraft actually on the runway paths. */
    fun inferFlow(moves: List<Movement>): FlowEstimate? {
        val near = moves.filter { it.alongM in -15_000.0..15_000.0 }
        if (near.isEmpty()) return null
        val east = near.count { it.flow == Flow.EAST }
        val west = near.size - east
        val flow = if (east >= west) Flow.EAST else Flow.WEST
        val n = maxOf(east, west)
        val share = n.toDouble() / near.size
        val conf = when {
            n >= 4 && share >= 0.85 -> Confidence.HIGH
            n >= 2 && share >= 0.75 -> Confidence.MEDIUM
            else -> Confidence.LOW
        }
        if (conf == Confidence.LOW) return null
        return FlowEstimate(flow, conf, n)
    }
}
