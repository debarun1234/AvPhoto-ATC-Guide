package dev.debarun.blrspotter.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Solar position (NOAA / Meeus low-precision algorithm, error well under 0.1 deg). */
object Sun {
    data class Position(val azimuth: Double, val elevation: Double)

    fun position(at: Instant, loc: LatLon): Position {
        val jd = at.toEpochMilli() / 86_400_000.0 + 2440587.5
        val t = (jd - 2451545.0) / 36525.0
        val l0 = Geo.norm360(280.46646 + t * (36000.76983 + 0.0003032 * t))
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val mr = Geo.rad(m)
        val c = sin(mr) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * mr) * (0.019993 - 0.000101 * t) + sin(3 * mr) * 0.000289
        val trueLong = l0 + c
        val omega = 125.04 - 1934.136 * t
        val lambda = trueLong - 0.00569 - 0.00478 * sin(Geo.rad(omega))
        val eps0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val eps = eps0 + 0.00256 * cos(Geo.rad(omega))
        val decl = asin(sin(Geo.rad(eps)) * sin(Geo.rad(lambda)))
        val y = tan(Geo.rad(eps) / 2).let { it * it }
        val l0r = Geo.rad(l0)
        val eqTime = 4.0 * Geo.deg(
            y * sin(2 * l0r) - 2 * e * sin(mr) + 4 * e * y * sin(mr) * cos(2 * l0r) -
                0.5 * y * y * sin(4 * l0r) - 1.25 * e * e * sin(2 * mr)
        )
        val utcMinutes = ((at.toEpochMilli() % 86_400_000L) + 86_400_000L) % 86_400_000L / 60_000.0
        val solarTime = utcMinutes + eqTime + 4.0 * loc.lon
        val ha = Geo.rad(solarTime / 4.0 - 180.0)
        val lat = Geo.rad(loc.lat)
        val cosZ = (sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(ha)).coerceIn(-1.0, 1.0)
        val elev = 90.0 - Geo.deg(kotlin.math.acos(cosZ))
        val az = Geo.norm360(
            Geo.deg(atan2(sin(ha), cos(ha) * sin(lat) - tan(decl) * cos(lat))) + 180.0
        )
        return Position(az, elev)
    }

    enum class Kind { BLUE_MORNING, GOLDEN_MORNING, GOLDEN_EVENING, BLUE_EVENING }

    data class Window(val kind: Kind, val start: Instant, val end: Instant) {
        fun contains(i: Instant) = !i.isBefore(start) && i.isBefore(end)
        fun mid(): Instant = start.plus(Duration.between(start, end).dividedBy(2))
    }

    data class Day(
        val date: LocalDate,
        val sunrise: Instant?,
        val sunset: Instant?,
        val solarNoon: Instant?,
        val windows: List<Window>,
    ) {
        fun window(kind: Kind) = windows.firstOrNull { it.kind == kind }
    }

    /**
     * Light windows for the local calendar day. Golden hour is taken as sun elevation
     * between [BLUE_TOP] and [goldenTop] degrees (default -4 .. +6, the usual photographic convention).
     */
    fun day(date: LocalDate, zone: ZoneId, loc: LatLon, goldenTop: Double = 6.0): Day {
        val start = date.atStartOfDay(zone).toInstant()
        val steps = 24 * 60
        val times = ArrayList<Instant>(steps + 1)
        val elev = DoubleArray(steps + 1)
        for (i in 0..steps) {
            val t = start.plusSeconds(i * 60L)
            times.add(t)
            elev[i] = position(t, loc).elevation
        }
        fun crossings(level: Double, rising: Boolean): List<Instant> {
            val out = ArrayList<Instant>()
            for (i in 0 until steps) {
                val a = elev[i] - level
                val b = elev[i + 1] - level
                val hit = if (rising) a < 0 && b >= 0 else a >= 0 && b < 0
                if (hit) {
                    val f = if (b == a) 0.0 else -a / (b - a)
                    out.add(times[i].plusMillis((f * 60_000).toLong()))
                }
            }
            return out
        }
        val sunrise = crossings(-0.833, true).firstOrNull()
        val sunset = crossings(-0.833, false).firstOrNull()
        var noonIdx = 0
        for (i in 1..steps) if (elev[i] > elev[noonIdx]) noonIdx = i
        val bm = crossings(-8.0, true).firstOrNull() to crossings(-4.0, true).firstOrNull()
        val gm = crossings(-4.0, true).firstOrNull() to crossings(goldenTop, true).firstOrNull()
        val ge = crossings(goldenTop, false).firstOrNull() to crossings(-4.0, false).firstOrNull()
        val be = crossings(-4.0, false).firstOrNull() to crossings(-8.0, false).firstOrNull()
        val w = ArrayList<Window>()
        fun add(k: Kind, p: Pair<Instant?, Instant?>) {
            val (s, e) = p
            if (s != null && e != null && e.isAfter(s)) w.add(Window(k, s, e))
        }
        add(Kind.BLUE_MORNING, bm); add(Kind.GOLDEN_MORNING, gm)
        add(Kind.GOLDEN_EVENING, ge); add(Kind.BLUE_EVENING, be)
        return Day(date, sunrise, sunset, times[noonIdx], w)
    }
}
