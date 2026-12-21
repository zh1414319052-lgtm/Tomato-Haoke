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

package org.nsh07.pomodoro.ui.timerScreen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.TodayTask
import org.nsh07.pomodoro.ui.theme.CustomColors
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.add
import tomato.shared.generated.resources.clear
import tomato.shared.generated.resources.delete
import tomato.shared.generated.resources.today_task_add_placeholder
import tomato.shared.generated.resources.today_task_clear_completed
import tomato.shared.generated.resources.today_task_empty_hint
import tomato.shared.generated.resources.today_task_unbind
import tomato.shared.generated.resources.today_tasks_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayTasksBottomSheet(
    tasks: List<TodayTask>,
    activeTaskTitle: String,
    onSelectTask: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleComplete: (TodayTask) -> Unit,
    onDeleteTask: (TodayTask) -> Unit,
    onClearCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var input by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CustomColors.ceramicSurface,
        scrimColor = colorScheme.scrim.copy(alpha = 0.34f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(Res.string.today_tasks_title),
                    style = typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                if (activeTaskTitle.isNotBlank()) {
                    TextButton(onClick = { onSelectTask("") }) {
                        Text(stringResource(Res.string.today_task_unbind))
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 60) input = it },
                    placeholder = { Text(stringResource(Res.string.today_task_add_placeholder)) },
                    singleLine = true,
                    shape = shapes.large,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (input.isNotBlank()) {
                                onAddTask(input.trim())
                                input = ""
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onAddTask(input.trim())
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(painterResource(Res.drawable.add), contentDescription = null)
                }
            }

            if (tasks.isEmpty()) {
                Text(
                    text = stringResource(Res.string.today_task_empty_hint),
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(tasks, key = { it.id }) { task ->
                        val isActive = !task.completed && task.title == activeTaskTitle
                        Surface(
                            color = if (isActive) colorScheme.primaryContainer else colorScheme.surfaceContainerLow,
                            shape = shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.large)
                                .clickable {
                                    if (!task.completed) {
                                        onSelectTask(if (isActive) "" else task.title)
                                        onDismiss()
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = task.completed,
                                    onCheckedChange = { onToggleComplete(task) }
                                )
                                Text(
                                    text = task.title,
                                    style = typography.bodyLarge.copy(
                                        textDecoration = if (task.completed) TextDecoration.LineThrough
                                        else TextDecoration.None
                                    ),
                                    color = when {
                                        isActive -> colorScheme.onPrimaryContainer
                                        task.completed -> colorScheme.onSurfaceVariant
                                        else -> colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteTask(task) }) {
                                    Icon(
                                        painter = painterResource(Res.drawable.delete),
                                        contentDescription = stringResource(Res.string.clear),
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (tasks.any { it.completed }) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = onClearCompleted) {
                            Text(stringResource(Res.string.today_task_clear_completed))
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
