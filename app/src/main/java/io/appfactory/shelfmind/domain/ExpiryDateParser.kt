package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.OcrTokenBox
import java.time.DateTimeException
import java.time.LocalDate

data class ParsedExpiry(val date: LocalDate, val keyword: String?, val rawMatch: String)

private object DatePatternMatcher {
    private const val MONTHS = "JAN|FEB|MAR|APR|MAY|JUN|JUL|AUG|SEP|OCT|NOV|DEC"
    private val monthIndex = MONTHS.split("|").withIndex().associate { it.value to it.index + 1 }

    private val iso = Regex("""(?<![\d.$€£])(\d{4})[-/. ](\d{1,2})[-/. ](\d{1,2})(?![.\d])""")
    private val dayMonthName = Regex("""(\d{1,2})\s*[-/. ]?\s*($MONTHS)[A-Z]*\s*[-/., ]?\s*(\d{4}|\d{2})""")
    private val monthNameDay = Regex("""($MONTHS)[A-Z]*\s*(\d{1,2})\s*[,\-/ ]\s*(\d{4}|\d{2})""")
    private val monthNameYear = Regex("""($MONTHS)[A-Z]*[\s/.\-]*(\d{4}|\d{2})""")
    private val numeric = Regex("""(?<![\d.$€£])(\d{1,2})([/.\-])(\d{1,2})[/.\-](\d{4}|\d{2})(?![.\d])""")
    private val spacedNumeric = Regex("""\b(\d{1,2})\s+(\d{1,2})\s+(\d{4}|\d{2})\b""")
    private val monthYearSlashDash = Regex("""(?<![\d.$€£])(\d{1,2})[/\-](\d{4}|\d{2})(?![.\d])""")
    private val monthYearDot = Regex("""(?<![\d.$€£])(\d{1,2})\.(\d{4})(?!\d)""")
    private val zeroNoise = Regex("""(?<=[\d/.\-\s])O(?=[\d/.\-])|(?<=[\d/.\-])O(?=[\d/.\-\s])|(?<=\d)O(?=\d)""")

    fun normalize(text: String): String = text.uppercase().replace(zeroNoise, "0")

    fun parseWithMatch(text: String): Pair<LocalDate, String>? = listOfNotNull(
        iso.find(text)?.let { m ->
            safeDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())?.to(m.value)
        },
        dayMonthName.find(text)?.let { m ->
            safeDate(year(m.groupValues[3]), monthIndex.getValue(m.groupValues[2]), m.groupValues[1].toInt())
                ?.to(m.value)
        },
        monthNameDay.find(text)?.let { m ->
            safeDate(year(m.groupValues[3]), monthIndex.getValue(m.groupValues[1]), m.groupValues[2].toInt())
                ?.to(m.value)
        },
        parseNumeric(text),
        parseMonthYear(text),
    ).firstOrNull()

    private fun parseNumeric(text: String): Pair<LocalDate, String>? = numeric.find(text)?.let { m ->
        val a = m.groupValues[1].toInt()
        val b = m.groupValues[3].toInt()
        val dayFirst = a > 12 || (b <= 12 && m.groupValues[2] == ".")
        val day = if (dayFirst) a else b
        val month = if (dayFirst) b else a
        safeDate(year(m.groupValues[4]), month, day)?.to(m.value)
    } ?: spacedNumeric.find(text)?.let { m ->
        val a = m.groupValues[1].toInt()
        val b = m.groupValues[2].toInt()
        val dayFirst = a > 12
        val day = if (dayFirst) a else b
        val month = if (dayFirst) b else a
        safeDate(year(m.groupValues[3]), month, day)?.to(m.value)
    }

    private fun parseMonthYear(text: String): Pair<LocalDate, String>? = monthNameYear.find(text)?.let { m ->
        endOfMonth(year(m.groupValues[2]), monthIndex.getValue(m.groupValues[1]))?.to(m.value)
    } ?: monthYearSlashDash.find(text)?.let { m ->
        endOfMonth(year(m.groupValues[2]), m.groupValues[1].toInt())?.to(m.value)
    } ?: monthYearDot.find(text)?.let { m ->
        endOfMonth(year(m.groupValues[2]), m.groupValues[1].toInt())?.to(m.value)
    }

    private fun year(raw: String): Int = raw.toInt().let { if (raw.length == 2) 2000 + it else it }

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? = try {
        LocalDate.of(y, m, d)
    } catch (_: DateTimeException) {
        null
    }

    private fun endOfMonth(y: Int, m: Int): LocalDate? =
        safeDate(y, m, 1)?.let { it.withDayOfMonth(it.lengthOfMonth()) }
}

