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

package org.nsh07.pomodoro.ui.settingsScreen.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.utils.AppLanguageManager
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.check
import tomato.shared.generated.resources.choose_language
import tomato.shared.generated.resources.language_english
import tomato.shared.generated.resources.language_simplified_chinese
import tomato.shared.generated.resources.selected
import tomato.shared.generated.resources.system_default

private data class LanguageOption(
    val overrideValue: String,
    val label: String
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
actual fun LocaleBottomSheet(
    setShowSheet: (Boolean) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    val currentOverride = remember(context) { AppLanguageManager.getOverride(context) }
    val zhLabel = stringResource(Res.string.language_simplified_chinese)
    val enLabel = stringResource(Res.string.language_english)
    val explicitOptions = remember(zhLabel, enLabel) {
        listOf(
            LanguageOption(AppLanguageManager.OVERRIDE_ZH_CN, zhLabel),
            LanguageOption(AppLanguageManager.OVERRIDE_EN, enLabel)
        )
    }

    val bottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val listState = rememberLazyListState()

    fun applySelection(newOverride: String) {
        val prevLocale = AppLanguageManager.resolveEffectiveLocale(context)
        scope
            .launch { bottomSheetState.hide() }
            .invokeOnCompletion {
                AppLanguageManager.setOverride(context, newOverride)
                val nextLocale = AppLanguageManager.resolveEffectiveLocale(context)
                setShowSheet(false)
                if (prevLocale != nextLocale) {
                    activity?.recreate()
                }
            }
    }

    ModalBottomSheet(
        onDismissRequest = { setShowSheet(false) },
        sheetState = bottomSheetState,
        containerColor = CustomColors.ceramicSurface,
        scrimColor = colorScheme.scrim.copy(alpha = 0.34f),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(Res.string.choose_language),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                state = listState,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .clip(shapes.large)
            ) {
                item {
                    val isSystem = currentOverride == AppLanguageManager.OVERRIDE_SYSTEM
                    SegmentedListItem(
                        onClick = { applySelection(AppLanguageManager.OVERRIDE_SYSTEM) },
                        content = {
                            Text(stringResource(Res.string.system_default))
                        },
                        trailingContent = {
                            if (isSystem)
                                Icon(
                                    painterResource(Res.drawable.check),
                                    tint = colorScheme.primary,
                                    contentDescription = stringResource(Res.string.selected)
                                )
                        },
                        colors = listItemColors,
                        selected = isSystem,
                        shapes = segmentedListItemShapes(0, 1)
                    )
                }
                item {
                    Spacer(Modifier.height(12.dp))
                }
                itemsIndexed(
                    explicitOptions,
                    key = { _: Int, it: LanguageOption -> it.overrideValue }
                ) { index, option ->
                    val selected = currentOverride == option.overrideValue

                    SegmentedListItem(
                        onClick = { applySelection(option.overrideValue) },
                        content = { Text(option.label) },
                        trailingContent = {
                            if (selected)
                                Icon(
                                    painterResource(Res.drawable.check),
                                    tint = colorScheme.primary,
                                    contentDescription = stringResource(Res.string.selected)
                                )
                        },
                        colors = listItemColors,
                        selected = selected,
                        shapes = segmentedListItemShapes(index, explicitOptions.size)
                    )
                }
            }
        }
    }
}
