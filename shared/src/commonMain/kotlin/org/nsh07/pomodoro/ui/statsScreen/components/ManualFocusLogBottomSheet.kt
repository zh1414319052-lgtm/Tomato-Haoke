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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.currentDayQuarter
import org.nsh07.pomodoro.ui.theme.CustomColors
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.cancel
import tomato.shared.generated.resources.manual_log_date_label
import tomato.shared.generated.resources.manual_log_duration_label
import tomato.shared.generated.resources.manual_log_minutes_placeholder
import tomato.shared.generated.resources.manual_log_note_placeholder
import tomato.shared.generated.resources.manual_log_slot_afternoon
import tomato.shared.generated.resources.manual_log_slot_evening
import tomato.shared.generated.resources.manual_log_slot_label
import tomato.shared.generated.resources.manual_log_slot_morning
import tomato.shared.generated.resources.manual_log_slot_night
import tomato.shared.generated.resources.manual_log_task_placeholder
import tomato.shared.generated.resources.manual_log_title
import tomato.shared.generated.resources.manual_log_topic_label
import tomato.shared.generated.resources.manual_log_yesterday
import tomato.shared.generated.resources.save
import tomato.shared.generated.resources.today
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualFocusLogBottomSheet(
    topics: List<Topic>,
    initialTopicId: Long,
    onConfirm: (
        date: LocalDate,
        topicId: Long,
        durationMinutes: Int,
        quarter: Int,
        taskTitle: String,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }
    var daysBack by remember { mutableIntStateOf(0) }
    var minutesInput by remember { mutableStateOf("25") }
    var selectedQuarter by remember { mutableIntStateOf(currentDayQuarter()) }
    var selectedTopicId by remember(topics, initialTopicId) {
        mutableLongStateOf(
            topics.firstOrNull { it.id == initialTopicId }?.id
                ?: topics.firstOrNull()?.id
                ?: Topic.DEFAULT_TOPIC_ID
        )
    }
    var taskTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val selectedDate = remember(today, daysBack) { today.minusDays(daysBack.toLong()) }
    val parsedMinutes = minutesInput.toIntOrNull()?.coerceIn(1, 480)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CustomColors.ceramicSurface,
        scrimColor = colorScheme.scrim.copy(alpha = 0.34f)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(Res.string.manual_log_title),
                style = typography.headlineSmall
            )

            // Date selector
            Text(
                text = "${stringResource(Res.string.manual_log_date_label)}: $selectedDate",
                style = typography.titleSmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = daysBack == 0,
                    onClick = { daysBack = 0 },
                    label = { Text(stringResource(Res.string.today)) }
                )
                FilterChip(
                    selected = daysBack == 1,
                    onClick = { daysBack = 1 },
                    label = { Text(stringResource(Res.string.manual_log_yesterday)) }
                )
                OutlinedButton(
                    onClick = { if (daysBack < 30) daysBack++ },
                    enabled = daysBack < 30
                ) { Text("-1d") }
                OutlinedButton(
                    onClick = { if (daysBack > 0) daysBack-- },
                    enabled = daysBack > 0
                ) { Text("+1d") }
            }

            // Duration selector
            Text(
                text = stringResource(Res.string.manual_log_duration_label),
                style = typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { preset ->
                    FilterChip(
                        selected = parsedMinutes == preset,
                        onClick = { minutesInput = preset.toString() },
                        label = { Text("${preset}m") }
                    )
                }
            }
            OutlinedTextField(
                value = minutesInput,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    minutesInput = digits
                },
                placeholder = { Text(stringResource(Res.string.manual_log_minutes_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = shapes.large,
                modifier = Modifier.fillMaxWidth()
            )

            // Time-of-day quadrant
            Text(
                text = stringResource(Res.string.manual_log_slot_label),
                style = typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    1 to Res.string.manual_log_slot_night,
                    2 to Res.string.manual_log_slot_morning,
                    3 to Res.string.manual_log_slot_afternoon,
                    4 to Res.string.manual_log_slot_evening
                ).forEach { (q, resId) ->
                    FilterChip(
                        selected = selectedQuarter == q,
                        onClick = { selectedQuarter = q },
                        label = { Text(stringResource(resId)) }
                    )
                }
            }

            // Topic selector
            if (topics.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.manual_log_topic_label),
                    style = typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    topics.forEach { topic ->
                        FilterChip(
                            selected = selectedTopicId == topic.id,
                            onClick = { selectedTopicId = topic.id },
                            label = { Text(topic.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = taskTitle,
                onValueChange = { if (it.length <= 60) taskTitle = it },
                placeholder = { Text(stringResource(Res.string.manual_log_task_placeholder)) },
                singleLine = true,
                shape = shapes.large,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 140) note = it },
                placeholder = { Text(stringResource(Res.string.manual_log_note_placeholder)) },
                singleLine = false,
                maxLines = 2,
                shape = shapes.large,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel))
                }
                Button(
                    enabled = parsedMinutes != null && parsedMinutes > 0,
                    onClick = {
                        val mins = parsedMinutes ?: return@Button
                        onConfirm(
                            selectedDate,
                            selectedTopicId,
                            mins,
                            selectedQuarter,
                            taskTitle.trim(),
                            note.trim()
                        )
                        onDismiss()
                    }
                ) {
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}
