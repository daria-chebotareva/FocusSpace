package ru.focusspace.app.domain

import ru.focusspace.app.data.FocusRepository
import ru.focusspace.app.data.TaskEntity

/** Domain layer: business rules are kept outside the UI and database implementation. */
class AddTaskUseCase(private val repository: FocusRepository) {
    suspend operator fun invoke(title: String, description: String, category: String, priority: String, dueDate: String) {
        TaskValidation.validate(title, priority, dueDate)
        repository.addTask(title.trim(), description.trim(), category, priority, dueDate.trim())
    }
}

class UpdateTaskUseCase(private val repository: FocusRepository) {
    suspend operator fun invoke(task: TaskEntity) {
        TaskValidation.validate(task.title, task.priority, task.dueDate)
        repository.updateTask(task.copy(title = task.title.trim(), description = task.description.trim()))
    }
}

class SortTasksUseCase {
    operator fun invoke(tasks: List<TaskEntity>): List<TaskEntity> = tasks.sortedWith(
        compareBy<TaskEntity> { it.isDone }
            .thenBy { when (it.priority) { "Высокий" -> 0; "Средний" -> 1; else -> 2 } }
            .thenBy { it.dueDate.ifBlank { "9999-99-99" } }
            .thenByDescending { it.createdAt }
    )
}
