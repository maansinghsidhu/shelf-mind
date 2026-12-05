package io.appfactory.shelfmind.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.FreshnessBucket
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.LocalizedStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ShelfEditorDraft(
    val itemId: Long,
    val name: String,
    val zone: StorageZone,
    val quantity: Int,
    val expiresDay: Long,
)

data class ShelfUiState(
    val items: List<PantryItem> = emptyList(),
    val recentlyConsumed: List<PantryItem> = emptyList(),
    val totalCount: Int = 0,
    val useToday: Int = 0,
    val use48h: Int = 0,
    val thisWeek: Int = 0,
    val zoneFilter: StorageZone? = null,
    val bucketFilter: FreshnessBucket? = null,
    val query: String = "",
    val editingDraft: ShelfEditorDraft? = null,
)

data class ShelfSnackEvent(val text: String, val undoItemId: Long? = null)

enum class ShelfItemAction { READD_GROCERY, DELETE }

// Public ViewModel surface covering zone/bucket filters, item CRUD actions, and editor draft restoration.
@Suppress("TooManyFunctions")
class ShelfViewModel(container: AppContainer, private val savedStateHandle: SavedStateHandle = SavedStateHandle()) :
    ViewModel() {
    private val appContext = container.appContext
    private val repo = container.repository
    private val grocery = container.groceryRepository
    private val zoneFilterName = savedStateHandle.getStateFlow<String?>(KEY_ZONE, null)
    private val bucketFilterName = savedStateHandle.getStateFlow<String?>(KEY_BUCKET, null)
    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val editingDraftFlow = MutableStateFlow(restoreEditorDraft(savedStateHandle))
    val snackEvent = MutableStateFlow<ShelfSnackEvent?>(null)

    private val listState =
        combine(
            repo.activeItems,
            repo.recentlyConsumed,
            zoneFilterName,
            bucketFilterName,
            query,
        ) { all, consumed, zoneName, bucketName, q ->
            val zone = zoneName?.let { raw -> StorageZone.entries.firstOrNull { it.name == raw } }
            val bucket = bucketName?.let { raw -> FreshnessBucket.entries.firstOrNull { it.name == raw } }
            val today = FreshnessCalculator.today()
            val trimmed = q.trim()
            val baseFiltered =
                all.filter { item ->
                    val zoneOk = zone == null || item.zone == zone
                    val queryOk =
                        trimmed.isBlank() ||
                            item.name.contains(trimmed, ignoreCase = true) ||
                            item.category.contains(trimmed, ignoreCase = true)
                    zoneOk && queryOk
                }
            val visible =
                FreshnessCalculator.fifo(
                    baseFiltered.filter { item ->
                        val dayLeft = FreshnessCalculator.daysLeft(item, today)
                        bucket == null || FreshnessCalculator.bucket(dayLeft) == bucket
                    },
                )
            val buckets = baseFiltered.map { FreshnessCalculator.bucket(FreshnessCalculator.daysLeft(it, today)) }
            ShelfUiState(
                items = visible,
                recentlyConsumed = consumed,
                totalCount = all.size,
                useToday = buckets.count { it == FreshnessBucket.USE_TODAY },
                use48h = buckets.count { it == FreshnessBucket.NEXT_48H },
                thisWeek = buckets.count { it == FreshnessBucket.THIS_WEEK },
                zoneFilter = zone,
                bucketFilter = bucket,
                query = q,
            )
        }

    val state: StateFlow<ShelfUiState> =
        combine(listState, editingDraftFlow) { base, draft ->
            base.copy(editingDraft = draft)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ShelfUiState())

    fun startEditing(item: PantryItem) {
        updateEditorDraft(
            ShelfEditorDraft(
                itemId = item.id,
                name = item.name,
                zone = item.zone,
                quantity = item.quantity,
                expiresDay = item.expiresDay,
            ),
        )
    }

    fun updateEditorDraft(draft: ShelfEditorDraft?) {
        editingDraftFlow.value = draft
        saveEditorDraft(savedStateHandle, draft)
    }

    fun setZone(zone: StorageZone?) {
        savedStateHandle[KEY_ZONE] = zone?.name
    }

    fun toggleBucketFilter(bucket: FreshnessBucket?) {
        val next = if (bucket == null || bucketFilterName.value == bucket.name) null else bucket.name
        savedStateHandle[KEY_BUCKET] = next
    }

    fun setQuery(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun consume(id: Long) = viewModelScope.launch {
        repo.consume(id)?.let {
            snackEvent.value =
                ShelfSnackEvent(
                    LocalizedStrings.get(appContext, R.string.shelf_snack_consumed_format, it.name),
                    undoItemId = it.id,
                )
        }
    }

    fun restore(id: Long) = viewModelScope.launch {
        repo.restore(id)?.let {
            val zoneLabel = LocalizedStrings.get(appContext, it.zone.labelRes)
            snackEvent.value =
                ShelfSnackEvent(
                    LocalizedStrings.get(
                        appContext,
                        R.string.shelf_snack_restored_format,
                        it.name,
                        zoneLabel,
                    ),
                )
        }
    }

    fun moveToFreezer(id: Long) = viewModelScope.launch {
        repo.moveToFreezer(id)?.let {
            snackEvent.value =
                ShelfSnackEvent(LocalizedStrings.get(appContext, R.string.shelf_snack_frozen_format, it.name))
        }
    }

    fun saveItemEdit(updated: PantryItem) = viewModelScope.launch {
        repo.updateItem(updated)
        snackEvent.value =
            ShelfSnackEvent(LocalizedStrings.get(appContext, R.string.shelf_snack_updated_format, updated.name))
    }

    fun performAction(id: Long, action: ShelfItemAction) = viewModelScope.launch {
        when (action) {
            ShelfItemAction.READD_GROCERY ->
                if (grocery.readdFromPantry(id)) {
                    snackEvent.value = ShelfSnackEvent(LocalizedStrings.get(appContext, R.string.shelf_snack_readded))
                }
            ShelfItemAction.DELETE -> repo.deleteItem(id)
        }
    }

    fun loadSampleKitchen() = viewModelScope.launch {
        val samples = DemoBench.sampleKitchen(LocalizedStrings.localizedContext(appContext))
        repo.addAll(samples)
        snackEvent.value =
            ShelfSnackEvent(
                LocalizedStrings.get(appContext, R.string.shelf_snack_loaded_samples_format, samples.size),
            )
    }

    fun consumeSnack() {
        snackEvent.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val KEY_ZONE = "shelf_zone"
        const val KEY_BUCKET = "shelf_bucket"
        const val KEY_QUERY = "shelf_query"
        const val KEY_EDIT_ID = "shelf_edit_id"
        const val KEY_EDIT_NAME = "shelf_edit_name"
        const val KEY_EDIT_ZONE = "shelf_edit_zone"
        const val KEY_EDIT_QTY = "shelf_edit_qty"
        const val KEY_EDIT_EXPIRES = "shelf_edit_expires"

        fun saveEditorDraft(handle: SavedStateHandle, draft: ShelfEditorDraft?) {
            if (draft == null) {
                handle.remove<Long>(KEY_EDIT_ID)
                handle.remove<String>(KEY_EDIT_NAME)
                handle.remove<String>(KEY_EDIT_ZONE)
                handle.remove<Int>(KEY_EDIT_QTY)
                handle.remove<Long>(KEY_EDIT_EXPIRES)
            } else {
                handle[KEY_EDIT_ID] = draft.itemId
                handle[KEY_EDIT_NAME] = draft.name.take(160)
                handle[KEY_EDIT_ZONE] = draft.zone.name
                handle[KEY_EDIT_QTY] = draft.quantity
                handle[KEY_EDIT_EXPIRES] = draft.expiresDay
            }
        }

        fun restoreEditorDraft(handle: SavedStateHandle): ShelfEditorDraft? {
            val id = handle.get<Long>(KEY_EDIT_ID)
            val name = handle.get<String>(KEY_EDIT_NAME)
            return if (id != null && name != null) {
                val zone =
                    handle.get<String>(KEY_EDIT_ZONE)
                        ?.let { raw -> StorageZone.entries.firstOrNull { it.name == raw } }
                        ?: StorageZone.FRIDGE
                val qty = (handle.get<Int>(KEY_EDIT_QTY) ?: 1).coerceIn(1, 99)
                val expires = handle.get<Long>(KEY_EDIT_EXPIRES) ?: FreshnessCalculator.today()
                ShelfEditorDraft(id, name, zone, qty, expires)
            } else {
                null
            }
        }
    }
}
