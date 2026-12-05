package com.taher.wallpaper.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA99BFF),
    onPrimary = Color(0xFF1A1140),
    secondary = Color(0xFF5EEAD4),
    background = Color(0xFF0A0A0F),
    onBackground = Color(0xFFEDEDF4),
    surface = Color(0xFF14141C),
    onSurface = Color(0xFFEDEDF4),
    surfaceVariant = Color(0xFF1E1E28),
    onSurfaceVariant = Color(0xFFA0A0B4)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF5B4BD6),
    onPrimary = Color.White,
    secondary = Color(0xFF0F9C8A),
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF15151C),
    surface = Color.White,
    onSurface = Color(0xFF15151C),
    surfaceVariant = Color(0xFFEDEDF5),
    onSurfaceVariant = Color(0xFF5A5A6E)
)

private val TaherTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Light, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Light, fontSize = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp)
)

@Composable
fun TaherTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = TaherTypography,
        content = content
    )
}
