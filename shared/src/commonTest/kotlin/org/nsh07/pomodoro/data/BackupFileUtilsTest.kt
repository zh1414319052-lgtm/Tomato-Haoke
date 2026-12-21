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

package org.nsh07.pomodoro.data

import java.io.File
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupFileUtilsTest {
    @Test
    fun `backup filename avoids colons and illegal characters`() {
        val filename = BackupFileUtils.buildSafeBackupFilename(LocalDateTime.of(2026, 12, 21, 13, 5, 9))
        assertEquals("tomato-backup-20261221-130509.db", filename)
        assertFalse(filename.contains(':'))
    }

    @Test
    fun `validates sqlite database header and rejects non-sqlite or truncated files`() {
        val tempDir = java.nio.file.Files.createTempDirectory("tomato-backup-test").toFile()
        try {
            val validFile = File(tempDir, "valid.db")
            val validBytes = ByteArray(128)
            "SQLite format 3\u0000".encodeToByteArray().copyInto(validBytes)
            validFile.writeBytes(validBytes)
            assertTrue(BackupFileUtils.isValidSqliteDatabaseFile(validFile))

            val textFile = File(tempDir, "notes.txt")
            textFile.writeText("not a sqlite database file at all ".repeat(10))
            assertFalse(BackupFileUtils.isValidSqliteDatabaseFile(textFile))

            val truncatedFile = File(tempDir, "short.db")
            truncatedFile.writeBytes("SQLite format 3\u0000".encodeToByteArray())
            assertFalse(BackupFileUtils.isValidSqliteDatabaseFile(truncatedFile))

            val emptyFile = File(tempDir, "empty.db")
            emptyFile.writeBytes(ByteArray(0))
            assertFalse(BackupFileUtils.isValidSqliteDatabaseFile(emptyFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
