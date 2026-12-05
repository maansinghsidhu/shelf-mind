package io.appfactory.shelfmind.data

import androidx.room.withTransaction
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.PantryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Core pantry repository with unlimited item capacity (zero caps on Free tier).
 */
class PantryRepository(
    private val db: ShelfMindDatabase,
    private val grocery: GroceryRepository,
    private val onChanged: () -> Unit = {},
) {
    private val pantry = db.pantryDao()

    val activeItems: Flow<List<PantryItem>> =
        pantry.observeActive().map { list -> list.map { it.toDomain() } }

    val recentlyConsumed: Flow<List<PantryItem>> =
        pantry.observeRecentlyConsumed().map { list -> list.map { it.toDomain() } }

    suspend fun activeSnapshot(): List<PantryItem> = pantry.activeSnapshot().map { it.toDomain() }

    suspend fun item(id: Long): PantryItem? = pantry.byId(id)?.toDomain()

    suspend fun addItem(item: PantryItem): Long {
        val id = pantry.insert(item.toEntity())
        onChanged()
        return id
    }

    suspend fun addAll(items: List<PantryItem>) {
        if (items.isEmpty()) return
        pantry.insertAll(items.map { it.toEntity() })
        onChanged()
    }

    suspend fun updateItem(item: PantryItem) {
        pantry.update(item.toEntity())
        onChanged()
    }

    suspend fun deleteItem(id: Long) {
        pantry.delete(id)
        onChanged()
    }

    /** Marks consumed and atomically moves the item to the offline restock list (de-duplicated). */
    suspend fun consume(id: Long): PantryItem? {
        val consumed =
            db.withTransaction {
                val existing = pantry.byId(id)?.toDomain() ?: return@withTransaction null
                if (existing.consumedAt != null) return@withTransaction null
                pantry.setConsumedAt(id, System.currentTimeMillis())
                grocery.addInternal(existing.name, existing.barcode, existing.zone)
                existing
            }
        if (consumed != null) onChanged()
        return consumed
    }

    /** Restores a consumed item back to active shelf status (used for Undo & history restore). */
    suspend fun restore(id: Long): PantryItem? {
        val restored =
            db.withTransaction {
                val existing = pantry.byId(id)?.toDomain() ?: return@withTransaction null
                pantry.setConsumedAt(id, null)
                existing.copy(consumedAt = null)
            }
        if (restored != null) onChanged()
        return restored
    }

    suspend fun moveToFreezer(id: Long): PantryItem? {
        val existing = item(id) ?: return null
        val moved = FreshnessCalculator.moveToFreezer(existing)
        pantry.update(moved.toEntity())
        onChanged()
        return moved
    }
}
