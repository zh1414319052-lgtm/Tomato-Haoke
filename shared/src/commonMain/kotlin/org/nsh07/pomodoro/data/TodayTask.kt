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
    tableName = "today_task",
    indices = [Index("createdDate")]
)
data class TodayTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val createdDate: LocalDate,
    val createdAtEpochMs: Long
)

@Dao
interface TodayTaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TodayTask): Long

    @Query(
        """
        SELECT * FROM today_task
        WHERE createdDate = :today OR completed = 0
        ORDER BY completed ASC, createdAtEpochMs DESC
        """
    )
    fun getActiveTasks(today: LocalDate): Flow<List<TodayTask>>

    @Query("UPDATE today_task SET completed = :completed WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM today_task WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM today_task WHERE completed = 1")
    suspend fun clearCompleted()
}

interface TodayTaskRepository {
    suspend fun addTask(title: String): Long
    fun observeActiveTasks(): Flow<List<TodayTask>>
    suspend fun setTaskCompleted(id: Long, completed: Boolean)
    suspend fun deleteTask(id: Long)
    suspend fun clearCompleted()
}

class AppTodayTaskRepository(
    private val dao: TodayTaskDao,
    private val ioDispatcher: CoroutineDispatcher
) : TodayTaskRepository {
    override suspend fun addTask(title: String): Long = withContext(ioDispatcher) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return@withContext -1L
        dao.insertTask(
            TodayTask(
                title = trimmed,
                completed = false,
                createdDate = LocalDate.now(),
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    override fun observeActiveTasks(): Flow<List<TodayTask>> =
        dao.getActiveTasks(LocalDate.now())

    override suspend fun setTaskCompleted(id: Long, completed: Boolean) =
        withContext(ioDispatcher) {
            dao.setTaskCompleted(id, completed)
        }

    override suspend fun deleteTask(id: Long) = withContext(ioDispatcher) {
        dao.deleteTask(id)
    }

    override suspend fun clearCompleted() = withContext(ioDispatcher) {
        dao.clearCompleted()
    }
}
