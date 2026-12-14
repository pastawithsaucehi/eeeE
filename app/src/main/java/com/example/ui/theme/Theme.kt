package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class LabVisualMode {
    STANDARD,
    BASIC,
    COMPLEX,
    SUPER_COMPLEX,
    HAYMAN,
    LIQUID_GLASS
}

private val LabDarkColorScheme = darkColorScheme(
    primary = CyanHover,
    onPrimary = LabObsidian,
    primaryContainer = CyanHoverDim,
    onPrimaryContainer = CyanHover,
    secondary = EmeraldActive,
    onSecondary = LabObsidian,
    secondaryContainer = EmeraldActiveDim,
    onSecondaryContainer = EmeraldActive,
    tertiary = AmberWarning,
    onTertiary = LabObsidian,
    tertiaryContainer = AmberWarningDim,
    onTertiaryContainer = AmberWarning,
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = LabObsidian,
    onBackground = LabTextPrimary,
    surface = LabSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = LabSurfaceElevated,
    onSurfaceVariant = LabTextSecondary,
    outline = LabOutline
)

private val ComplexDarkColorScheme = darkColorScheme(
    primary = ComplexTeal,
    onPrimary = LabObsidian,
    primaryContainer = CyanHoverDim,
    onPrimaryContainer = ComplexTeal,
    secondary = ComplexMint,
    onSecondary = LabObsidian,
    secondaryContainer = EmeraldActiveDim,
    onSecondaryContainer = ComplexMint,
    tertiary = AmberWarning,
    onTertiary = LabObsidian,
    tertiaryContainer = AmberWarningDim,
    onTertiaryContainer = AmberWarning,
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = LabObsidian,
    onBackground = LabTextPrimary,
    surface = LabSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = LabSurfaceElevated,
    onSurfaceVariant = LabTextSecondary,
    outline = ComplexOutline
)

private val SuperComplexDarkColorScheme = darkColorScheme(
    primary = CyanHover,
    onPrimary = LabObsidian,
    primaryContainer = CyanHoverDim,
    onPrimaryContainer = CyanHover,
    secondary = SuperGold,
    onSecondary = LabObsidian,
    secondaryContainer = AmberWarningDim,
    onSecondaryContainer = SuperGold,
    tertiary = SuperViolet,
    onTertiary = LabObsidian,
    tertiaryContainer = Color(0xFF3D1E6D),
    onTertiaryContainer = SuperViolet,
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = LabObsidian,
    onBackground = LabTextPrimary,
    surface = LabSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = LabSurfaceElevated,
    onSurfaceVariant = LabTextSecondary,
    outline = LabOutline
)

private val HaymanDarkColorScheme = darkColorScheme(
    primary = CyanHover,
    onPrimary = LabObsidian,
    primaryContainer = CyanHoverDim,
    onPrimaryContainer = CyanHover,
    secondary = EmeraldActive,
    onSecondary = LabObsidian,
    secondaryContainer = EmeraldActiveDim,
    onSecondaryContainer = EmeraldActive,
    tertiary = HaymanAmber,
    onTertiary = LabObsidian,
    tertiaryContainer = AmberWarningDim,
    onTertiaryContainer = HaymanAmber,
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = LabObsidian,
    onBackground = LabTextPrimary,
    surface = LabSurface,
    onSurface = LabTextPrimary,
    surfaceVariant = LabSurfaceElevated,
    onSurfaceVariant = LabTextSecondary,
    outline = LabOutline
)

