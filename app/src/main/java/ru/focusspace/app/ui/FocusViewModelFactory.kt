package ru.focusspace.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.focusspace.app.data.FocusRepository

class FocusViewModelFactory(private val repository: FocusRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FocusViewModel::class.java)) return FocusViewModel(repository) as T
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
