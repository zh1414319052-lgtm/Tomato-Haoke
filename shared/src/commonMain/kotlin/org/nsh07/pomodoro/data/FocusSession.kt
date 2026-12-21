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

import androidx.compose.runtime.Immutable
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Immutable
@Entity(
    tableName = "focus_session",
    foreignKeys = [
        ForeignKey(
            entity = Topic::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("date"), Index("topicId")]
)
data class FocusSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val topicId: Long,
    val durationMs: Long,
    val quarter: Int,
    val taskTitle: String = "",
    val note: String = "",
    val completedAtEpochMs: Long,
    val isManual: Boolean = false
)

@Dao
interface FocusSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSession): Long

    @Query("UPDATE focus_session SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String)

    @Query("SELECT * FROM focus_session WHERE id = :id")
    suspend fun getSessionById(id: Long): FocusSession?

    @Query("SELECT * FROM focus_session ORDER BY completedAtEpochMs DESC LIMIT :limit")
    fun getRecentSessions(limit: Int = 50): Flow<List<FocusSession>>

    @Query(
        """
        SELECT * FROM focus_session
        WHERE topicId = :topicId
        ORDER BY completedAtEpochMs DESC
        LIMIT :limit
        """
    )
    fun getRecentSessionsForTopic(topicId: Long, limit: Int = 50): Flow<List<FocusSession>>

    @Query("SELECT COUNT(*) FROM focus_session WHERE date = :date")
    fun getSessionCountForDate(date: LocalDate): Flow<Int>

    @Query("SELECT COUNT(*) FROM focus_session WHERE date >= :startDate")
    fun getSessionCountSince(startDate: LocalDate): Flow<Int>

    @Query("SELECT * FROM focus_session ORDER BY completedAtEpochMs DESC")
    suspend fun getAllSessionsSnapshot(): List<FocusSession>

    @Query("DELETE FROM focus_session WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM focus_session")
    suspend fun clearAll()
}

interface FocusSessionRepository {
    suspend fun insertSession(session: FocusSession): Long
    suspend fun updateNote(id: Long, note: String)
    suspend fun getSessionById(id: Long): FocusSession?
    fun getRecentSessions(limit: Int = 50): Flow<List<FocusSession>>
    fun getRecentSessionsForTopic(topicId: Long, limit: Int = 50): Flow<List<FocusSession>>
    fun getSessionCountForDate(date: LocalDate): Flow<Int>
    fun getSessionCountSince(startDate: LocalDate): Flow<Int>
    suspend fun getAllSessionsSnapshot(): List<FocusSession>
    suspend fun deleteSessionById(id: Long)
    suspend fun clearAll()
}

class AppFocusSessionRepository(
    private val dao: FocusSessionDao,
    private val ioDispatcher: CoroutineDispatcher
) : FocusSessionRepository {
    override suspend fun insertSession(session: FocusSession): Long = withContext(ioDispatcher) {
        dao.insertSession(session)
    }

    override suspend fun updateNote(id: Long, note: String) = withContext(ioDispatcher) {
        dao.updateNote(id, note)
    }

    override suspend fun getSessionById(id: Long): FocusSession? = withContext(ioDispatcher) {
        dao.getSessionById(id)
    }

    override fun getRecentSessions(limit: Int): Flow<List<FocusSession>> =
        dao.getRecentSessions(limit)

    override fun getRecentSessionsForTopic(topicId: Long, limit: Int): Flow<List<FocusSession>> =
        dao.getRecentSessionsForTopic(topicId, limit)

    override fun getSessionCountForDate(date: LocalDate): Flow<Int> =
        dao.getSessionCountForDate(date)

    override fun getSessionCountSince(startDate: LocalDate): Flow<Int> =
        dao.getSessionCountSince(startDate)

    override suspend fun getAllSessionsSnapshot(): List<FocusSession> = withContext(ioDispatcher) {
        dao.getAllSessionsSnapshot()
    }

    override suspend fun deleteSessionById(id: Long) = withContext(ioDispatcher) {
        dao.deleteSessionById(id)
    }

    override suspend fun clearAll() = withContext(ioDispatcher) {
        dao.clearAll()
    }
}
