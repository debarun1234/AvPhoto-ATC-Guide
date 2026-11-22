package dev.debarun.blrspotter.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.view.MotionEvent
import dev.debarun.blrspotter.core.Aircraft
import dev.debarun.blrspotter.core.Lookup
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Overlay

/** Altitude colour used on the map and in the legend. */
fun altitudeColor(ac: Aircraft): Int {
    val a = ac.altFt
    return when {
        ac.onGround -> 0xFF8A94A6.toInt()
        a == null -> 0xFF8A94A6.toInt()
        a < 5_000 -> 0xFF4FD1A5.toInt()
        a < 15_000 -> 0xFFFFB547.toInt()
        a < 30_000 -> 0xFF5AB0FF.toInt()
        else -> 0xFFB69CFF.toInt()
    }
}

/**
 * Draws every aircraft in one pass and moves each one along its track between feed updates,
 * so traffic glides instead of jumping every few seconds.
 */
class AircraftOverlay(private val map: MapView) : Overlay() {
    var aircraft: List<Aircraft> = emptyList()
    var fetchedAtMs: Long = 0L
    var selectedHex: String? = null
    var onTap: (Aircraft?) -> Unit = {}

    private class Hit(val ac: Aircraft, val x: Float, val y: Float)

    private val density = map.resources.displayMetrics.density
    private val hits = ArrayList<Hit>()
    private val pt = Point()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.09f; color = 0xCC0B1220.toInt() }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * density; color = 0xFFFFFFFF.toInt() }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f * density; color = 0xFFFFFFFF.toInt(); setShadowLayer(3f * density, 0f, 0f, 0xFF000000.toInt())
    }

    /** Aeroplane silhouette pointing up, in a -1..1 box. */
    private val shape = Path().apply {
        val right = listOf(
            0.10f to -0.70f, 0.12f to -0.25f, 0.95f to 0.15f, 0.95f to 0.32f,
            0.12f to 0.12f, 0.10f to 0.62f, 0.38f to 0.86f, 0.38f to 0.98f, 0.0f to 0.88f,
        )
        moveTo(0f, -1f)
        right.forEach { lineTo(it.first, it.second) }
        right.dropLast(1).reversed().forEach { lineTo(-it.first, it.second) }
        close()
    }

    override fun draw(c: Canvas, proj: Projection) {
        val zoom = map.zoomLevelDouble
        val aheadBase = (System.currentTimeMillis() - fetchedAtMs) / 1000.0
        val w = map.width
        val h = map.height
        val base = (if (zoom >= 12) 15f else if (zoom >= 8) 12f else 9f) * density
        hits.clear()
        for (ac in aircraft) {
            if (ac.onGround && zoom < 10.5) continue
            val p = Lookup.deadReckon(ac, aheadBase + (ac.seenPosSec ?: 0.0)) ?: continue
            proj.toPixels(GeoPoint(p.lat, p.lon), pt)
            if (pt.x < -60 || pt.y < -60 || pt.x > w + 60 || pt.y > h + 60) continue
            val sel = ac.hex == selectedHex
            val s = if (sel) base * 1.35f else base
            c.save()
            c.translate(pt.x.toFloat(), pt.y.toFloat())
            c.rotate((ac.track ?: 0.0).toFloat())
            c.scale(s, s)
            fill.color = altitudeColor(ac)
            c.drawPath(shape, fill)
            c.drawPath(shape, edge)
            c.restore()
            if (sel) c.drawCircle(pt.x.toFloat(), pt.y.toFloat(), s * 1.15f, ring)
            if (zoom >= 10.5 || sel) (ac.callsign ?: ac.reg)?.let { c.drawText(it, pt.x + s * 0.95f, pt.y + 4f * density, label) }
            hits.add(Hit(ac, pt.x.toFloat(), pt.y.toFloat()))
        }
    }

    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        val reach = 30f * density
        val best = hits.minByOrNull { (it.x - e.x) * (it.x - e.x) + (it.y - e.y) * (it.y - e.y) }
            ?.takeIf { (it.x - e.x) * (it.x - e.x) + (it.y - e.y) * (it.y - e.y) <= reach * reach }
        if (best != null) { onTap(best.ac); return true }
        return false
    }
}
