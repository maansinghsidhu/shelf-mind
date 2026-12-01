package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.StapleEntry
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.serialization.json.Json

/** Bundled common-staples dictionary + zone-aware shelf-life estimator (fully offline). */
class StaplesCatalog(val entries: List<StapleEntry>) {
    fun lookup(name: String): StapleEntry? {
        val needle = name.trim().lowercase()
        if (needle.isEmpty()) return null
        return entries
            .mapNotNull { e ->
                val best = e.keywords.filter { needle.contains(it.lowercase()) }.maxOfOrNull { it.length }
                best?.let { e to it }
            }.maxByOrNull { it.second }
            ?.first
    }

    /** Suggests matching staple entries for live autocomplete while typing an item name. */
    fun suggestMatches(query: String, limit: Int = DEFAULT_SUGGEST_LIMIT): List<StapleEntry> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return entries
            .filter { e ->
                e.name.lowercase().contains(q) || e.keywords.any { it.lowercase().contains(q) }
            }.sortedBy { e -> if (e.name.lowercase().startsWith(q)) 0 else 1 }
            .take(limit)
    }

    /**
     * Estimates shelf life in days for [name] stored in [zone]. A staple known for another zone is scaled:
     * freezing multiplies life, fridge/pantry conversions use conservative ratios.
     */
    fun estimateDays(name: String, zone: StorageZone): Int {
        val staple = lookup(name) ?: return zone.defaultShelfLifeDays
        return when {
            staple.zone == zone -> staple.shelfLifeDays
            zone == StorageZone.FREEZER -> (staple.shelfLifeDays * FREEZE_FACTOR).coerceAtMost(MAX_FROZEN_DAYS)
            staple.zone == StorageZone.FREEZER -> zone.defaultShelfLifeDays
            zone == StorageZone.PANTRY -> maxOf(1, staple.shelfLifeDays / PANTRY_DIVISOR)
            else -> staple.shelfLifeDays
        }
    }

    companion object {
        private const val FREEZE_FACTOR = 6
        private const val MAX_FROZEN_DAYS = 365
        private const val PANTRY_DIVISOR = 3
        private const val DEFAULT_SUGGEST_LIMIT = 5
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): StaplesCatalog = StaplesCatalog(json.decodeFromString<List<StapleEntry>>(text))
    }
}
