package io.appfactory.shelfmind.domain

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone

/** Demo Barcode/Expiry Bench fixtures and sample kitchen items so every flow works without a camera. */
object DemoBench {
    data class DemoBarcode(val code: String, val name: String) {
        @get:StringRes
        val nameRes: Int
            get() = when (code) {
                "0041220576463" -> R.string.demo_barcode_whole_milk
                "0070470003764" -> R.string.demo_barcode_greek_yogurt
                "0021130126026" -> R.string.demo_barcode_large_eggs
                "0073731001394" -> R.string.demo_barcode_sourdough_bread
                "0016000275683" -> R.string.demo_barcode_rolled_oats
                else -> R.string.demo_barcode_whole_milk
            }
    }

    @StringRes
    fun haulPresetLabelRes(label: String): Int? = when (label) {
        "Dairy Run" -> R.string.haul_preset_dairy_run
        "Produce Bag" -> R.string.haul_preset_produce_bag
        "Freezer Restock" -> R.string.haul_preset_freezer_restock
        else -> null
    }

    val barcodes =
        listOf(
            DemoBarcode("0041220576463", "Whole Milk"),
            DemoBarcode("0070470003764", "Greek Yogurt"),
            DemoBarcode("0021130126026", "Large Eggs"),
            DemoBarcode("0073731001394", "Sourdough Bread"),
            DemoBarcode("0016000275683", "Rolled Oats"),
        )

    val expirySamples =
        listOf(
            "BEST BY 12 JAN 2027",
            "EXP 03/15/2027",
            "MHD 15.03.2027",
            "BB 2027-04-02",
            "USE BY 30NOV27",
        )

    val haulPresets =
        listOf(
            "Dairy Run" to "Whole Milk, Greek Yogurt, Cheddar Cheese, Butter",
            "Produce Bag" to "Spinach, Tomatoes, Avocados, Lemons, Garlic",
            "Freezer Restock" to "Frozen Peas, Frozen Blueberries, Chicken Breast, Salmon Fillets",
        )

    val demoReceipt =
        """
        GREEN GROCER MARKET
        WHOLE MILK 1GAL        3.89
        LARGE EGGS 12CT        4.49
        SPINACH BABY 5OZ       2.99
        CHICKEN BREAST         8.72
        SOURDOUGH BREAD        4.25
        FROZEN PEAS            1.99
        BASMATI RICE 2LB       3.49
        SUBTOTAL              25.82
        TAX                    0.00
        TOTAL                 25.82
        VISA ****1234
        """.trimIndent()

    fun lookupBarcode(code: String): DemoBarcode? = barcodes.firstOrNull { it.code == code }

    /** Creates an organic starter kitchen set spanning Use Today, Next 48h, This Week, and Fresh. */
    fun sampleKitchen(today: Long = FreshnessCalculator.today()): List<PantryItem> = listOf(
        PantryItem(
            name = "Baby Spinach",
            zone = StorageZone.FRIDGE,
            addedDay = today - 5,
            expiresDay = today,
            category = "Produce",
        ),
        PantryItem(
            name = "Whole Milk",
            barcode = "0041220576463",
            zone = StorageZone.FRIDGE,
            addedDay = today - 6,
            expiresDay = today + 1,
            category = "Dairy",
        ),
        PantryItem(
            name = "Large Eggs",
            barcode = "0021130126026",
            zone = StorageZone.FRIDGE,
            quantity = 12,
            addedDay = today - 12,
            expiresDay = today + 2,
            category = "Eggs",
        ),
        PantryItem(
            name = "Sourdough Loaf",
            barcode = "0073731001394",
            zone = StorageZone.PANTRY,
            addedDay = today - 2,
            expiresDay = today + 4,
            category = "Bakery",
        ),
        PantryItem(
            name = "Frozen Blueberries",
            zone = StorageZone.FREEZER,
            addedDay = today - 15,
            expiresDay = today + 120,
            category = "Frozen",
        ),
        PantryItem(
            name = "Rolled Oats",
            barcode = "0016000275683",
            zone = StorageZone.PANTRY,
            addedDay = today - 10,
            expiresDay = today + 180,
            category = "Grains",
        ),
    )

    fun sampleKitchen(context: Context, today: Long = FreshnessCalculator.today()): List<PantryItem> {
        val sampleNameRes =
            listOf(
                R.string.sample_item_baby_spinach,
                R.string.sample_item_whole_milk,
                R.string.sample_item_large_eggs,
                R.string.sample_item_sourdough_loaf,
                R.string.sample_item_frozen_blueberries,
                R.string.sample_item_rolled_oats,
            )
        return sampleKitchen(today).zip(sampleNameRes) { item, resId ->
            item.copy(name = context.getString(resId))
        }
    }
}
