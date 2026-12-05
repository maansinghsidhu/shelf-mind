package io.appfactory.shelfmind.domain

import android.content.Context
import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.serialization.json.Json
import java.time.LocalDate

/** JSON + RFC-4180 CSV export/import with bounds validation so users safely own their data. */
object ExportCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }
    private const val CSV_HEADER = "name,barcode,zone,quantity,added,expires,category,consumed"
    private const val UTF8_BOM = "\uFEFF"

    fun isCsvContent(text: String): Boolean {
        val header = text.removePrefix(UTF8_BOM).trimStart().lineSequence().firstOrNull().orEmpty()
        return header.startsWith("name,", ignoreCase = true)
    }

    fun toJson(snapshot: BackupSnapshot): String = json.encodeToString(BackupSnapshot.serializer(), snapshot)

    fun fromJson(text: String): BackupSnapshot {
        val cleaned = text.removePrefix(UTF8_BOM).trim()
        require(cleaned.isNotEmpty()) { "Empty JSON backup" }
        val raw = json.decodeFromString(BackupSnapshot.serializer(), cleaned)
        return BackupSnapshot(
            version = raw.version,
            items =
            raw.items
                .filter { it.name.isNotBlank() }
                .map { item ->
                    item.copy(
                        name = item.name.trim().take(MAX_NAME_LEN),
                        barcode = item.barcode?.trim()?.take(MAX_BARCODE_LEN)?.ifBlank { null },
                        quantity = item.quantity.coerceIn(1, MAX_QUANTITY),
                        addedDay = item.addedDay.coerceIn(
                            FreshnessCalculator.MIN_SAFE_EPOCH_DAY,
                            FreshnessCalculator.MAX_SAFE_EPOCH_DAY,
                        ),
                        expiresDay = item.expiresDay.coerceIn(
                            FreshnessCalculator.MIN_SAFE_EPOCH_DAY,
                            FreshnessCalculator.MAX_SAFE_EPOCH_DAY,
                        ),
                        category = item.category.trim().take(MAX_CATEGORY_LEN).ifBlank { "General" },
                    )
                },
            grocery =
            raw.grocery
                .filter { it.name.isNotBlank() }
                .map { entry -> entry.copy(name = entry.name.trim().take(MAX_NAME_LEN)) },
            barcodes =
            raw.barcodes
                .filter { it.barcode.isNotBlank() && it.name.isNotBlank() }
                .map { mem ->
                    mem.copy(
                        barcode = mem.barcode.trim().take(MAX_BARCODE_LEN),
                        name = mem.name.trim().take(MAX_NAME_LEN),
                        shelfLifeDays = mem.shelfLifeDays.coerceIn(1, MAX_SHELF_DAYS),
                        category = mem.category.trim().take(MAX_CATEGORY_LEN).ifBlank { "General" },
                    )
                },
        )
    }

    fun toCsv(items: List<PantryItem>): String = buildString {
        appendLine(CSV_HEADER)
        items.forEach { i ->
            appendLine(
                listOf(
                    i.name,
                    i.barcode.orEmpty(),
                    i.zone.name,
                    i.quantity.toString(),
                    FreshnessCalculator.safeDate(i.addedDay).toString(),
                    FreshnessCalculator.safeDate(i.expiresDay).toString(),
                    i.category,
                    if (i.consumedAt != null) "yes" else "no",
                ).joinToString(",") { esc(it) },
            )
        }
    }

    fun fromCsv(text: String): List<PantryItem> {
        val normalized = text.removePrefix(UTF8_BOM).replace("\r\n", "\n").replace("\r", "\n")
        val records = parseCsvRecords(normalized)
        val rows =
            if (records.firstOrNull()?.firstOrNull()?.equals("name", ignoreCase = true) == true) {
                records.drop(1)
            } else {
                records
            }
        return rows.mapNotNull { fields -> parseCsvRow(fields) }
    }

    private fun parseCsvRow(fields: List<String>): PantryItem? {
        if (fields.size < MIN_FIELDS || fields[0].isBlank()) return null
        return runCatching {
            val cleanName = fields[0].trim().take(MAX_NAME_LEN)
            if (cleanName.isBlank()) return@runCatching null
            PantryItem(
                name = cleanName,
                barcode = fields[1].trim().take(MAX_BARCODE_LEN).ifBlank { null },
                zone = StorageZone.fromRaw(fields[2]),
                quantity = fields[3].trim().toIntOrNull()?.coerceIn(1, MAX_QUANTITY) ?: 1,
                addedDay = LocalDate.parse(fields[4].trim()).toEpochDay().coerceIn(
                    FreshnessCalculator.MIN_SAFE_EPOCH_DAY,
                    FreshnessCalculator.MAX_SAFE_EPOCH_DAY,
                ),
                expiresDay = LocalDate.parse(fields[5].trim()).toEpochDay().coerceIn(
                    FreshnessCalculator.MIN_SAFE_EPOCH_DAY,
                    FreshnessCalculator.MAX_SAFE_EPOCH_DAY,
                ),
                category = fields[6].trim().take(MAX_CATEGORY_LEN).ifBlank { "General" },
                consumedAt =
                if (fields.getOrNull(CONSUMED_INDEX)?.trim()?.equals("yes", true) == true) {
                    System.currentTimeMillis()
                } else {
                    null
                },
            )
        }.getOrNull()
    }

    fun groceryToText(entries: List<GroceryEntry>): String = entries.joinToString("\n") { e ->
        val mark = if (e.checked) "[x]" else "[ ]"
        "$mark ${e.name} (${e.zone.label})"
    }

    fun groceryToText(context: Context, entries: List<GroceryEntry>): String = entries.joinToString("\n") { e ->
        val mark = if (e.checked) "[x]" else "[ ]"
        "$mark ${e.name} (${context.getString(e.zone.labelRes)})"
    }

    fun groceryToCsv(entries: List<GroceryEntry>): String = entries.joinToString("\n") { esc(it.name) }

    private fun esc(v: String): String = if (v.any { it in CSV_SPECIAL_CHARS }) {
        "\"${v.replace("\"", "\"\"")}\""
    } else {
        v
    }

    /** Stateful RFC-4180 parser preserving quoted newlines inside fields. */
    private fun parseCsvRecords(input: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '"') {
                val isEscaped = isEscapedQuote(input, i, inQuotes)
                if (isEscaped) cell.append('"') else inQuotes = !inQuotes
                if (isEscaped) i++
            } else if (!inQuotes && c == ',') {
                commitCsvCell(currentRow, cell)
            } else if (!inQuotes && c == '\n') {
                commitCsvCell(currentRow, cell)
                flushCsvRow(currentRow, records)
            } else {
                cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            commitCsvCell(currentRow, cell)
            flushCsvRow(currentRow, records)
        }
        return records
    }

    private const val MIN_FIELDS = 7
    private const val CONSUMED_INDEX = 7
    private const val MAX_NAME_LEN = 160
    private const val MAX_BARCODE_LEN = 64
    private const val MAX_CATEGORY_LEN = 64
    private const val MAX_QUANTITY = 999
    private const val MAX_SHELF_DAYS = 3_650
}

private val CSV_SPECIAL_CHARS = charArrayOf(',', '"', '\n', '\r')

private fun isEscapedQuote(input: String, index: Int, inQuotes: Boolean): Boolean =
    inQuotes && input.getOrNull(index + 1) == '"'

private fun commitCsvCell(row: MutableList<String>, cell: StringBuilder) {
    row += cell.toString()
    cell.clear()
}

private fun flushCsvRow(row: MutableList<String>, records: MutableList<List<String>>) {
    if (row.any { it.isNotBlank() }) records += row.toList()
    row.clear()
}
