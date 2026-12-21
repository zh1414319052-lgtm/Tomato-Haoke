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

package org.nsh07.pomodoro.ui.timerScreen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterHorizontally
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.LocalDarkTheme
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerAction
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerState
import org.nsh07.pomodoro.ui.topBarWindowInsets
import org.nsh07.pomodoro.utils.androidSdkVersionAtLeast
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.ambient_sound_chip
import tomato.shared.generated.resources.app_name
import tomato.shared.generated.resources.app_name_plus
import tomato.shared.generated.resources.create_new_topic
import tomato.shared.generated.resources.default_topic_display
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
    val isDark = LocalDarkTheme.current
    val motionScheme = motionScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val colorScheme = colorScheme
    val ceramicSurface = CustomColors.ceramicSurface
    val ceramicBorder = CustomColors.ceramicBorder
    val shadowTint = CustomColors.ceramicShadowColor
    val apricotAccent = CustomColors.apricotAccent

    val timerResetSettingsInfo = stringResource(Res.string.timer_settings_reset_info)

    val fraction by animateFloatAsState(
        targetValue = if (timerState.timerMode == TimerMode.FOCUS) 1f else 0f,
        animationSpec = tween(360)
    )

    val activeAccent = lerp(colorScheme.tertiary, colorScheme.primary, fraction)
    val onActiveAccent = lerp(colorScheme.onTertiary, colorScheme.onPrimary, fraction)
    val softAccentContainer =
        lerp(colorScheme.tertiaryContainer, colorScheme.primaryContainer, fraction)
    val onSoftAccentContainer =
        lerp(colorScheme.onTertiaryContainer, colorScheme.primary, fraction)

    val clockFontSize by animateFloatAsState(
        targetValue = if (!timerState.infiniteFocus) {
            if (timerState.timeStr.length < 6) 58f else 48f
        } else {
            if (timerState.timeStr.length < 6) 68f else 56f
        },
        animationSpec = motionScheme.defaultSpatialSpec()
    )

    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

    val requestNotificationPermissionCallback = rememberRequestNotificationPermissionCallback()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }

    val defaultTopicDisplay = stringResource(Res.string.default_topic_display)
    val resolvedCurrentTopicName = if (
        currentTopic.id == Topic.DEFAULT_TOPIC_ID &&
        currentTopic.name.equals("Default", ignoreCase = true)
    ) {
        defaultTopicDisplay
    } else {
        currentTopic.name
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = topBarWindowInsets(),
                navigationIcon = {
                    // Symmetric counterweight to the 42dp + 12dp trailing topic button so title & pill stay dead-center
                    Spacer(Modifier.width(54.dp))
                },
                title = {
                    AnimatedContent(
                        targetState = if (!timerState.showBrandTitle) timerState.timerMode else TimerMode.BRAND,
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = tween(220),
                                initialOffsetY = { (-it * 0.6f).toInt() }
                            ) + fadeIn(tween(220))).togetherWith(
                                slideOutVertically(
                                    animationSpec = tween(180),
                                    targetOffsetY = { (it * 0.6f).toInt() }
                                ) + fadeOut(tween(180))
                            )
                        },
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) { mode ->
                        val titleText = when (mode) {
                            TimerMode.BRAND -> if (!isPlus) stringResource(Res.string.app_name)
                            else stringResource(Res.string.app_name_plus)
                            TimerMode.FOCUS -> if (timerState.infiniteFocus) stringResource(Res.string.infinite_focus)
                            else stringResource(Res.string.focus)
                            TimerMode.SHORT_BREAK -> stringResource(Res.string.short_break)
                            TimerMode.LONG_BREAK -> stringResource(Res.string.long_break)
                        }
                        val titleColor = when (mode) {
                            TimerMode.SHORT_BREAK, TimerMode.LONG_BREAK -> colorScheme.tertiary
                            else -> colorScheme.onSurface
                        }
                        Text(
                            text = titleText,
                            style = TextStyle(
                                fontFamily = LocalAppFonts.current.topBarTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (mode == TimerMode.BRAND && titleText.length > 6) 24.sp else 28.sp,
                                lineHeight = 34.sp,
                                color = titleColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                },
                subtitle = {
                    // Style D soft eucalyptus topic capsule directly below title
                    Surface(
                        color = softAccentContainer,
                        shape = CircleShape,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        AnimatedContent(
                            targetState = resolvedCurrentTopicName,
                            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) }
                        ) { topicName ->
                            Text(
                                text = topicName,
                                style = typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = onSoftAccentContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                },
                actions = {
                    var expanded by remember { mutableStateOf(false) }
                    val canSwitchTopic = !timerState.sessionActive
                    val topicItemColors = MenuDefaults.selectableItemColors()

                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        Surface(
                            onClick = { expanded = !expanded },
                            shape = CircleShape,
                            color = ceramicSurface,
                            border = BorderStroke(1.dp, ceramicBorder),
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(
                                    elevation = if (isDark) 2.dp else 6.dp,
                                    shape = CircleShape,
                                    ambientColor = shadowTint.copy(alpha = 0.16f),
                                    spotColor = shadowTint.copy(alpha = 0.22f)
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(Res.drawable.label),
                                    contentDescription = stringResource(Res.string.topic_settings),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenuPopup(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(0, 2),
                                containerColor = ceramicSurface
                            ) {
                                topics.fastForEachIndexed { index, topic ->
                                    val menuTopicName = if (
                                        topic.id == Topic.DEFAULT_TOPIC_ID &&
                                        topic.name.equals("Default", ignoreCase = true)
                                    ) defaultTopicDisplay else topic.name
                                    DropdownMenuItem(
                                        checked = topic.id == currentTopic.id,
                                        onCheckedChange = {
                                            expanded = false
                                            if (canSwitchTopic) onAction(TimerAction.SetTopic(topic))
                                        },
                                        text = { Text(menuTopicName) },
                                        colors = topicItemColors,
                                        shapes = MenuDefaults.itemShape(index, topics.size),
                                        enabled = canSwitchTopic
                                    )
                                }
                            }

                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(1, 2),
                                containerColor = ceramicSurface
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        expanded = false
                                        onAddTopic()
                                    },
                                    text = { Text(stringResource(Res.string.create_new_topic)) },
                                    leadingIcon = {
                                        Icon(
                                            painterResource(Res.drawable.new_label),
                                            null,
                                            tint = colorScheme.primary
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
                                            null,
                                            tint = colorScheme.primary
                                        )
                                    },
                                    shape = MenuDefaults.trailingItemShape
                                )
                            }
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
                minOf(228.dp, availableHeight - 20.dp, maxWidth * 0.40f).coerceAtLeast(164.dp)
            } else {
                minOf(286.dp, maxWidth - 68.dp)
            }
            val strokeDp = if (compactLandscape) 11.dp else 14.dp

            val focusToolsRow: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    // Elevated ceramic Today's Task pill
                    Surface(
                        onClick = onOpenTasksSheet,
                        shape = CircleShape,
                        color = ceramicSurface,
                        border = BorderStroke(1.dp, ceramicBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .shadow(
                                elevation = if (isDark) 2.dp else 6.dp,
                                shape = CircleShape,
                                ambientColor = shadowTint.copy(alpha = 0.14f),
                                spotColor = shadowTint.copy(alpha = 0.18f)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.edit),
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeTaskTitle.ifBlank { stringResource(Res.string.today_task_bind_chip) },
                                style = typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (activeTaskTitle.isNotBlank()) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = if (activeTaskTitle.isNotBlank()) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 168.dp)
                            )
                        }
                    }

                    // Ambient Soundscape pill (soft eucalyptus + terracotta soundwave bars when active)
                    val soundActive = ambientSound != AmbientSoundType.NONE
                    Surface(
                        onClick = onOpenAmbientSheet,
                        shape = CircleShape,
                        color = if (soundActive) colorScheme.primaryContainer else ceramicSurface,
                        border = if (soundActive) null else BorderStroke(1.dp, ceramicBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .then(
                                if (!soundActive && !isDark) {
                                    Modifier.shadow(
                                        elevation = 4.dp,
                                        shape = CircleShape,
                                        ambientColor = shadowTint.copy(alpha = 0.12f),
                                        spotColor = shadowTint.copy(alpha = 0.16f)
                                    )
                                } else Modifier
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            if (soundActive) {
                                SoundwaveBarsIcon(
                                    color = apricotAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.music_note),
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (soundActive) {
                                    stringResource(ambientSound.labelRes())
                                } else {
                                    stringResource(Res.string.ambient_sound_chip)
                                },
                                style = typography.labelMedium.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (soundActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (soundActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val dialContent: @Composable () -> Unit = {
                // Style D elevated ceramic-white circular timer disc with diffused sage shadow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(dialSize)
                        .shadow(
                            elevation = if (isDark) 6.dp else 18.dp,
                            shape = CircleShape,
                            ambientColor = shadowTint.copy(alpha = 0.22f),
                            spotColor = shadowTint.copy(alpha = 0.26f)
                        )
                        .clip(CircleShape)
                        .background(ceramicSurface)
                ) {
                    Surface(
                        color = ceramicSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ceramicBorder),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            AnimatedVisibility(
                                visible = !timerState.infiniteFocus,
                                enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                                        scaleIn(motionScheme.defaultSpatialSpec(), 0.92f),
                                exit = fadeOut(motionScheme.defaultEffectsSpec()) +
                                        scaleOut(motionScheme.defaultSpatialSpec(), 0.92f)
                            ) {
                                TimerProgressIndicator(
                                    timerState = timerState,
                                    progress = progress,
                                    color = activeAccent,
                                    trackColor = colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                        .aspectRatio(1f),
                                    strokeWidth = strokeDp,
                                    gapSize = 6.dp,
                                    wavelength = 56.dp
                                )
                            }

                            var showRoundCount by remember { mutableStateOf(true) }
                            Column(
                                horizontalAlignment = CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .clip(shapes.extraLarge)
                                    .combinedClickable(
                                        hapticFeedbackEnabled = false,
                                        onClick = { showRoundCount = !showRoundCount },
                                        onLongClick = {
                                            if (!timerState.timerRunning) {
                                                haptic.performLongPress()
                                                onAction(
                                                    TimerAction.SetInfiniteFocus(!timerState.infiniteFocus)
                                                )
                                            } else {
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
                                    .padding(vertical = 8.dp)
                            ) {
                                val effectiveMaxClockSp = if (compactLandscape) {
                                    (clockFontSize * 0.78f).sp
                                } else {
                                    clockFontSize.sp
                                }
                                Text(
                                    text = timerState.timeStr,
                                    style = TextStyle(
                                        fontFamily = typography.displayLarge.fontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = effectiveMaxClockSp,
                                        letterSpacing = (-1.8).sp,
                                        fontFeatureSettings = "tnum",
                                        color = colorScheme.onSurface
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(
                                        maxFontSize = effectiveMaxClockSp
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedBounds(
                                            sharedContentState = this@TimerMainPane.rememberSharedContentState("clock"),
                                            animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                        )
                                )
                                AnimatedVisibility(
                                    visible = showRoundCount && !timerState.infiniteFocus,
                                    enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                                    exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
                                ) {
                                    Text(
                                        text = stringResource(
                                            Res.string.timer_session_count,
                                            timerState.currentFocusCount,
                                            timerState.totalFocusCount
                                        ),
                                        style = typography.bodyMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val controlsContent: @Composable () -> Unit = {
                val timerResetMessage = stringResource(Res.string.timer_reset_message)
                val undo = stringResource(Res.string.undo)

                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed) 0.96f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                val playCornerRadius by animateDpAsState(
                    targetValue = if (timerState.timerRunning) 28.dp else 22.dp,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                )

                val btnHeight = if (compactLandscape) 50.dp else 56.dp
                val sideSize = if (compactLandscape) 50.dp else 56.dp
                val centerWidth = if (compactLandscape) 104.dp else 118.dp

                // Exact Style D symmetrical triad: Reset (left) · Pause/Play (center) · Skip (right)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = if (compactLandscape) 6.dp else 14.dp)
                ) {
                    // Left: Soft eucalyptus squircle Reset button
                    Surface(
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
                        shape = RoundedCornerShape(18.dp),
                        color = softAccentContainer,
                        modifier = Modifier.size(sideSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.restart_large),
                                contentDescription = stringResource(Res.string.restart),
                                tint = onSoftAccentContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Center: Plump botanical pine pill Play/Pause button with tactile spring
                    Surface(
                        onClick = {
                            val nextRunning = !timerState.timerRunning
                            onAction(TimerAction.ToggleTimer)
                            haptic.performToggle(nextRunning)
                            if (androidSdkVersionAtLeast(33) && nextRunning) {
                                requestNotificationPermissionCallback()
                            }
                        },
                        interactionSource = playInteraction,
                        shape = RoundedCornerShape(playCornerRadius),
                        color = activeAccent,
                        modifier = Modifier
                            .size(width = centerWidth, height = btnHeight)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .shadow(
                                elevation = if (isDark) 4.dp else 10.dp,
                                shape = RoundedCornerShape(playCornerRadius),
                                ambientColor = activeAccent.copy(alpha = 0.35f),
                                spotColor = activeAccent.copy(alpha = 0.42f)
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = timerState.timerRunning,
                                transitionSpec = { fadeIn(tween(160)).togetherWith(fadeOut(tween(120))) }
                            ) { running ->
                                Icon(
                                    painter = painterResource(
                                        if (running) Res.drawable.pause_large else Res.drawable.play_large
                                    ),
                                    contentDescription = stringResource(
                                        if (running) Res.string.pause else Res.string.play
                                    ),
                                    tint = onActiveAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Right: Soft eucalyptus squircle Skip button
                    Surface(
                        onClick = {
                            onAction(TimerAction.SkipTimer(fromButton = true))
                            haptic.performVirtualKey()
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = softAccentContainer,
                        modifier = Modifier.size(sideSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(Res.drawable.skip_next_large),
                                contentDescription = stringResource(Res.string.skip_to_next),
                                tint = onSoftAccentContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            val extendAddedMsg = stringResource(Res.string.extend_timer_added)
            val finishSavedMsg = stringResource(Res.string.finish_early_saved)

            val focusQuickActionsRow: @Composable () -> Unit = {
                val showExtend = timerState.timerMode == TimerMode.FOCUS && !timerState.infiniteFocus
                val showFinishEarly = timerState.timerMode == TimerMode.FOCUS && timerState.sessionActive
                AnimatedVisibility(
                    visible = showExtend || showFinishEarly || flipToFocusEnabled,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
                ) {
                    Column(
                        horizontalAlignment = CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showExtend || showFinishEarly) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            ) {
                                if (showExtend) {
                                    Surface(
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
                                        shape = CircleShape,
                                        color = ceramicSurface,
                                        border = BorderStroke(1.dp, ceramicBorder),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.extend_five_min_short),
                                                style = typography.labelLarge.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (showFinishEarly) {
                                    Surface(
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
                                        shape = CircleShape,
                                        color = ceramicSurface,
                                        border = BorderStroke(1.dp, ceramicBorder),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.finish_early),
                                                style = typography.labelLarge.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (flipToFocusEnabled) {
                            Text(
                                text = stringResource(Res.string.flip_to_focus_active_badge),
                                style = typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Style D crisp ceramic Up-Next card with warm terracotta-apricot status dot
            val upNextContent: @Composable () -> Unit = {
                val nextModeLabel = when (timerState.nextTimerMode) {
                    TimerMode.FOCUS -> stringResource(Res.string.focus)
                    TimerMode.SHORT_BREAK -> stringResource(Res.string.short_break)
                    else -> stringResource(Res.string.long_break)
                }
                val dotColor = if (timerState.nextTimerMode == TimerMode.FOCUS) {
                    colorScheme.primary
                } else {
                    apricotAccent
                }
                val upNextText = "${stringResource(Res.string.up_next)} · ${timerState.nextTimeStr} $nextModeLabel"

                Surface(
                    color = ceramicSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ceramicBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .height(46.dp)
                        .shadow(
                            elevation = if (isDark) 2.dp else 5.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = shadowTint.copy(alpha = 0.12f),
                            spotColor = shadowTint.copy(alpha = 0.16f)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        AnimatedContent(
                            targetState = upNextText,
                            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) }
                        ) { line ->
                            Text(
                                text = line,
                                style = typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = CenterHorizontally,
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 6.dp,
                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item { focusToolsRow() }

                    item {
                        Box(modifier = Modifier.padding(vertical = 4.dp)) {
                            dialContent()
                        }
                    }

                    item { controlsContent() }

                    item { focusQuickActionsRow() }

                    if (!widthExpanded) {
                        item {
                            Spacer(Modifier.height(2.dp))
                            upNextContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundwaveBarsIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val heights = floatArrayOf(0.40f, 0.72f, 1.0f, 0.68f, 0.38f)
        val count = heights.size
        val step = size.width / (count + 1)
        val strokeW = (size.width * 0.11f).coerceAtLeast(1.8f)
        val cy = size.height / 2f
        for (i in 0 until count) {
            val x = step * (i + 1)
            val halfH = (size.height * 0.44f) * heights[i]
            drawLine(
                color = color,
                start = Offset(x, cy - halfH),
                end = Offset(x, cy + halfH),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Preview
@Composable
fun TimerMainPanePreview() {
    val timerState = TimerState(
        timeStr = "18:42", nextTimeStr = "5:00", timerMode = TimerMode.FOCUS, timerRunning = true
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
                                currentTopic = sampleTopics[0],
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
