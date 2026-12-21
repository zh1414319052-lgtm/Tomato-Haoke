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

package org.nsh07.pomodoro.ui.settingsScreen.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.AmbientSoundType
import org.nsh07.pomodoro.ui.LocalIsPlus
import org.nsh07.pomodoro.ui.mergePaddingValues
import org.nsh07.pomodoro.ui.performConfirm
import org.nsh07.pomodoro.ui.performToggle
import org.nsh07.pomodoro.ui.rememberRequestNotificationPermissionCallback
import org.nsh07.pomodoro.ui.rememberRingtoneNameProviderCallback
import org.nsh07.pomodoro.ui.rememberRingtonePickerLauncherCallback
import org.nsh07.pomodoro.ui.timerScreen.AmbientSoundBottomSheet
import org.nsh07.pomodoro.ui.timerScreen.labelRes
import org.nsh07.pomodoro.utils.androidSdkVersionAtLeast
import org.nsh07.pomodoro.ui.settingsScreen.SYSTEM_DEFAULT_AMPLITUDE
import org.nsh07.pomodoro.ui.settingsScreen.SettingsSwitchItem
import org.nsh07.pomodoro.ui.settingsScreen.components.PlusDivider
import org.nsh07.pomodoro.ui.settingsScreen.components.SliderListItem
import org.nsh07.pomodoro.ui.settingsScreen.rememberPlatformVibrator
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsAction
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsState
import org.nsh07.pomodoro.ui.theme.CustomColors.detailPaneTopBarColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.switchColors
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.PANE_MAX_WIDTH
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.bottomListItemShape
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.middleListItemShape
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.topListItemShape
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.topBarWindowInsets
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.airwave
import tomato.shared.generated.resources.alarm
import tomato.shared.generated.resources.alarm_desc
import tomato.shared.generated.resources.alarm_on
import tomato.shared.generated.resources.alarm_sound
import tomato.shared.generated.resources.ambient_sound_title
import tomato.shared.generated.resources.arrow_back
import tomato.shared.generated.resources.arrow_forward_big
import tomato.shared.generated.resources.back
import tomato.shared.generated.resources.bolt
import tomato.shared.generated.resources.cancel
import tomato.shared.generated.resources.check
import tomato.shared.generated.resources.clear
import tomato.shared.generated.resources.clocks
import tomato.shared.generated.resources.daily_reminder_desc
import tomato.shared.generated.resources.daily_reminder_time_label
import tomato.shared.generated.resources.daily_reminder_title
import tomato.shared.generated.resources.duration
import tomato.shared.generated.resources.gap
import tomato.shared.generated.resources.media_volume_for_alarm
import tomato.shared.generated.resources.media_volume_for_alarm_desc
import tomato.shared.generated.resources.menu
import tomato.shared.generated.resources.milliseconds_format
import tomato.shared.generated.resources.mobile_vibrate
import tomato.shared.generated.resources.music_note
import tomato.shared.generated.resources.play
import tomato.shared.generated.resources.restore_default
import tomato.shared.generated.resources.save
import tomato.shared.generated.resources.settings
import tomato.shared.generated.resources.sound
import tomato.shared.generated.resources.stop
import tomato.shared.generated.resources.system_default
import tomato.shared.generated.resources.vibrate
import tomato.shared.generated.resources.vibrate_desc
import tomato.shared.generated.resources.vibration_pattern
import tomato.shared.generated.resources.vibration_strength
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlarmSettings(
    settingsState: SettingsState,
    contentPadding: PaddingValues,
    onAction: (SettingsAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlus = LocalIsPlus.current

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val inspectionMode = LocalInspectionMode.current // used to show all features in preview
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

    var alarmName by remember { mutableStateOf("...") }
    var vibrationPlaying by remember { mutableStateOf(false) }
    var showAmbientSheet by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    val msFormat = stringResource(Res.string.milliseconds_format)
    val requestNotificationPermission = rememberRequestNotificationPermissionCallback()

    val ringtoneNameProviderCallback = rememberRingtoneNameProviderCallback()
    val ringtonePickerLauncherCallback = rememberRingtonePickerLauncherCallback(
        alarmSoundFilePath = settingsState.alarmSoundUri,
        onResult = onAction
    )

    LaunchedEffect(settingsState.alarmSoundUri) {
        alarmName = ringtoneNameProviderCallback(settingsState.alarmSoundUri)
    }

    val vibrator = rememberPlatformVibrator()

    val hasVibrator = if (!inspectionMode) vibrator.hasVibrator else true
    val hasAmplitudeControl = if (!inspectionMode) vibrator.hasAmplitudeControl else true

    DisposableEffect(Unit) {
        onDispose { vibrator.cancel() }
    }

    val switchItems = remember(
        settingsState.alarmEnabled,
        settingsState.vibrateEnabled,
        settingsState.mediaVolumeForAlarm
    ) {
        listOf(
            buildList {
                add(
                    SettingsSwitchItem(
                        checked = settingsState.alarmEnabled,
                        icon = Res.drawable.alarm_on,
                        label = Res.string.sound,
                        description = Res.string.alarm_desc,
                        onClick = { onAction(SettingsAction.SaveAlarmEnabled(it)) }
                    )
                )

                if (hasVibrator) add(
                    SettingsSwitchItem(
                        checked = settingsState.vibrateEnabled,
                        icon = Res.drawable.mobile_vibrate,
                        label = Res.string.vibrate,
                        description = Res.string.vibrate_desc,
                        onClick = { onAction(SettingsAction.SaveVibrateEnabled(it)) }
                    )
                )
            },
            listOf(
                SettingsSwitchItem(
                    checked = settingsState.mediaVolumeForAlarm,
                    collapsible = true,
                    icon = Res.drawable.music_note,
                    label = Res.string.media_volume_for_alarm,
                    description = Res.string.media_volume_for_alarm_desc,
                    onClick = { onAction(SettingsAction.SaveMediaVolumeForAlarm(it)) }
                )
            )
        )
    }

    val barColors = if (widthExpanded) detailPaneTopBarColors
    else topBarColors

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(barColors.containerColor)
    ) {
        Scaffold(
            topBar = {
                LargeFlexibleTopAppBar(
                    windowInsets = topBarWindowInsets(),
                    title = {
                        Text(
                            stringResource(Res.string.alarm),
                            fontFamily = LocalAppFonts.current.topBarTitle
                        )
                    },
                    subtitle = {
                        Text(stringResource(Res.string.settings))
                    },
                    navigationIcon = {
                        if (!widthExpanded)
                            FilledTonalIconButton(
                                onClick = onBack,
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = listItemColors.containerColor
                                )
                            ) {
                                Icon(
                                    painterResource(Res.drawable.arrow_back),
                                    stringResource(Res.string.back)
                                )
                            }
                    },
                    colors = barColors,
                    scrollBehavior = scrollBehavior
                )
            },
            containerColor = barColors.containerColor,
            modifier = modifier
                .widthIn(max = PANE_MAX_WIDTH)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) { innerPadding ->
            val insets = mergePaddingValues(innerPadding, contentPadding)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = insets,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                item {
                    Spacer(Modifier.height(14.dp))
                }

                item {
                    SegmentedListItem(
                        onClick = { scope.launch { ringtonePickerLauncherCallback() } },
                        leadingContent = {
                            Icon(painterResource(Res.drawable.alarm), null)
                        },
                        content = { Text(stringResource(Res.string.alarm_sound)) },
                        supportingContent = { Text(alarmName) },
                        trailingContent = {
                            Icon(
                                painterResource(Res.drawable.arrow_forward_big),
                                null
                            )
                        },
                        colors = listItemColors,
                        shapes = segmentedListItemShapes(0, 3)
                    )
                }

                switchItems.fastForEachIndexed { baseIndex, items ->
                    itemsIndexed(items) { index, item ->
                        SegmentedListItem(
                            onClick = {
                                haptic.performToggle(!item.checked)
                                item.onClick(!item.checked)
                            },
                            leadingContent = {
                                Icon(painterResource(item.icon), contentDescription = null)
                            },
                            content = { Text(stringResource(item.label)) },
                            supportingContent = {
                                if (item.collapsible) {
                                    var expanded by remember { mutableStateOf(false) }
                                    Text(
                                        stringResource(item.description),
                                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clickable { expanded = !expanded }
                                            .animateContentSize(motionScheme.defaultSpatialSpec())
                                    )
                                } else {
                                    Text(stringResource(item.description))
                                }
                            },
                            trailingContent = {
                                Switch(
                                    checked = item.checked,
                                    onCheckedChange = {
                                        haptic.performToggle(it)
                                        item.onClick(it)
                                    },
                                    thumbContent = {
                                        if (item.checked) {
                                            Icon(
                                                painter = painterResource(Res.drawable.check),
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(Res.drawable.clear),
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        }
                                    },
                                    colors = switchColors
                                )
                            },
                            colors = listItemColors,
                            shapes = if (baseIndex == 0)
                                segmentedListItemShapes(index + 1, items.size + 1)
                            else segmentedListItemShapes(index, items.size)
                        )
                    }

                    if (baseIndex != switchItems.lastIndex)
                        item {
                            Spacer(Modifier.height(12.dp))
                        }
                }

                item { Spacer(Modifier.height(12.dp)) }

                // Offline ambient soundscape control
                item {
                    val currentAmbient = AmbientSoundType.fromKey(settingsState.ambientSound)
                    val ambientSubtitle = if (currentAmbient == AmbientSoundType.NONE) {
                        stringResource(currentAmbient.labelRes())
                    } else {
                        "${stringResource(currentAmbient.labelRes())} · ${(settingsState.ambientVolume * 100f).roundToInt()}%"
                    }
                    SegmentedListItem(
                        onClick = { showAmbientSheet = true },
                        leadingContent = { Icon(painterResource(Res.drawable.airwave), null) },
                        content = { Text(stringResource(Res.string.ambient_sound_title)) },
                        supportingContent = { Text(ambientSubtitle) },
                        trailingContent = { Icon(painterResource(Res.drawable.arrow_forward_big), null) },
                        colors = listItemColors,
                        shapes = segmentedListItemShapes(0, 1)
                    )
                }

                item { Spacer(Modifier.height(12.dp)) }

                // Daily focus reminder toggle + time picker
                item {
                    SegmentedListItem(
                        onClick = {
                            val next = !settingsState.dailyReminderEnabled
                            haptic.performToggle(next)
                            if (next && androidSdkVersionAtLeast(33)) {
                                requestNotificationPermission()
                            }
                            onAction(SettingsAction.SaveDailyReminderEnabled(next))
                        },
                        leadingContent = { Icon(painterResource(Res.drawable.clocks), null) },
                        content = { Text(stringResource(Res.string.daily_reminder_title)) },
                        supportingContent = { Text(stringResource(Res.string.daily_reminder_desc)) },
                        trailingContent = {
                            Switch(
                                checked = settingsState.dailyReminderEnabled,
                                onCheckedChange = { next ->
                                    haptic.performToggle(next)
                                    if (next && androidSdkVersionAtLeast(33)) {
                                        requestNotificationPermission()
                                    }
                                    onAction(SettingsAction.SaveDailyReminderEnabled(next))
                                },
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            if (settingsState.dailyReminderEnabled) Res.drawable.check
                                            else Res.drawable.clear
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize),
                                    )
                                },
                                colors = switchColors
                            )
                        },
                        colors = listItemColors,
                        shapes = segmentedListItemShapes(0, if (settingsState.dailyReminderEnabled) 2 else 1)
                    )
                }

                if (settingsState.dailyReminderEnabled) {
                    item {
                        val reminderTimeText = String.format(
                            "%02d:%02d",
                            settingsState.dailyReminderHour,
                            settingsState.dailyReminderMinute
                        )
                        SegmentedListItem(
                            onClick = { showReminderTimeDialog = true },
                            leadingContent = { Icon(painterResource(Res.drawable.alarm), null) },
                            content = { Text(stringResource(Res.string.daily_reminder_time_label)) },
                            supportingContent = { Text(reminderTimeText) },
                            trailingContent = { Icon(painterResource(Res.drawable.arrow_forward_big), null) },
                            colors = listItemColors,
                            shapes = segmentedListItemShapes(1, 2)
                        )
                    }
                }

                if (hasVibrator) {
                    if (!isPlus) item { PlusDivider() }
                    else item { Spacer(Modifier.height(12.dp)) }

                    item {
                        val interactionSources = remember { List(2) { MutableInteractionSource() } }

                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.vibration_pattern)) },
                            trailingContent = {
                                ButtonGroup(
                                    overflowIndicator = {},
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    customItem(
                                        buttonGroupContent = {
                                            FilledIconToggleButton(
                                                checked = vibrationPlaying,
                                                onCheckedChange = {
                                                    vibrationPlaying = it
                                                    if (it) {
                                                        vibrator.playWaveform(
                                                            settingsState.vibrationOnDuration,
                                                            settingsState.vibrationOffDuration,
                                                            settingsState.vibrationAmplitude
                                                        )
                                                    } else {
                                                        vibrator.cancel()
                                                    }
                                                },
                                                interactionSource = interactionSources[0],
                                                modifier = Modifier
                                                    .size(52.dp, 40.dp)
                                                    .animateWidth(interactionSources[0])
                                            ) {
                                                if (vibrationPlaying)
                                                    Icon(painterResource(Res.drawable.stop), null)
                                                else
                                                    Icon(painterResource(Res.drawable.play), null)
                                            }
                                        },
                                        menuContent = {}
                                    )
                                    customItem(
                                        buttonGroupContent = {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    haptic.performConfirm()
                                                    onAction(
                                                        SettingsAction.SaveVibrationOnDuration(
                                                            1000L
                                                        )
                                                    )
                                                    onAction(
                                                        SettingsAction.SaveVibrationOffDuration(
                                                            1000L
                                                        )
                                                    )
                                                    onAction(
                                                        SettingsAction.SaveVibrationAmplitude(
                                                            SYSTEM_DEFAULT_AMPLITUDE
                                                        )
                                                    )
                                                },
                                                enabled = isPlus,
                                                shapes = IconButtonDefaults.shapes(),
                                                interactionSource = interactionSources[1],
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .animateWidth(interactionSources[1])
                                            ) {
                                                Icon(
                                                    painterResource(Res.drawable.restore_default),
                                                    null
                                                )
                                            }
                                        },
                                        menuContent = {}
                                    )
                                }
                            },
                            colors = listItemColors,
                            modifier = Modifier.clip(topListItemShape)
                        )
                    }
                    item {
                        SliderListItem(
                            value = settingsState.vibrationOnDuration.toFloat(),
                            valueRange = 10f..5000f,
                            enabled = isPlus,
                            label = stringResource(Res.string.duration),
                            trailingLabel = { String.format(msFormat, it.roundToInt()) },
                            trailingIcon = { Icon(painterResource(Res.drawable.airwave), null) },
                            shape = middleListItemShape
                        ) { onAction(SettingsAction.SaveVibrationOnDuration(it.roundToLong())) }
                    }
                    item {
                        SliderListItem(
                            value = settingsState.vibrationOffDuration.toFloat(),
                            valueRange = 10f..5000f,
                            enabled = isPlus,
                            label = stringResource(Res.string.gap),
                            trailingLabel = { String.format(msFormat, it.roundToInt()) },
                            trailingIcon = { Icon(painterResource(Res.drawable.menu), null) },
                            shape = if (hasAmplitudeControl) middleListItemShape else bottomListItemShape
                        ) { onAction(SettingsAction.SaveVibrationOffDuration(it.roundToLong())) }
                    }

                    if (hasAmplitudeControl) item {
                        val systemDefaultText = stringResource(Res.string.system_default)
                        SliderListItem(
                            value = if (settingsState.vibrationAmplitude == SYSTEM_DEFAULT_AMPLITUDE) 127f
                            else settingsState.vibrationAmplitude.toFloat(),
                            valueRange = 2f..255f,
                            enabled = isPlus,
                            label = stringResource(Res.string.vibration_strength),
                            trailingLabel = {
                                if (settingsState.vibrationAmplitude == SYSTEM_DEFAULT_AMPLITUDE)
                                    systemDefaultText
                                else "${((it * 100) / 255f).roundToInt()}%"
                            },
                            trailingIcon = { Icon(painterResource(Res.drawable.bolt), null) },
                            shape = bottomListItemShape
                        ) { onAction(SettingsAction.SaveVibrationAmplitude(it.roundToInt())) }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }

        if (showAmbientSheet) {
            AmbientSoundBottomSheet(
                settingsState = settingsState,
                onAction = onAction,
                onDismiss = { showAmbientSheet = false }
            )
        }

        if (showReminderTimeDialog) {
            val timeState = rememberTimePickerState(
                initialHour = settingsState.dailyReminderHour,
                initialMinute = settingsState.dailyReminderMinute,
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { showReminderTimeDialog = false },
                title = { Text(stringResource(Res.string.daily_reminder_time_label)) },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    Button(
                        onClick = {
                            onAction(
                                SettingsAction.SaveDailyReminderTime(
                                    timeState.hour,
                                    timeState.minute
                                )
                            )
                            showReminderTimeDialog = false
                        }
                    ) {
                        Text(stringResource(Res.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReminderTimeDialog = false }) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Preview
@Composable
fun AlarmSettingsPreview() {
    val settingsState = SettingsState()
    TomatoTheme(dynamicColor = false) {
        AlarmSettings(
            settingsState = settingsState,
            contentPadding = PaddingValues(),
            onAction = {},
            onBack = {}
        )
    }
}
