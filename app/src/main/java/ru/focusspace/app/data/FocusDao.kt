package ru.focusspace.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusDao {
    @Query("SELECT * FROM tasks ORDER BY isDone ASC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>
    @Insert suspend fun insertTask(task: TaskEntity): Long
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTask(taskId: Long): TaskEntity?
    @Update suspend fun updateTask(task: TaskEntity)
    @Delete suspend fun deleteTask(task: TaskEntity)

    @Query("SELECT * FROM goals ORDER BY id DESC")
    fun observeGoals(): Flow<List<GoalEntity>>
    @Insert suspend fun insertGoal(goal: GoalEntity)
    @Update suspend fun updateGoal(goal: GoalEntity)
    @Delete suspend fun deleteGoal(goal: GoalEntity)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>
    @Insert suspend fun insertNote(note: NoteEntity)
    @Update suspend fun updateNote(note: NoteEntity)
    @Delete suspend fun deleteNote(note: NoteEntity)

    @Insert suspend fun insertSession(session: FocusSessionEntity)
    @Query("SELECT COUNT(*) FROM focus_sessions WHERE completedAt >= :from")
    fun countSessionsSince(from: Long): Flow<Int>
    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE completedAt >= :from")
    fun minutesSince(from: Long): Flow<Int>
    @Query("SELECT * FROM tasks ORDER BY CASE priority WHEN 'Высокий' THEN 0 WHEN 'Средний' THEN 1 ELSE 2 END ASC, dueDate ASC, createdAt DESC")
    fun observeTasksSorted(): Flow<List<TaskEntity>>
    @Query("SELECT COUNT(*) FROM tasks WHERE isDone = 1")
    fun completedTasksCount(): Flow<Int>
}
