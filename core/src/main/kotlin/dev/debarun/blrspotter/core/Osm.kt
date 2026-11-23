package dev.debarun.blrspotter.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.floor
import kotlin.math.hypot

data class OsmRoad(
    val id: Long,
    val name: String?,
    val highway: String,
    val access: String?,
    val service: String?,
    val points: List<LatLon>,
    val bridge: String? = null,
    val layer: Int? = null,
    /** Route number such as "NH 44", used when the road has no name. */
    val ref: String? = null,
) {
    /** What to call this road on screen: its name, else its route number. */
    val label: String? get() = name ?: ref

    /** A flyover or viaduct that lifts the viewer clear of ground-level walls. Plain culverts and small bridges do not count. */
    val elevated: Boolean
        get() = bridge != null && bridge != "no" && ((layer ?: 0) >= 1 || bridge == "viaduct")
}

data class OsmAeroLine(val kind: String, val points: List<LatLon>)

/** A named village, suburb or neighbourhood, used to say where a spot is. */
data class OsmPlace(val name: String, val kind: String, val pos: LatLon)

data class OsmSnapshot(
    val roads: List<OsmRoad>,
    val aeroLines: List<OsmAeroLine>,
    val aerodrome: List<List<LatLon>>,
    val places: List<OsmPlace> = emptyList(),
) {
    /** The closest named place within [maxM] metres of [p]; bigger settlements win a near tie. */
    fun nearestPlace(p: LatLon, maxM: Double = 3000.0): Pair<OsmPlace, Double>? =
        places.map { it to Geo.distance(p, it.pos) }
            .filter { it.second <= maxM }
            .minByOrNull { (pl, d) -> d - if (pl.kind == "town" || pl.kind == "suburb") 300.0 else 0.0 }

    /** The closest named road within [maxM] metres of [p], with its distance. Measured to the road's vertices. */
    fun nearestNamedRoad(p: LatLon, maxM: Double = 200.0): Pair<OsmRoad, Double>? {
        var best: Pair<OsmRoad, Double>? = null
        for (r in roads) {
            if (r.label == null) continue
            for (q in r.points) {
                val d = Geo.distance(p, q)
                if (d <= maxM && (best == null || d < best.second)) best = r to d
            }
        }
        return best
    }
}

object Osm {
    /** Overpass QL for drivable roads within [radiusM] of the airport. */
    fun roadsQuery(radiusM: Int): String =
        "[out:json][timeout:90];way[\"highway\"~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|" +
            "residential|service|track|living_street|motorway_link|trunk_link|primary_link|secondary_link|" +
            "tertiary_link)$\"](around:$radiusM,${Blr.arp.lat},${Blr.arp.lon});out tags geom;"

    /** One map tile of public roads. Service roads and tracks are left out: they are almost always private. */
    fun tileQuery(south: Double, west: Double, north: Double, east: Double): String =
        "[out:json][timeout:40];way[\"highway\"~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|" +
            "residential|living_street|motorway_link|trunk_link|primary_link|secondary_link|tertiary_link)$\"]" +
            "($south,$west,$north,$east);out tags geom;"

    fun airfieldQuery(): String =
        "[out:json][timeout:60];(way[\"aeroway\"~\"^(runway|taxiway|apron|aerodrome)$\"](13.15,77.64,13.24,77.76);" +
            "relation[\"aeroway\"=\"aerodrome\"](13.15,77.64,13.24,77.76););out tags geom;"

    private fun JsonObject.tag(k: String): String? =
        (this["tags"] as? JsonObject)?.get(k)?.jsonPrimitive?.content

    private fun geometry(e: JsonObject): List<LatLon> =
        (e["geometry"] as? JsonArray)?.mapNotNull { g ->
            val o = g as? JsonObject ?: return@mapNotNull null
            val la = o["lat"]?.jsonPrimitive?.doubleOrNull
            val lo = o["lon"]?.jsonPrimitive?.doubleOrNull
            if (la != null && lo != null) LatLon(la, lo) else null
        } ?: emptyList()

