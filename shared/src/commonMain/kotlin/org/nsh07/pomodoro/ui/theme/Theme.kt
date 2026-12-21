/*
 * Copyright (c) 2025-2026 Nishant Mishra
 * Copyright (c) 2026 Haoke Tools Community Contributors
 *
 * This file is part of Tomato - a minimalist pomodoro timer for Android.
 *
 * Tomato is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Tomato is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Tomato.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.nsh07.pomodoro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.animateColorScheme
import com.materialkolor.rememberDynamicColorScheme

val lightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

fun ColorScheme.withAmoledSurfaces(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0D1310),
    surfaceContainer = Color.Black,
    surfaceBright = Color(0xFF141B17),
    surfaceContainerHigh = Color(0xFF19221D),
    surfaceContainerHighest = Color(0xFF212E27),
)

/**
 * Preserves Style D's serene misty-sage / deep-forest ceramic canvas and warm apricot break
 * tokens while adopting the custom accent [seeded] primary & container colors.
 */
fun ColorScheme.withStyleDSurfacesAndAccentFrom(seeded: ColorScheme): ColorScheme = copy(
    primary = seeded.primary,
    onPrimary = seeded.onPrimary,
    primaryContainer = seeded.primaryContainer,
    onPrimaryContainer = seeded.onPrimaryContainer,
    secondary = seeded.secondary,
    onSecondary = seeded.onSecondary,
    secondaryContainer = seeded.secondaryContainer,
    onSecondaryContainer = seeded.onSecondaryContainer,
    inversePrimary = seeded.inversePrimary
)

/**
 * Whether the enclosing [TomatoTheme] is a dark theme
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Whether the enclosing [TomatoTheme] is a black (AMOLED) theme. This is only ever true for dark
 * themes.
 */
val LocalBlackTheme = staticCompositionLocalOf { false }

@Composable
expect fun TomatoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    seedColor: Color = Color.White,
    dynamicColor: Boolean = false,
    blackTheme: Boolean = false,
    content: @Composable () -> Unit
)

/**
 * A nested theme whose accent colors harmonize with [seedColor] (typically a custom topic color),
 * while preserving Style D's soft ceramic & misty botanical surfaces.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SeededTheme(
    seedColor: Color,
    content: @Composable () -> Unit
) {
    val appScheme = colorScheme
    val darkTheme = LocalDarkTheme.current
    val blackTheme = LocalBlackTheme.current

    val seededScheme = rememberDynamicColorScheme(
        seedColor = when (seedColor) {
            Color.White -> appScheme.primary
            else -> seedColor
        },
        isDark = darkTheme,
        specVersion = if (blackTheme) ColorSpec.SpecVersion.SPEC_2021 else ColorSpec.SpecVersion.SPEC_2025,
        isAmoled = blackTheme
    )

    val targetScheme = if (seedColor == Color.White) {
        appScheme
    } else {
        appScheme.withStyleDSurfacesAndAccentFrom(seededScheme)
    }

    val scheme = animateColorScheme(targetScheme)

    MaterialExpressiveTheme(colorScheme = scheme, content = content)
}
