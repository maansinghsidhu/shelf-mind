package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExportAndSafetyDomainTest {
    private val fixedToday = LocalDate.of(2026, 11, 30)

    @Test
    fun exportCodec_csvRoundTripPreservesQuotedCommasQuotesAndNewlines() {
        val todayDay = fixedToday.toEpochDay()
        val item =
            PantryItem(
                id = 10L,
                name = "Jam, \"Wild\"\nBerry",
                barcode = "0011223344556",
                zone = StorageZone.PANTRY,
                quantity = 3,
                addedDay = todayDay - 1,
                expiresDay = todayDay + 30,
                category = "Spreads,\n\"Sweet\"",
                consumedAt = null,
            )

        val csv = ExportCodec.toCsv(listOf(item))
        val decoded = ExportCodec.fromCsv(csv)

        assertEquals(1, decoded.size)
        val restored = decoded.single()
        assertEquals(item.name, restored.name)
        assertEquals(item.barcode, restored.barcode)
        assertEquals(item.zone, restored.zone)
        assertEquals(item.quantity, restored.quantity)
        assertEquals(item.addedDay, restored.addedDay)
        assertEquals(item.expiresDay, restored.expiresDay)
        assertEquals(item.category, restored.category)
        assertNull(restored.consumedAt)
    }

    @Test
    fun exportCodec_isCsvContentHandlesBomWhitespaceCaseAndRejectsJson() {
        assertTrue(ExportCodec.isCsvContent("\uFEFF  \n\tNAME,zone,quantity\nOats,PANTRY,1"))
        assertTrue(ExportCodec.isCsvContent("name,barcode,zone,quantity,added,expires,category,consumed"))
        assertFalse(ExportCodec.isCsvContent("""{"schemaVersion":1,"items":[]}"""))
        assertFalse(ExportCodec.isCsvContent("   \n  {\"version\":1,\"items\":[]}"))
        assertFalse(ExportCodec.isCsvContent("   "))
    }

    @Test
    fun exportCodec_fromJsonClampsExtremeDatesAndQuantitiesAndFailsSafely() {
        val rawJson =
            """
            {
              "version": 1,
              "items": [
                {
                  "id": 1,
                  "name": "  Ancient Honey  ",
                  "barcode": "   ",
                  "zone": "PANTRY",
                  "quantity": 0,
                  "addedDay": -999999999,
                  "expiresDay": 999999999,
                  "category": "  "
                },
                {
                  "id": 2,
                  "name": "Frozen Peas",
                  "zone": "FREEZER",
                  "quantity": -5,
                  "addedDay": 20000,
                  "expiresDay": 20090,
                  "category": "Frozen"
                },
                {
                  "id": 3,
                  "name": "   ",
                  "zone": "FRIDGE",
                  "quantity": 1,
                  "addedDay": 20000,
                  "expiresDay": 20005,
                  "category": "Dairy"
                }
              ],
              "barcodes": [
                {
                  "barcode": "0099887766554",
                  "name": "Honey",
                  "zone": "PANTRY",
                  "shelfLifeDays": 0,
                  "category": ""
                }
              ]
            }
            """.trimIndent()

        val snapshot = ExportCodec.fromJson(rawJson)
        assertEquals(2, snapshot.items.size)
        val first = snapshot.items[0]
        assertEquals("Ancient Honey", first.name)
        assertNull(first.barcode)
        assertEquals(1, first.quantity)
        assertEquals(FreshnessCalculator.MIN_SAFE_EPOCH_DAY, first.addedDay)
        assertEquals(FreshnessCalculator.MAX_SAFE_EPOCH_DAY, first.expiresDay)
        assertEquals("General", first.category)
        assertEquals(1, snapshot.items[1].quantity)
        assertEquals(1, snapshot.barcodes.single().shelfLifeDays)
        assertEquals("General", snapshot.barcodes.single().category)

        assertTrue(runCatching { ExportCodec.fromJson("   ") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { ExportCodec.fromJson("{not-json") }.exceptionOrNull() is SerializationException)
    }

    @Test
    fun freshnessCalculator_safeDateClampsExtremeLongsWithoutThrowing() {
        val maxDate = FreshnessCalculator.safeDate(Long.MAX_VALUE)
        val minDate = FreshnessCalculator.safeDate(Long.MIN_VALUE)

        assertEquals(LocalDate.ofEpochDay(FreshnessCalculator.MAX_SAFE_EPOCH_DAY), maxDate)
        assertEquals(LocalDate.ofEpochDay(FreshnessCalculator.MIN_SAFE_EPOCH_DAY), minDate)
    }

    @Test
    fun exportCodec_capsOversizedNamesAndQuantities() {
        val hugeName = "OatMilk".repeat(60)
        val rawJson =
            """
            {
              "version": 1,
              "items": [
                {
                  "id": 1,
                  "name": "$hugeName",
                  "zone": "FRIDGE",
                  "quantity": 9999999,
                  "addedDay": 20000,
                  "expiresDay": 20005,
                  "category": "${"Dairy".repeat(30)}"
                }
              ]
            }
            """.trimIndent()
        val snap = ExportCodec.fromJson(rawJson)
        val item = snap.items.single()
        assertEquals(160, item.name.length)
        assertEquals(999, item.quantity)
        assertEquals(64, item.category.length)
    }
}