    /** Parses one or more Overpass responses and merges them. */
    fun parse(vararg bodies: String): OsmSnapshot {
        val roads = LinkedHashMap<Long, OsmRoad>()
        val lines = ArrayList<OsmAeroLine>()
        val aerodrome = ArrayList<List<LatLon>>()
        val places = LinkedHashMap<Long, OsmPlace>()
        for (body in bodies) {
            val root = Json.parseToJsonElement(body).jsonObject
            val els: JsonArray = root["elements"]?.jsonArray ?: continue
            for (el: JsonElement in els) {
                val e = el as? JsonObject ?: continue
                val id = e["id"]?.jsonPrimitive?.longOrNull ?: 0L
                val hw = e.tag("highway")
                val aw = e.tag("aeroway")
                val pl = e.tag("place")
                if (pl != null && e["type"]?.jsonPrimitive?.content == "node") {
                    val la = e["lat"]?.jsonPrimitive?.doubleOrNull
                    val lo = e["lon"]?.jsonPrimitive?.doubleOrNull
                    val nm = e.tag("name")
                    if (la != null && lo != null && nm != null) places[id] = OsmPlace(nm, pl, LatLon(la, lo))
                } else if (hw != null) {
                    val g = geometry(e)
                    if (g.size >= 2) roads[id] = OsmRoad(id, e.tag("name"), hw, e.tag("access"), e.tag("service"), g, e.tag("bridge"), e.tag("layer")?.toIntOrNull(), e.tag("ref"))
                } else if (aw != null) {
                    if (aw == "aerodrome") {
                        val g = geometry(e)
                        if (g.size >= 3) aerodrome.add(g)
                        // relations carry geometry in members
                        (e["members"] as? JsonArray)?.forEach { m ->
                            val g2 = geometry(m as? JsonObject ?: return@forEach)
                            if (g2.size >= 3) aerodrome.add(g2)
                        }
                    } else {
                        val g = geometry(e)
                        if (g.size >= 2) lines.add(OsmAeroLine(aw, g))
                    }
                }
            }
        }
        return OsmSnapshot(roads.values.toList(), lines, aerodrome, places.values.toList())
    }

    private val blockedAccess = setOf("private", "no", "military", "customers", "delivery", "agricultural", "forestry")
    private val minorService = setOf("driveway", "parking_aisle", "drive-through", "emergency_access")
    private val mainClasses = setOf(
        "motorway", "trunk", "primary", "secondary", "tertiary", "unclassified", "residential", "living_street",
        "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link",
    )

    /**
     * Candidate standing points: road samples every [stepM], outside the aerodrome boundary and at least
     * [keepOutM] from any runway, taxiway or apron. Private/no-access ways and driveways are dropped.
     * Only points within [zoneM] of a runway are kept, so suggestions stay around the airfield.
     */
    fun candidates(
        snap: OsmSnapshot,
        radiusM: Double,
        keepOutM: Double = 300.0,
        stepM: Double = 70.0,
        zoneM: Double = Double.MAX_VALUE,
    ): List<Candidate> {
        val loc = Blr.local
        val poly = snap.aerodrome.map { ring -> ring.map(loc::toXy) }
        val lineSegs = ArrayList<Pair<Xy, Xy>>()
        for (l in snap.aeroLines) {
            val xy = l.points.map(loc::toXy)
            for (i in 0 until xy.size - 1) lineSegs.add(xy[i] to xy[i + 1])
        }
        for (r in Blr.runways) lineSegs.add(loc.toXy(r.low.threshold) to loc.toXy(r.high.threshold))
        // coarse index on 500 m cells so the keep-out test stays cheap
        val cell = 500.0
        val index = HashMap<Long, MutableList<Pair<Xy, Xy>>>()
        fun key(cx: Int, cy: Int) = (cx.toLong() shl 32) xor (cy.toLong() and 0xffffffffL)
        val reach = keepOutM + cell
        for (s in lineSegs) {
            val minX = minOf(s.first.x, s.second.x) - reach
            val maxX = maxOf(s.first.x, s.second.x) + reach
            val minY = minOf(s.first.y, s.second.y) - reach
            val maxY = maxOf(s.first.y, s.second.y) + reach
            var cx = floor(minX / cell).toInt()
            while (cx <= floor(maxX / cell).toInt()) {
                var cy = floor(minY / cell).toInt()
                while (cy <= floor(maxY / cell).toInt()) {
                    index.getOrPut(key(cx, cy)) { ArrayList() }.add(s)
                    cy++
                }
                cx++
            }
        }
        fun tooClose(p: Xy): Boolean {
            val l = index[key(floor(p.x / cell).toInt(), floor(p.y / cell).toInt())] ?: return false
            return l.any { Geo.distToSegment(p, it.first, it.second) < keepOutM }
        }

        val out = ArrayList<Candidate>()
        for (r in snap.roads) {
            if (r.access in blockedAccess) continue
            if (r.highway == "service" && r.service in minorService) continue
            val xy = r.points.map(loc::toXy)
            var carry = 0.0
            for (i in 0 until xy.size - 1) {
                val a = xy[i]
                val b = xy[i + 1]
                val len = hypot(b.x - a.x, b.y - a.y)
                if (len == 0.0) continue
                var t = carry
                while (t <= len) {
                    val f = t / len
                    val p = Xy(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
                    if (hypot(p.x, p.y) <= radiusM && RunwayZone.distToRunways(p) <= zoneM && poly.none { Geo.pointInPolygon(p, it) } && !tooClose(p)) {
                        out.add(
                            Candidate(
                                loc.toLatLon(p), r.label, r.highway, publicRoad = r.highway in mainClasses,
                                elevatedM = if (r.elevated) ELEVATED_DECK_M else 0.0,
                            ),
                        )
                    }
                    t += stepM
                }
                carry = t - len
            }
        }
        return out
    }
}
