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

package org.nsh07.pomodoro.data

import android.content.Context
import android.content.Intent
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.room.RoomRawQuery
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.nsh07.pomodoro.BuildKonfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class AndroidBackupRestoreManager(
    private val database: AppDatabase,
    private val systemDao: SystemDao,
    private val context: Context
) : BackupRestoreManager {
    override suspend fun performBackup(directory: PlatformFile) {
        withContext(Dispatchers.IO) {
            systemDao.checkpoint(RoomRawQuery("PRAGMA wal_checkpoint(full)"))

            val dbName = BuildKonfig.DATABASE_NAME
            val dbFile = context.getDatabasePath(dbName)
            if (!dbFile.exists()) {
                throw IOException("Database file not found: ${dbFile.name}")
            }

            val treeUri = directory.path.toUri()
            val documentId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocumentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

            val fileUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocumentUri,
                "application/octet-stream",
                BackupFileUtils.buildSafeBackupFilename()
            ) ?: throw IOException("Unable to create backup file in selected folder")

            val outputStream = context.contentResolver.openOutputStream(fileUri)
                ?: throw IOException("Unable to open output stream for backup file")

            outputStream.use { output ->
                FileInputStream(dbFile).use { input ->
                    input.copyTo(output)
                }
                output.flush()
            }
        }
    }

    override suspend fun performRestore(file: PlatformFile?) {
        if (file == null) throw InvalidBackupFileException("No backup file selected")
        withContext(Dispatchers.IO) {
            val dbName = BuildKonfig.DATABASE_NAME
            val dbFile = context.getDatabasePath(dbName)
            val dbDir = dbFile.parentFile ?: throw IOException("Database directory unavailable")
            if (!dbDir.exists() && !dbDir.mkdirs()) {
                throw IOException("Unable to create database directory")
            }

            // Stage and validate the incoming file BEFORE touching the live database
            val stagedFile = File(context.cacheDir, "tomato-restore-staged.db")
            try {
                val inputStream = context.contentResolver.openInputStream(file.path.toUri())
                    ?: throw IOException("Unable to read selected backup file")
                inputStream.use { input ->
                    FileOutputStream(stagedFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }

                if (!BackupFileUtils.isValidSqliteDatabaseFile(stagedFile)) {
                    throw InvalidBackupFileException("Selected file is not a valid SQLite backup database")
                }

                val rollbackCopy = File(dbDir, "${dbName}.restore-bak")
                if (rollbackCopy.exists()) rollbackCopy.delete()

                database.close()
                if (dbFile.exists()) {
                    dbFile.copyTo(rollbackCopy, overwrite = true)
                }

                try {
                    File("${dbFile.path}-wal").delete()
                    File("${dbFile.path}-shm").delete()
                    stagedFile.copyTo(dbFile, overwrite = true)
                    rollbackCopy.delete()
                } catch (e: Exception) {
                    if (rollbackCopy.exists()) {
                        runCatching { rollbackCopy.copyTo(dbFile, overwrite = true) }
                        rollbackCopy.delete()
                    }
                    throw e
                }
            } finally {
                stagedFile.delete()
            }
        }
    }

    override fun restartApp() {
        val packageManager = context.packageManager
        val intent = packageManager.getLaunchIntentForPackage(context.packageName)
        val componentName = intent?.component ?: return

        val mainIntent = Intent.makeRestartActivityTask(componentName)
        mainIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)

        context.startActivity(mainIntent)
        Runtime.getRuntime().exit(0)
    }
}
