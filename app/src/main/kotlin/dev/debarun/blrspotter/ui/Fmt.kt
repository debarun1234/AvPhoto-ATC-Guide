package dev.debarun.blrspotter.ui

import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.data.AltUnit
import dev.debarun.blrspotter.data.DistUnit
import dev.debarun.blrspotter.data.Settings
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object Fmt {
    private val h12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(Blr.zone)
    private val h24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH).withZone(Blr.zone)
    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    fun time(i: Instant, s: Settings): String = (if (s.clock24) h24 else h12).format(i).replace("am", "AM").replace("pm", "PM")
    fun range(a: Instant, b: Instant, s: Settings) = "${time(a, s)} – ${time(b, s)}"
    fun day(d: LocalDate): String = dayFmt.format(d)

    fun minutesOfDay(m: Int, s: Settings): String {
        val i = LocalDate.now(Blr.zone).atStartOfDay(Blr.zone).plusMinutes(m.toLong()).toInstant()
        return time(i, s)
    }

    fun dist(m: Double, s: Settings): String = if (s.distUnit == DistUnit.METRIC) {
        if (m < 1000) "${(m / 10).roundToInt() * 10} m" else "%.1f km".format(m / 1000)
    } else {
        val ft = m * 3.28084
        if (ft < 5280 * 0.5) "${(ft / 10).roundToInt() * 10} ft" else "%.1f mi".format(m / 1609.344)
    }

    /** Altitude above the airport, from barometric altitude in feet. */
    fun alt(ft: Int?, s: Settings): String = when {
        ft == null -> "—"
        s.altUnit == AltUnit.FEET -> "${(ft / 50.0).roundToInt() * 50} ft"
        else -> "${(ft * 0.3048 / 10).roundToInt() * 10} m"
    }

    private val names = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
    fun compass(deg: Double): String = names[(((deg % 360 + 360) % 360) / 22.5 + 0.5).toInt() % 16]
    fun bearing(deg: Double): String = "%03d° %s".format(((deg % 360 + 360) % 360).roundToInt() % 360, compass(deg))

    fun duration(sec: Long): String {
        val m = sec / 60
        return when {
            sec < 90 -> "${sec} s"
            m < 60 -> "$m min"
            else -> "${m / 60} h ${"%02d".format(m % 60)} min"
        }
    }

    fun until(from: Instant, to: Instant): String = duration(Duration.between(from, to).seconds.coerceAtLeast(0))

    fun age(at: Instant?, now: Instant): String {
        if (at == null) return "never"
        val s = Duration.between(at, now).seconds.coerceAtLeast(0)
        return when {
            s < 10 -> "just now"
            s < 90 -> "$s s ago"
            s < 5400 -> "${s / 60} min ago"
            else -> "${s / 3600} h ago"
        }
    }
}
