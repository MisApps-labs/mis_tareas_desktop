// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = BrandOrange,
    onPrimary = Color.White,
    primaryContainer = BrandOrangeContainer,
    onPrimaryContainer = BrandOrangeOnContainer,
    secondary = LogoTeal,
    onSecondary = Color.White,
    secondaryContainer = BrandOrangeContainer,
    onSecondaryContainer = BrandOrangeOnContainer,
    tertiary = LogoMustard,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFFD5EBF2),
    onTertiaryContainer = Color(0xFF0B3542),
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = SurfaceLight,
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = SurfaceLight,
    outline = OutlineLight,
    outlineVariant = TextTertiaryLight,
    error = AccentRedLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandOrangeLight,
    onPrimary = Color(0xFF3A1600),
    primaryContainer = BrandOrangeDarkContainer,
    onPrimaryContainer = Color.White,
    secondary = LogoTeal,
    onSecondary = Color.White,
    secondaryContainer = BrandOrangeDarkContainer,
    onSecondaryContainer = Color.White,
    tertiary = LogoMustard,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF1F4F5E),
    onTertiaryContainer = Color.White,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = TextTertiaryDark,
    error = AccentRedDark,
    onError = Color.White
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = BackgroundAmoled,
    surface = SurfaceAmoled,
    surfaceVariant = SurfaceVariantAmoled,
    surfaceContainerLow = SurfaceAmoled,
    surfaceContainer = SurfaceAmoled,
    surfaceContainerHigh = SurfaceVariantAmoled,
    outline = Color(0xFF2C2C2E),
    outlineVariant = Color(0xFF1C1C1E)
)

val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun isAppInDarkTheme(): Boolean = LocalDarkTheme.current

@Composable
fun MisTareasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        !darkTheme -> LightColorScheme
        amoled -> AmoledColorScheme
        else -> DarkColorScheme
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
