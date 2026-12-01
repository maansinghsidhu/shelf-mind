package io.appfactory.shelfmind.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.domain.BatchCandidate
import io.appfactory.shelfmind.domain.BatchVisionParser
import io.appfactory.shelfmind.domain.ChefPlan
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.ReceiptParser
import io.appfactory.shelfmind.domain.RescueChef
import io.appfactory.shelfmind.domain.StaplesCatalog
import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.ImageBitmapUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProPhotoTarget { BATCH, RECEIPT }

data class ProToolsUiState(
    val batchZone: StorageZone = StorageZone.FRIDGE,
    val batchText: String = "",
    val batchPreview: List<BatchCandidate> = emptyList(),
    val receiptPreview: List<ReceiptParser.ReceiptLine> = emptyList(),
    val receiptRawText: String = "",
    val chefFilter: ChefFilter = ChefFilter.ALL,
    val plans: List<ChefPlan> = emptyList(),
    val isScanningPhoto: Boolean = false,
    val isSavingBatch: Boolean = false,
    val isImportingReceipt: Boolean = false,
    val message: String? = null,
)

class ProToolsViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val repo = container.repository
    private val catalog = container.catalog
    private val _state = MutableStateFlow(restoreProToolsState(savedStateHandle, catalog))
    val state: StateFlow<ProToolsUiState> = _state

    fun previewBatch(text: String, zone: StorageZone = _state.value.batchZone) {
        savedStateHandle[KEY_BATCH_TEXT] = text
        savedStateHandle[KEY_BATCH_ZONE] = zone.name
        _state.update { s ->
            s.copy(
                batchZone = zone,
                batchText = text,
                batchPreview = BatchVisionParser.fromManualList(text, zone, catalog),
            )
        }
    }

    fun toggleBatchCandidate(index: Int) = _state.update { s ->
        val updated =
            s.batchPreview.mapIndexed { idx, candidate ->
                if (idx == index) candidate.copy(selected = !candidate.selected) else candidate
            }
        s.copy(batchPreview = updated)
    }

    fun scanPhoto(uri: Uri, target: ProPhotoTarget) {
        if (_state.value.isScanningPhoto) return
        _state.update { it.copy(isScanningPhoto = true) }
        viewModelScope.launch {
            var bitmap: Bitmap? = null
            try {
                bitmap = withContext(Dispatchers.IO) {
                    ImageBitmapUtils.decodeUprightBitmapFromUri(container.appContext, uri)
                }
                if (bitmap == null) {
                    _state.update { it.copy(message = "Could not open that photo") }
                } else {
                    val out = container.visionEngine.analyzeBitmap(bitmap, withText = true)
                    _state.update { s ->
                        val next = applyScannedOcr(s, out.rawText, target, catalog)
                        savedStateHandle[KEY_RECEIPT_TEXT] = next.receiptRawText
                        savedStateHandle[KEY_BATCH_TEXT] = next.batchText
                        next
                    }
                }
            } finally {
                if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
                _state.update { it.copy(isScanningPhoto = false) }
            }
        }
    }

    fun addBatch() {
        val current = _state.value
        val chosen = current.batchPreview.filter { it.selected }
        if (current.isSavingBatch || chosen.isEmpty()) return
        _state.update { it.copy(isSavingBatch = true) }
        viewModelScope.launch {
            try {
                val today = FreshnessCalculator.today()
                val items =
                    chosen.map { c ->
                        PantryItem(
                            name = c.name,
                            zone = c.zone,
                            addedDay = today,
                            expiresDay = today + c.shelfLifeDays,
                            category = c.category,
                        )
                    }
                repo.addAll(items)
                savedStateHandle[KEY_BATCH_TEXT] = ""
                _state.update {
                    it.copy(
                        batchText = "",
                        batchPreview = emptyList(),
                        message = "Added ${items.size} item(s) to shelf",
                    )
                }
            } finally {
                _state.update { it.copy(isSavingBatch = false) }
            }
        }
    }

    fun previewReceipt(text: String) {
        savedStateHandle[KEY_RECEIPT_TEXT] = text
        _state.update { s ->
            s.copy(
                receiptRawText = text,
                receiptPreview = ReceiptParser.parse(text, catalog),
            )
        }
    }

    fun editReceiptLine(index: Int, cycleZone: Boolean = false, remove: Boolean = false) = _state.update { s ->
        val updated =
            if (remove) {
                s.receiptPreview.filterIndexed { idx, _ -> idx != index }
            } else {
                s.receiptPreview.mapIndexed { idx, line ->
                    if (idx == index && cycleZone) {
                        val zones = StorageZone.entries
                        val nextZone = zones[(line.zone.ordinal + 1) % zones.size]
                        line.copy(zone = nextZone, shelfLifeDays = catalog.estimateDays(line.name, nextZone))
                    } else {
                        line
                    }
                }
            }
        s.copy(receiptPreview = updated)
    }

    fun importReceipt() {
        val current = _state.value
        val lines = current.receiptPreview
        if (current.isImportingReceipt || lines.isEmpty()) return
        _state.update { it.copy(isImportingReceipt = true) }
        viewModelScope.launch {
            try {
                val today = FreshnessCalculator.today()
                val items =
                    lines.map { line ->
                        PantryItem(
                            name = line.name,
                            zone = line.zone,
                            quantity = line.quantity,
                            addedDay = today,
                            expiresDay = today + line.shelfLifeDays,
                            category = line.category,
                        )
                    }
                repo.addAll(items)
                savedStateHandle[KEY_RECEIPT_TEXT] = ""
                _state.update {
                    it.copy(
                        receiptRawText = "",
                        receiptPreview = emptyList(),
                        message = "Imported ${items.size} item(s) from receipt",
                    )
                }
            } finally {
                _state.update { it.copy(isImportingReceipt = false) }
            }
        }
    }

    fun cook(filter: ChefFilter = _state.value.chefFilter) = viewModelScope.launch {
        savedStateHandle[KEY_CHEF_FILTER] = filter.name
        val items = repo.activeSnapshot()
        val plans = withContext(Dispatchers.Default) { RescueChef.suggestPlans(items, filter = filter) }
        val msg = if (plans.isEmpty()) "Add some food first and the chef will rescue it" else null
        _state.update { it.copy(chefFilter = filter, plans = plans, message = msg) }
    }

    fun markPlanConsumed(plan: ChefPlan) = viewModelScope.launch {
        var count = 0
        plan.usedItemIds.forEach { id ->
            if (repo.consume(id) != null) count++
        }
        val items = repo.activeSnapshot()
        val activeFilter = _state.value.chefFilter
        val refreshed = withContext(Dispatchers.Default) { RescueChef.suggestPlans(items, filter = activeFilter) }
        _state.update {
            it.copy(
                plans = refreshed,
                message = "Rescued $count item(s) with ${plan.title}!",
            )
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}

private const val KEY_BATCH_ZONE = "batch_zone"
private const val KEY_BATCH_TEXT = "batch_text"
private const val KEY_RECEIPT_TEXT = "receipt_raw_text"
private const val KEY_CHEF_FILTER = "chef_filter"

private fun restoreProToolsState(handle: SavedStateHandle, catalog: StaplesCatalog): ProToolsUiState {
    val zoneName = handle.get<String>(KEY_BATCH_ZONE)
    val batchZone = zoneName?.let { raw -> StorageZone.entries.firstOrNull { it.name == raw } } ?: StorageZone.FRIDGE
    val batchText = handle.get<String>(KEY_BATCH_TEXT).orEmpty()
    val receiptText = handle.get<String>(KEY_RECEIPT_TEXT).orEmpty()
    val filterName = handle.get<String>(KEY_CHEF_FILTER)
    val chefFilter = filterName?.let { raw -> ChefFilter.entries.firstOrNull { it.name == raw } } ?: ChefFilter.ALL
    val previewBatch =
        if (batchText.isBlank()) {
            emptyList()
        } else {
            BatchVisionParser.fromManualList(batchText, batchZone, catalog)
        }
    return ProToolsUiState(
        batchZone = batchZone,
        batchText = batchText,
        batchPreview = previewBatch,
        receiptRawText = receiptText,
        receiptPreview = if (receiptText.isBlank()) emptyList() else ReceiptParser.parse(receiptText, catalog),
        chefFilter = chefFilter,
    )
}

private fun applyScannedOcr(
    state: ProToolsUiState,
    rawText: String,
    target: ProPhotoTarget,
    catalog: StaplesCatalog,
): ProToolsUiState = when (target) {
    ProPhotoTarget.BATCH -> {
        val candidates = BatchVisionParser.fromOcrFrame(rawText, catalog, state.batchZone)
        val msg =
            if (candidates.isEmpty()) {
                "No known staples spotted in photo — type or pick a haul preset"
            } else {
                "Spotted ${candidates.size} staple(s) from photo"
            }
        state.copy(batchPreview = candidates, message = msg)
    }
    ProPhotoTarget.RECEIPT -> {
        val lines = ReceiptParser.parse(rawText, catalog)
        val msg =
            if (lines.isEmpty()) {
                "No priced receipt lines found — adjust or paste receipt text"
            } else {
                "Parsed ${lines.size} item(s) from receipt photo"
            }
        state.copy(
            receiptRawText = rawText,
            receiptPreview = lines,
            message = msg,
        )
    }
}
