package dev.debarun.blrspotter.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

    val Flight: ImageVector by lazy { icon("Flight", FLIGHT_PATH) }
    val Sun: ImageVector by lazy { icon("Sun", SUN_PATH) }
}
