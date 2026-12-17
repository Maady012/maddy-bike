package dev.tvsopen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

// Maddy Teal accent: #00BFA6
private val MaddyTeal = Color(0xFF00BFA6)
private val MaddyTealLight = Color(0xFF5EEAD4)
private val MaddyTealDark = Color(0xFF0D9488)

@Composable
private fun MaddyLightColorScheme() = lightColorScheme(
    primary = MaddyTeal,
    primaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF0F766E),
    secondaryContainer = Color(0xFF99F6E4),
    tertiary = Color(0xFF14B8A6),
    tertiaryContainer = Color(0xFF5EEAD4),
    surface = Color.White,
    surfaceVariant = Color(0xFFF0FDF4),
    background = Color(0xFFFAFAFA),
    error = Color(0xFFDC2626),
    onPrimary = Color.White,
    onPrimaryContainer = Color(0xFF134E4A),
    onSecondary = Color.White,
    onSecondaryContainer = Color(0xFF134E4A),
    onTertiary = Color.White,
    onTertiaryContainer = Color(0xFF134E4A),
    onSurface = Color(0xFF181C1B),
    onSurfaceVariant = Color(0xFF444746),
    onBackground = Color(0xFF181C1B),
    onError = Color.White,
    outline = Color(0xFF747978),
    outlineVariant = Color(0xFFC4C7C6),
    inverseSurface = Color(0xFF2D3130),
    inverseOnSurface = Color(0xFFF1F0F0),
    shadow = Color(0xFF000000),
    scrim = Color(0xFF000000),
    surfaceTint = MaddyTeal,
)

@Composable
private fun MaddyDarkColorScheme() = darkColorScheme(
    primary = MaddyTealLight,
    primaryContainer = Color(0xFF0F766E),
    secondary = Color(0xFF2DD4BF),
    secondaryContainer = Color(0xFF0F766E),
    tertiary = Color(0xFF5EEAD4),
    tertiaryContainer = Color(0xFF0F766E),
    surface = Color(0xFF1C1F1E),
    surfaceVariant = Color(0xFF444746),
    background = Color(0xFF181C1B),
    error = Color(0xFFEF4444),
    onPrimary = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    onSecondary = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    onTertiary = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFFCCFBF1),
    onSurface = Color(0xFFE6E6E5),
    onSurfaceVariant = Color(0xFFC4C7C6),
    onBackground = Color(0xFFE6E6E5),
    onError = Color(0xFF181C1B),
    outline = Color(0xFF8E9392),
    outlineVariant = Color(0xFF444746),
    inverseSurface = Color(0xFFE6E6E5),
    inverseOnSurface = Color(0xFF2D3130),
    shadow = Color(0xFF000000),
    scrim = Color(0xFF000000),
    surfaceTint = MaddyTealLight,
)

@Composable
private fun MaddyTypography() = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = -0.25.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun MaddyBike(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MaddyDarkColorScheme() else MaddyLightColorScheme()
    val typography = MaddyTypography()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content,
    )
}

@Composable
fun MaddySurface(
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.MaterialTheme.shapes.medium,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = color,
        shape = shape,
        tonalElevation = 2.dp,
        content = content,
    )
}