private val LiquidGlassDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7BE8FF),
    onPrimary = Color(0xFF042235),
    primaryContainer = Color(0xFF14466B),
    onPrimaryContainer = Color(0xFFD6F7FF),
    secondary = Color(0xFF72F5C8),
    onSecondary = Color(0xFF052A1D),
    secondaryContainer = Color(0xFF13483A),
    onSecondaryContainer = Color(0xFFD3FFF0),
    tertiary = Color(0xFFD5B8FF),
    onTertiary = Color(0xFF28114A),
    tertiaryContainer = Color(0xFF3E266B),
    onTertiaryContainer = Color(0xFFF1E6FF),
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = Color(0xFF081526),
    onBackground = Color(0xFFEAF6FF),
    surface = Color(0xFF112540),
    onSurface = Color(0xFFEAF6FF),
    surfaceVariant = Color(0xFF1A3557),
    onSurfaceVariant = Color(0xFF9AC2E3),
    outline = Color(0xFF66A4D9)
)

private val LiquidGlassLightColorScheme = lightColorScheme(
    primary = Color(0xFF0077C2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEFF),
    onPrimaryContainer = Color(0xFF003258),
    secondary = Color(0xFF008F6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F6E9),
    onSecondaryContainer = Color(0xFF003828),
    tertiary = Color(0xFF6F42C1),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE2FF),
    onTertiaryContainer = Color(0xFF2D0D66),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFF7F0000),
    background = Color(0xFFE9F4FC),
    onBackground = Color(0xFF0B2239),
    surface = Color(0xFFF6FBFF),
    onSurface = Color(0xFF0B2239),
    surfaceVariant = Color(0xFFDCEDF9),
    onSurfaceVariant = Color(0xFF3C5E7B),
    outline = Color(0xFF79AED9)
)

private val BasicDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF06131F),
    primaryContainer = Color(0xFF0C3654),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF042117),
    secondaryContainer = Color(0xFF093D2D),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF241802),
    tertiaryContainer = Color(0xFF452E05),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = CoralSpike,
    onError = Color.White,
    errorContainer = CoralSpikeDim,
    onErrorContainer = CoralSpike,
    background = Color(0xFF090E16),
    onBackground = LabTextPrimary,
    surface = Color(0xFF101826),
    onSurface = LabTextPrimary,
    surfaceVariant = Color(0xFF182438),
    onSurfaceVariant = LabTextSecondary,
    outline = Color(0xFF2A3B55)
)

private val LabStudioShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val LabLightColorScheme = lightColorScheme(
    primary = BlueprintPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EEF8),
    onPrimaryContainer = Color(0xFF003554),
    secondary = BlueprintSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F4E5),
    onSecondaryContainer = Color(0xFF003D27),
    tertiary = BlueprintTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF0D5),
    onTertiaryContainer = Color(0xFF6B3200),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFF7F0000),
    background = BlueprintBg,
    onBackground = BlueprintTextPrimary,
    surface = BlueprintSurface,
    onSurface = BlueprintTextPrimary,
    surfaceVariant = BlueprintSurfaceVariant,
    onSurfaceVariant = BlueprintTextSecondary,
    outline = BlueprintOutline
)

@Composable
fun SPenLabTheme(
    darkTheme: Boolean = true,
    visualMode: LabVisualMode = LabVisualMode.STANDARD,
    liquidGlassEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (liquidGlassEnabled || visualMode == LabVisualMode.LIQUID_GLASS) {
        if (darkTheme) LiquidGlassDarkColorScheme else LiquidGlassLightColorScheme
    } else if (darkTheme) {
        when (visualMode) {
            LabVisualMode.HAYMAN -> HaymanDarkColorScheme
            LabVisualMode.SUPER_COMPLEX -> SuperComplexDarkColorScheme
            LabVisualMode.COMPLEX -> ComplexDarkColorScheme
            LabVisualMode.LIQUID_GLASS -> LiquidGlassDarkColorScheme
            LabVisualMode.BASIC -> BasicDarkColorScheme
            LabVisualMode.STANDARD -> LabDarkColorScheme
        }
    } else {
        LabLightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = if (liquidGlassEnabled || visualMode == LabVisualMode.LIQUID_GLASS) LiquidGlassShapes else LabStudioShapes,
        content = content
    )
}
