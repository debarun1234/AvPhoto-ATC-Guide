package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.math.abs
import kotlin.math.roundToInt

data class AirportRef(
    val iata: String?, val icao: String?, val name: String?, val city: String?, val country: String?,
    val lat: Double? = null, val lon: Double? = null,
) {
    val pos: LatLon? get() = if (lat != null && lon != null) LatLon(lat, lon) else null
    /** Short code for a route line: IATA if known, else ICAO. */
    val code: String get() = iata ?: icao ?: "?"
}

/** Scheduled route for a callsign (airline, origin, destination). Schedule-based, so it can differ from today's actual flight. */
data class RouteInfo(
    val callsign: String, val airline: String?, val origin: AirportRef?, val destination: AirportRef?,
    /** Every scheduled stop in order, when the source lists them (origin first, destination last). */
    val stops: List<AirportRef> = emptyList(),
    /** True when the schedule lists the opposite direction and the aircraft's heading says it is flying this way round. */
    val inferred: Boolean = false,
    /** True when no schedule exists for the callsign and the airports were worked out from the aircraft's own movement. */
    val estimated: Boolean = false,
)

/** A lat/lon rectangle, as seen on the map. */
data class GeoBox(val south: Double, val west: Double, val north: Double, val east: Double)

/** Registry details for an airframe. */
data class AircraftInfo(
    val registration: String?,
    val icaoType: String?,
    val typeName: String?,
    val manufacturer: String?,
    val owner: String?,
    val ownerCountry: String?,
)

enum class QueryKind { CALLSIGN, REGISTRATION, HEX }

object Lookup {
    private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    private fun airport(o: JsonObject?): AirportRef? = o?.let {
        AirportRef(
            it.s("iata_code"), it.s("icao_code"), it.s("name"), it.s("municipality"), it.s("country_name"),
            it.s("latitude")?.toDoubleOrNull(), it.s("longitude")?.toDoubleOrNull(),
        )
    }

    private fun standingAirport(o: JsonObject): AirportRef = AirportRef(
        o.s("iata"), o.s("icao"), o.s("name"), o.s("location"), o.s("countryiso2"),
        o.s("lat")?.toDoubleOrNull(), o.s("lon")?.toDoubleOrNull(),
    )

