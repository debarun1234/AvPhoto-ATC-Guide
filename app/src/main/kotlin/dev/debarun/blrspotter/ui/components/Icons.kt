package dev.debarun.blrspotter.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object AppIcons {
    const val FLIGHT_PATH =
        "M21,16v-2l-8,-5V3.5c0,-0.83 -0.67,-1.5 -1.5,-1.5S10,2.67 10,3.5V9l-8,5v2l8,-2.5V19l-2,1.5V22l3.5,-1l3.5,1v-1.5L13,19v-5.5L21,16z"

    private const val SUN_PATH =
        "M12,7.5a4.5,4.5 0 1,0 0.01,0z" +
            "M11,1.5h2v3.5h-2z M11,19h2v3.5h-2z M1.5,11h3.5v2H1.5z M19,11h3.5v2H19z" +
            "M4.4,5.8l1.4,-1.4 2.5,2.5 -1.4,1.4z M15.7,17.1l1.4,-1.4 2.5,2.5 -1.4,1.4z" +
            "M17.1,8.3l-1.4,-1.4 2.5,-2.5 1.4,1.4z M5.8,19.6l-1.4,-1.4 2.5,-2.5 1.4,1.4z"

    private fun icon(name: String, path: String) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(path).toNodes(),
        fill = SolidColor(Color.Black),
    ).build()

    private fun lineIcon(name: String, path: String, width: Float = 1.8f) = ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = PathParser().parsePathString(path).toNodes(),
        stroke = SolidColor(Color.Black), strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

    /** A tab icon in two states: an outline, and the same outline with a soft fill and a heavier line when selected. */
    class NavIcon(val line: ImageVector, val active: ImageVector)

    private fun navIcon(name: String, stroke: String, fill: String): NavIcon {
        fun builder(n: String) = ImageVector.Builder(
            name = n, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        )
        val line = builder(name).addPath(
            pathData = PathParser().parsePathString(stroke).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()
        val active = builder("$name-active")
            .addPath(pathData = PathParser().parsePathString(fill).toNodes(), fill = SolidColor(Color.Black), fillAlpha = 0.3f)
            .addPath(
                pathData = PathParser().parsePathString(stroke).toNodes(),
                stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ).build()
        return NavIcon(line, active)
    }

    /** Sun on the horizon: golden hour. */
    val NavNow: NavIcon by lazy {
        navIcon("NavNow", "M3,18h18 M8,21.5h8 M12,8.5v2 M17.3,12.7l1.4,-1.4 M6.7,12.7l-1.4,-1.4 M7,18a5,5 0 0,1 10,0", "M7,18a5,5 0 0,1 10,0z")
    }

    /** Folded chart. */
    val NavMap: NavIcon by lazy {
        navIcon(
            "NavMap", "M3,6.5l6,-2.5 6,2.5 6,-2.5v13.5l-6,2.5 -6,-2.5 -6,2.5z M9,4v13.5 M15,6.5v13.5",
            "M3,6.5l6,-2.5 6,2.5 6,-2.5v13.5l-6,2.5 -6,-2.5 -6,2.5z",
        )
    }

    /** Viewfinder frame with a focus point: planning the shot. */
    val NavPlan: NavIcon by lazy {
        navIcon(
            "NavPlan",
            "M4,9V6a2,2 0 0,1 2,-2h3 M15,4h3a2,2 0 0,1 2,2v3 M20,15v3a2,2 0 0,1 -2,2h-3 M9,20H6a2,2 0 0,1 -2,-2v-3 M12,9.8a2.2,2.2 0 1,0 0.01,0z",
            "M6,4h12a2,2 0 0,1 2,2v12a2,2 0 0,1 -2,2H6a2,2 0 0,1 -2,-2V6a2,2 0 0,1 2,-2z",
        )
    }

    /** Two slider controls, like a cockpit panel. */
    val NavSettings: NavIcon by lazy {
        navIcon(
            "NavSettings",
            "M4,7h8 M18,7h2 M4,17h2 M12,17h8 M12,7a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z M6,17a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z",
            "M12,7a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z M6,17a3,3 0 1,0 6,0a3,3 0 1,0 -6,0z",
        )
    }

    val StarLine: ImageVector by lazy {
        lineIcon("StarLine", "M12,3.5l2.6,5.3 5.9,0.9 -4.3,4.1 1,5.8 -5.2,-2.7 -5.2,2.7 1,-5.8 -4.3,-4.1 5.9,-0.9z")
    }

    /** Radar scope: two range rings and a sweep line. */
    val Radar: ImageVector by lazy {
        lineIcon("Radar", "M12,3a9,9 0 1,0 0.01,0z M12,7.5a4.5,4.5 0 1,0 0.01,0z M12,12L18.4,5.6 M12,12h0.01")
    }

    /** Crosshair: the position-fix marker. */
    val Crosshair: ImageVector by lazy {
        lineIcon("Crosshair", "M12,7a5,5 0 1,0 0.01,0z M12,2v3 M12,19v3 M2,12h3 M19,12h3 M12,12h0.01")
    }

    /** Runway seen in perspective: edge lines converging, dashed centreline. */
    val Runway: ImageVector by lazy {
        lineIcon("Runway", "M7.5,21L10.5,3 M16.5,21L13.5,3 M12,20v-2.5 M12,15v-2.5 M12,10v-2 M12,6v-1.5")
    }

    val Flight: ImageVector by lazy { icon("Flight", FLIGHT_PATH) }
    val Sun: ImageVector by lazy { icon("Sun", SUN_PATH) }
}
