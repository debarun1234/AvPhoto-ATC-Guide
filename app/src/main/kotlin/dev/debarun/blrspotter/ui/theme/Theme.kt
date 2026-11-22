package dev.debarun.blrspotter.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.debarun.blrspotter.data.ThemeMode

val Golden = Color(0xFFFFB547)
val Sky = Color(0xFF8CC8FF)

private fun dark(black: Boolean) = darkColorScheme(
    primary = Golden, onPrimary = Color(0xFF3B2500),
    primaryContainer = Color(0xFF5A3A00), onPrimaryContainer = Color(0xFFFFDDB0),
    secondary = Sky, onSecondary = Color(0xFF00344F),
    secondaryContainer = Color(0xFF144B6F), onSecondaryContainer = Color(0xFFCDE8FF),
    tertiary = Color(0xFFFF9B7A), onTertiary = Color(0xFF4A1700),
    tertiaryContainer = Color(0xFF6A2B13), onTertiaryContainer = Color(0xFFFFDBCF),
    background = if (black) Color.Black else Color(0xFF0A0F1A),
    onBackground = Color(0xFFE6EAF2),
    surface = if (black) Color.Black else Color(0xFF0A0F1A),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF1F2C44), onSurfaceVariant = Color(0xFFA3AEC4),
    surfaceDim = if (black) Color.Black else Color(0xFF070B14),
    surfaceBright = Color(0xFF222F48),
    surfaceContainerLowest = if (black) Color.Black else Color(0xFF070B14),
    surfaceContainerLow = if (black) Color(0xFF080B11) else Color(0xFF0F1623),
    surfaceContainer = if (black) Color(0xFF0D121B) else Color(0xFF131C2C),
    surfaceContainerHigh = if (black) Color(0xFF131A26) else Color(0xFF192438),
    surfaceContainerHighest = if (black) Color(0xFF1A2231) else Color(0xFF1F2C44),
    outline = Color(0xFF5F6E8A), outlineVariant = if (black) Color(0xFF1E2636) else Color(0xFF27324A),
)

private val light = lightColorScheme(
    primary = Color(0xFF8A5300), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDB0), onPrimaryContainer = Color(0xFF2C1700),
    secondary = Color(0xFF00629B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE5FF), onSecondaryContainer = Color(0xFF001D33),
    tertiary = Color(0xFFA33F1F), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCF), onTertiaryContainer = Color(0xFF390C00),
    background = Color(0xFFFBF8F2), onBackground = Color(0xFF1C1B17),
    surface = Color(0xFFFBF8F2), onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFEAE4D8), onSurfaceVariant = Color(0xFF4D4639),
    surfaceDim = Color(0xFFDDD8CC), surfaceBright = Color(0xFFFBF8F2),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = Color(0xFFF0EBE1), surfaceContainerHigh = Color(0xFFEAE4D8),
    surfaceContainerHighest = Color(0xFFE3DCCE),
    outline = Color(0xFF7F7667), outlineVariant = Color(0xFFD3CBBB),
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
    ThemeMode.DARK, ThemeMode.BLACK -> true
}

@Composable
fun SpotterTheme(mode: ThemeMode, dynamic: Boolean, content: @Composable () -> Unit) {
    val darkTheme = isDark(mode)
    val ctx = LocalContext.current
    val scheme: ColorScheme = when {
        dynamic && Build.VERSION.SDK_INT >= 31 ->
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        darkTheme -> dark(mode == ThemeMode.BLACK)
        else -> light
    }
    MaterialTheme(colorScheme = scheme, typography = type, shapes = shapes, content = content)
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
