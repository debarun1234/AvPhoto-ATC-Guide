package dev.debarun.blrspotter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.debarun.blrspotter.ui.theme.BrandCrimson
import dev.debarun.blrspotter.ui.theme.BrandTeal
import dev.debarun.blrspotter.ui.theme.BrandYellow

/** True when the current colour scheme is a dark one. */
@Composable
fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * The page behind the glass cards: the plain background with three soft washes of the logo's teal,
 * crimson and yellow. Frosted cards need something to frost, and this is what shows through them.
 * The top of the screen is left plain so the status bar band stays seamless.
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val dark = isDarkScheme()
    val k = if (dark) 1f else 0.7f
    Canvas(modifier.fillMaxSize()) {
        drawRect(bg)
        fun wash(c: Color, cx: Float, cy: Float, r: Float, a: Float) = drawCircle(
            Brush.radialGradient(listOf(c.copy(alpha = a * k), Color.Transparent), center = Offset(size.width * cx, size.height * cy), radius = size.width * r),
            radius = size.width * r, center = Offset(size.width * cx, size.height * cy),
        )
        wash(BrandTeal, 0.05f, 0.38f, 0.75f, 0.30f)
        wash(BrandCrimson, 1.0f, 0.66f, 0.65f, 0.20f)
        wash(BrandYellow, 0.25f, 0.98f, 0.7f, 0.20f)
    }
}

/** A screen that opens on top of the tabs: it carries the same backdrop and is opaque while it slides. */
@Composable
fun GlassScreen(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        GlassBackdrop()
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/** Edge light for a glass panel: bright at the top left, fading to a faint rim at the bottom right. */
@Composable
fun glassEdge(): Brush {
    val cs = MaterialTheme.colorScheme
    return if (isDarkScheme()) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f)))
    else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), cs.outline.copy(alpha = 0.22f)))
}

/** The faint sheen across the top of a glass panel. */
@Composable
fun glassSheen(): Brush {
    val a = if (isDarkScheme()) 0.07f else 0.5f
    return Brush.linearGradient(listOf(Color.White.copy(alpha = a), Color.Transparent))
}

/** Logo-coloured gradient for hero text. */
@Composable
fun brandBrush(): Brush {
    val dark = isDarkScheme()
    return Brush.linearGradient(
        if (dark) listOf(Color(0xFF3FD8D4), Color(0xFFFF7B97), Color(0xFFFFD54A))
        else listOf(Color(0xFF00807E), Color(0xFFB3123A), Color(0xFFB07A00)),
    )
}
