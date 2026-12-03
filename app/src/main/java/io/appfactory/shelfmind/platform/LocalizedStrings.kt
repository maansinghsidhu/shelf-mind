package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.shelfmind.R

object LocalizedStrings {
    private val CATEGORY_RES_MAP: Map<String, Int> =
        mapOf(
            "General" to R.string.category_general,
            "Produce" to R.string.category_produce,
            "Dairy" to R.string.category_dairy,
            "Eggs" to R.string.category_eggs,
            "Bakery" to R.string.category_bakery,
            "Frozen" to R.string.category_frozen,
            "Grains" to R.string.category_grains,
            "Meat" to R.string.category_meat,
            "Seafood" to R.string.category_seafood,
            "Canned" to R.string.category_canned,
            "Condiments" to R.string.category_condiments,
            "Snacks" to R.string.category_snacks,
            "Spices" to R.string.category_spices,
            "Beverages" to R.string.category_beverages,
            "Leftovers" to R.string.category_leftovers,
        )

    fun localizedContext(context: Context): Context = AppLocaleManager.wrapContext(context)

    fun get(context: Context, @StringRes id: Int, vararg args: Any): String =
        localizedContext(context).getString(id, *args)

    fun describeFreshness(context: Context, daysLeft: Long): String = when {
        daysLeft < -1L -> context.getString(R.string.freshness_expired_days_ago_format, -daysLeft)
        daysLeft == -1L -> context.getString(R.string.freshness_expired_yesterday)
        daysLeft == 0L -> context.getString(R.string.freshness_use_today)
        daysLeft == 1L -> context.getString(R.string.freshness_tomorrow)
        else -> context.getString(R.string.freshness_days_left_format, daysLeft)
    }

    @StringRes
    fun categoryLabelRes(category: String): Int? = CATEGORY_RES_MAP[category.trim()]
}
