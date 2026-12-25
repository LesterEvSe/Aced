package app.aced.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.aced.AppParts

fun createViewModels(parts: AppParts): ViewModelProvider.Factory = viewModelFactory {
    initializer { ImportViewModel(parts.files, parts.importer, parts.versions) }
    initializer { BackupViewModel(parts.files, parts.backups) { parts.reminders.planLater() } }
    initializer { PracticeViewModel(parts::newPractice) }
    initializer {
        NewTasksViewModel(
            store = parts.newTasks,
            allTypes = parts.learning.module.types,
            copy = parts.clipboard::copy,
            handle = createSavedStateHandle(),
        )
    }
}
