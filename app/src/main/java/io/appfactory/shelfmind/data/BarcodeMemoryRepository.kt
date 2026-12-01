package io.appfactory.shelfmind.data

import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.StaplesCatalog
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class BarcodeSource { PERSONAL_MEMORY, DEMO_BENCH, UNKNOWN }

data class BarcodeLookup(
    val barcode: String,
    val name: String?,
    val zone: StorageZone?,
    val shelfLifeDays: Int?,
    val category: String?,
    val source: BarcodeSource,
)

/** Self-learning local barcode dictionary backed by Room + bundled staples estimation. */
class BarcodeMemoryRepository(db: ShelfMindDatabase, private val catalog: StaplesCatalog) {
    private val dao = db.barcodeDao()

    val learnedBarcodes: Flow<List<BarcodeMemory>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    val learnedCount: Flow<Int> = dao.observeCount()

    suspend fun lookup(code: String): BarcodeLookup {
        val personal = dao.find(code)?.toDomain()
        val demo = DemoBench.lookupBarcode(code)
        return when {
            personal != null ->
                BarcodeLookup(
                    barcode = code,
                    name = personal.name,
                    zone = personal.zone,
                    shelfLifeDays = personal.shelfLifeDays,
                    category = personal.category,
                    source = BarcodeSource.PERSONAL_MEMORY,
                )
            demo != null -> {
                val staple = catalog.lookup(demo.name)
                val zone = staple?.zone ?: StorageZone.FRIDGE
                BarcodeLookup(
                    barcode = code,
                    name = demo.name,
                    zone = zone,
                    shelfLifeDays = catalog.estimateDays(demo.name, zone),
                    category = staple?.category,
                    source = BarcodeSource.DEMO_BENCH,
                )
            }
            else -> BarcodeLookup(code, null, null, null, null, BarcodeSource.UNKNOWN)
        }
    }

    suspend fun learn(memory: BarcodeMemory) = dao.upsert(memory.toEntity())

    suspend fun forget(barcode: String) = dao.delete(barcode)
}
