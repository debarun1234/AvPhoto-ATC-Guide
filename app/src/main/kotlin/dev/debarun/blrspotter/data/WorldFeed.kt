package dev.debarun.blrspotter.data

import dev.debarun.blrspotter.core.Adsb
import dev.debarun.blrspotter.core.Aircraft
import dev.debarun.blrspotter.core.AircraftInfo
import dev.debarun.blrspotter.core.LatLon
import dev.debarun.blrspotter.core.QueryKind
import dev.debarun.blrspotter.core.RouteInfo
import dev.debarun.blrspotter.core.GeoBox
import dev.debarun.blrspotter.core.Lookup
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale

/**
 * Live aircraft for anywhere on Earth, from community ADS-B networks.
 * adsb.lol is tried first and adsb.fi is the fallback. Both are free and non-commercial.
 * Zoomed-out views use the OpenSky Network, which can return a whole region in one request.
 * Routes come from adsb.lol standing data and adsbdb.com, airframe details from adsbdb.com. None of these carry Flightradar24 data.
 */
object WorldFeed {
    data class Area(val aircraft: List<Aircraft>, val source: String)

    /** Route candidates for a callsign. [failed] means a source could not be reached, so an empty list is not proof that no route exists. */
    data class RouteLookup(val candidates: List<RouteInfo>, val failed: Boolean)

    private const val LOL = "https://api.adsb.lol"
    private const val FI = "https://opendata.adsb.fi/api"
    private const val DB = "https://api.adsbdb.com/v0"
    private const val OPENSKY = "https://opensky-network.org/api/states/all"
    private const val STANDING = "https://vrs-standing-data.adsb.lol/routes"

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun num(d: Double) = String.format(Locale.US, "%.4f", d)

    /** Two decimals, about 1 km. The map centre can be the user's own position, so what leaves the phone stays approximate. */
    private fun coarse(d: Double) = String.format(Locale.US, "%.2f", d)

    /** Aircraft within [radiusNm] (at most 250) of [center]. [preferFallback] skips adsb.lol, used by the manual refresh. */
    suspend fun area(center: LatLon, radiusNm: Int, preferFallback: Boolean = false, avoid: String? = null): Area {
        val nm = radiusNm.coerceIn(5, 250)
        val lat = coarse(center.lat)
        val lon = coarse(center.lon)
        var firstError: Exception? = null
        if (avoid == "adsb.fi") return Area(Adsb.parse(Net.get("$LOL/v2/point/$lat/$lon/$nm", 12_000)), "adsb.lol")
        if (!preferFallback && avoid != "adsb.lol") {
            try {
                val l = Adsb.parse(Net.get("$LOL/v2/point/$lat/$lon/$nm", 12_000))
                return Area(l, "adsb.lol")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                firstError = e
            }
        }
        try {
            return Area(Adsb.parse(Net.get("$FI/v2/lat/$lat/lon/$lon/dist/$nm", 12_000)), "adsb.fi")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw firstError ?: e
        }
    }

    /**
     * Every aircraft in [box], for views too big for a 250 nm point query. OpenSky has no type or registration
     * but returns a whole region in one small request. Anonymous use is limited to 400 credits a day, so callers must not poll fast.
     */
    suspend fun wide(box: GeoBox): Area {
        fun clampLon(x: Double) = x.coerceIn(-180.0, 180.0)
        val south = box.south.coerceIn(-90.0, 90.0)
        val north = box.north.coerceIn(-90.0, 90.0)
        var west = box.west
        var east = box.east
        val boxes = if (east - west >= 360.0) {
            listOf(doubleArrayOf(-180.0, 180.0))
        } else {
            fun wrap(x: Double): Double = ((x + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
            west = wrap(west); east = wrap(east)
            if (west <= east) listOf(doubleArrayOf(west, east))
            else listOf(doubleArrayOf(west, 180.0), doubleArrayOf(-180.0, east)) // crosses the antimeridian
        }
        val all = ArrayList<Aircraft>()
        for (b in boxes) {
            val url = "$OPENSKY?lamin=${num(south)}&lomin=${num(clampLon(b[0]))}&lamax=${num(north)}&lomax=${num(clampLon(b[1]))}"
            all += Adsb.parseOpenSky(Net.get(url, 15_000))
        }
        return Area(all.distinctBy { it.hex }, "OpenSky")
    }

    /** Exact-match lookup anywhere in the feed's coverage. Returns only aircraft that are flying now. */
    suspend fun find(kind: QueryKind, query: String): List<Aircraft> {
        val q = enc(query)
        val lol = when (kind) {
            QueryKind.CALLSIGN -> "$LOL/v2/callsign/$q"
            QueryKind.REGISTRATION -> "$LOL/v2/reg/$q"
            QueryKind.HEX -> "$LOL/v2/hex/$q"
        }
        val fi = when (kind) {
            QueryKind.CALLSIGN -> "$FI/v2/callsign/$q"
            QueryKind.REGISTRATION -> "$FI/v2/registration/$q"
            QueryKind.HEX -> "$FI/v2/hex/$q"
        }
        return try {
            Adsb.parse(Net.get(lol, 12_000))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Adsb.parse(Net.get(fi, 12_000))
        }
    }

    /**
     * Candidate scheduled routes for a callsign, best source first: the adsb.lol standing-data set, then adsbdb.
     * Callsigns get reused for different legs and either source can be stale, so the caller must check each
     * candidate against the aircraft with [Lookup.legFor] before showing it.
     */
    suspend fun routes(callsign: String): RouteLookup {
        val cs = callsign.trim().uppercase()
        if (cs.length < 3 || !cs.all { it.isLetterOrDigit() }) return RouteLookup(emptyList(), false)
        var failed = false
        val standing = try {
            db("$STANDING/${cs.take(2)}/$cs.json") { Lookup.parseStandingRoute(it) }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { failed = true; null }
        val dbRoute = try {
            db("$DB/callsign/${enc(cs)}") { Lookup.parseRoute(it) }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { failed = true; null }
        val first = standing?.copy(airline = standing.airline ?: dbRoute?.airline)
        val list = listOfNotNull(first, dbRoute).distinctBy { it.origin?.code to it.destination?.code }
        return RouteLookup(list, failed = failed && list.isEmpty())
    }

    /** Registry details for a registration or Mode S hex, or null when unknown. */
    suspend fun airframe(regOrHex: String): AircraftInfo? = db("$DB/aircraft/${enc(regOrHex)}") { Lookup.parseAircraft(it) }

    private suspend fun <T> db(url: String, parse: (String) -> T?): T? = try {
        parse(Net.get(url, 10_000))
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        if (e.message?.contains("404") == true) null else throw e
    }
}
