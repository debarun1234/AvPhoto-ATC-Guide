package dev.debarun.blrspotter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Sun
import dev.debarun.blrspotter.ui.theme.Golden
import java.time.Duration
import java.time.Instant

/**
 * One line that shows the day: the daylight stretch, the two golden hours in gold, and a marker for now.
 * It spans from half an hour before the first light to half an hour after the last.
 */
@Composable
fun DayBar(day: Sun.Day, now: Instant, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val morning = day.window(Sun.Kind.GOLDEN_MORNING)
    val evening = day.window(Sun.Kind.GOLDEN_EVENING)
    val midnight = day.date.atStartOfDay(Blr.zone).toInstant()
    val first = listOfNotNull(morning?.start, day.sunrise).minOrNull() ?: midnight.plus(Duration.ofMinutes(330))
    val last = listOfNotNull(evening?.end, day.sunset).maxOrNull() ?: midnight.plus(Duration.ofMinutes(1170))
    val from = first.minus(Duration.ofMinutes(30))
    val total = Duration.between(from, last.plus(Duration.ofMinutes(30))).toMillis().toFloat().coerceAtLeast(1f)
    fun frac(i: Instant) = (Duration.between(from, i).toMillis() / total).coerceIn(0f, 1f)

    val track = cs.surfaceContainerHighest
    val daylight = cs.secondary.copy(alpha = 0.28f)
    val marker = cs.onSurface
    val ring = cs.surfaceContainer

    Canvas(modifier.fillMaxWidth().height(34.dp)) {
        val h = 14.dp.toPx()
        val top = (size.height - h) / 2
        val r = CornerRadius(h / 2)
        fun bar(a: Float, b: Float, color: androidx.compose.ui.graphics.Color) {
            val x0 = a * size.width
            val w = (b - a) * size.width
            if (w > 0f) drawRoundRect(color, Offset(x0, top), Size(w, h), r)
        }
        drawRoundRect(track, Offset(0f, top), Size(size.width, h), r)
        val rise = day.sunrise
        val set = day.sunset
        if (rise != null && set != null) bar(frac(rise), frac(set), daylight)
        morning?.let { bar(frac(it.start), frac(it.end), Golden) }
        evening?.let { bar(frac(it.start), frac(it.end), Golden) }

        val x = frac(now) * size.width
        drawLine(marker, Offset(x, 2.dp.toPx()), Offset(x, size.height - 2.dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(ring, radius = 7.dp.toPx(), center = Offset(x, size.height / 2))
        drawCircle(marker, radius = 4.5.dp.toPx(), center = Offset(x, size.height / 2))
    }
}
