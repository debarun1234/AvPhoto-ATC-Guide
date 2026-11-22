package dev.debarun.blrspotter.core

/** Standing eye height of a photographer at street level, metres. */
const val EYE_HEIGHT_M = 1.6

/** Assumed deck height of a flyover or bridge above the ground beside it, metres. Not measured. */
const val ELEVATED_DECK_M = 5.0

/**
 * A tall wall assumed to run along the aerodrome boundary, [heightM] above the ground on the road side.
 * Flat ground is assumed. Buildings, trees and fences elsewhere are not modelled.
 */
class Walls(rings: List<List<LatLon>>, val heightM: Double) {
    private val edges: List<Pair<Xy, Xy>> = rings.flatMap { ring ->
        val xy = ring.map(Blr.local::toXy)
        if (xy.size < 2) emptyList() else (0 until xy.size - 1).map { xy[it] to xy[it + 1] } + (xy.last() to xy.first())
    }

    val isActive: Boolean get() = heightM > 0.0 && edges.isNotEmpty()

    /**
     * Fraction (0..1) of the subject's height that shows above the wall, seen from [viewer] with eyes [eyeM]
     * above the ground. The subject spans [bottomM]..[topM]. Returns 1.0 when the line of sight never crosses the wall.
     */
    fun visibleFraction(viewer: LatLon, eyeM: Double, subject: LatLon, bottomM: Double, topM: Double): Double {
        if (!isActive || eyeM >= heightM) return 1.0
        val v = Blr.local.toXy(viewer)
        val s = Blr.local.toXy(subject)
        var f = Double.MAX_VALUE
        for (e in edges) {
            val t = Geo.segmentCrossing(v, s, e.first, e.second) ?: continue
            if (t < f) f = t
        }
        if (f == Double.MAX_VALUE || f <= 0.0) return 1.0
        // height at the subject's distance of the sight line that just grazes the wall top
        val grazeM = eyeM + (heightM - eyeM) / f
        val span = topM - bottomM
        if (span <= 0.0) return if (bottomM > grazeM) 1.0 else 0.0
        return ((topM - grazeM) / span).coerceIn(0.0, 1.0)
    }
}
