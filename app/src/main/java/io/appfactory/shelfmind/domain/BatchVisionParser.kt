package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.StorageZone

data class BatchCandidate(
    val name: String,
    val zone: StorageZone,
    val shelfLifeDays: Int,
    val category: String,
    val selected: Boolean = true,
)

/**
 * Extracts multiple grocery/pantry items from OCR text or comma/newline lists
 * and estimates zone-aware shelf life from [StaplesCatalog].
 */
object BatchVisionParser {
    fun fromManualList(text: String, zone: StorageZone, catalog: StaplesCatalog): List<BatchCandidate> = text
        .split('\n', ',', ';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .map { name ->
            val staple = catalog.lookup(name)
            BatchCandidate(
                name = name,
                zone = zone,
                shelfLifeDays = catalog.estimateDays(name, zone),
                category = staple?.category ?: "General",
            )
        }

    fun fromOcrFrame(
        rawText: String,
        catalog: StaplesCatalog,
        fallbackZone: StorageZone? = null,
    ): List<BatchCandidate> {
        if (rawText.isBlank()) return emptyList()
        val matched = mutableListOf<BatchCandidate>()
        val seen = mutableSetOf<String>()
        rawText
            .lines()
            .flatMap { it.split(',', ';') }
            .map { it.trim() }
            .filter { it.length >= MIN_LINE_LEN }
            .forEach { fragment ->
                val staple = catalog.lookup(fragment)
                if (staple != null && seen.add(staple.name.lowercase())) {
                    val zone = fallbackZone ?: staple.zone
                    matched +=
                        BatchCandidate(
                            name = staple.name,
                            zone = zone,
                            shelfLifeDays = catalog.estimateDays(staple.name, zone),
                            category = staple.category,
                        )
                }
            }
        return matched
    }

    private const val MIN_LINE_LEN = 3
}
