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

package org.nsh07.pomodoro.updates

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.nsh07.pomodoro.R
import org.nsh07.pomodoro.ui.theme.CustomColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaokeUpdateHost(
    controller: HaokeUpdateCoreController,
    isHomeSettled: Boolean
) {
    val context = LocalContext.current
    val uiState by controller.uiState.collectAsStateWithLifecycle()

    val checkingText = stringResource(R.string.haoke_update_checking)
    val failedText = stringResource(R.string.haoke_update_failed)
    val invalidLinkText = stringResource(R.string.haoke_update_invalid_link)
    val latestTemplate = stringResource(R.string.haoke_update_latest, "%1\$s")

    // Quiet auto-check once user settles on Timer home (bounded debounce + retries inside controller)
    LaunchedEffect(isHomeSettled) {
        if (isHomeSettled) {
            delay(1_200L)
            controller.triggerAutoCheck(this)
        }
    }

    // Manual check user feedback
    LaunchedEffect(controller, checkingText, failedText, latestTemplate) {
        controller.events.collect { event ->
            val msg = when (event) {
                HaokeUpdateUiEvent.CheckingManual -> checkingText
                is HaokeUpdateUiEvent.UpToDateManual -> latestTemplate.replace("%1\$s", event.currentVersionName)
                HaokeUpdateUiEvent.FailedManual -> failedText
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val release = uiState.pendingPrompt ?: return

    BasicAlertDialog(
        onDismissRequest = { controller.onDismissedByBack() }
    ) {
        Surface(
            color = CustomColors.ceramicSurface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, CustomColors.ceramicBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = release.title.ifBlank { stringResource(R.string.haoke_update_dialog_title) },
                    style = typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )

                Surface(
                    color = colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.haoke_update_dialog_version, release.versionName),
                        style = typography.labelLarge,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = release.releaseNotes.ifBlank {
                        stringResource(R.string.haoke_update_dialog_notes_fallback)
                    },
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = { controller.onLater() }) {
                        Text(stringResource(R.string.haoke_update_action_later))
                    }
                    Button(
                        onClick = {
                            if (!HaokeUpdateManifestVerifier.isSafeOfficialActionUrl(release.actionUrl)) {
                                Toast.makeText(context, invalidLinkText, Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(release.actionUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                                controller.onOpenedExternalLink()
                            }.onFailure {
                                Toast.makeText(context, invalidLinkText, Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text(stringResource(R.string.haoke_update_action_open))
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = { controller.onIgnoreVersion() }) {
                        Text(
                            text = stringResource(R.string.haoke_update_action_ignore),
                            style = typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
