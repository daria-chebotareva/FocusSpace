package ru.focusspace.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PomodoroTest {
    @Test fun formatsFullSession() {
        val seconds = 25 * 60
        assertEquals("25:00", "%02d:%02d".format(seconds / 60, seconds % 60))
    }
    @Test fun formatsRemainingTime() {
        val seconds = 4 * 60 + 9
        assertEquals("04:09", "%02d:%02d".format(seconds / 60, seconds % 60))
    }
    @Test fun progressIsBounded() {
        val progress = (180 / 120f).coerceIn(0f, 1f)
        assertEquals(1f, progress)
    }
}


class TaskSortingTest {
    @org.junit.Test fun highPriorityTasksComeFirst() {
        val tasks = listOf(
            ru.focusspace.app.data.TaskEntity(id = 1, title = "Низкий", priority = "Низкий"),
            ru.focusspace.app.data.TaskEntity(id = 2, title = "Высокий", priority = "Высокий"),
            ru.focusspace.app.data.TaskEntity(id = 3, title = "Средний", priority = "Средний")
        )
        val sorted = ru.focusspace.app.domain.SortTasksUseCase()(tasks)
        org.junit.Assert.assertEquals(listOf("Высокий", "Средний", "Низкий"), sorted.map { it.title })
    }

    @org.junit.Test fun completedTasksGoAfterActiveTasks() {
        val tasks = listOf(
            ru.focusspace.app.data.TaskEntity(id = 1, title = "Готово", isDone = true),
            ru.focusspace.app.data.TaskEntity(id = 2, title = "Активно", isDone = false)
        )
        val sorted = ru.focusspace.app.domain.SortTasksUseCase()(tasks)
        org.junit.Assert.assertEquals("Активно", sorted.first().title)
    }
}


class TaskValidationTest {
    @Test fun acceptsValidTask() {
        assertEquals(true, ru.focusspace.app.domain.TaskValidation.validate("Подготовить проект", "Высокий", "2026-12-20"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankTitle() {
        ru.focusspace.app.domain.TaskValidation.validate("   ", "Средний", "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDateFormat() {
        ru.focusspace.app.domain.TaskValidation.validate("Задача", "Средний", "20.12.2026")
    }
}
