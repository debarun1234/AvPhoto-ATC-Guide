package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.math.roundToInt

data class AirportRef(val iata: String?, val icao: String?, val name: String?, val city: String?, val country: String?) {
    /** Short code for a route line: IATA if known, else ICAO. */
    val code: String get() = iata ?: icao ?: "?"
}

/** Scheduled route for a callsign (airline, origin, destination). Schedule-based, so it can differ from today's actual flight. */
data class RouteInfo(val callsign: String, val airline: String?, val origin: AirportRef?, val destination: AirportRef?)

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
        AirportRef(it.s("iata_code"), it.s("icao_code"), it.s("name"), it.s("municipality"), it.s("country_name"))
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
