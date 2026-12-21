/*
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

package org.nsh07.pomodoro.ui.statsScreen.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.FocusSession
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.cardShape
import org.nsh07.pomodoro.utils.millisecondsToHoursMinutes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.add
import tomato.shared.generated.resources.cancel
import tomato.shared.generated.resources.delete
import tomato.shared.generated.resources.focus_log_add_note_hint
import tomato.shared.generated.resources.focus_log_edit_note_title
import tomato.shared.generated.resources.focus_log_empty
import tomato.shared.generated.resources.focus_log_manual_badge
import tomato.shared.generated.resources.focus_log_title
import tomato.shared.generated.resources.manual_log_button
import tomato.shared.generated.resources.quick_note_placeholder
import tomato.shared.generated.resources.save
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FocusSessionHistoryCard(
    sessions: List<FocusSession>,
    topicsById: Map<Long, Topic>,
    hoursMinutesFormat: String,
    onOpenManualLog: () -> Unit,
    onUpdateNote: (Long, String) -> Unit,
    onDeleteManualSession: (FocusSession) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingSession by remember { mutableStateOf<FocusSession?>(null) }
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.getDefault())
    }

    editingSession?.let { session ->
        var noteInput by remember(session.id) { mutableStateOf(session.note) }
        AlertDialog(
            onDismissRequest = { editingSession = null },
            containerColor = CustomColors.ceramicSurface,
            title = { Text(stringResource(Res.string.focus_log_edit_note_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (session.taskTitle.isNotBlank()) {
                        Text(
                            text = session.taskTitle,
                            style = typography.labelLarge,
                            color = colorScheme.primary
                        )
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { if (it.length <= 140) noteInput = it },
                        placeholder = { Text(stringResource(Res.string.quick_note_placeholder)) },
                        singleLine = false,
                        maxLines = 3,
                        shape = shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateNote(session.id, noteInput.trim())
                        editingSession = null
                    }
                ) {
                    Text(stringResource(Res.string.save))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (session.isManual) {
                        TextButton(
                            onClick = {
                                onDeleteManualSession(session)
                                editingSession = null
                            }
                        ) {
                            Text(
                                text = stringResource(Res.string.delete),
                                color = colorScheme.error
                            )
                        }
                    }
                    TextButton(onClick = { editingSession = null }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            }
        )
    }

    val ceramicRadius = RoundedCornerShape(22.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(ceramicRadius)
            .background(listItemColors.containerColor)
            .border(1.dp, CustomColors.ceramicBorder, ceramicRadius)
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(Res.string.focus_log_title),
                style = typography.titleLarge,
                fontFamily = LocalAppFonts.current.topBarTitle,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenManualLog) {
                Icon(
                    painter = painterResource(Res.drawable.add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(Res.string.manual_log_button),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        if (sessions.isEmpty()) {
            Text(
                text = stringResource(Res.string.focus_log_empty),
                style = typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sessions.take(12).forEach { session ->
                    val topic = topicsById[session.topicId]
                    val topicColor = topic?.color?.takeUnless { it == Color.White } ?: colorScheme.primary
                    val formattedTime = remember(session.completedAtEpochMs) {
                        Instant.ofEpochMilli(session.completedAtEpochMs)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime()
                            .format(timeFormatter)
                    }

                    Surface(
                        color = colorScheme.surfaceContainerLow,
                        shape = shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.medium)
                            .clickable { editingSession = session }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(topicColor)
                                )
                                Text(
                                    text = topic?.name ?: "#${session.topicId}",
                                    style = typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (session.isManual) {
                                    Text(
                                        text = stringResource(Res.string.focus_log_manual_badge),
                                        style = typography.labelSmall,
                                        color = colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = millisecondsToHoursMinutes(session.durationMs, hoursMinutesFormat),
                                    style = typography.labelLarge,
                                    color = colorScheme.primary
                                )
                            }

                            if (session.taskTitle.isNotBlank()) {
                                Text(
                                    text = session.taskTitle,
                                    style = typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = session.note.ifBlank { stringResource(Res.string.focus_log_add_note_hint) },
                                    style = typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formattedTime,
                                    style = typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
