package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SFriendDarkColorScheme = darkColorScheme(
    primary = WarmAmber,
    onPrimary = DeepPlum,
    primaryContainer = RoyalPlum,
    onPrimaryContainer = Color(0xFFFFE9C7),
    secondary = CoralRose,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF521A37),
    onSecondaryContainer = SoftBlush,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF06291E),
    tertiaryContainer = Color(0xFF123F33),
    onTertiaryContainer = WellnessSageLight,
    background = DeepSlate,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF53447A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3F0A0A)
)

private val SFriendLightColorScheme = lightColorScheme(
    primary = DeepPlum,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = DeepPlum,
    secondary = CoralRose,
    onSecondary = Color.White,
    secondaryContainer = SoftBlush,
    onSecondaryContainer = Color(0xFF5E1026),
    tertiary = WellnessSage,
    onTertiary = Color.White,
    tertiaryContainer = WellnessSageLight,
    onTertiaryContainer = Color(0xFF0E3E34),
    background = WarmSand,
    onBackground = LightInk,
    surface = CreamSurface,
    onSurface = LightInk,
    surfaceVariant = MutedStone,
    onSurfaceVariant = SubtleInk,
    outline = Color(0xFFD8CEC5),
    error = ErrorCrimson,
    onError = Color.White
)

@Composable
fun SFriendGroupTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SFriendDarkColorScheme else SFriendLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
