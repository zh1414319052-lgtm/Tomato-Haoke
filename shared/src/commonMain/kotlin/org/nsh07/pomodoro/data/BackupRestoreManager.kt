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

import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class InvalidBackupFileException(message: String) : IOException(message)

object BackupFileUtils {
    private val SQLITE_MAGIC = "SQLite format 3\u0000".encodeToByteArray()
    private const val MIN_SQLITE_DB_BYTES = 100L
    private val TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /**
     * Generates a filename safe across Android SAF, Nextcloud/WebDAV, SMB, FAT32, Windows, and macOS
     * (avoids ':' which causes crashes on Nextcloud and non-POSIX filesystems).
     */
    fun buildSafeBackupFilename(now: LocalDateTime = LocalDateTime.now()): String =
        "tomato-backup-${now.format(TIMESTAMP_FORMATTER)}.db"

    fun isValidSqliteDatabaseFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < MIN_SQLITE_DB_BYTES) {
            return false
        }
        val header = ByteArray(SQLITE_MAGIC.size)
        val bytesRead = file.inputStream().use { input ->
            var total = 0
            while (total < header.size) {
                val read = input.read(header, total, header.size - total)
                if (read <= 0) break
                total += read
            }
            total
        }
        return bytesRead == SQLITE_MAGIC.size && header.contentEquals(SQLITE_MAGIC)
    }
}

interface BackupRestoreManager {
    suspend fun performBackup(directory: PlatformFile)
    suspend fun performRestore(file: PlatformFile?)

    fun restartApp()
}
