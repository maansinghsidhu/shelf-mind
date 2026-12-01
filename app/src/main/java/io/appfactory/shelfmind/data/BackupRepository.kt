package io.appfactory.shelfmind.data

import androidx.room.withTransaction
import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem

/** Portable JSON & CSV backup/restore repository with atomic Room transactions. */
class BackupRepository(private val db: ShelfMindDatabase, private val onChanged: () -> Unit = {}) {
    private val pantry = db.pantryDao()
    private val grocery = db.groceryDao()
    private val barcodes = db.barcodeDao()

    suspend fun snapshot(): BackupSnapshot = BackupSnapshot(
        items = pantry.allSnapshot().map { it.toDomain() },
        grocery = grocery.snapshot().map { it.toDomain() },
        barcodes = barcodes.snapshot().map { it.toDomain() },
    )

    /** Merges a JSON backup snapshot into local storage atomically without wiping existing data. */
    suspend fun importSnapshot(snapshot: BackupSnapshot): Int {
        db.withTransaction {
            if (snapshot.items.isNotEmpty()) {
                pantry.insertAll(snapshot.items.map { it.copy(id = 0).toEntity() })
            }
            if (snapshot.grocery.isNotEmpty()) {
                grocery.insertAll(snapshot.grocery.map { it.copy(id = 0).toEntity() })
            }
            if (snapshot.barcodes.isNotEmpty()) {
                barcodes.upsertAll(snapshot.barcodes.map { it.toEntity() })
            }
        }
        onChanged()
        return snapshot.items.size
    }

    /** Idempotently merges a cloud backup snapshot, skipping duplicates already present on device. */
    suspend fun mergeCloudSnapshot(snapshot: BackupSnapshot): Int {
        var addedItems = 0
        db.withTransaction {
            val existingItems = pantry.allSnapshot().mapTo(HashSet()) { itemDedupeKey(it.toDomain()) }
            val newItems =
                snapshot.items.filter { item ->
                    existingItems.add(itemDedupeKey(item))
                }
            if (newItems.isNotEmpty()) {
                pantry.insertAll(newItems.map { it.copy(id = 0).toEntity() })
                addedItems = newItems.size
            }

            val existingGrocery = grocery.snapshot().mapTo(HashSet()) { groceryDedupeKey(it.toDomain()) }
            val newGrocery =
                snapshot.grocery.filter { entry ->
                    existingGrocery.add(groceryDedupeKey(entry))
                }
            if (newGrocery.isNotEmpty()) {
                grocery.insertAll(newGrocery.map { it.copy(id = 0).toEntity() })
            }

            if (snapshot.barcodes.isNotEmpty()) {
                barcodes.upsertAll(snapshot.barcodes.map { it.toEntity() })
            }
        }
        if (addedItems > 0 || snapshot.grocery.isNotEmpty() || snapshot.barcodes.isNotEmpty()) {
            onChanged()
        }
        return addedItems
    }

    suspend fun importCsvItems(items: List<PantryItem>): Int {
        if (items.isNotEmpty()) {
            pantry.insertAll(items.map { it.copy(id = 0).toEntity() })
            onChanged()
        }
        return items.size
    }

    private fun itemDedupeKey(item: PantryItem): String {
        val flag = item.consumedAt != null
        return "${item.name.trim().lowercase()}|${item.zone.name}|${item.addedDay}|${item.expiresDay}|$flag"
    }

    private fun groceryDedupeKey(entry: GroceryEntry): String =
        "${entry.name.trim().lowercase()}|${entry.zone.name}|${entry.checked}"
}
