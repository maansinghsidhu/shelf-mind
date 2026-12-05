package io.appfactory.shelfmind.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.LocalizedStrings
import kotlinx.coroutines.launch

class GroceryViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.groceryRepository
    val entries = repo.entries

    fun add(name: String, zone: StorageZone = StorageZone.FRIDGE) =
        viewModelScope.launch { repo.add(name, zone = zone) }

    fun toggle(id: Long, checked: Boolean) = viewModelScope.launch { repo.setChecked(id, checked) }

    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }

    fun clearChecked() = viewModelScope.launch { repo.clearChecked() }

    fun stock(id: Long, name: String, zone: StorageZone) = viewModelScope.launch { repo.restockToShelf(id, name, zone) }

    fun formatShareText(context: Context, list: List<GroceryEntry>): String =
        ExportCodec.groceryToText(LocalizedStrings.localizedContext(context), list)
}
