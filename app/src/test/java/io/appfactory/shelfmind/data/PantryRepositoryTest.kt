package io.appfactory.shelfmind.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.StaplesCatalog
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StapleEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PantryRepositoryTest {
    private lateinit var db: ShelfMindDatabase
    private lateinit var catalog: StaplesCatalog
    private lateinit var groceryRepo: GroceryRepository
    private lateinit var repo: PantryRepository
    private lateinit var barcodeRepo: BarcodeMemoryRepository
    private lateinit var backupRepo: BackupRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    ShelfMindDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        catalog =
            StaplesCatalog(
                listOf(
                    StapleEntry("Whole Milk", listOf("whole milk", "milk"), StorageZone.FRIDGE, 7, "Dairy"),
                    StapleEntry("Large Eggs", listOf("eggs"), StorageZone.FRIDGE, 21, "Eggs"),
                ),
            )
        groceryRepo = GroceryRepository(db, catalog)
        repo = PantryRepository(db, groceryRepo)
        barcodeRepo = BarcodeMemoryRepository(db, catalog)
        backupRepo = BackupRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addingOverOneThousandItemsWorksWithNoItemCap() = runBlocking {
        val today = FreshnessCalculator.today()
        val items =
            (1..1050).map { idx ->
                PantryItem(
                    name = "Item $idx",
                    zone = StorageZone.PANTRY,
                    addedDay = today,
                    expiresDay = today + 30,
                )
            }
        repo.addAll(items)

        val active = repo.activeSnapshot()
        assertEquals(1050, active.size)
    }

    @Test
    fun consumeRestoreUndoDeduplicatesGroceryAndRestocksToShelf() = runBlocking {
        val today = FreshnessCalculator.today()
        val id1 =
            repo.addItem(
                PantryItem(
                    name = "Whole Milk",
                    barcode = "0041220576463",
                    zone = StorageZone.FRIDGE,
                    addedDay = today,
                    expiresDay = today + 5,
                ),
            )
        val id2 =
            repo.addItem(
                PantryItem(
                    name = "whole milk",
                    zone = StorageZone.FRIDGE,
                    addedDay = today,
                    expiresDay = today + 7,
                ),
            )

        val consumed = repo.consume(id1)
        assertNotNull(consumed)
        assertNotNull(repo.item(id1)?.consumedAt)
        assertEquals(listOf(id2), repo.activeSnapshot().map { it.id })

        val restored = repo.restore(id1)
        assertNotNull(restored)
        assertNull(restored?.consumedAt)
        assertNull(repo.item(id1)?.consumedAt)
        assertEquals(setOf(id1, id2), repo.activeSnapshot().map { it.id }.toSet())

        repo.consume(id2)
        val grocery = groceryRepo.entries.first()
        assertEquals(1, grocery.size)
        assertEquals("Whole Milk", grocery.first().name)

        val entry = grocery.first()
        groceryRepo.restockToShelf(entry.id, entry.name, StorageZone.FRIDGE)
        assertTrue(groceryRepo.entries.first().isEmpty())
        val restocked = repo.activeSnapshot().filter { it.id != id1 }
        assertEquals(1, restocked.size)
        assertEquals("Whole Milk", restocked.first().name)
        assertEquals(today + 7, restocked.first().expiresDay)
    }

    @Test
    fun moveToFreezerAndReaddFromPantryUpdateState() = runBlocking {
        val today = FreshnessCalculator.today()
        val id =
            repo.addItem(
                PantryItem(
                    name = "Chicken Breast",
                    zone = StorageZone.FRIDGE,
                    addedDay = today,
                    expiresDay = today + 2,
                ),
            )

        val frozen = repo.moveToFreezer(id)
        assertNotNull(frozen)
        assertEquals(StorageZone.FREEZER, frozen?.zone)
        assertEquals(today + 2 + FreshnessCalculator.FREEZER_EXTENSION_DAYS, frozen?.expiresDay)

        assertTrue(groceryRepo.readdFromPantry(id))
        assertFalse(groceryRepo.readdFromPantry(999_999L))
        val grocery = groceryRepo.entries.first()
        assertEquals(listOf("Chicken Breast"), grocery.map { it.name })
    }

    @Test
    fun barcodeMemoryRepository_usesPersonalThenDemoBenchThenUnknownAndForgets() = runBlocking {
        val demo = DemoBench.barcodes.first()
        val demoLookup = barcodeRepo.lookup(demo.code)
        assertEquals(BarcodeSource.DEMO_BENCH, demoLookup.source)
        assertEquals(demo.name, demoLookup.name)

        barcodeRepo.learn(
            BarcodeMemory(
                barcode = demo.code,
                name = "Custom Oat Milk",
                zone = StorageZone.PANTRY,
                shelfLifeDays = 60,
                category = "Dairy",
            ),
        )
        val personalLookup = barcodeRepo.lookup(demo.code)
        assertEquals(BarcodeSource.PERSONAL_MEMORY, personalLookup.source)
        assertEquals("Custom Oat Milk", personalLookup.name)
        assertEquals(StorageZone.PANTRY, personalLookup.zone)
        assertEquals(60, personalLookup.shelfLifeDays)

        barcodeRepo.forget(demo.code)
        assertEquals(BarcodeSource.DEMO_BENCH, barcodeRepo.lookup(demo.code).source)

        val customCode = "9999999999999"
        assertEquals(BarcodeSource.UNKNOWN, barcodeRepo.lookup(customCode).source)
        assertNull(barcodeRepo.lookup(customCode).name)

        barcodeRepo.learn(
            BarcodeMemory(
                barcode = customCode,
                name = "Spiced Chai",
                zone = StorageZone.PANTRY,
                shelfLifeDays = 120,
                category = "Beverages",
            ),
        )
        assertEquals(BarcodeSource.PERSONAL_MEMORY, barcodeRepo.lookup(customCode).source)
        barcodeRepo.forget(customCode)
        assertEquals(BarcodeSource.UNKNOWN, barcodeRepo.lookup(customCode).source)
    }

    @Test
    fun backupRepository_roundTripsJsonSnapshotAndCsvItems() = runBlocking {
        val today = FreshnessCalculator.today()
        repo.addItem(
            PantryItem(
                name = "Sourdough Bread",
                barcode = "0073731001394",
                zone = StorageZone.PANTRY,
                quantity = 2,
                addedDay = today,
                expiresDay = today + 5,
                category = "Bakery",
            ),
        )
        groceryRepo.add("Butter", zone = StorageZone.FRIDGE)
        barcodeRepo.learn(
            BarcodeMemory(
                barcode = "0073731001394",
                name = "Sourdough Bread",
                zone = StorageZone.PANTRY,
                shelfLifeDays = 5,
                category = "Bakery",
            ),
        )

        val snapshot = backupRepo.snapshot()
        val targetDb =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    ShelfMindDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        try {
            val targetBackup = BackupRepository(targetDb)
            val targetGrocery = GroceryRepository(targetDb, catalog)
            val targetPantry = PantryRepository(targetDb, targetGrocery)

            val importedCount = targetBackup.importSnapshot(snapshot)
            assertEquals(1, importedCount)

            val restored = targetBackup.snapshot()
            assertEquals(snapshot.items.map { it.name }, restored.items.map { it.name })
            assertEquals(snapshot.grocery.map { it.name }, restored.grocery.map { it.name })
            assertEquals(snapshot.barcodes, restored.barcodes)

            val csvItems = ExportCodec.fromCsv(ExportCodec.toCsv(snapshot.items))
            assertEquals(1, targetBackup.importCsvItems(csvItems))
            assertEquals(2, targetPantry.activeSnapshot().size)
        } finally {
            targetDb.close()
        }
    }

    @Test
    fun restockToShelf_and_consume_ignoreDuplicateDoubleTaps() = runBlocking {
        val today = FreshnessCalculator.today()
        val itemId =
            repo.addItem(
                PantryItem(
                    name = "Yogurt",
                    zone = StorageZone.FRIDGE,
                    addedDay = today,
                    expiresDay = today + 4,
                ),
            )
        assertNotNull(repo.consume(itemId))
        assertNull(repo.consume(itemId))

        val entry = groceryRepo.entries.first().single()
        groceryRepo.restockToShelf(entry.id, entry.name, StorageZone.FRIDGE)
        groceryRepo.restockToShelf(entry.id, entry.name, StorageZone.FRIDGE)
        assertEquals(1, repo.activeSnapshot().size)
    }
}
