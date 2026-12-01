package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.domain.model.Freshness
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.OcrTokenBox
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StapleEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainTest {
    private val fixedToday = LocalDate.of(2026, 11, 30)

    private fun testCatalog(): StaplesCatalog = StaplesCatalog(
        listOf(
            StapleEntry("Whole Milk", listOf("whole milk", "milk"), StorageZone.FRIDGE, 7, "Dairy"),
            StapleEntry("Almond Milk", listOf("almond milk"), StorageZone.FRIDGE, 10, "Dairy"),
            StapleEntry("Greek Yogurt", listOf("greek yogurt", "yogurt"), StorageZone.FRIDGE, 14, "Dairy"),
            StapleEntry("Chicken Breast", listOf("chicken breast", "chicken"), StorageZone.FRIDGE, 2, "Meat"),
            StapleEntry("Large Eggs", listOf("eggs"), StorageZone.FRIDGE, 21, "Eggs"),
            StapleEntry("Spinach", listOf("spinach", "baby spinach"), StorageZone.FRIDGE, 5, "Produce"),
        ),
    )

    @Test
    fun expiryDateParser_parsesSupportedFormatsAndRejectsGarbage() {
        val cases =
            listOf(
                "BEST BY 12 JAN 2027" to LocalDate.of(2027, 1, 12),
                "EXP 03/15/2027" to LocalDate.of(2027, 3, 15),
                "MHD 15.03.2027" to LocalDate.of(2027, 3, 15),
                "BB 2027-04-02" to LocalDate.of(2027, 4, 2),
                "USE BY 30NOV27" to LocalDate.of(2027, 11, 30),
                "EXP 06/2027" to LocalDate.of(2027, 6, 30),
                "EXP 1O/12/2027" to LocalDate.of(2027, 10, 12),
                "EXP 15 03 27" to LocalDate.of(2027, 3, 15),
                "EXPIRY 2027-05-20" to LocalDate.of(2027, 5, 20),
            )
        cases.forEach { (raw, expected) ->
            val parsed = ExpiryDateParser.parse(raw, today = fixedToday)
            assertNotNull("Expected parsed date for $raw", parsed)
            assertEquals("Mismatch for $raw", expected, parsed?.date)
        }
        assertEquals("EXPIRY", ExpiryDateParser.parse("EXPIRY 2027-05-20", today = fixedToday)?.keyword)
        assertNull(ExpiryDateParser.parse("$12.25", today = fixedToday))
        assertNull(ExpiryDateParser.parse("TOTAL 12.25", today = fixedToday))
        assertEquals(
            LocalDate.of(2027, 5, 31),
            ExpiryDateParser.parse("TOTAL $12.25 BEST BY 05/2027", today = fixedToday)?.date,
        )
        assertNull(ExpiryDateParser.parse("NOT A DATE XYZ", today = fixedToday))
        assertNull(ExpiryDateParser.parse("   ", today = fixedToday))
    }

    @Test
    fun expiryDateParser_matchingTokenIndicesFindsKeywordAndDateTokens() {
        val parsed = ExpiryDateParser.parse("EXP 15 03 27", today = fixedToday)
        val tokens =
            listOf(
                OcrTokenBox("ORGANIC"),
                OcrTokenBox("EXP"),
                OcrTokenBox("15"),
                OcrTokenBox("03"),
                OcrTokenBox("27"),
                OcrTokenBox("LOT99"),
            )
        val matched = ExpiryDateParser.matchingTokenIndices(tokens, parsed)
        assertEquals(setOf(1, 2, 3, 4), matched)
        assertTrue(ExpiryDateParser.matchingTokenIndices(tokens, null).isEmpty())
    }

    @Test
    fun freshnessCalculator_statusFifoUseWithinFreezerAndFraction() {
        val todayDay = fixedToday.toEpochDay()
        assertEquals(Freshness.EXPIRED, FreshnessCalculator.status(-1))
        assertEquals(Freshness.URGENT, FreshnessCalculator.status(0))
        assertEquals(Freshness.URGENT, FreshnessCalculator.status(2))
        assertEquals(Freshness.SOON, FreshnessCalculator.status(3))
        assertEquals(Freshness.SOON, FreshnessCalculator.status(7))
        assertEquals(Freshness.FRESH, FreshnessCalculator.status(8))

        val later = PantryItem(id = 1, name = "Rice", addedDay = todayDay - 5, expiresDay = todayDay + 10)
        val tieNewerAdded = PantryItem(id = 2, name = "Yogurt", addedDay = todayDay - 1, expiresDay = todayDay + 2)
        val tieOlderAdded = PantryItem(id = 3, name = "Milk", addedDay = todayDay - 3, expiresDay = todayDay + 2)
        val consumed =
            PantryItem(
                id = 4,
                name = "Old Dip",
                addedDay = todayDay - 4,
                expiresDay = todayDay,
                consumedAt = 123L,
            )

        val fifo = FreshnessCalculator.fifo(listOf(later, tieNewerAdded, tieOlderAdded))
        assertEquals(listOf(3L, 2L, 1L), fifo.map { it.id })

        val urgent = FreshnessCalculator.useWithin(listOf(later, tieNewerAdded, tieOlderAdded, consumed), 2, todayDay)
        assertEquals(listOf(3L, 2L), urgent.map { it.id })

        val frozenFuture = FreshnessCalculator.moveToFreezer(tieOlderAdded, today = todayDay)
        assertEquals(StorageZone.FREEZER, frozenFuture.zone)
        assertEquals(todayDay + 2 + 30, frozenFuture.expiresDay)

        val expired = PantryItem(id = 5, name = "Berries", addedDay = todayDay - 10, expiresDay = todayDay - 2)
        val frozenExpired = FreshnessCalculator.moveToFreezer(expired, today = todayDay)
        assertEquals(StorageZone.FREEZER, frozenExpired.zone)
        assertEquals(todayDay + 30, frozenExpired.expiresDay)

        val tenDayItem = PantryItem(id = 6, name = "Juice", addedDay = todayDay, expiresDay = todayDay + 10)
        assertEquals(1f, FreshnessCalculator.remainingFraction(tenDayItem, todayDay - 2), 0.001f)
        assertEquals(0.5f, FreshnessCalculator.remainingFraction(tenDayItem, todayDay + 5), 0.001f)
        assertEquals(0f, FreshnessCalculator.remainingFraction(tenDayItem, todayDay + 12), 0.001f)
    }

    @Test
    fun staplesCatalog_longestKeywordFreezerScalingAndSuggestMatches() {
        val catalog =
            StaplesCatalog(
                listOf(
                    StapleEntry("Milk", listOf("milk"), StorageZone.FRIDGE, 7, "Dairy"),
                    StapleEntry("Almond Milk", listOf("almond milk"), StorageZone.FRIDGE, 10, "Dairy"),
                    StapleEntry("Oat Milk", listOf("oat milk"), StorageZone.FRIDGE, 10, "Dairy"),
                    StapleEntry("Milk Chocolate", listOf("milk chocolate"), StorageZone.PANTRY, 180, "Snacks"),
                    StapleEntry("Chicken Breast", listOf("chicken"), StorageZone.FRIDGE, 2, "Meat"),
                ),
            )

        assertEquals("Almond Milk", catalog.lookup("Organic Almond Milk")?.name)
        assertEquals("Milk", catalog.lookup("Whole Milk")?.name)
        assertNull(catalog.lookup("   "))

        assertEquals(7, catalog.estimateDays("Whole Milk", StorageZone.FRIDGE))
        assertEquals(42, catalog.estimateDays("Whole Milk", StorageZone.FREEZER))
        assertEquals(2, catalog.estimateDays("Whole Milk", StorageZone.PANTRY))
        assertEquals(StorageZone.PANTRY.defaultShelfLifeDays, catalog.estimateDays("Cumin", StorageZone.PANTRY))

        val matches = catalog.suggestMatches("milk")
        assertEquals(listOf("Milk", "Milk Chocolate", "Almond Milk", "Oat Milk"), matches.map { it.name })
        assertTrue(catalog.suggestMatches("m").isEmpty())
    }

    @Test
    fun receiptParser_parsesDemoAndAbbreviatedLinesAndSkipsTotalsAndLoyalty() {
        val catalog = testCatalog()
        val demoParsed = ReceiptParser.parse(DemoBench.demoReceipt, catalog)
        val demoNames = demoParsed.map { it.name }
        assertTrue(demoNames.contains("Whole Milk"))
        assertTrue(demoNames.contains("Large Eggs"))
        assertFalse(demoNames.any { it.contains("TOTAL", ignoreCase = true) })
        assertFalse(demoNames.any { it.contains("TAX", ignoreCase = true) })
        assertFalse(demoNames.any { it.contains("VISA", ignoreCase = true) })

        val abbreviatedReceipt =
            """
            CORNER MARKET
            2x WHL MLK 1GAL        7.78
            CHKN BRST              8.72
            GRK YGT                5.49
            LOYALTY SAVINGS        1.50
            SUBTOTAL              20.49
            TAX                    0.00
            TOTAL                 20.49
            VISA ****9999
            """.trimIndent()
        val lines = ReceiptParser.parse(abbreviatedReceipt, catalog)
        assertEquals(3, lines.size)
        assertEquals("Whole Milk", lines[0].name)
        assertEquals(2, lines[0].quantity)
        assertEquals(StorageZone.FRIDGE, lines[0].zone)
        assertEquals("Chicken Breast", lines[1].name)
        assertEquals(1, lines[1].quantity)
        assertEquals("Greek Yogurt", lines[2].name)
    }

    @Test
    fun rescueChef_prefersUrgentReturnsEmptyWhenNoFoodAndSuggestsSubstitutions() {
        val todayDay = fixedToday.toEpochDay()
        assertNull(RescueChef.plan(emptyList(), todayDay))

        val consumedOnly =
            listOf(
                PantryItem(id = 1, name = "Milk", addedDay = todayDay - 2, expiresDay = todayDay, consumedAt = 1L),
            )
        assertNull(RescueChef.plan(consumedOnly, todayDay))

        val urgentMilk =
            PantryItem(
                id = 2,
                name = "Whole Milk",
                zone = StorageZone.FRIDGE,
                addedDay = todayDay - 5,
                expiresDay = todayDay + 1,
                category = "Dairy",
            )
        val laterRice =
            PantryItem(
                id = 3,
                name = "Basmati Rice",
                zone = StorageZone.PANTRY,
                addedDay = todayDay - 1,
                expiresDay = todayDay + 60,
                category = "Grains",
            )

        val plan = RescueChef.plan(listOf(laterRice, urgentMilk), todayDay)
        assertNotNull(plan)
        assertEquals(listOf("Whole Milk"), plan?.usedItems)
        assertTrue(plan?.summary?.contains("48h") == true)
        assertTrue(plan?.substitutions?.any { it.contains("egg", ignoreCase = true) } == true)
    }

    @Test
    fun rescueChef_suggestPlansRanksUrgentSupportsFiltersAndSubstitutions() {
        val todayDay = fixedToday.toEpochDay()
        val urgentSpinach =
            PantryItem(
                id = 10,
                name = "Spinach",
                zone = StorageZone.FRIDGE,
                addedDay = todayDay - 4,
                expiresDay = todayDay + 1,
                category = "Produce",
            )
        val urgentTomato =
            PantryItem(
                id = 11,
                name = "Tomatoes",
                zone = StorageZone.PANTRY,
                addedDay = todayDay - 3,
                expiresDay = todayDay + 2,
                category = "Produce",
            )
        val distantBeans =
            PantryItem(
                id = 12,
                name = "Black Beans",
                zone = StorageZone.PANTRY,
                addedDay = todayDay - 1,
                expiresDay = todayDay + 90,
                category = "Canned",
            )
        val items = listOf(distantBeans, urgentSpinach, urgentTomato)

        val quickPlans = RescueChef.suggestPlans(items, todayDay, filter = ChefFilter.QUICK)
        assertTrue(quickPlans.isNotEmpty())
        assertTrue(quickPlans.all { ChefFilter.QUICK in it.tags })
        assertTrue(quickPlans.first().usedItems.containsAll(listOf("Spinach", "Tomatoes")))
        assertFalse(quickPlans.first().usedItems.contains("Black Beans"))

        val vegPlans = RescueChef.suggestPlans(items, todayDay, filter = ChefFilter.VEGETARIAN)
        assertTrue(vegPlans.isNotEmpty())
        assertTrue(vegPlans.all { ChefFilter.VEGETARIAN in it.tags })

        val onePanPlans = RescueChef.suggestPlans(items, todayDay, filter = ChefFilter.ONE_PAN)
        assertTrue(onePanPlans.isNotEmpty())
        assertTrue(onePanPlans.all { ChefFilter.ONE_PAN in it.tags })
        assertTrue(onePanPlans.any { it.substitutions.isNotEmpty() })
    }

    @Test
    fun batchVisionParser_deduplicatesManualListAndMatchesOcrFrameStaples() {
        val catalog = testCatalog()
        val manual =
            BatchVisionParser.fromManualList(
                text = "Whole Milk, whole milk\nGreek Yogurt; Bread",
                zone = StorageZone.FRIDGE,
                catalog = catalog,
            )
        assertEquals(listOf("Whole Milk", "Greek Yogurt", "Bread"), manual.map { it.name })
        assertEquals(7, manual[0].shelfLifeDays)
        assertEquals("Dairy", manual[0].category)
        assertEquals("General", manual[2].category)

        val ocrText = "NOISE 123\nORGANIC WHOLE MILK\nBABY SPINACH, XY\n"
        val ocrItems = BatchVisionParser.fromOcrFrame(ocrText, catalog, fallbackZone = StorageZone.FREEZER)
        assertEquals(listOf("Whole Milk", "Spinach"), ocrItems.map { it.name })
        assertTrue(ocrItems.all { it.zone == StorageZone.FREEZER })
        assertEquals(42, ocrItems[0].shelfLifeDays)
        assertTrue(BatchVisionParser.fromOcrFrame("   ", catalog).isEmpty())
    }

    @Test
    fun exportCodec_roundTripsJsonCsvBomCrlfSkipsMalformedAndFormatsGrocery() {
        val todayDay = fixedToday.toEpochDay()
        val specialItem =
            PantryItem(
                id = 1,
                name = "Cheese, \"Aged\" Cheddar",
                barcode = "0012345678901",
                zone = StorageZone.FRIDGE,
                quantity = 2,
                addedDay = todayDay - 2,
                expiresDay = todayDay + 14,
                category = "Dairy",
                consumedAt = null,
            )
        val consumedItem =
            PantryItem(
                id = 2,
                name = "Oats",
                barcode = null,
                zone = StorageZone.PANTRY,
                quantity = 1,
                addedDay = todayDay - 10,
                expiresDay = todayDay + 90,
                category = "Grains",
                consumedAt = 9999L,
            )
        val snapshot =
            BackupSnapshot(
                version = 1,
                items = listOf(specialItem, consumedItem),
                grocery = listOf(GroceryEntry(id = 1, name = "Butter", zone = StorageZone.FRIDGE)),
                barcodes = listOf(BarcodeMemory("0012345678901", specialItem.name, StorageZone.FRIDGE, 16, "Dairy")),
            )

        assertEquals(snapshot, ExportCodec.fromJson(ExportCodec.toJson(snapshot)))

        val bomCrlfCsv = "\uFEFF" + ExportCodec.toCsv(listOf(specialItem, consumedItem)).replace("\n", "\r\n")
        val decodedCsv = ExportCodec.fromCsv(bomCrlfCsv)
        assertEquals(2, decodedCsv.size)
        assertEquals(specialItem.name, decodedCsv[0].name)
        assertEquals(specialItem.barcode, decodedCsv[0].barcode)
        assertEquals(specialItem.zone, decodedCsv[0].zone)
        assertEquals(specialItem.quantity, decodedCsv[0].quantity)
        assertEquals(specialItem.addedDay, decodedCsv[0].addedDay)
        assertEquals(specialItem.expiresDay, decodedCsv[0].expiresDay)
        assertEquals(specialItem.category, decodedCsv[0].category)
        assertNull(decodedCsv[0].consumedAt)
        assertNotNull(decodedCsv[1].consumedAt)

        val dirtyCsv =
            """
            name,barcode,zone,quantity,added,expires,category,consumed
            ,123,FRIDGE,1,2026-11-30,2026-12-05,Dairy,no
            TooFewColumns,FRIDGE
            BadDate,,FRIDGE,1,not-a-date,2026-12-05,Dairy,no
            Valid Apples,,FRIDGE,3,2026-11-30,2026-12-10,Produce,no
            """.trimIndent()
        val validOnly = ExportCodec.fromCsv(dirtyCsv)
        assertEquals(listOf("Valid Apples"), validOnly.map { it.name })

        val groceryText =
            ExportCodec.groceryToText(
                listOf(
                    GroceryEntry(id = 1, name = "Whole Milk", zone = StorageZone.FRIDGE, checked = false),
                    GroceryEntry(id = 2, name = "Rolled Oats", zone = StorageZone.PANTRY, checked = true),
                ),
            )
        assertEquals("[ ] Whole Milk (Fridge)\n[x] Rolled Oats (Pantry)", groceryText)
    }
}
