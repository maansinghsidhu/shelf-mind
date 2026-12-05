package io.appfactory.shelfmind.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.shelfmind.AppContainer

class ShelfMindViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val handle = runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() }
        return when (modelClass) {
            ShelfViewModel::class.java -> ShelfViewModel(container, handle)
            ScanViewModel::class.java -> ScanViewModel(container, handle)
            ProToolsViewModel::class.java -> ProToolsViewModel(container, handle)
            GroceryViewModel::class.java -> GroceryViewModel(container)
            SettingsViewModel::class.java -> SettingsViewModel(container)
            AuthViewModel::class.java -> AuthViewModel(container, savedStateHandle = handle)
            SubscriptionViewModel::class.java -> SubscriptionViewModel(container)
            else -> error("Unknown ViewModel ${modelClass.name}")
        } as T
    }

    override fun <T : ViewModel> create(modelClass: Class<T>): T = create(modelClass, CreationExtras.Empty)
}