/**
 * Hunts stamped / dot-matrix expiry dates (BEST BY / EXP / MHD / BB / USE BY) in raw OCR text.
 * Tolerant of OCR noise (O vs 0), 2-digit years, space-separated dot-matrix digits, and month-only dates.
 */
object ExpiryDateParser {
    private val keywordRegex =
        Regex(
            """\b(BEST BY|BEST BEFORE|BEST IF USED BY|USE BY|SELL BY|""" +
                """EXPIRY|EXPIRES|EXP|MHD|BBE|BB|VERBRAUCHEN BIS)\b""",
        )

    /** Parses the best date in a single line/fragment (no keyword search). */
    fun parseFragment(fragment: String): LocalDate? =
        DatePatternMatcher.parseWithMatch(DatePatternMatcher.normalize(fragment))?.first

    /**
     * Finds the most plausible expiry in [rawText]. Lines/fragments following an expiry keyword win;
     * otherwise any plausible future-ish date is returned.
     */
    fun parse(rawText: String, today: LocalDate = LocalDate.now()): ParsedExpiry? {
        val text = DatePatternMatcher.normalize(rawText)
        if (text.isBlank()) return null
        val plausibleFrom = today.minusDays(MAX_PAST_DAYS)
        val plausibleTo = today.plusYears(MAX_FUTURE_YEARS)

        fun plausible(d: LocalDate) = !d.isBefore(plausibleFrom) && !d.isAfter(plausibleTo)

        val keyworded =
            keywordRegex.findAll(text).mapNotNull { k ->
                val tail = text.substring(k.range.last + 1).take(KEYWORD_WINDOW)
                DatePatternMatcher.parseWithMatch(tail)?.takeIf { plausible(it.first) }?.let { (d, raw) ->
                    ParsedExpiry(d, k.value, raw)
                }
            }.firstOrNull()
        return keyworded ?: text.lines().firstNotNullOfOrNull { line ->
            DatePatternMatcher.parseWithMatch(line)?.takeIf { plausible(it.first) }?.let { (d, raw) ->
                ParsedExpiry(d, null, raw)
            }
        }
    }

    /** Returns indices of OCR tokens matching the parsed expiry date or keyword for AR highlights. */
    fun matchingTokenIndices(tokens: List<OcrTokenBox>, parsed: ParsedExpiry?): Set<Int> {
        if (parsed == null || tokens.isEmpty()) return emptySet()
        val rawTokens =
            DatePatternMatcher.normalize(parsed.rawMatch)
                .split(Regex("""[\s,.:]+"""))
                .filter { it.isNotBlank() }
                .toSet()
        val kwTokens = parsed.keyword?.let { DatePatternMatcher.normalize(it).split(" ").toSet() }.orEmpty()
        return tokens.mapIndexedNotNull { idx, tok ->
            val norm = DatePatternMatcher.normalize(tok.text)
            val hit = rawTokens.any { norm.contains(it) || it.contains(norm) } ||
                kwTokens.any { it.length >= 2 && norm == it }
            if (hit) idx else null
        }.toSet()
    }

    private const val MAX_PAST_DAYS = 400L
    private const val MAX_FUTURE_YEARS = 12L
    private const val KEYWORD_WINDOW = 26
}
