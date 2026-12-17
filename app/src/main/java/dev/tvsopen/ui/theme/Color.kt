package dev.tvsopen.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Maddy Teal accent: #00BFA6
private val MaddyTeal = Color(0xFF00BFA6)
private val MaddyTealLight = Color(0xFF5EEAD4)
private val MaddyTealDark = Color(0xFF0D9488)

@Composable
fun MaddyLightColorScheme() = lightColorScheme(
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
fun MaddyDarkColorScheme() = darkColorScheme(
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