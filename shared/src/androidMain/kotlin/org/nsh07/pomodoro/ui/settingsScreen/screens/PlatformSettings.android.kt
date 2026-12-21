/*
 * Copyright (c) 2026 Nishant Mishra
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

package org.nsh07.pomodoro.ui.settingsScreen.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.ui.settingsScreen.components.LocaleBottomSheet
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.utils.AppLanguageManager
import org.nsh07.pomodoro.utils.ResolvedAppLanguage
import org.nsh07.pomodoro.utils.androidDeviceManufacturerIs
import org.nsh07.pomodoro.utils.androidSdkVersionAtLeast
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.external_link_open_failed
import tomato.shared.generated.resources.language
import tomato.shared.generated.resources.language_english
import tomato.shared.generated.resources.language_simplified_chinese
import tomato.shared.generated.resources.mobile_text
import tomato.shared.generated.resources.now_bar
import tomato.shared.generated.resources.open_in_browser
import tomato.shared.generated.resources.system_default

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun PlatformSettings() {
    val context = LocalContext.current
    var showLocaleSheet by remember { mutableStateOf(false) }

    val override = AppLanguageManager.getOverride(context)
    val effectiveLanguage = AppLanguageManager.resolveEffectiveLanguage(context)
    val effectiveLabel = when (effectiveLanguage) {
        ResolvedAppLanguage.ZH_CN -> stringResource(Res.string.language_simplified_chinese)
        ResolvedAppLanguage.EN -> stringResource(Res.string.language_english)
    }
    val languageSummary = if (override == AppLanguageManager.OVERRIDE_SYSTEM) {
        "${stringResource(Res.string.system_default)} ($effectiveLabel)"
    } else {
        effectiveLabel
    }

    if (showLocaleSheet)
        LocaleBottomSheet({ showLocaleSheet = it })

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SegmentedListItem(
            leadingContent = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer)
                ) {
                    Icon(
                        painterResource(Res.drawable.language),
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            supportingContent = {
                Text(languageSummary, color = colorScheme.onSurfaceVariant)
            },
            selected = showLocaleSheet,
            shapes = segmentedListItemShapes(0, 1),
            colors = listItemColors,
            onClick = { showLocaleSheet = true }
        ) { Text(stringResource(Res.string.language), fontWeight = FontWeight.Bold) }

        if (androidSdkVersionAtLeast(36) && androidDeviceManufacturerIs("samsung")) {
            val uriHandler = LocalUriHandler.current
            val openFailedMessage = stringResource(Res.string.external_link_open_failed)
            Spacer(Modifier.height(14.dp))
            SegmentedListItem(
                leadingContent = {
                    Icon(painterResource(Res.drawable.mobile_text), null)
                },
                trailingContent = {
                    Icon(painterResource(Res.drawable.open_in_browser), null)
                },
                shapes = segmentedListItemShapes(0, 1),
                colors = listItemColors,
                onClick = {
                    runCatching {
                        uriHandler.openUri("https://gist.github.com/nsh07/3b42969aef017d98f72b097f1eca8911")
                    }.onFailure {
                        Toast.makeText(context, openFailedMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text(stringResource(Res.string.now_bar)) }
        }
    }
}
