package com.roboderiv.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF071729)
val Surface1 = Color(0xFF0A1628)
val Surface2 = Color(0xFF0B2239)
val Line = Color(0x1FFFFFFF)
val Gold = Color(0xFFE8B64C)
val Red = Color(0xFFE74C3C)
val Green = Color(0xFF00A947)
val GreenLabel = Color(0xFF00C950)
val BarRed = Color(0xFFE7000B)
val BarGrey = Color(0xFFD1D5DC)
val Cyan = Color(0xFF22E0EE)
val Accent = Color(0xFF7683FF)
val TextHi = Color(0xFFEEF2F9)
val TextDim = Color(0xFF8A93A6)

private val Scheme = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A1200),
    secondary = Cyan,
    background = Bg,
    onBackground = TextHi,
    surface = Surface1,
    onSurface = TextHi,
    error = Red
)

@Composable
fun RoboDerivTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
