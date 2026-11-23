package dev.debarun.blrspotter.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val lat: Double, val lon: Double)

/** Point in a local east/north plane, metres. */
data class Xy(val x: Double, val y: Double)

object Geo {
    const val EARTH_R = 6_371_008.8

    fun rad(d: Double) = d * PI / 180.0
    fun deg(r: Double) = r * 180.0 / PI

    fun norm360(d: Double): Double {
        val x = d % 360.0
        return if (x < 0) x + 360.0 else x
    }

    /** Smallest absolute difference between two bearings, 0..180. */
    fun angDiff(a: Double, b: Double): Double {
        val d = abs(norm360(a) - norm360(b))
        return if (d > 180.0) 360.0 - d else d
    }

    private val points16 = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")

    /** 16-point compass name for a bearing. */
    fun compass(deg: Double): String = points16[(norm360(deg) / 22.5 + 0.5).toInt() % 16]

    /** Signed difference a - b, in -180..180. */
    fun signedDiff(a: Double, b: Double): Double {
        var d = norm360(a - b)
        if (d > 180.0) d -= 360.0
        return d
    }

    fun distance(a: LatLon, b: LatLon): Double {
        val dLat = rad(b.lat - a.lat)
        val dLon = rad(b.lon - a.lon)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(rad(a.lat)) * cos(rad(b.lat)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_R * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /** Initial true bearing a -> b, 0..360. */
    fun bearing(a: LatLon, b: LatLon): Double {
        val p1 = rad(a.lat)
        val p2 = rad(b.lat)
        val dl = rad(b.lon - a.lon)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return norm360(deg(atan2(y, x)))
    }

    fun destination(a: LatLon, bearingDeg: Double, meters: Double): LatLon {
        val br = rad(bearingDeg)
        val dr = meters / EARTH_R
        val p1 = rad(a.lat)
        val l1 = rad(a.lon)
        val p2 = asin(sin(p1) * cos(dr) + cos(p1) * sin(dr) * cos(br))
        val l2 = l1 + atan2(sin(br) * sin(dr) * cos(p1), cos(dr) - sin(p1) * sin(p2))
        return LatLon(deg(p2), ((deg(l2) + 540.0) % 360.0) - 180.0)
    }

    /** Equirectangular local plane around [origin]; accurate to well under 1 m within 30 km. */
    class Local(val origin: LatLon) {
        private val kx = EARTH_R * cos(rad(origin.lat)) * PI / 180.0
        private val ky = EARTH_R * PI / 180.0
        fun toXy(p: LatLon) = Xy((p.lon - origin.lon) * kx, (p.lat - origin.lat) * ky)
        fun toLatLon(p: Xy) = LatLon(origin.lat + p.y / ky, origin.lon + p.x / kx)
    }

    /** Fraction along a->b (0..1) where it crosses segment c->d, or null if it does not. */
    fun segmentCrossing(a: Xy, b: Xy, c: Xy, d: Xy): Double? {
        val rx = b.x - a.x; val ry = b.y - a.y
        val sx = d.x - c.x; val sy = d.y - c.y
        val den = rx * sy - ry * sx
        if (den == 0.0) return null
        val t = ((c.x - a.x) * sy - (c.y - a.y) * sx) / den
        val u = ((c.x - a.x) * ry - (c.y - a.y) * rx) / den
        return if (t in 0.0..1.0 && u in 0.0..1.0) t else null
    }

    fun distToSegment(p: Xy, a: Xy, b: Xy): Double {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        if (len2 == 0.0) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0.0, 1.0)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    fun pointInPolygon(p: Xy, poly: List<Xy>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[j]
            if ((a.y > p.y) != (b.y > p.y) &&
                p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x
            ) inside = !inside
            j = i
        }
        return inside
    }
}
