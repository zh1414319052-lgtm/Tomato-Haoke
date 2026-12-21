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

package org.nsh07.pomodoro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.nsh07.pomodoro.data.AmbientSoundType
import org.nsh07.pomodoro.di.FlavorUI
import org.nsh07.pomodoro.ui.settingsScreen.SettingsScreenRoot
import org.nsh07.pomodoro.ui.settingsScreen.components.CreateTopicBottomSheet
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsAction
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsViewModel
import org.nsh07.pomodoro.ui.statsScreen.StatsScreenRoot
import org.nsh07.pomodoro.ui.statsScreen.viewModel.StatsViewModel
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.LocalDarkTheme
import org.nsh07.pomodoro.ui.timerScreen.AlarmDialog
import org.nsh07.pomodoro.ui.timerScreen.AmbientSoundBottomSheet
import org.nsh07.pomodoro.ui.timerScreen.TimerScreen
import org.nsh07.pomodoro.ui.timerScreen.TodayTasksBottomSheet
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerAction
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerViewModel
import org.nsh07.pomodoro.utils.onBack
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.cancel
import tomato.shared.generated.resources.flag
import tomato.shared.generated.resources.goal_achieved_banner_title
import tomato.shared.generated.resources.monitoring
import tomato.shared.generated.resources.monitoring_filled
import tomato.shared.generated.resources.quick_note_dialog_title
import tomato.shared.generated.resources.quick_note_placeholder
import tomato.shared.generated.resources.save
import tomato.shared.generated.resources.settings
import tomato.shared.generated.resources.settings_filled
import tomato.shared.generated.resources.stats
import tomato.shared.generated.resources.timer
import tomato.shared.generated.resources.timer_filled
import tomato.shared.generated.resources.timer_outlined
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppScreen(
    isAODEnabled: Boolean,
    modifier: Modifier = Modifier,
    onCheckForUpdates: (() -> Unit)? = null,
    updateHost: @Composable (isHomeSettled: Boolean) -> Unit = {},
    flavorUI: FlavorUI = koinInject(),
    timerViewModel: TimerViewModel = koinViewModel(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
    statsViewModel: StatsViewModel = koinViewModel()
) {
    val uiState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val progress by timerViewModel.progress.collectAsStateWithLifecycle()
    val currentTopic by timerViewModel.currentTopic.collectAsStateWithLifecycle()
    val activeTaskTitle by timerViewModel.activeTaskTitle.collectAsStateWithLifecycle()
    val todayTasks by timerViewModel.todayTasks.collectAsStateWithLifecycle()
    val todayFocusTime by timerViewModel.todayFocusTime.collectAsStateWithLifecycle()
    val lastCompletedSessionId by timerViewModel.lastCompletedSessionId.collectAsStateWithLifecycle()
    val lastCompletedMode by timerViewModel.lastCompletedMode.collectAsStateWithLifecycle()
    val isPlus by settingsViewModel.isPlus.collectAsStateWithLifecycle()

    val haptic = LocalHapticFeedback.current
    val isDark = LocalDarkTheme.current
    var showGoalAchievedBanner by remember { mutableStateOf(false) }
    var showTasksSheet by remember { mutableStateOf(false) }
    var showAmbientSheet by remember { mutableStateOf(false) }
    var showEarlyFinishNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(todayFocusTime, settingsState.focusGoal, settingsState.lastGoalCelebratedDate) {
        val goal = settingsState.focusGoal
        val todayIso = LocalDate.now().toString()
        if (goal > 0L && todayFocusTime >= goal && settingsState.lastGoalCelebratedDate != todayIso) {
            settingsViewModel.onAction(SettingsAction.SaveLastGoalCelebratedDate(todayIso))
            haptic.performConfirm()
            showGoalAchievedBanner = true
            delay(4500L)
            showGoalAchievedBanner = false
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val motionScheme = motionScheme
    val systemBarsInsets = WindowInsets.systemBars.asPaddingValues()
    val cutoutInsets = WindowInsets.displayCutout.asPaddingValues()

    val backStack = timerViewModel.rootBackstack

    val mainScreens = remember {
        listOf(
            NavItem(
                Screen.Timer,
                Res.drawable.timer_outlined,
                Res.drawable.timer_filled,
                Res.string.timer
            ) {},
            NavItem(
                Screen.Stats.Main,
                Res.drawable.monitoring,
                Res.drawable.monitoring_filled,
                Res.string.stats
            ) { statsViewModel.backStack.removeRange(1, statsViewModel.backStack.size) },
            NavItem(
                Screen.Settings.Main,
                Res.drawable.settings,
                Res.drawable.settings_filled,
                Res.string.settings
            ) { settingsViewModel.backStack.removeRange(1, settingsViewModel.backStack.size) }
        )
    }

    var showPaywall by remember { mutableStateOf(false) }
    val setShowPaywall = remember { { show: Boolean -> showPaywall = show } }

    val isHomeSettled by remember {
        derivedStateOf {
            backStack.lastOrNull() == Screen.Timer &&
                !uiState.alarmRinging &&
                !showTasksSheet &&
                !showAmbientSheet &&
                !showEarlyFinishNoteDialog &&
                !showPaywall
        }
    }

    CompositionLocalProvider(
        LocalIsPlus provides isPlus,
        LocalSetShowPaywall provides setShowPaywall
    ) {
        Scaffold(
            containerColor = colorScheme.background,
            contentWindowInsets = LocalContentWindowInsets.current(),
            bottomBar = {
                AnimatedVisibility(
                    visible = backStack.last() !is Screen.AOD,
                    enter = slideInVertically(motionScheme.slowSpatialSpec()) { it },
                    exit = slideOutVertically(motionScheme.slowSpatialSpec()) { it }
                ) {
                    val ceramicSurface = CustomColors.ceramicSurface
                    val ceramicBorder = CustomColors.ceramicBorder
                    val shadowTint = CustomColors.ceramicShadowColor
                    val activePillBg = colorScheme.primaryContainer
                    val activeContent = colorScheme.primary
                    val inactiveContent = colorScheme.onSurfaceVariant

                    // Style D floating ceramic rounded pill dock
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = cutoutInsets.calculateStartPadding(layoutDirection) + 20.dp,
                                end = cutoutInsets.calculateEndPadding(layoutDirection) + 20.dp,
                                top = 8.dp,
                                bottom = systemBarsInsets.calculateBottomPadding() + 12.dp
                            )
                            .zIndex(1f)
                    ) {
                        Surface(
                            color = ceramicSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, ceramicBorder),
                            modifier = Modifier
                                .widthIn(max = 360.dp)
                                .fillMaxWidth()
                                .height(64.dp)
                                .shadow(
                                    elevation = if (isDark) 6.dp else 14.dp,
                                    shape = CircleShape,
                                    ambientColor = shadowTint.copy(alpha = 0.20f),
                                    spotColor = shadowTint.copy(alpha = 0.24f)
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                mainScreens.fastForEach { item ->
                                    val selected by remember {
                                        derivedStateOf { backStack.lastOrNull() == item.route }
                                    }
                                    val pillColor by animateColorAsState(
                                        targetValue = if (selected) activePillBg else Color.Transparent,
                                        animationSpec = tween(220)
                                    )
                                    val itemTint by animateColorAsState(
                                        targetValue = if (selected) activeContent else inactiveContent,
                                        animationSpec = tween(200)
                                    )

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(pillColor)
                                            .clickable(
                                                role = Role.Tab,
                                                onClick = {
                                                    if (!selected) {
                                                        if (item.route != Screen.Timer) {
                                                            if (backStack.size < 2) backStack.add(item.route)
                                                            else backStack[1] = item.route
                                                        } else {
                                                            if (backStack.size > 1) backStack.removeAt(1)
                                                        }
                                                    } else {
                                                        item.onNavigateHome()
                                                    }
                                                }
                                            )
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Crossfade(
                                                targetState = selected,
                                                animationSpec = tween(180)
                                            ) { isSel ->
                                                Icon(
                                                    painter = painterResource(
                                                        if (isSel) item.selectedIcon else item.unselectedIcon
                                                    ),
                                                    contentDescription = stringResource(item.label),
                                                    tint = itemTint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Text(
                                                text = stringResource(item.label),
                                                style = typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 14.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = itemTint,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            modifier = modifier
        ) { contentPadding ->
            val aodInteractionSource = remember { MutableInteractionSource() }
            SharedTransitionLayout {
                NavDisplay(
                    backStack = backStack,
                    onBack = backStack::onBack,
                    transitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec())
                            .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                    },
                    popTransitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec())
                            .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                    },
                    predictivePopTransitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec())
                            .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                    },
                    entryProvider = entryProvider {
                        entry<Screen.Timer> {
                            val topics by settingsViewModel.allTopics.collectAsStateWithLifecycle()
                            var showCreateTopicSheet by remember { mutableStateOf(false) }

                            if (showCreateTopicSheet) {
                                CreateTopicBottomSheet(
                                    topics = topics,
                                    setShowSheet = { showCreateTopicSheet = it },
                                    onAction = settingsViewModel::onAction,
                                    setAsCurrent = true
                                )
                            }

                            TimerScreen(
                                timerState = uiState,
                                topics = topics,
                                currentTopic = currentTopic,
                                contentPadding = contentPadding,
                                progress = { progress },
                                onAction = timerViewModel::onAction,
                                onAddTopic = { showCreateTopicSheet = true },
                                onOpenTopicSettings = {
                                    if (backStack.size < 2) backStack.add(Screen.Settings.Main)
                                    else backStack[1] = Screen.Settings.Main
                                    settingsViewModel.backStack.clear()
                                    settingsViewModel.backStack.add(Screen.Settings.Main)
                                    settingsViewModel.backStack.add(Screen.Settings.Topics)
                                },
                                activeTaskTitle = activeTaskTitle,
                                ambientSound = AmbientSoundType.fromKey(settingsState.ambientSound),
                                flipToFocusEnabled = settingsState.flipToFocusEnabled,
                                onOpenTasksSheet = { showTasksSheet = true },
                                onOpenAmbientSheet = { showAmbientSheet = true },
                                onFinishEarlyWithNote = {
                                    if (settingsState.quickNotePromptEnabled) {
                                        showEarlyFinishNoteDialog = true
                                    }
                                },
                                modifier = if (isAODEnabled) Modifier
                                    .clickable(
                                        interactionSource = aodInteractionSource,
                                        onClick = {
                                            if (!uiState.timerRunning)
                                                timerViewModel.onAction(TimerAction.ToggleTimer)
                                            if (backStack.size < 2)
                                                backStack.add(Screen.AOD)
                                        }
                                    )
                                else Modifier
                            )
                        }

                        entry<Screen.AOD> {
                            AlwaysOnDisplay(
                                timerState = uiState,
                                secureAod = settingsState.secureAod,
                                progress = { progress },
                                modifier = if (isAODEnabled) Modifier
                                    .clickable(
                                        interactionSource = aodInteractionSource,
                                        indication = null,
                                        onClick = { if (backStack.size > 1) backStack.removeLastOrNull() }
                                    )
                                    .hideCursor()
                                else Modifier
                            )
                        }

                        entry<Screen.Settings.Main> {
                            SettingsScreenRoot(
                                contentPadding = contentPadding,
                                onCheckForUpdates = onCheckForUpdates
                            )
                        }

                        entry<Screen.Stats.Main> {
                            StatsScreenRoot(
                                contentPadding = contentPadding,
                                focusGoal = settingsState.focusGoal
                            )
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showGoalAchievedBanner,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it }
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = systemBarsInsets.calculateTopPadding() + 12.dp, start = 16.dp, end = 16.dp)
                    .zIndex(2f)
            ) {
                Surface(
                    color = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    shape = CircleShape,
                    shadowElevation = 8.dp,
                    modifier = Modifier.clickable { showGoalAchievedBanner = false }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.flag),
                            contentDescription = null
                        )
                        Text(
                            text = stringResource(Res.string.goal_achieved_banner_title),
                            style = typography.titleSmall,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    }
                }
            }
        }

        if (showTasksSheet) {
            TodayTasksBottomSheet(
                tasks = todayTasks,
                activeTaskTitle = activeTaskTitle,
                onSelectTask = { timerViewModel.onAction(TimerAction.SetActiveTask(it)) },
                onAddTask = { timerViewModel.addTodayTask(it) },
                onToggleComplete = { timerViewModel.toggleTodayTaskCompleted(it) },
                onDeleteTask = { timerViewModel.deleteTodayTask(it) },
                onClearCompleted = { timerViewModel.clearCompletedTasks() },
                onDismiss = { showTasksSheet = false }
            )
        }

        if (showAmbientSheet) {
            AmbientSoundBottomSheet(
                settingsState = settingsState,
                onAction = settingsViewModel::onAction,
                onDismiss = { showAmbientSheet = false }
            )
        }

        if (showEarlyFinishNoteDialog) {
            var earlyNote by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showEarlyFinishNoteDialog = false },
                containerColor = CustomColors.ceramicSurface,
                title = { Text(stringResource(Res.string.quick_note_dialog_title)) },
                text = {
                    OutlinedTextField(
                        value = earlyNote,
                        onValueChange = { if (it.length <= 140) earlyNote = it },
                        placeholder = { Text(stringResource(Res.string.quick_note_placeholder)) },
                        singleLine = true,
                        shape = shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val sessionId = lastCompletedSessionId
                            if (sessionId != null && earlyNote.isNotBlank()) {
                                timerViewModel.onAction(TimerAction.SaveQuickNote(sessionId, earlyNote))
                            }
                            showEarlyFinishNoteDialog = false
                        }
                    ) {
                        Text(stringResource(Res.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEarlyFinishNoteDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = uiState.alarmRinging,
            enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInVertically(motionScheme.slowSpatialSpec()) { -it },
            exit = fadeOut(motionScheme.defaultEffectsSpec()) + slideOutVertically(motionScheme.slowSpatialSpec()) { -it }
        ) {
            val isFocusFinished = lastCompletedMode == TimerMode.FOCUS
            AlarmDialog(
                showFocusExtend = isFocusFinished,
                showQuickNoteInput = isFocusFinished && settingsState.quickNotePromptEnabled && lastCompletedSessionId != null,
                onSaveQuickNote = { note ->
                    lastCompletedSessionId?.let { id ->
                        timerViewModel.onAction(TimerAction.SaveQuickNote(id, note))
                    }
                },
                onExtendFiveMinutes = {
                    timerViewModel.onAction(TimerAction.ExtendAfterAlarm(5 * 60 * 1000L))
                },
                stopAlarm = {
                    timerViewModel.onAction(TimerAction.StopAlarm)
                }
            )
        }

        AnimatedVisibility(
            showPaywall,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            flavorUI.tomatoPlusPaywallDialog(isPlus) { showPaywall = false }
        }

        updateHost(isHomeSettled)
    }
}

val LocalContentWindowInsets = compositionLocalOf {
    @Composable { ScaffoldDefaults.contentWindowInsets }
}

@Composable
fun topBarWindowInsets(): WindowInsets =
    LocalContentWindowInsets
        .current()
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
