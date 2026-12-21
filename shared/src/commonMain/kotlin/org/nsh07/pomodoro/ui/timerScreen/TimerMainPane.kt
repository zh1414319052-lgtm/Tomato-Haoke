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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.AmbientSoundType
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.ui.LocalIsPlus
import org.nsh07.pomodoro.ui.performLongPress
import org.nsh07.pomodoro.ui.performReject
import org.nsh07.pomodoro.ui.performToggle
import org.nsh07.pomodoro.ui.performVirtualKey
import org.nsh07.pomodoro.ui.rememberRequestNotificationPermissionCallback
import org.nsh07.pomodoro.ui.settingsScreen.screens.sampleTopics
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerAction
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerState
import org.nsh07.pomodoro.ui.topBarWindowInsets
import org.nsh07.pomodoro.utils.androidSdkVersionAtLeast
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.add
import tomato.shared.generated.resources.ambient_sound_chip
import tomato.shared.generated.resources.app_name
import tomato.shared.generated.resources.app_name_plus
import tomato.shared.generated.resources.check
import tomato.shared.generated.resources.create_new_topic
import tomato.shared.generated.resources.edit
import tomato.shared.generated.resources.extend_five_min_short
import tomato.shared.generated.resources.extend_timer_added
import tomato.shared.generated.resources.finish_early
import tomato.shared.generated.resources.finish_early_saved
import tomato.shared.generated.resources.flip_to_focus_active_badge
import tomato.shared.generated.resources.focus
import tomato.shared.generated.resources.goto_settings
import tomato.shared.generated.resources.infinite_focus
import tomato.shared.generated.resources.label
import tomato.shared.generated.resources.long_break
import tomato.shared.generated.resources.music_note
import tomato.shared.generated.resources.new_label
import tomato.shared.generated.resources.pause
import tomato.shared.generated.resources.pause_large
import tomato.shared.generated.resources.play
import tomato.shared.generated.resources.play_large
import tomato.shared.generated.resources.restart
import tomato.shared.generated.resources.restart_large
import tomato.shared.generated.resources.short_break
import tomato.shared.generated.resources.skip_next
import tomato.shared.generated.resources.skip_next_large
import tomato.shared.generated.resources.skip_to_next
import tomato.shared.generated.resources.timer_reset_message
import tomato.shared.generated.resources.timer_session_count
import tomato.shared.generated.resources.timer_settings_reset_info
import tomato.shared.generated.resources.today_task_bind_chip
import tomato.shared.generated.resources.topic_settings
import tomato.shared.generated.resources.undo
import tomato.shared.generated.resources.up_next

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3AdaptiveApi::class
)
@Composable
fun SharedTransitionScope.TimerMainPane(
    timerState: TimerState,
    topics: List<Topic>,
    currentTopic: Topic,
    contentPadding: PaddingValues,
    progress: () -> Float,
    onAction: (TimerAction) -> Unit,
    onAddTopic: () -> Unit,
    onOpenTopicSettings: () -> Unit,
    modifier: Modifier = Modifier,
    activeTaskTitle: String = "",
    ambientSound: AmbientSoundType = AmbientSoundType.NONE,
    flipToFocusEnabled: Boolean = false,
    onOpenTasksSheet: () -> Unit = {},
    onOpenAmbientSheet: () -> Unit = {},
    onFinishEarlyWithNote: () -> Unit = {}
) {
    val isPlus = LocalIsPlus.current

    val motionScheme = motionScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val colorScheme = colorScheme

    val timerResetSettingsInfo = stringResource(Res.string.timer_settings_reset_info)

    val fraction by animateFloatAsState(
        targetValue = if (timerState.timerMode == TimerMode.FOCUS) 1f else 0f,
        animationSpec = motionScheme.slowEffectsSpec()
    )

    val color = lerp(colorScheme.tertiary, colorScheme.primary, fraction)
    val onColor = lerp(colorScheme.onTertiary, colorScheme.onPrimary, fraction)
    val colorContainer =
        lerp(colorScheme.tertiaryContainer, colorScheme.secondaryContainer, fraction)
    val onColorContainer =
        lerp(colorScheme.onTertiaryContainer, colorScheme.onSecondaryContainer, fraction)

    val clockFontSize by animateFloatAsState(
        targetValue = if (!timerState.infiniteFocus) {
            if (timerState.timeStr.length < 6) 72f else 64f
        } else {
            if (timerState.timeStr.length < 6) 100f else 88f
        },
        animationSpec = motionScheme.defaultSpatialSpec()
    )

    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

    val requestNotificationPermissionCallback = rememberRequestNotificationPermissionCallback()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = topBarWindowInsets(),
                title = {
                    AnimatedContent(
                        if (!timerState.showBrandTitle) timerState.timerMode else TimerMode.BRAND,
                        transitionSpec = {
                            slideInVertically(
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                initialOffsetY = { (-it * 1.25).toInt() }
                            ).togetherWith(
                                slideOutVertically(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    targetOffsetY = { (it * 1.25).toInt() }
                                )
                            )
                        },
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth(.9f)
                    ) {
                        when (it) {
                            TimerMode.BRAND ->
                                Text(
                                    if (!isPlus) stringResource(Res.string.app_name)
                                    else stringResource(Res.string.app_name_plus),
                                    style = TextStyle(
                                        fontFamily = LocalAppFonts.current.topBarTitle,
                                        fontSize = 32.sp,
                                        lineHeight = 32.sp,
                                        color = colorScheme.error
                                    ),
                                    textAlign = TextAlign.Center
                                )

                            TimerMode.FOCUS ->
                                AnimatedContent(timerState.infiniteFocus) { inf ->
                                    Text(
                                        if (inf) stringResource(Res.string.infinite_focus)
                                        else stringResource(Res.string.focus),
                                        style = TextStyle(
                                            fontFamily = LocalAppFonts.current.topBarTitle,
                                            fontSize = 32.sp,
                                            lineHeight = 32.sp,
                                            color = color
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }

                            TimerMode.SHORT_BREAK -> Text(
                                stringResource(Res.string.short_break),
                                style = TextStyle(
                                    fontFamily = LocalAppFonts.current.topBarTitle,
                                    fontSize = 32.sp,
                                    lineHeight = 32.sp,
                                    color = color
                                ),
                                textAlign = TextAlign.Center
                            )

                            TimerMode.LONG_BREAK -> Text(
                                stringResource(Res.string.long_break),
                                style = TextStyle(
                                    fontFamily = LocalAppFonts.current.topBarTitle,
                                    fontSize = 32.sp,
                                    lineHeight = 32.sp,
                                    color = colorScheme.tertiary
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                },
                subtitle = {
                    AnimatedContent(currentTopic.name) {
                        Text(it)
                    }
                },
                actions = {
                    var expanded by remember { mutableStateOf(false) }

                    val canSwitchTopic = !timerState.sessionActive
                    val topicItemColors = MenuDefaults.selectableItemColors()

                    FilledTonalIconToggleButton(
                        checked = expanded,
                        onCheckedChange = { expanded = it },
                        shapes = IconButtonDefaults.toggleableShapes()
                    ) { Icon(painterResource(Res.drawable.label), null) }

                    DropdownMenuPopup(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 2)) {
                            topics.fastForEachIndexed { index, topic ->
                                DropdownMenuItem(
                                    checked = topic.id == currentTopic.id,
                                    onCheckedChange = {
                                        expanded = false
                                        if (canSwitchTopic) onAction(TimerAction.SetTopic(topic))
                                    },
                                    text = { Text(topic.name) },
                                    colors = topicItemColors,
                                    shapes = MenuDefaults.itemShape(index, topics.size),
                                    enabled = canSwitchTopic
                                )
                            }
                        }

                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                        DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, 2)) {
                            DropdownMenuItem(
                                onClick = {
                                    expanded = false
                                    onAddTopic()
                                },
                                text = { Text(stringResource(Res.string.create_new_topic)) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.new_label),
                                        null
                                    )
                                },
                                shape = MenuDefaults.leadingItemShape
                            )

                            DropdownMenuItem(
                                onClick = {
                                    expanded = false
                                    onOpenTopicSettings()
                                },
                                text = { Text(stringResource(Res.string.topic_settings)) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.goto_settings),
                                        null
                                    )
                                },
                                shape = MenuDefaults.trailingItemShape
                            )
                        }
                    }
                },
                titleHorizontalAlignment = CenterHorizontally,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = { Spacer(Modifier.height(contentPadding.calculateBottomPadding())) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compactLandscape = maxHeight < 480.dp && maxWidth > maxHeight
            val availableHeight = (maxHeight - innerPadding.calculateTopPadding() - innerPadding.calculateBottomPadding())
                .coerceAtLeast(180.dp)
            val dialSize = if (compactLandscape) {
                minOf(240.dp, availableHeight - 24.dp, maxWidth * 0.42f).coerceAtLeast(160.dp)
            } else {
                350.dp
            }
            val controlHeight = if (compactLandscape) 72.dp else 96.dp
            val playButtonWidth = if (compactLandscape) 104.dp else 128.dp
            val resetButtonSize = if (compactLandscape) 72.dp else 96.dp
            val skipButtonWidth = if (compactLandscape) 56.dp else 64.dp
            val strokeDp = if (compactLandscape) 12.dp else 16.dp

            val dialContent: @Composable () -> Unit = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .widthIn(max = dialSize)
                        .aspectRatio(1f),
                ) {
                    AnimatedVisibility(
                        !timerState.infiniteFocus,
                        enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                                scaleIn(motionScheme.defaultSpatialSpec(), 4f),
                        exit = fadeOut(motionScheme.defaultEffectsSpec()) +
                                scaleOut(motionScheme.defaultSpatialSpec(), 4f)
                    ) {
                        TimerProgressIndicator(
                            timerState = timerState,
                            progress = progress,
                            color = color,
                            trackColor = colorContainer,
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .aspectRatio(1f),
                            strokeWidth = strokeDp,
                            gapSize = 8.dp,
                            wavelength = 60.dp,
                        )
                    }
                    var expanded by remember { mutableStateOf(timerState.showBrandTitle) }
                    Column(
                        horizontalAlignment = CenterHorizontally,
                        modifier = Modifier
                            .clip(shapes.largeIncreased)
                            .combinedClickable(
                                hapticFeedbackEnabled = false,
                                onClick = { expanded = !expanded },
                                onLongClick = {
                                    if (!timerState.timerRunning) {
                                        haptic.performLongPress()
                                        onAction(
                                            TimerAction.SetInfiniteFocus(
                                                !timerState.infiniteFocus
                                            )
                                        )
                                    } else {
                                        // Infinite focus cannot be toggled mid-session
                                        haptic.performReject()
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                timerResetSettingsInfo,
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    }
                                }
                            )
                    ) {
                        LaunchedEffect(timerState.showBrandTitle) {
                            expanded = timerState.showBrandTitle
                        }
                        val effectiveMaxClockSp = if (compactLandscape) {
                            (clockFontSize * 0.72f).sp
                        } else {
                            clockFontSize.sp
                        }
                        Text(
                            text = timerState.timeStr,
                            style = TextStyle(
                                fontFamily = typography.bodyLarge.fontFamily,
                                fontSize = effectiveMaxClockSp,
                                letterSpacing = (-2.6).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(
                                maxFontSize = effectiveMaxClockSp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedBounds(
                                    sharedContentState = this@TimerMainPane.rememberSharedContentState(
                                        "clock"
                                    ),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                )
                        )
                        AnimatedVisibility(
                            expanded,
                            enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                                    expandVertically(motionScheme.defaultSpatialSpec()),
                            exit = fadeOut(motionScheme.defaultEffectsSpec()) +
                                    shrinkVertically(motionScheme.defaultSpatialSpec())
                        ) {
                            Text(
                                stringResource(
                                    Res.string.timer_session_count,
                                    timerState.currentFocusCount,
                                    timerState.totalFocusCount
                                ),
                                fontFamily = typography.bodyLarge.fontFamily,
                                style = typography.titleLarge,
                                color = colorScheme.outline
                            )
                        }
                    }
                }
            }

            val controlsContent: @Composable () -> Unit = {
                val interactionSources =
                    remember { List(3) { MutableInteractionSource() } }
                ButtonGroup(
                    overflowIndicator = { state ->
                        ButtonGroupDefaults.OverflowIndicator(
                            state,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(),
                            modifier = Modifier.size(skipButtonWidth, controlHeight)
                        )
                    },
                    modifier = Modifier.padding(if (compactLandscape) 8.dp else 16.dp)
                ) {
                    customItem(
                        {
                            FilledIconToggleButton(
                                onCheckedChange = { checked ->
                                    onAction(TimerAction.ToggleTimer)

                                    haptic.performToggle(checked)

                                    if (androidSdkVersionAtLeast(33) && checked) {
                                        requestNotificationPermissionCallback()
                                    }
                                },
                                checked = timerState.timerRunning,
                                colors = IconButtonDefaults.filledIconToggleButtonColors(
                                    checkedContainerColor = color,
                                    checkedContentColor = onColor
                                ),
                                shapes = IconButtonDefaults.toggleableShapes(
                                    checkedShape = shapes.extraLarge
                                ),
                                interactionSource = interactionSources[0],
                                modifier = Modifier
                                    .size(width = playButtonWidth, height = controlHeight)
                                    .animateWidth(interactionSources[0])
                            ) {
                                if (timerState.timerRunning) {
                                    Icon(
                                        painterResource(Res.drawable.pause_large),
                                        contentDescription = stringResource(Res.string.pause),
                                        modifier = Modifier.size(if (compactLandscape) 26.dp else 32.dp)
                                    )
                                } else {
                                    Icon(
                                        painterResource(Res.drawable.play_large),
                                        contentDescription = stringResource(Res.string.play),
                                        modifier = Modifier.size(if (compactLandscape) 26.dp else 32.dp)
                                    )
                                }
                            }
                        },
                        { state ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    if (timerState.timerRunning) {
                                        Icon(
                                            painterResource(Res.drawable.pause),
                                            contentDescription = stringResource(Res.string.pause)
                                        )
                                    } else {
                                        Icon(
                                            painterResource(Res.drawable.play),
                                            contentDescription = stringResource(Res.string.play)
                                        )
                                    }
                                },
                                text = {
                                    Text(
                                        if (timerState.timerRunning) stringResource(
                                            Res.string.pause
                                        ) else stringResource(
                                            Res.string.play
                                        )
                                    )
                                },
                                onClick = {
                                    onAction(TimerAction.ToggleTimer)
                                    state.dismiss()
                                }
                            )
                        }
                    )

                    customItem(
                        {
                            val timerResetMessage =
                                stringResource(Res.string.timer_reset_message)
                            val undo = stringResource(Res.string.undo)

                            FilledTonalIconButton(
                                onClick = {
                                    onAction(TimerAction.ResetTimer)
                                    haptic.performVirtualKey()

                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            timerResetMessage,
                                            actionLabel = undo,
                                            withDismissAction = true,
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onAction(TimerAction.UndoReset)
                                        }
                                    }
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colorContainer,
                                    contentColor = onColorContainer
                                ),
                                shapes = IconButtonDefaults.shapes(),
                                interactionSource = interactionSources[1],
                                modifier = Modifier
                                    .size(resetButtonSize)
                                    .animateWidth(interactionSources[1])
                            ) {
                                Icon(
                                    painterResource(Res.drawable.restart_large),
                                    contentDescription = stringResource(Res.string.restart),
                                    modifier = Modifier.size(if (compactLandscape) 26.dp else 32.dp)
                                )
                            }
                        },
                        { state ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.restart),
                                        stringResource(Res.string.restart)
                                    )
                                },
                                text = { Text(stringResource(Res.string.restart)) },
                                onClick = {
                                    onAction(TimerAction.ResetTimer)
                                    state.dismiss()
                                }
                            )
                        }
                    )

                    customItem(
                        {
                            FilledTonalIconButton(
                                onClick = {
                                    onAction(TimerAction.SkipTimer(fromButton = true))
                                    haptic.performVirtualKey()
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colorContainer,
                                    contentColor = onColorContainer
                                ),
                                shapes = IconButtonDefaults.shapes(),
                                interactionSource = interactionSources[2],
                                modifier = Modifier
                                    .size(skipButtonWidth, controlHeight)
                                    .animateWidth(interactionSources[2])
                            ) {
                                Icon(
                                    painterResource(Res.drawable.skip_next_large),
                                    contentDescription = stringResource(Res.string.skip_to_next),
                                    modifier = Modifier.size(if (compactLandscape) 26.dp else 32.dp)
                                )
                            }
                        },
                        { state ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.skip_next),
                                        stringResource(Res.string.skip_to_next)
                                    )
                                },
                                text = { Text(stringResource(Res.string.skip_to_next)) },
                                onClick = {
                                    onAction(TimerAction.SkipTimer(fromButton = true))
                                    state.dismiss()
                                }
                            )
                        }
                    )
                }
            }

            val upNextContent: @Composable () -> Unit = {
                Column(horizontalAlignment = CenterHorizontally) {
                    Text(
                        stringResource(Res.string.up_next),
                        style = typography.titleSmall
                    )
                    AnimatedContent(
                        timerState.nextTimeStr,
                        transitionSpec = {
                            slideInVertically(
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                initialOffsetY = { (-it * 1.25).toInt() }
                            ).togetherWith(
                                slideOutVertically(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    targetOffsetY = { (it * 1.25).toInt() }
                                )
                            )
                        }
                    ) {
                        Text(
                            it,
                            style = TextStyle(
                                fontFamily = typography.bodyLarge.fontFamily,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                color = if (timerState.nextTimerMode == TimerMode.FOCUS) colorScheme.primary else colorScheme.tertiary,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.width(200.dp)
                        )
                    }
                    AnimatedContent(
                        timerState.nextTimerMode,
                        transitionSpec = {
                            slideInVertically(
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                initialOffsetY = { (-it * 1.25).toInt() }
                            ).togetherWith(
                                slideOutVertically(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    targetOffsetY = { (it * 1.25).toInt() }
                                )
                            )
                        }
                    ) {
                        Text(
                            when (it) {
                                TimerMode.FOCUS -> stringResource(Res.string.focus)
                                TimerMode.SHORT_BREAK -> stringResource(Res.string.short_break)
                                else -> stringResource(Res.string.long_break)
                            },
                            style = typography.titleMediumEmphasized,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(200.dp)
                        )
                    }
                }
            }

            val extendAddedMsg = stringResource(Res.string.extend_timer_added)
            val finishSavedMsg = stringResource(Res.string.finish_early_saved)

            val focusToolsRow: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    InputChip(
                        selected = activeTaskTitle.isNotBlank(),
                        onClick = onOpenTasksSheet,
                        label = {
                            Text(
                                text = activeTaskTitle.ifBlank { stringResource(Res.string.today_task_bind_chip) },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 156.dp)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.edit),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    InputChip(
                        selected = ambientSound != AmbientSoundType.NONE,
                        onClick = onOpenAmbientSheet,
                        label = {
                            Text(
                                text = if (ambientSound == AmbientSoundType.NONE) {
                                    stringResource(Res.string.ambient_sound_chip)
                                } else {
                                    stringResource(ambientSound.labelRes())
                                },
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(Res.drawable.music_note),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            val focusQuickActionsRow: @Composable () -> Unit = {
                val showExtend = timerState.timerMode == TimerMode.FOCUS && !timerState.infiniteFocus
                val showFinishEarly = timerState.timerMode == TimerMode.FOCUS && timerState.sessionActive
                if (showExtend || showFinishEarly || flipToFocusEnabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        if (showExtend) {
                            AssistChip(
                                onClick = {
                                    haptic.performVirtualKey()
                                    onAction(TimerAction.ExtendTimer(5 * 60 * 1000L))
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            extendAddedMsg,
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                label = { Text(stringResource(Res.string.extend_five_min_short)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.add),
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                }
                            )
                        }

                        if (showFinishEarly) {
                            AssistChip(
                                onClick = {
                                    haptic.performVirtualKey()
                                    onAction(TimerAction.FinishFocusEarly)
                                    onFinishEarlyWithNote()
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            finishSavedMsg,
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                label = { Text(stringResource(Res.string.finish_early)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.check),
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                }
                            )
                        }

                        if (flipToFocusEnabled) {
                            Text(
                                text = stringResource(Res.string.flip_to_focus_active_badge),
                                style = typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            if (compactLandscape) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp, CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    dialContent()
                    Column(
                        horizontalAlignment = CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        focusToolsRow()
                        controlsContent()
                        focusQuickActionsRow()
                        if (!widthExpanded) {
                            upNextContent()
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = CenterHorizontally,
                    contentPadding = innerPadding,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        focusToolsRow()
                        Spacer(Modifier.height(8.dp))
                    }

                    item {
                        Column(horizontalAlignment = CenterHorizontally) {
                            dialContent()
                            controlsContent()
                            focusQuickActionsRow()
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }

                    if (!widthExpanded)
                        item {
                            upNextContent()
                        }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Preview
@Composable
fun TimerMainPanePreview() {
    val timerState = TimerState(
        timeStr = "03:34", nextTimeStr = "5:00", timerMode = TimerMode.FOCUS, timerRunning = true
    )
    TomatoTheme {
        Surface {
            SharedTransitionLayout {
                AnimatedContent(true) {
                    if (it)
                        CompositionLocalProvider(
                            LocalNavAnimatedContentScope provides this,
                            LocalIsPlus provides true
                        ) {
                            TimerMainPane(
                                timerState = timerState,
                                topics = sampleTopics,
                                currentTopic = sampleTopics[5],
                                contentPadding = PaddingValues(),
                                { 0.3f },
                                {},
                                {},
                                {}
                            )
                        }
                }
            }
        }
    }
}
