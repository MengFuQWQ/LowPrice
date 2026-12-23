package com.lowprice.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LowPriceColors = lightColorScheme(
    primary = ChampagneDeep,
    onPrimary = Color.White,
    primaryContainer = ChampagneWash,
    onPrimaryContainer = ChampagneInk,
    secondary = Color(0xFF8B7C6C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4EFE9),
    onSecondaryContainer = Color(0xFF585049),
    tertiary = Sage,
    onTertiary = Color.White,
    tertiaryContainer = SageWash,
    onTertiaryContainer = Color(0xFF405448),
    background = CanvasWhite,
    onBackground = Ink,
    surface = CanvasWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF8F6F3),
    onSurfaceVariant = MutedInk,
    surfaceContainer = CanvasWhite,
    surfaceContainerLow = Paper,
    surfaceContainerHigh = Color(0xFFF7F4F0),
    outline = Color(0xFFE4DED6),
    outlineVariant = SoftLine,
    error = Color(0xFFB0574F),
    onError = Color.White,
    errorContainer = Color(0xFFFBEDEB),
    onErrorContainer = Color(0xFF7A3B35),
    scrim = Color(0x66000000)
)

private val LowPriceDarkColors = darkColorScheme(
    primary = Champagne,
    onPrimary = Color(0xFF1C1C1E),
    primaryContainer = Color(0xFF3A3029),
    onPrimaryContainer = Color(0xFFF0E3D6),
    secondary = Color(0xFFB99576),
    onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF3A3029),
    onSecondaryContainer = Color(0xFFE8D6C4),
    tertiary = Color(0xFFA9C4B0),
    onTertiary = Color(0xFF1C1C1E),
    tertiaryContainer = Color(0xFF26302A),
    onTertiaryContainer = Color(0xFFB9D1BE),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE5E5E5),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFE5E5E5),
    surfaceVariant = Color(0xFF303034),
    onSurfaceVariant = Color(0xFF929292),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF272729),
    surfaceContainerHigh = Color(0xFF303034),
    outline = Color(0xFF333333),
    outlineVariant = Color(0xFF333333),
    error = Color(0xFFE08A82),
    onError = Color(0xFF1C1C1E),
    errorContainer = Color(0xFF3B2422),
    onErrorContainer = Color(0xFFF0B8B2),
    scrim = Color(0x99000000)
)

private val LowPriceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun ColorScheme.isDarkScheme(): Boolean = background.luminance() < 0.5f

@Composable
fun LowPriceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LowPriceDarkColors else LowPriceColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LowPriceTypography,
        shapes = LowPriceShapes,
        content = content
    )
}
