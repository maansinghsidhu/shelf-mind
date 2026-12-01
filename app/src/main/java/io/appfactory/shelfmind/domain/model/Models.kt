package io.appfactory.shelfmind.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class StorageZone(val label: String, val defaultShelfLifeDays: Int) {
    FRIDGE("Fridge", 7),
    FREEZER("Freezer", 90),
    PANTRY("Pantry", 180),
    ;

    companion object {
        fun fromRaw(raw: String): StorageZone =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PANTRY
    }
}

enum class Freshness { FRESH, SOON, URGENT, EXPIRED }

enum class FreshnessBucket(val title: String) {
    USE_TODAY("Use Today & Overdue"),
    NEXT_48H("Next 48 Hours"),
    THIS_WEEK("This Week"),
    FRESH("Fresh & Stocked"),
}

enum class ChefFilter(val label: String) {
    ALL("All"),
    QUICK("Quick <=15m"),
    VEGETARIAN("Vegetarian"),
    ONE_PAN("One-Pan"),
}

/** Dates are stored as epoch days (UTC-agnostic local calendar days) for DST-proof FIFO ordering. */
@Serializable
data class PantryItem(
    val id: Long = 0,
    val name: String,
    val barcode: String? = null,
    val zone: StorageZone = StorageZone.FRIDGE,
    val quantity: Int = 1,
    val addedDay: Long,
    val expiresDay: Long,
    val category: String = "General",
    val consumedAt: Long? = null,
)

@Serializable
data class GroceryEntry(
    val id: Long = 0,
    val name: String,
    val barcode: String? = null,
    val zone: StorageZone = StorageZone.FRIDGE,
    val checked: Boolean = false,
    val createdAt: Long = 0,
)

@Serializable
data class BarcodeMemory(
    val barcode: String,
    val name: String,
    val zone: StorageZone,
    val shelfLifeDays: Int,
    val category: String = "General",
)

@Serializable
data class StapleEntry(
    val name: String,
    val keywords: List<String>,
    val zone: StorageZone,
    val shelfLifeDays: Int,
    val category: String,
)

@Serializable
data class BackupSnapshot(
    val version: Int = 1,
    val items: List<PantryItem> = emptyList(),
    val grocery: List<GroceryEntry> = emptyList(),
    val barcodes: List<BarcodeMemory> = emptyList(),
)

data class NormalizedBoundingBox(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class OcrTokenBox(
    val text: String,
    val box: NormalizedBoundingBox? = null,
    val lineIndex: Int = 0,
    val confidence: Float = 1f,
)
