package io.appfactory.shelfmind.data

import androidx.room.withTransaction
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.StaplesCatalog
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Offline restock list repository with de-duplication and atomic 1-tap restock-to-shelf. */
class GroceryRepository(
    private val db: ShelfMindDatabase,
    private val catalog: StaplesCatalog,
    private val onPantryChanged: () -> Unit = {},
) {
    private val grocery = db.groceryDao()
    private val pantry = db.pantryDao()

    val entries: Flow<List<GroceryEntry>> =
        grocery.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun add(name: String, barcode: String? = null, zone: StorageZone = StorageZone.FRIDGE) {
        db.withTransaction {
            addInternal(name, barcode, zone)
        }
    }

    internal suspend fun addInternal(name: String, barcode: String?, zone: StorageZone) {
        val clean = name.trim()
        if (clean.isBlank() || grocery.openCountByName(clean) > 0) return
        val entry =
            GroceryEntry(
                name = clean,
                barcode = barcode,
                zone = zone,
                createdAt = System.currentTimeMillis(),
            )
        grocery.insert(entry.toEntity())
    }

    suspend fun readdFromPantry(id: Long): Boolean = db.withTransaction {
        val item = pantry.byId(id)?.toDomain() ?: return@withTransaction false
        addInternal(item.name, item.barcode, item.zone)
        true
    }

    suspend fun setChecked(id: Long, checked: Boolean) = grocery.setChecked(id, checked)

    suspend fun delete(id: Long) = grocery.delete(id)

    suspend fun clearChecked() = grocery.clearChecked()

    /** Restocks a grocery entry straight into the pantry atomically with a staples-estimated expiry. */
    suspend fun restockToShelf(id: Long, name: String, zone: StorageZone) {
        val restocked =
            db.withTransaction {
                if (grocery.delete(id) <= 0) return@withTransaction false
                val today = FreshnessCalculator.today()
                val days = catalog.estimateDays(name, zone)
                pantry.insert(
                    PantryItem(
                        name = name,
                        zone = zone,
                        addedDay = today,
                        expiresDay = today + days,
                        category = catalog.lookup(name)?.category ?: "General",
                    ).toEntity(),
                )
                true
            }
        if (restocked) onPantryChanged()
    }
}
