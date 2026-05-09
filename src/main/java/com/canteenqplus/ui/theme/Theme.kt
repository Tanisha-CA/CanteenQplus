package com.canteenqplus.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

// ─── Warm Palette ────────────────────────────────────────────────────────────

// Primary warm orange
val OrangePrimary = Color(0xFFE07B39)
val OrangeDark = Color(0xFFC0632A)
val OrangeLight = Color(0xFFF5A96A)
val OrangeContainer = Color(0xFFFFE4CC)

// Neutrals
val Beige = Color(0xFFF5ECD7)
val Cream = Color(0xFFFFF8EE)
val LightBrown = Color(0xFFA0714F)
val DarkBrown = Color(0xFF5C3D2E)

// Accents
val SuccessGreen = Color(0xFF4CAF50)
val ErrorRed = Color(0xFFE53935)
val InfoBlue = Color(0xFF1565C0)

// Surface shades
val SurfaceWarm = Color(0xFFFFF3E0)
val SurfaceCard = Color(0xFFFFFFFF)
val OnSurfaceWarm = Color(0xFF3E2723)

// ─── Light Color Scheme ───────────────────────────────────────────────────────

private val LightColorScheme = lightColorScheme(
    primary = OrangePrimary,
    onPrimary = Color.White,
    primaryContainer = OrangeContainer,
    onPrimaryContainer = DarkBrown,
    secondary = LightBrown,
    onSecondary = Color.White,
    secondaryContainer = Beige,
    onSecondaryContainer = DarkBrown,
    tertiary = OrangeLight,
    onTertiary = DarkBrown,
    background = Cream,
    onBackground = DarkBrown,
    surface = SurfaceCard,
    onSurface = OnSurfaceWarm,
    surfaceVariant = Beige,
    onSurfaceVariant = LightBrown,
    error = ErrorRed,
    onError = Color.White
)

// ─── Dark Color Scheme ────────────────────────────────────────────────────────

private val DarkColorScheme = darkColorScheme(
    primary = OrangeLight,
    onPrimary = DarkBrown,
    primaryContainer = OrangeDark,
    onPrimaryContainer = Cream,
    secondary = Beige,
    onSecondary = DarkBrown,
    background = Color(0xFF1C1208),
    onBackground = Cream,
    surface = Color(0xFF2C1A0E),
    onSurface = Beige,
    surfaceVariant = Color(0xFF3C2512),
    onSurfaceVariant = OrangeLight
)

// ─── Typography ───────────────────────────────────────────────────────────────

val CanteenQTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

// ─── Shapes ──────────────────────────────────────────────────────────────────

val CanteenQShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// ─── Theme Composable ────────────────────────────────────────────────────────

@Composable
fun CanteenQPlusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CanteenQTypography,
        shapes = CanteenQShapes,
        content = content
    )
}
