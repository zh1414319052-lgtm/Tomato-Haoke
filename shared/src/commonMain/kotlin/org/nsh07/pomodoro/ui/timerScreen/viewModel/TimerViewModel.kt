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

package org.nsh07.pomodoro.ui.timerScreen.viewModel

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.nsh07.pomodoro.data.FocusSessionRepository
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.StatRepository
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.data.TodayTask
import org.nsh07.pomodoro.data.TodayTaskRepository
import org.nsh07.pomodoro.data.TopicRepository
import org.nsh07.pomodoro.service.TimerHelper
import org.nsh07.pomodoro.ui.Screen
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
class TimerViewModel(
    private val timerHelper: TimerHelper,
    private val stateRepository: StateRepository,
    private val statRepository: StatRepository,
    private val topicRepository: TopicRepository,
    private val focusSessionRepository: FocusSessionRepository,
    private val todayTaskRepository: TodayTaskRepository
) : ViewModel() {
    val rootBackstack = mutableStateListOf<Screen>(Screen.Timer)

    private val _time: MutableStateFlow<Long> = stateRepository.time
    val timerState: StateFlow<TimerState> = stateRepository.timerState.asStateFlow()

    val currentTopic = stateRepository.currentTopic
    val activeTaskTitle = stateRepository.activeTaskTitle
    val lastCompletedSessionId = stateRepository.lastCompletedSessionId.asStateFlow()
    val lastCompletedMode = stateRepository.lastCompletedMode.asStateFlow()

    val todayTasks: StateFlow<List<TodayTask>> = todayTaskRepository
        .observeActiveTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayFocusTime: StateFlow<Long> = statRepository
        .getTodayStat()
        .combine(stateRepository.settingsState) { stat, _ -> stat?.totalFocusTime() ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val progress = _time.combine(stateRepository.timerState) { remainingTime, uiState ->
        (uiState.totalTime.toFloat() - remainingTime) / uiState.totalTime
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val topicIds = topicRepository.getTopicIds()
            var lastDate = statRepository.getLastDate()
            val today = LocalDate.now()

            // Fills dates between today and lastDate with 0s to ensure continuous history
            if (lastDate != null) {
                while (ChronoUnit.DAYS.between(lastDate, today) > 0) {
                    lastDate = lastDate?.plusDays(1)
                    topicIds.forEach { topicId ->
                        statRepository.insertStat(Stat(lastDate!!, topicId, 0, 0, 0, 0, 0))
                    }
                }
            } else {
                topicIds.forEach { topicId ->
                    statRepository.insertStat(Stat(today, topicId, 0, 0, 0, 0, 0))
                }
            }

            delay(1500.milliseconds)

            stateRepository.timerState.update { currentState ->
                currentState.copy(showBrandTitle = false)
            }
        }
    }

    fun onAction(action: TimerAction) {
        when (action) {
            is TimerAction.SetInfiniteFocus -> {
                stateRepository.timerState.update {
                    it.copy(
                        infiniteFocus = action.value
                    )
                }
                onAction(TimerAction.ResetTimer)
            }

            is TimerAction.SetTopic -> {
                if (!timerState.value.sessionActive) {
                    viewModelScope.launch {
                        stateRepository.setTopic(action.topic)
                        onAction(TimerAction.ResetTimer)
                    }
                }
            }

            is TimerAction.SetActiveTask -> {
                viewModelScope.launch {
                    stateRepository.setActiveTaskTitle(action.title)
                }
            }

            is TimerAction.SaveQuickNote -> {
                val trimmed = action.note.trim()
                if (trimmed.isNotEmpty()) {
                    viewModelScope.launch {
                        focusSessionRepository.updateNote(action.sessionId, trimmed)
                    }
                }
            }

            TimerAction.FinishFocusEarly, is TimerAction.SkipTimer -> {
                stateRepository.lastCompletedSessionId.value = null
                timerHelper.onAction(action)
            }

            else -> timerHelper.onAction(action)
        }
    }

    fun addTodayTask(title: String, bindAsActive: Boolean = true) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            todayTaskRepository.addTask(trimmed)
            if (bindAsActive) {
                stateRepository.setActiveTaskTitle(trimmed)
            }
        }
    }

    fun toggleTodayTaskCompleted(task: TodayTask) {
        viewModelScope.launch {
            val newCompleted = !task.completed
            todayTaskRepository.setTaskCompleted(task.id, newCompleted)
            if (newCompleted && activeTaskTitle.value == task.title) {
                stateRepository.setActiveTaskTitle("")
            }
        }
    }

    fun deleteTodayTask(task: TodayTask) {
        viewModelScope.launch {
            todayTaskRepository.deleteTask(task.id)
            if (activeTaskTitle.value == task.title) {
                stateRepository.setActiveTaskTitle("")
            }
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            todayTaskRepository.clearCompleted()
        }
    }
}