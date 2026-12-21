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

package org.nsh07.pomodoro.ui.statsScreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberCsvExportLauncher(buildCsv: suspend () -> String): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope, buildCsv) {
        {
            scope.launch {
                val file = FileKit.openFileSaver(
                    suggestedName = StatsCsvBuilder.defaultCsvFilename().removeSuffix(".csv"),
                    extension = "csv"
                ) ?: return@launch
                withContext(Dispatchers.IO) {
                    runCatching {
                        file.writeString(buildCsv())
                    }
                }
            }
        }
    }
}

@Composable
actual fun rememberFocusCardActions(): FocusCardActions = remember {
    FocusCardActions(
        saveToGallery = {},
        shareImage = {}
    )
}
