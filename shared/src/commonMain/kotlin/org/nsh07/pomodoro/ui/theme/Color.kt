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

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import com.materialkolor.ktx.harmonize

@Stable
fun Color.harmonizeIf(other: Color, condition: Boolean, matchSaturation: Boolean = true) =
    if (!condition) this.harmonize(other, matchSaturation) else other

// Style D: "森林疗愈柔光" (Botanical Sage & Soft Ceramic Calm) — Light Palette
val primaryLight = Color(0xFF2D6A4F)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFDCEBE2)
val onPrimaryContainerLight = Color(0xFF1E4D38)
val secondaryLight = Color(0xFF4A6B5C)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFDCEBE2)
val onSecondaryContainerLight = Color(0xFF2D6A4F)
val tertiaryLight = Color(0xFFE07A5F)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFFCECE6)
val onTertiaryContainerLight = Color(0xFF9D442C)
val errorLight = Color(0xFFC94A3D)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFDEAE7)
val onErrorContainerLight = Color(0xFF8E291F)
val backgroundLight = Color(0xFFF1F5F0)
val onBackgroundLight = Color(0xFF1B2A22)
val surfaceLight = Color(0xFFF1F5F0)
val onSurfaceLight = Color(0xFF1B2A22)
val surfaceVariantLight = Color(0xFFE4ECE5)
val onSurfaceVariantLight = Color(0xFF5F7267)
val outlineLight = Color(0xFF6E8276)
val outlineVariantLight = Color(0xFFDCE5DE)
val scrimLight = Color(0xFF1B2A22)
val inverseSurfaceLight = Color(0xFF1B2A22)
val inverseOnSurfaceLight = Color(0xFFF1F5F0)
val inversePrimaryLight = Color(0xFF7FC8A5)
val surfaceDimLight = Color(0xFFE2EAE3)
val surfaceBrightLight = Color(0xFFFFFFFF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF7FAF7)
val surfaceContainerLight = Color(0xFFF1F5F0)
val surfaceContainerHighLight = Color(0xFFE8F0EA)
val surfaceContainerHighestLight = Color(0xFFDCEBE2)

// Style D: "森林疗愈柔光" (Botanical Sage & Soft Ceramic Calm) — Dark Palette
val primaryDark = Color(0xFF7FC8A5)
val onPrimaryDark = Color(0xFF0C2A1E)
val primaryContainerDark = Color(0xFF223A30)
val onPrimaryContainerDark = Color(0xFFC6EBDA)
val secondaryDark = Color(0xFF9DC4B0)
val onSecondaryDark = Color(0xFF132B21)
val secondaryContainerDark = Color(0xFF20362D)
val onSecondaryContainerDark = Color(0xFFCFEAD9)
val tertiaryDark = Color(0xFFF29F87)
val onTertiaryDark = Color(0xFF4A1F13)
val tertiaryContainerDark = Color(0xFF3A251F)
val onTertiaryContainerDark = Color(0xFFFFD8CC)
val errorDark = Color(0xFFFFB4AB)
val onErrorDark = Color(0xFF690005)
val errorContainerDark = Color(0xFF7E241C)
val onErrorContainerDark = Color(0xFFFFDAD6)
val backgroundDark = Color(0xFF0F1613)
val onBackgroundDark = Color(0xFFE9F0EB)
val surfaceDark = Color(0xFF0F1613)
val onSurfaceDark = Color(0xFFE9F0EB)
val surfaceVariantDark = Color(0xFF223029)
val onSurfaceVariantDark = Color(0xFF9BB0A3)
val outlineDark = Color(0xFF6B8275)
val outlineVariantDark = Color(0xFF24342D)
val scrimDark = Color(0xFF000000)
val inverseSurfaceDark = Color(0xFFE9F0EB)
val inverseOnSurfaceDark = Color(0xFF1B2A22)
val inversePrimaryDark = Color(0xFF2D6A4F)
val surfaceDimDark = Color(0xFF0B110E)
val surfaceBrightDark = Color(0xFF18231E)
val surfaceContainerLowestDark = Color(0xFF0A100D)
val surfaceContainerLowDark = Color(0xFF141E1A)
val surfaceContainerDark = Color(0xFF0F1613)
val surfaceContainerHighDark = Color(0xFF1D2A24)
val surfaceContainerHighestDark = Color(0xFF24352D)

object CustomColors {
    var black = false

    val ceramicSurface: Color
        @Composable get() = when {
            black -> Color(0xFF141B17)
            LocalDarkTheme.current -> Color(0xFF18231E)
            else -> Color(0xFFFFFFFF)
        }

    val ceramicBorder: Color
        @Composable get() = when {
            black -> Color(0xFF24302A)
            LocalDarkTheme.current -> Color(0xFF24342D)
            else -> Color(0xFFDCE5DE)
        }

    val ceramicShadowColor: Color
        @Composable get() = if (LocalDarkTheme.current) {
            Color(0xFF000000)
        } else {
            Color(0xFF2D6A4F)
        }

    val apricotAccent: Color
        @Composable get() = if (LocalDarkTheme.current) tertiaryDark else tertiaryLight

    val topBarColors: TopAppBarColors
        @Composable get() =
            TopAppBarDefaults.topAppBarColors(
                containerColor = if (!black) colorScheme.background else Color.Black,
                scrolledContainerColor = if (!black) colorScheme.background else Color.Black
            )

    val detailPaneTopBarColors: TopAppBarColors
        @Composable get() =
            TopAppBarDefaults.topAppBarColors(
                containerColor = if (!black) colorScheme.background else Color.Black,
                scrolledContainerColor = if (!black) colorScheme.background else Color.Black
            )

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val listItemColors: ListItemColors
        @Composable get() =
            ListItemDefaults.segmentedColors(
                containerColor = ceramicSurface,
                disabledContainerColor = ceramicSurface,
            )

    val switchColors: SwitchColors
        @Composable get() = SwitchDefaults.colors(
            checkedIconColor = colorScheme.primary,
            checkedTrackColor = colorScheme.primary,
            checkedThumbColor = colorScheme.onPrimary,
            uncheckedBorderColor = ceramicBorder,
            uncheckedTrackColor = colorScheme.surfaceContainerHigh
        )
}
