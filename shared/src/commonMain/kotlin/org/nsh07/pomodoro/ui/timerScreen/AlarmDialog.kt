/*
 * Copyright (c) 2025-2026 Nishant Mishra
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
package org.nsh07.pomodoro.ui.timerScreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.ui.performConfirm
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.alarm
import tomato.shared.generated.resources.extend_focus_five_min
import tomato.shared.generated.resources.quick_note_placeholder
import tomato.shared.generated.resources.stop_alarm
import tomato.shared.generated.resources.stop_alarm_dialog_text
import tomato.shared.generated.resources.stop_alarm_question

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlarmDialog(
    modifier: Modifier = Modifier,
    showFocusExtend: Boolean = false,
    showQuickNoteInput: Boolean = false,
    onSaveQuickNote: (String) -> Unit = {},
    onExtendFiveMinutes: () -> Unit = {},
    stopAlarm: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var noteText by remember { mutableStateOf("") }

    val saveNoteIfPresent = {
        val trimmed = noteText.trim()
        if (trimmed.isNotEmpty()) {
            onSaveQuickNote(trimmed)
        }
    }

    val stopAlarmWithHaptics = {
        haptic.performConfirm()
        saveNoteIfPresent()
        stopAlarm()
    }

    val extendWithHaptics = {
        haptic.performConfirm()
        saveNoteIfPresent()
        onExtendFiveMinutes()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background.copy(alpha = 0.94f))
            .clickable(onClick = stopAlarmWithHaptics)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(24.dp)
    ) {
        Surface(
            color = CustomColors.ceramicSurface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, CustomColors.ceramicBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 400.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.alarm),
                        contentDescription = stringResource(Res.string.alarm),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.stop_alarm_question),
                        style = typography.headlineSmall,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(Res.string.stop_alarm_dialog_text),
                        style = typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (showQuickNoteInput) {
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { if (it.length <= 140) noteText = it },
                            placeholder = { Text(stringResource(Res.string.quick_note_placeholder)) },
                            singleLine = true,
                            shape = shapes.large,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colorScheme.background,
                                unfocusedContainerColor = colorScheme.background
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (showFocusExtend) {
                            FilledTonalButton(
                                onClick = extendWithHaptics,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text(stringResource(Res.string.extend_focus_five_min))
                            }
                        }
                        Button(
                            onClick = stopAlarmWithHaptics,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(Res.string.stop_alarm))
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun AlarmDialogPreview() {
    TomatoTheme {
        AlarmDialog(showFocusExtend = true, showQuickNoteInput = true, stopAlarm = {})
    }
}
