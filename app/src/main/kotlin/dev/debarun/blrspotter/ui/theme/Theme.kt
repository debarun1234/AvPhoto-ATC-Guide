package dev.debarun.blrspotter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.debarun.blrspotter.data.ThemeMode

val Golden = Color(0xFFFFB547)
val Sky = Color(0xFF8CC8FF)

/** The Kempegowda International Airport logo colours. */
val BrandTeal = Color(0xFF04ADAA)
val BrandCrimson = Color(0xFFDB1E49)
val BrandYellow = Color(0xFFFFD500)
val BrandOrange = Color(0xFFF7A709)

private fun dark() = darkColorScheme(
    primary = Color(0xFF3FD8D4), onPrimary = Color(0xFF00201F),
    primaryContainer = Color(0xFF00504E), onPrimaryContainer = Color(0xFFA6F2EF),
    secondary = Color(0xFFFFD54A), onSecondary = Color(0xFF3B2F00),
    secondaryContainer = Color(0xFF574500), onSecondaryContainer = Color(0xFFFFE690),
    tertiary = Color(0xFFFF7B97), onTertiary = Color(0xFF4B0016),
    tertiaryContainer = Color(0xFF7A1530), onTertiaryContainer = Color(0xFFFFD9E0),
    background = Color(0xFF061316),
    onBackground = Color(0xFFE3EFEF),
    surface = Color(0xFF061316),
    onSurface = Color(0xFFE3EFEF),
    surfaceVariant = Color(0xFF1B3234), onSurfaceVariant = Color(0xFFA2BCBD),
    surfaceDim = Color(0xFF041012),
    surfaceBright = Color(0xFF1F383B),
    surfaceContainerLowest = Color(0xFF041012),
    surfaceContainerLow = Color(0xFF0B1D20),
    surfaceContainer = Color(0xFF0F262A),
    surfaceContainerHigh = Color(0xFF153035),
    surfaceContainerHighest = Color(0xFF1B3A3F),
    outline = Color(0xFF5E8184), outlineVariant = Color(0xFF244448),
)

private val light = lightColorScheme(
    primary = Color(0xFF00807E), onPrimary = Color.White,
    primaryContainer = Color(0xFFB4F1EF), onPrimaryContainer = Color(0xFF00201F),
    secondary = Color(0xFF7A5C00), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE690), onSecondaryContainer = Color(0xFF251A00),
    tertiary = Color(0xFFB3123A), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E0), onTertiaryContainer = Color(0xFF3F0010),
    background = Color(0xFFF2F9F8), onBackground = Color(0xFF0F1F20),
    surface = Color(0xFFF2F9F8), onSurface = Color(0xFF0F1F20),
    surfaceVariant = Color(0xFFD9E8E7), onSurfaceVariant = Color(0xFF3F5556),
    surfaceDim = Color(0xFFD0DEDD), surfaceBright = Color(0xFFF2F9F8),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEAF4F3),
    surfaceContainer = Color(0xFFE3EFEE), surfaceContainerHigh = Color(0xFFDBEAE9),
    surfaceContainerHighest = Color(0xFFD3E4E3),
    outline = Color(0xFF6B8586), outlineVariant = Color(0xFFBCD3D2),
)

private val type = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    )
}

private val shapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
)

@Composable
@ReadOnlyComposable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * The whole interface is drawn a little smaller than the phone's display size so that more fits on screen.
 * Text still follows the phone's font-size setting. 1.0 is the phone's own size.
 */
private const val UI_SCALE = 0.88f

@Composable
fun SpotterTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val scheme: ColorScheme = if (isDark(mode)) dark() else light
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * UI_SCALE, d.fontScale)) {
        MaterialTheme(colorScheme = scheme, typography = type, shapes = shapes, content = content)
    }
}

/** Green / amber / coral for a 0..100 score, readable on both light and dark surfaces. */
@Composable
@ReadOnlyComposable
fun scoreColor(score: Int): Color {
    val dark = MaterialTheme.colorScheme.background.red < 0.5f
    return when {
        score >= 75 -> if (dark) Color(0xFF4CE0A0) else Color(0xFF16774A)
        score >= 50 -> if (dark) Golden else Color(0xFF8A5300)
        else -> if (dark) Color(0xFFFF8B6B) else Color(0xFFB3401F)
    }
}
