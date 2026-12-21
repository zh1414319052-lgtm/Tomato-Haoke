/*
 * Copyright (c) 2026 Nishant Mishra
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

package org.nsh07.pomodoro.ui.settingsScreen.screens.backupRestore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.nsh07.pomodoro.data.InvalidBackupFileException
import org.nsh07.pomodoro.ui.mergePaddingValues
import org.nsh07.pomodoro.ui.settingsScreen.screens.backupRestore.viewModel.BackupRestoreState
import org.nsh07.pomodoro.ui.settingsScreen.screens.backupRestore.viewModel.BackupRestoreViewModel
import org.nsh07.pomodoro.ui.statsScreen.rememberCsvExportLauncher
import org.nsh07.pomodoro.ui.statsScreen.viewModel.StatsViewModel
import org.nsh07.pomodoro.ui.theme.CustomColors.detailPaneTopBarColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.PANE_MAX_WIDTH
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.topBarWindowInsets
import org.nsh07.pomodoro.utils.logError
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.arrow_back
import tomato.shared.generated.resources.back
import tomato.shared.generated.resources.backup
import tomato.shared.generated.resources.backup_and_restore
import tomato.shared.generated.resources.backup_desc
import tomato.shared.generated.resources.backup_failed
import tomato.shared.generated.resources.csv_export_action
import tomato.shared.generated.resources.csv_export_desc
import tomato.shared.generated.resources.monitoring
import tomato.shared.generated.resources.restore
import tomato.shared.generated.resources.restore_desc
import tomato.shared.generated.resources.restore_failed
import tomato.shared.generated.resources.restore_failed_invalid_file
import tomato.shared.generated.resources.settings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BackupRestoreScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupRestoreViewModel = koinViewModel(),
    statsViewModel: StatsViewModel = koinViewModel()
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val exportCsvLauncher = rememberCsvExportLauncher(statsViewModel::buildExportCsv)

    var showDialog by remember { mutableIntStateOf(0) }

    var backupState by remember { mutableStateOf(BackupRestoreState.CHOOSE_FILE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val backupFailedText = stringResource(Res.string.backup_failed)
    val restoreFailedText = stringResource(Res.string.restore_failed)
    val restoreInvalidFileText = stringResource(Res.string.restore_failed_invalid_file)

    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

    if (showDialog == 1) BackupBottomSheet(
        backupState = backupState,
        errorMessage = errorMessage,
        onDismissRequest = {
            errorMessage = null
            backupState = BackupRestoreState.CHOOSE_FILE
            showDialog = 0
        },
        onStartBackup = {
            scope.launch {
                errorMessage = null
                backupState = BackupRestoreState.LOADING
                try {
                    viewModel.performBackup(it)
                    backupState = BackupRestoreState.DONE
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logError("BackupRestore", "Backup failed: ${e.message}")
                    errorMessage = backupFailedText
                    backupState = BackupRestoreState.ERROR
                }
            }
        },
        resetBackupState = {
            errorMessage = null
            backupState = BackupRestoreState.CHOOSE_FILE
        }
    )
    else if (showDialog == 2) RestoreBottomSheet(
        restoreState = backupState,
        errorMessage = errorMessage,
        onDismissRequest = if (backupState == BackupRestoreState.DONE)
            viewModel::restartApp
        else {
            {
                errorMessage = null
                backupState = BackupRestoreState.CHOOSE_FILE
                showDialog = 0
            }
        },
        onStartRestore = {
            scope.launch {
                errorMessage = null
                backupState = BackupRestoreState.LOADING
                try {
                    viewModel.performRestore(it)
                    backupState = BackupRestoreState.DONE
                } catch (e: CancellationException) {
                    throw e
                } catch (e: InvalidBackupFileException) {
                    logError("BackupRestore", "Invalid backup file: ${e.message}")
                    errorMessage = restoreInvalidFileText
                    backupState = BackupRestoreState.ERROR
                } catch (e: Exception) {
                    logError("BackupRestore", "Restore failed: ${e.message}")
                    errorMessage = restoreFailedText
                    backupState = BackupRestoreState.ERROR
                }
            }
        },
        resetRestoreState = {
            errorMessage = null
            backupState = BackupRestoreState.CHOOSE_FILE
        }
    )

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
                            stringResource(Res.string.backup_and_restore),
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
                        onClick = {
                            errorMessage = null
                            backupState = BackupRestoreState.CHOOSE_FILE
                            showDialog = 1
                        },
                        content = { Text(stringResource(Res.string.backup)) },
                        supportingContent = { Text(stringResource(Res.string.backup_desc)) },
                        leadingContent = { Icon(painterResource(Res.drawable.backup), null) },
                        selected = showDialog == 1,
                        shapes = segmentedListItemShapes(0, 3),
                        colors = listItemColors
                    )
                }
                item {
                    SegmentedListItem(
                        onClick = {
                            errorMessage = null
                            backupState = BackupRestoreState.CHOOSE_FILE
                            showDialog = 2
                        },
                        content = { Text(stringResource(Res.string.restore)) },
                        supportingContent = { Text(stringResource(Res.string.restore_desc)) },
                        leadingContent = { Icon(painterResource(Res.drawable.restore), null) },
                        selected = showDialog == 2,
                        shapes = segmentedListItemShapes(1, 3),
                        colors = listItemColors
                    )
                }
                item {
                    SegmentedListItem(
                        onClick = exportCsvLauncher,
                        content = { Text(stringResource(Res.string.csv_export_action)) },
                        supportingContent = { Text(stringResource(Res.string.csv_export_desc)) },
                        leadingContent = { Icon(painterResource(Res.drawable.monitoring), null) },
                        shapes = segmentedListItemShapes(2, 3),
                        colors = listItemColors
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun BackupRestoreScreenPreview() {
    TomatoTheme(dynamicColor = false) {
        BackupRestoreScreen(
            contentPadding = PaddingValues(),
            onBack = {}
        )
    }
}
