package io.appfactory.shelfmind.data

import androidx.room.withTransaction
import io.appfactory.shelfmind.domain.model.BackupSnapshot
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

    suspend fun importCsvItems(items: List<PantryItem>): Int {
        if (items.isNotEmpty()) {
            pantry.insertAll(items.map { it.copy(id = 0).toEntity() })
            onChanged()
        }
        return items.size
    }
}
