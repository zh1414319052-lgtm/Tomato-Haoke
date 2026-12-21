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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.AmbientSoundType
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsAction
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsState
import org.nsh07.pomodoro.ui.theme.CustomColors
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.ambient_mix_music
import tomato.shared.generated.resources.ambient_pause_on_break
import tomato.shared.generated.resources.ambient_sound_brown
import tomato.shared.generated.resources.ambient_sound_desc
import tomato.shared.generated.resources.ambient_sound_fireplace
import tomato.shared.generated.resources.ambient_sound_none
import tomato.shared.generated.resources.ambient_sound_ocean
import tomato.shared.generated.resources.ambient_sound_pink
import tomato.shared.generated.resources.ambient_sound_rain
import tomato.shared.generated.resources.ambient_sound_tick
import tomato.shared.generated.resources.ambient_sound_title
import tomato.shared.generated.resources.ambient_volume
import kotlin.math.roundToInt

fun AmbientSoundType.labelRes(): StringResource = when (this) {
    AmbientSoundType.NONE -> Res.string.ambient_sound_none
    AmbientSoundType.RAIN -> Res.string.ambient_sound_rain
    AmbientSoundType.OCEAN -> Res.string.ambient_sound_ocean
    AmbientSoundType.FIREPLACE -> Res.string.ambient_sound_fireplace
    AmbientSoundType.BROWN -> Res.string.ambient_sound_brown
    AmbientSoundType.PINK -> Res.string.ambient_sound_pink
    AmbientSoundType.TICK -> Res.string.ambient_sound_tick
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AmbientSoundBottomSheet(
    settingsState: SettingsState,
    onAction: (SettingsAction) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = AmbientSoundType.fromKey(settingsState.ambientSound)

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(Res.string.ambient_sound_title),
                style = typography.headlineSmall
            )
            Text(
                text = stringResource(Res.string.ambient_sound_desc),
                style = typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AmbientSoundType.entries.forEach { sound ->
                    FilterChip(
                        selected = selected == sound,
                        onClick = { onAction(SettingsAction.SaveAmbientSound(sound.key)) },
                        label = { Text(stringResource(sound.labelRes())) }
                    )
                }
            }

            if (selected != AmbientSoundType.NONE) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(Res.string.ambient_volume),
                            style = typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(settingsState.ambientVolume * 100f).roundToInt()}%",
                            style = typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = settingsState.ambientVolume,
                        onValueChange = { onAction(SettingsAction.SaveAmbientVolume(it)) },
                        valueRange = 0.05f..1f
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.ambient_pause_on_break),
                        style = typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settingsState.ambientPauseOnBreak,
                        onCheckedChange = { onAction(SettingsAction.SaveAmbientPauseOnBreak(it)) }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.ambient_mix_music),
                        style = typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settingsState.ambientMixWithMusic,
                        onCheckedChange = { onAction(SettingsAction.SaveAmbientMixWithMusic(it)) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
