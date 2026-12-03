package dev.debarun.blrspotter.ui.components

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.Shader
import dev.debarun.blrspotter.core.Trail
import dev.debarun.blrspotter.core.TrailPoint
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/** Where the selected aircraft has been, drawn as a ribbon whose colour follows altitude. */
class TrailOverlay(map: MapView) : Overlay() {
    var points: List<TrailPoint> = emptyList()

    /** Scheduled departure airport, when known. Receivers do not cover every part of a flight, so the tracked path
     *  can begin well after take-off; the gap is drawn dashed and never as if it were tracked. */
    var origin: dev.debarun.blrspotter.core.LatLon? = null
    var originCode: String? = null

    private val density = map.resources.displayMetrics.density
    private val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 7f * density; color = 0x99000000.toInt()
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f * density; strokeCap = Paint.Cap.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * density; color = 0xFFFFFFFF.toInt() }
    private val gapLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f * density; color = 0xCCFFFFFF.toInt()
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f * density, 8f * density), 0f)
    }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f * density; color = 0xFFFFFFFF.toInt(); setShadowLayer(3f * density, 0f, 0f, 0xFF000000.toInt())
    }
    private val path = Path()
    private val tmp = Point()
    private val gp = GeoPoint(0.0, 0.0)

    override fun draw(c: Canvas, map: MapView, shadow: Boolean) {
        if (shadow || points.size < 2) return
        val proj = map.projection
        val n = points.size
        val xs = FloatArray(n); val ys = FloatArray(n)
        for (i in 0 until n) {
            gp.setCoords(points[i].pos.lat, points[i].pos.lon)
            proj.toPixels(gp, tmp)
            xs[i] = tmp.x.toFloat(); ys[i] = tmp.y.toFloat()
        }
        path.reset()
        path.moveTo(xs[0], ys[0])
        for (i in 1 until n) path.lineTo(xs[i], ys[i])
        c.drawPath(path, casing)
        val w = map.width.toFloat(); val h = map.height.toFloat()
        for (i in 1 until n) {
            // skip segments that are entirely off screen
            if ((xs[i - 1] < 0 && xs[i] < 0) || (xs[i - 1] > w && xs[i] > w) || (ys[i - 1] < 0 && ys[i] < 0) || (ys[i - 1] > h && ys[i] > h)) continue
            val c0 = Trail.color(points[i - 1].altFt); val c1 = Trail.color(points[i].altFt)
            line.shader = if (c0 == c1) null else LinearGradient(xs[i - 1], ys[i - 1], xs[i], ys[i], c0, c1, Shader.TileMode.CLAMP)
            line.color = c1
            c.drawLine(xs[i - 1], ys[i - 1], xs[i], ys[i], line)
        }
        line.shader = null
        // the untracked stretch between the departure airport and where tracking begins
        origin?.let { o ->
            if (dev.debarun.blrspotter.core.Geo.distance(o, points[0].pos) > GAP_M) {
                gp.setCoords(o.lat, o.lon); proj.toPixels(gp, tmp)
                val ox = tmp.x.toFloat(); val oy = tmp.y.toFloat()
                c.drawLine(ox, oy, xs[0], ys[0], gapLine)
                dot.color = 0xFFFFFFFF.toInt()
                c.drawCircle(ox, oy, 4f * density, dot)
                originCode?.let { c.drawText(it, ox + 7f * density, oy - 7f * density, tag) }
            }
        }
        // where the track begins
        dot.color = Trail.color(points[0].altFt)
        c.drawCircle(xs[0], ys[0], 5f * density, dot)
        c.drawCircle(xs[0], ys[0], 5f * density, dotRing)
    }

    private companion object { const val GAP_M = 30_000.0 }
}
