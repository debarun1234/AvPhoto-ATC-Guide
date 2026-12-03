package dev.debarun.blrspotter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Flow
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.ui.theme.Golden
import kotlin.math.cos
import kotlin.math.sin

/** Colour of the best-spot marker on the dial and in its legend. Fixed, so it never matches the theme accent. */
val SpotMarker = Color(0xFF2EC4A0)

/** Azimuth sweep of the sun during a golden hour, start to end, clockwise. */
data class AzArc(val from: Double, val to: Double)

/**
 * Plan view of BLR: both runways, which way traffic is flowing, where the sun is, the arc the sun
 * sweeps through each golden hour, and the compass bearing of the best place to stand.
 */
@Composable
fun SunDial(
    flow: Flow,
    sunAz: Double,
    sunEl: Double,
    goldenMorning: AzArc?,
    goldenEvening: AzArc?,
    standBearing: Double?,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tm = rememberTextMeasurer()
    val label = TextStyle(fontSize = 11.sp, color = cs.onSurfaceVariant)
    val small = TextStyle(fontSize = 9.sp, color = cs.onSurfaceVariant)
    val axisHeading = Blr.north.heading09

    Canvas(modifier.aspectRatio(1f)) {
        val c = center
        val r = size.minDimension / 2 - 26.dp.toPx()
        fun polar(rad: Float, bearing: Double): Offset {
            val a = Geo.rad(bearing)
            return Offset(c.x + rad * sin(a).toFloat(), c.y - rad * cos(a).toFloat())
        }

        // compass ring and ticks
        drawCircle(cs.outlineVariant, r, c, style = Stroke(1.5.dp.toPx()))
        for (a in 0 until 360 step 10) {
            val len = when { a % 90 == 0 -> 10.dp.toPx(); a % 30 == 0 -> 6.dp.toPx(); else -> 3.dp.toPx() }
            drawLine(cs.outline, polar(r, a.toDouble()), polar(r - len, a.toDouble()), 1.dp.toPx())
        }
        listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).forEach { (t, b) ->
            val m = tm.measure(t, label)
            val p = polar(r + 15.dp.toPx(), b)
            drawText(m, topLeft = Offset(p.x - m.size.width / 2f, p.y - m.size.height / 2f))
        }

        // golden-hour arcs
        fun arc(a: AzArc?) {
            if (a == null) return
            var sweep = (a.to - a.from) % 360
            if (sweep < 0) sweep += 360
            drawArc(
                color = Golden, startAngle = (a.from - 90).toFloat(), sweepAngle = sweep.toFloat(), useCenter = false,
                topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r),
                style = Stroke(9.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        arc(goldenMorning); arc(goldenEvening)

        // runways: two parallel 4 km strips about 1.9 km apart, drawn to scale
        val half = r * 0.52f
        val sep = half * 2 * (1940f / 4000f)
        rotate(degrees = (axisHeading - 90.0).toFloat(), pivot = c) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
            for ((idx, y) in listOf(-sep / 2, sep / 2).withIndex()) {
                val yy = c.y + y
                // extended approach and climb-out paths
                val landX = if (flow == Flow.EAST) c.x - half else c.x + half
                val farX = if (flow == Flow.EAST) c.x + half else c.x - half
                val outLand = if (flow == Flow.EAST) c.x - r * 0.96f else c.x + r * 0.96f
                val outFar = if (flow == Flow.EAST) c.x + r * 0.96f else c.x - r * 0.96f
                drawLine(cs.secondary.copy(alpha = 0.7f), Offset(landX, yy), Offset(outLand, yy), 1.5.dp.toPx(), pathEffect = dash)
                drawLine(cs.tertiary.copy(alpha = 0.7f), Offset(farX, yy), Offset(outFar, yy), 1.5.dp.toPx(), pathEffect = dash)
                drawLine(cs.onSurface, Offset(c.x - half, yy), Offset(c.x + half, yy), 6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(cs.surface, Offset(c.x - half + 6.dp.toPx(), yy), Offset(c.x + half - 6.dp.toPx(), yy), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx())))
                // direction chevrons on the active runway direction
                val dir = if (flow == Flow.EAST) 1f else -1f
                for (k in -1..1) {
                    val x = c.x + k * half * 0.5f
                    drawLine(cs.surface, Offset(x - dir * 4.dp.toPx(), yy - 3.dp.toPx()), Offset(x + dir * 2.dp.toPx(), yy), 1.6.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(cs.surface, Offset(x - dir * 4.dp.toPx(), yy + 3.dp.toPx()), Offset(x + dir * 2.dp.toPx(), yy), 1.6.dp.toPx(), cap = StrokeCap.Round)
                }
                val l = if (idx == 0) "09L" else "09R"
                val rr = if (idx == 0) "27R" else "27L"
                val ml = tm.measure(l, small)
                val mr = tm.measure(rr, small)
                val ty = if (idx == 0) yy - 18.dp.toPx() else yy + 8.dp.toPx()
                drawText(ml, topLeft = Offset(c.x - half - ml.size.width / 2f + 2.dp.toPx(), ty))
                drawText(mr, topLeft = Offset(c.x + half - mr.size.width / 2f - 2.dp.toPx(), ty))
            }
        }

        // where to stand
        if (standBearing != null) {
            val p = polar(r * 0.80f, standBearing)
            drawLine(SpotMarker.copy(alpha = 0.45f), c, p, 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx())))
            drawCircle(SpotMarker, 7.dp.toPx(), p)
            drawCircle(Color.White, 3.dp.toPx(), p)
        }

        // the sun
        val sp = polar(r, sunAz)
        if (sunEl > -6) {
            drawLine(Golden.copy(alpha = 0.35f), c, sp, 1.dp.toPx())
            drawCircle(Golden.copy(alpha = 0.28f), 15.dp.toPx(), sp)
            drawCircle(Golden, 8.dp.toPx(), sp)
        } else {
            drawCircle(cs.outline, 8.dp.toPx(), sp, style = Stroke(2.dp.toPx()))
        }
    }
}

/** Plain-language key for the dial, using the same colours the dial draws with. */
@Composable
fun SunDialLegend(hasSpot: Boolean, sunUp: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LegendItem(Golden, CircleShape, 10.dp, 10.dp, if (sunUp) "Sun right now" else "Sun (below the horizon)")
            LegendItem(Golden, RoundedCornerShape(50), 16.dp, 5.dp, "Sun's path in golden hour")
            if (hasSpot) LegendItem(SpotMarker, CircleShape, 10.dp, 10.dp, "Direction of your best spot")
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LegendItem(cs.onSurface, RoundedCornerShape(50), 16.dp, 5.dp, "Runways, arrows show direction aircraft move")
            LegendItem(cs.secondary, RoundedCornerShape(50), 16.dp, 3.dp, "Dashed: aircraft approach")
            LegendItem(cs.tertiary, RoundedCornerShape(50), 16.dp, 3.dp, "Dashed: aircraft climb out")
        }
    }
}

@Composable
private fun LegendItem(color: Color, shape: androidx.compose.ui.graphics.Shape, w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(16.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(w).height(h).clip(shape).background(color)) }
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
