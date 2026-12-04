package dev.debarun.blrspotter.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import dev.debarun.blrspotter.core.Shot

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

    // ---- line icons used by the cards and guide
    val Chevron: ImageVector by lazy { lineIcon("Chevron", "M6,9l6,6 6,-6", 2f) }
    val SunLine: ImageVector by lazy {
        lineIcon("SunLine", "M12,8a4,4 0 1,0 0.01,0z M12,2.5v2 M12,19.5v2 M2.5,12h2 M19.5,12h2 M5.3,5.3l1.4,1.4 M17.3,17.3l1.4,1.4 M18.7,5.3l-1.4,1.4 M6.7,17.3l-1.4,1.4")
    }
    val Wind: ImageVector by lazy { lineIcon("Wind", "M3,8h10a3,3 0 1,0 -3,-3 M3,12h15a3,3 0 1,1 -3,3 M3,16h7") }
    val Camera: ImageVector by lazy {
        lineIcon("Camera", "M4,8a2,2 0 0,1 2,-2h2l1.5,-2h5L16,6h2a2,2 0 0,1 2,2v9a2,2 0 0,1 -2,2H6a2,2 0 0,1 -2,-2z M12,9.5a3.5,3.5 0 1,0 0.01,0z")
    }
    val Shield: ImageVector by lazy { lineIcon("Shield", "M12,3l7,3v5c0,4.5 -3,8 -7,10 -4,-2 -7,-5.5 -7,-10V6z M12,8v4 M12,15h0.01") }
    val Download: ImageVector by lazy { lineIcon("Download", "M12,4v11 M7.5,11l4.5,4.5 4.5,-4.5 M5,20h14") }
    val Pin: ImageVector by lazy {
        lineIcon("Pin", "M12,21s-6.5,-5.6 -6.5,-11a6.5,6.5 0 0,1 13,0c0,5.4 -6.5,11 -6.5,11z M12,7.8a2.2,2.2 0 1,0 0.01,0z")
    }
    val Info: ImageVector by lazy { lineIcon("Info", "M12,3a9,9 0 1,0 0.01,0z M12,11v5 M12,7.8h0.01") }
    val Book: ImageVector by lazy {
        lineIcon("Book", "M12,6.5C10.5,5.2 8.5,4.5 5,4.5v13c3.5,0 5.5,0.7 7,2 1.5,-1.3 3.5,-2 7,-2v-13c-3.5,0 -5.5,0.7 -7,2z M12,6.5v13")
    }
    val Person: ImageVector by lazy { lineIcon("Person", "M12,4a4,4 0 1,0 0.01,0z M4.5,20.5c0.8,-3.6 3.8,-5.5 7.5,-5.5s6.7,1.9 7.5,5.5") }
    // One icon per shot, drawn to show the moment: nose-on, descending, wheels down, nose lifting, climbing.
    private val headOn by lazy { lineIcon("HeadOn", "M12,9.2a2.4,2.4 0 1,0 0.01,0z M12,9.2V4.8 M10,5h4 M2.5,13.2l6.8,-0.6 M21.5,13.2l-6.8,-0.6 M6.2,15.4a1.3,1.3 0 1,0 0.01,0z M17.8,15.4a1.3,1.3 0 1,0 0.01,0z", 1.6f) }
    private val lowFinal by lazy { lineIcon("LowFinal", "M17.5,11.03 L16.23,9.28 L7.5,7.9 L4.89,3.7 L3.22,3.43 L2.5,7.97 L3.52,9.68 L8.55,10.48 L5.48,13.6 L8,14 L12.75,11.14 L15.69,11.61z M3,20.5h18 M20.5,12v6.6 M19.2,13.8l1.3,-1.8 1.3,1.8 M19.2,16.8l1.3,1.8 1.3,-1.8", 1.6f) }
    private val touchdown by lazy { lineIcon("Touchdown", "M18.66,14.04 L17.05,12.59 L8.22,13.05 L4.8,9.49 L3.1,9.58 L3.34,14.16 L4.7,15.62 L9.79,15.36 L7.43,19.05 L9.98,18.92 L14.03,15.13 L17,14.98z M3,20.5h18 M4.5,18.3h-1.5 M5.2,16.3h-2.2", 1.6f) }
    private val rotation by lazy { lineIcon("Rotation", "M18.01,11.88 L16.15,10.76 L7.57,12.9 L3.53,10.06 L1.88,10.47 L2.99,14.92 L4.6,16.1 L9.55,14.86 L7.94,18.94 L10.41,18.33 L13.67,13.83 L16.56,13.12z M3,20.5h18 M19,20.5a7,7 0 0,0 -0.9,-3.4", 1.6f) }
    private val climbOut by lazy { lineIcon("ClimbOut", "M20.3,5.97 L18.21,5.41 L10.55,9.83 L5.88,8.21 L4.41,9.06 L6.7,13.03 L8.57,13.72 L12.99,11.17 L12.57,15.53 L14.78,14.26 L16.67,9.04 L19.25,7.56z M3,20.5h18 M4,16l1.8,-1.6 M7.4,12.8l1.8,-1.6", 1.6f) }

    fun shot(s: Shot): ImageVector = when (s) {
        Shot.HEAD_ON_APPROACH -> headOn
        Shot.LOW_FINAL -> lowFinal
        Shot.TOUCHDOWN -> touchdown
        Shot.ROTATION -> rotation
        Shot.CLIMB_OUT -> climbOut
    }
    val Layers: ImageVector by lazy { lineIcon("Layers", "M12,3l9,5 -9,5 -9,-5z M3,12.5l9,5 9,-5 M3,16.5l9,5 9,-5") }
    val Palette: ImageVector by lazy {
        lineIcon("Palette", "M12,3a9,9 0 1,0 0,18c1.2,0 1.8,-0.9 1.5,-2 -0.4,-1.4 0.5,-2.5 2,-2.5h2A3.5,3.5 0 0,0 21,12.5C21,7.3 17,3 12,3z M7.5,11h0.01 M10,7.5h0.01 M14.5,7.5h0.01")
    }
    val Clock: ImageVector by lazy { lineIcon("Clock", "M12,3a9,9 0 1,0 0.01,0z M12,7v5l3,2") }
}
