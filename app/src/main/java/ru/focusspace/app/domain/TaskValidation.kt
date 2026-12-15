package ru.focusspace.app.domain

object TaskValidation {
    val priorities = setOf("Низкий", "Средний", "Высокий")

    fun validate(title: String, priority: String, dueDate: String): Boolean {
        require(title.isNotBlank()) { "Название задачи обязательно" }
        require(priority in priorities) { "Неизвестный приоритет" }
        require(dueDate.isBlank() || dueDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            "Срок должен быть в формате ГГГГ-ММ-ДД"
        }
        return true
    }
}
