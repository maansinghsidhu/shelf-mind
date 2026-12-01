package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.StorageZone

/** Parses supermarket receipt text into pantry candidates (Receipt-to-Pantry bulk importer). */
object ReceiptParser {
    data class ReceiptLine(
        val name: String,
        val zone: StorageZone,
        val shelfLifeDays: Int,
        val category: String,
        val quantity: Int = 1,
    )

    private val skip =
        Regex(
            """\b(SUBTOTAL|TOTAL|TAX|VISA|MASTERCARD|AMEX|CASH|CHANGE|BALANCE|THANK|SAVINGS|""" +
                """DEBIT|CARD|AMOUNT|ITEMS?|MARKET|STORE|RECEIPT|TENDER|DISCOUNT|LOYALTY)\b""",
        )
    private val priceTail = Regex("""\s+\$?\d+[.,]\d{2}\s*[A-Z]{0,2}$""")
    private val qtyPrefix = Regex("""^(\d+)\s*[X*]\s+""")
    private val sizeTail = Regex("""\s+\d+(\.\d+)?\s?(GAL|OZ|LB|LBS|CT|PK|KG|G|L|ML)\b""")
    private val abbreviations =
        mapOf(
            "WHL MLK" to "WHOLE MILK",
            "GRK YGT" to "GREEK YOGURT",
            "CHKN BRST" to "CHICKEN BREAST",
            "SRDGH" to "SOURDOUGH",
            "ORG" to "ORGANIC",
            "FRZ" to "FROZEN",
            "AVO" to "AVOCADOS",
            "TOM" to "TOMATOES",
        )

    fun parse(text: String, catalog: StaplesCatalog): List<ReceiptLine> = text
        .lines()
        .map { it.trim().uppercase() }
        .filter { it.isNotBlank() && !skip.containsMatchIn(it) && priceTail.containsMatchIn(it) }
        .mapNotNull { line -> parseLine(line, catalog) }

    private fun parseLine(line: String, catalog: StaplesCatalog): ReceiptLine? {
        val qtyMatch = qtyPrefix.find(line)
        val qty = qtyMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, MAX_QTY) ?: 1
        var cleaned = line.replace(qtyPrefix, "").replace(priceTail, "").replace(sizeTail, "").trim()
        abbreviations.forEach { (abbr, full) ->
            cleaned = cleaned.replace(Regex("""\b${Regex.escape(abbr)}\b"""), full)
        }
        if (cleaned.length < MIN_NAME_LEN || cleaned.all { it.isDigit() || !it.isLetter() }) return null
        val pretty =
            cleaned.lowercase().split(Regex("""\s+""")).joinToString(" ") { w ->
                w.replaceFirstChar { it.uppercase() }
            }
        val staple = catalog.lookup(cleaned)
        val zone = staple?.zone ?: StorageZone.PANTRY
        return ReceiptLine(
            name = pretty,
            zone = zone,
            shelfLifeDays = catalog.estimateDays(cleaned, zone),
            category = staple?.category ?: "General",
            quantity = qty,
        )
    }

    private const val MIN_NAME_LEN = 3
    private const val MAX_QTY = 24
}