    /** Parses a vrs-standing-data.adsb.lol `routes/XX/CALLSIGN.json` file. Stops are ordered, first is the origin, last the destination. */
    fun parseStandingRoute(body: String): RouteInfo? {
        val o = Json.parseToJsonElement(body) as? JsonObject ?: return null
        val cs = o.s("callsign") ?: return null
        val stops = (o["_airports"] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::standingAirport) }
        if (stops.size < 2) return null
        return RouteInfo(cs, null, stops.first(), stops.last(), stops)
    }

    /**
     * The leg of [route] that is consistent with where the aircraft is and what it is doing, or null if none is.
     * Callsigns are reused for different legs, and schedule data can be stale, so a route that contradicts the
     * aircraft (descending into the "origin", flying away from the "destination", far off the great circle) is rejected.
     */
    fun legFor(route: RouteInfo, ac: Aircraft): RouteInfo? {
        val pos = ac.pos
        val stops = route.stops.ifEmpty { listOfNotNull(route.origin, route.destination) }
        if (pos == null || stops.size < 2 || stops.any { it.pos == null }) return route
        var flipped: RouteInfo? = null
        for (i in 0 until stops.size - 1) {
            val a = stops[i]
            val b = stops[i + 1]
            when (check(a.pos!!, b.pos!!, ac, pos)) {
                Fit.OK -> return route.copy(origin = a, destination = b)
                // same city pair, opposite direction: only trusted in the cruise, where heading is decisive
                Fit.WRONG_WAY -> if (flipped == null && check(b.pos!!, a.pos!!, ac, pos) == Fit.OK) {
                    flipped = route.copy(origin = b, destination = a, inferred = true)
                }
                Fit.NO -> {}
            }
        }
        return flipped
    }

    private enum class Fit { OK, WRONG_WAY, NO }

    private fun check(o: LatLon, d: LatLon, ac: Aircraft, pos: LatLon): Fit {
        val dO = Geo.distance(o, pos)
        val dD = Geo.distance(pos, d)
        val dOD = Geo.distance(o, d)
        if (dO + dD > dOD * 1.15 + 50_000) return Fit.NO
        val vs = ac.vsFpm
        if (!ac.onGround && vs != null) {
            if (dD < 60_000 && dD < dO && vs > 500) return Fit.NO
            if (dO < 60_000 && dO < dD && vs < -500) return Fit.NO
        }
        val trk = ac.track
        val gs = ac.gsKt
        if (!ac.onGround && trk != null && gs != null && gs > 150 && dO > 80_000 && dD > 80_000) {
            val diff = abs(((Geo.bearing(pos, d) - trk + 540.0) % 360.0) - 180.0)
            if (diff > 45.0) return Fit.WRONG_WAY
        }
        return Fit.OK
    }

    /** Parses an adsbdb.com `/v0/callsign/{callsign}` response; null when the callsign is unknown. */
    fun parseRoute(body: String): RouteInfo? {
        val resp = Json.parseToJsonElement(body).jsonObject["response"] as? JsonObject ?: return null
        val r = resp["flightroute"] as? JsonObject ?: return null
        return RouteInfo(
            callsign = r.s("callsign") ?: return null,
            airline = (r["airline"] as? JsonObject)?.s("name"),
            origin = airport(r["origin"] as? JsonObject),
            destination = airport(r["destination"] as? JsonObject),
        )
    }

    /** Parses an adsbdb.com `/v0/aircraft/{reg-or-hex}` response; null when the airframe is unknown. */
    fun parseAircraft(body: String): AircraftInfo? {
        val resp = Json.parseToJsonElement(body).jsonObject["response"] as? JsonObject ?: return null
        val a = resp["aircraft"] as? JsonObject ?: return null
        return AircraftInfo(
            registration = a.s("registration"), icaoType = a.s("icao_type"), typeName = a.s("type"),
            manufacturer = a.s("manufacturer"), owner = a.s("registered_owner"), ownerCountry = a.s("registered_owner_country_name"),
        )
    }

    /** Which lookups to try for a search string, most likely first. */
    fun queryKinds(raw: String): List<QueryKind> {
        val q = raw.trim().uppercase()
        if (q.length < 2) return emptyList()
        val out = ArrayList<QueryKind>()
        val hexLike = q.length == 6 && q.all { it in '0'..'9' || it in 'A'..'F' }
        if (q.contains('-')) out.add(QueryKind.REGISTRATION)
        if (q.all { it.isLetterOrDigit() }) {
            if (hexLike) out.add(QueryKind.HEX)
            out.add(QueryKind.CALLSIGN)
            if (!out.contains(QueryKind.REGISTRATION)) out.add(QueryKind.REGISTRATION)
        }
        return out.distinct()
    }

    /** Registrations are looked up with their dash stripped or kept as typed; the feeds match the stored form. */
    fun normalise(raw: String): String = raw.trim().uppercase().replace(" ", "")

    /** Centre-to-corner distance of the view in nautical miles, not capped. Above [POINT_QUERY_MAX_NM] the view needs a regional query. */
    fun viewRadiusNm(halfDiagonalM: Double): Int = (halfDiagonalM / 1852.0).roundToInt().coerceAtLeast(10)

    const val POINT_QUERY_MAX_NM = 250

    /** Feed radius in nautical miles for a map view whose centre-to-corner distance is [halfDiagonalM]. Feeds allow at most 250 nm. */
    fun radiusNm(halfDiagonalM: Double): Int = (halfDiagonalM / 1852.0).roundToInt().coerceIn(10, 250)

    /** Where [ac] is expected to be [secondsAhead] after its last report, assuming it holds course and speed. */
    fun deadReckon(ac: Aircraft, secondsAhead: Double): LatLon? {
        val p = ac.pos ?: return null
        val gs = ac.gsKt
        val trk = ac.track
        if (ac.onGround || gs == null || trk == null || gs < 40.0) return p
        val t = secondsAhead.coerceIn(0.0, 30.0)
        return Geo.destination(p, trk, gs * 0.514444 * t)
    }
}
