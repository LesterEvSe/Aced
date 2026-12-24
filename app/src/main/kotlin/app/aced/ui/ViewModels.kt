package app.aced.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.aced.AppParts

fun createViewModels(parts: AppParts): ViewModelProvider.Factory = viewModelFactory {
    initializer { ImportViewModel(parts.database.tasks(), parts.files, parts.importer) }
}
