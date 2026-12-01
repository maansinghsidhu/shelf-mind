package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.Freshness
import io.appfactory.shelfmind.domain.model.FreshnessBucket
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import java.time.LocalDate

/** Pure freshness math used by the arc meter, the FIFO timeline, notifications, and the Glance widget. */
object FreshnessCalculator {
    const val URGENT_DAYS = 2
    const val SOON_DAYS = 7
    const val FREEZER_EXTENSION_DAYS = 30
    const val MIN_SAFE_EPOCH_DAY = -365_000L
    const val MAX_SAFE_EPOCH_DAY = 365_000L

    fun today(): Long = LocalDate.now().toEpochDay()

    fun safeDate(epochDay: Long): LocalDate =
        LocalDate.ofEpochDay(epochDay.coerceIn(MIN_SAFE_EPOCH_DAY, MAX_SAFE_EPOCH_DAY))

    fun daysLeft(item: PantryItem, today: Long = today()): Long = item.expiresDay - today

    fun status(daysLeft: Long): Freshness = when {
        daysLeft < 0 -> Freshness.EXPIRED
        daysLeft <= URGENT_DAYS -> Freshness.URGENT
        daysLeft <= SOON_DAYS -> Freshness.SOON
        else -> Freshness.FRESH
    }

    fun bucket(daysLeft: Long): FreshnessBucket = when {
        daysLeft <= 0 -> FreshnessBucket.USE_TODAY
        daysLeft <= URGENT_DAYS -> FreshnessBucket.NEXT_48H
        daysLeft <= SOON_DAYS -> FreshnessBucket.THIS_WEEK
        else -> FreshnessBucket.FRESH
    }

    /** 1.0 = just stocked, 0.0 = expired. */
    fun remainingFraction(item: PantryItem, today: Long = today()): Float {
        val total = (item.expiresDay - item.addedDay).coerceAtLeast(1)
        return ((item.expiresDay - today).toFloat() / total).coerceIn(0f, 1f)
    }

    /** FIFO: soonest expiry first, then oldest stocked. */
    fun fifo(items: List<PantryItem>): List<PantryItem> =
        items.sortedWith(compareBy({ it.expiresDay }, { it.addedDay }, { it.id }))

    fun useWithin(items: List<PantryItem>, days: Int, today: Long = today()): List<PantryItem> =
        fifo(items.filter { it.consumedAt == null && daysLeft(it, today) <= days })

    fun describe(daysLeft: Long): String = when {
        daysLeft < -1 -> "Expired ${-daysLeft} days ago"
        daysLeft == -1L -> "Expired yesterday"
        daysLeft == 0L -> "Use today"
        daysLeft == 1L -> "Tomorrow"
        else -> "$daysLeft days left"
    }

    /** Re-freezing extends the remaining life by [extraDays] from today (or from expiry if still in the future). */
    fun moveToFreezer(item: PantryItem, extraDays: Int = FREEZER_EXTENSION_DAYS, today: Long = today()): PantryItem =
        item.copy(
            zone = StorageZone.FREEZER,
            expiresDay = maxOf(item.expiresDay, today) + extraDays,
        )
}
