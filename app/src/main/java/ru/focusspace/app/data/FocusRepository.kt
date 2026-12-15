package ru.focusspace.app.data

import kotlinx.coroutines.flow.Flow

class FocusRepository(private val dao: FocusDao) {
    val tasks = dao.observeTasks()
    val goals = dao.observeGoals()
    val notes = dao.observeNotes()
    val completedTasks = dao.completedTasksCount()
    val todaySessions = dao.countSessionsSince(startOfToday())
    val todayMinutes = dao.minutesSince(startOfToday())

    suspend fun addTask(title: String, description: String, category: String, priority: String, dueDate: String = "") {
        dao.insertTask(TaskEntity(title = title, description = description, category = category, priority = priority, dueDate = dueDate))
    }
    suspend fun toggleTask(task: TaskEntity) = dao.updateTask(task.copy(isDone = !task.isDone))
    suspend fun updateTask(task: TaskEntity) = dao.updateTask(task)
    suspend fun getTask(taskId: Long) = dao.getTask(taskId)
    suspend fun removeTask(task: TaskEntity) = dao.deleteTask(task)
    suspend fun addGoal(title: String, target: Int) = dao.insertGoal(GoalEntity(title = title, target = target))
    suspend fun advanceGoal(goal: GoalEntity) = dao.updateGoal(goal.copy(progress = (goal.progress + 1).coerceAtMost(goal.target)))
    suspend fun removeGoal(goal: GoalEntity) = dao.deleteGoal(goal)
    suspend fun addNote(title: String, body: String) = dao.insertNote(NoteEntity(title = title, body = body))
    suspend fun removeNote(note: NoteEntity) = dao.deleteNote(note)
    suspend fun saveSession(minutes: Int) = dao.insertSession(FocusSessionEntity(durationMinutes = minutes))

    private fun startOfToday(): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
