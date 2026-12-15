package ru.focusspace.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ru.focusspace.app.data.*
import ru.focusspace.app.domain.AddTaskUseCase
import ru.focusspace.app.domain.UpdateTaskUseCase
import ru.focusspace.app.domain.SortTasksUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class FocusViewModel(private val repository: FocusRepository) : ViewModel() {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()
    private val addTaskUseCase = AddTaskUseCase(repository)
    private val updateTaskUseCase = UpdateTaskUseCase(repository)
    private val sortTasksUseCase = SortTasksUseCase()
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goals = repository.goals.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notes = repository.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val completedTasks = repository.completedTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val todaySessions = repository.todaySessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val todayMinutes = repository.todayMinutes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun addTask(title: String, description: String, category: String, priority: String, dueDate: String = "") = viewModelScope.launch {
        runCatching { addTaskUseCase(title, description, category, priority, dueDate) }
            .onFailure { _messages.emit(it.message ?: "Не удалось сохранить задачу") }
    }
    fun sortedTasks(list: List<TaskEntity>) = sortTasksUseCase(list)
    fun updateTask(task: TaskEntity) = viewModelScope.launch {
        runCatching { updateTaskUseCase(task) }
            .onFailure { _messages.emit(it.message ?: "Не удалось обновить задачу") }
    }
    fun toggleTask(task: TaskEntity) = viewModelScope.launch { repository.toggleTask(task) }
    fun removeTask(task: TaskEntity) = viewModelScope.launch { repository.removeTask(task) }
    fun addGoal(title: String, target: Int) = viewModelScope.launch {
        if (title.isNotBlank()) repository.addGoal(title.trim(), target.coerceAtLeast(1))
    }
    fun advanceGoal(goal: GoalEntity) = viewModelScope.launch { repository.advanceGoal(goal) }
    fun removeGoal(goal: GoalEntity) = viewModelScope.launch { repository.removeGoal(goal) }
    fun addNote(title: String, body: String) = viewModelScope.launch {
        if (title.isNotBlank() && body.isNotBlank()) repository.addNote(title.trim(), body.trim())
    }
    fun removeNote(note: NoteEntity) = viewModelScope.launch { repository.removeNote(note) }
    fun saveSession(minutes: Int) = viewModelScope.launch { repository.saveSession(minutes) }
}
