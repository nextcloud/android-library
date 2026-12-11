/*
 * Nextcloud Android Library
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: MIT
 */
package com.nextcloud.android.lib.resources.contacts

/**
 * Reads vCards (RFC 6350, and the 3.0 cards older clients write) as far as birthdays need: `FN`, `N`, `NICKNAME`,
 * `UID` and `BDAY`, with folded lines and grouped properties (`item1.BDAY`). Text birthdays (`VALUE=text`) are not
 * dates.
 */
object VCardBirthday {
    private const val FN = "FN"
    private const val N = "N"
    private const val NICKNAME = "NICKNAME"
    private const val UID = "UID"
    private const val BDAY = "BDAY"
    private const val VALUE_TEXT = "VALUE=TEXT"
    private const val OMIT_YEAR = "X-APPLE-OMIT-YEAR"
    private const val NO_YEAR_PREFIX = "--"

    /** Apple's contacts write this year for a birthday without year. */
    private const val APPLE_NO_YEAR = 1604
    private const val FULL_DATE_DIGITS = 8
    private const val YEAR_DIGITS = 4
    private const val MONTH_DAY_DIGITS = 4
    private const val MONTH_DIGITS = 2
    private const val MONTHS = 12
    private const val DAYS = 31

    /** A line that starts with one of these continues the line before (folding). */
    private val FOLDS = setOf(' ', '\t')

    /** The birthday of one card; `null` when it has no usable `BDAY` or no name. */
    fun parse(
        card: String,
        fallbackUid: String
    ): ContactBirthday? {
        var name: String? = null
        var structured: List<String>? = null
        val nicknames = mutableListOf<String>()
        var birthday: Triple<Int, Int, Int?>? = null
        var uid: String? = null
        for (line in unfolded(card)) {
            val colon = colonIndex(line) ?: continue
            val parts = line.substring(0, colon).split(';')
            val value = line.substring(colon + 1)
            // A group prefix ("item1.BDAY") is not part of the name.
            val property = parts.first().substringAfterLast('.').uppercase()
            val parameters = parts.drop(1).map { it.uppercase() }
            when (property) {
                FN -> name = unescaped(value).trim()
                N -> structured = value.split(';').map(::unescaped)
                NICKNAME -> nicknames += value.split(',').map { unescaped(it).trim() }.filter { it.isNotEmpty() }
                UID -> uid = value.trim()
                BDAY ->
                    if (VALUE_TEXT !in parameters) {
                        birthday = date(value, omitYear = parameters.any { it.startsWith(OMIT_YEAR) })
                    }
            }
        }
        val given = structured?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        val family = structured?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        val display = name?.takeIf { it.isNotEmpty() } ?: listOfNotNull(given, family).joinToString(" ")
        return birthday?.takeIf { display.isNotEmpty() }?.let { (month, day, year) ->
            ContactBirthday(uid ?: fallbackUid, display, given, nicknames, month, day, year)
        }
    }

    /**
     * `19850412`, `1985-04-12`, `--0412`, `--04-12`, `1985-04-12T00:00:00Z` as month, day and year; Apple's "no year"
     * (1604, or [omitYear]) and year 0 have no year.
     */
    internal fun date(
        raw: String,
        omitYear: Boolean
    ): Triple<Int, Int, Int?>? {
        val datePart = raw.trim().substringBefore('T')
        val digits = datePart.filter(Char::isDigit)
        val withoutYear = datePart.startsWith(NO_YEAR_PREFIX)
        val year = digits.take(YEAR_DIGITS).toIntOrNull()?.takeIf { !withoutYear && digits.length == FULL_DATE_DIGITS }
        val monthDay =
            when {
                withoutYear -> digits
                year != null -> digits.drop(YEAR_DIGITS)
                else -> ""
            }.takeIf { it.length == MONTH_DAY_DIGITS }
        val month = monthDay?.take(MONTH_DIGITS)?.toInt()?.takeIf { it in 1..MONTHS }
        val day = monthDay?.takeLast(MONTH_DIGITS)?.toInt()?.takeIf { it in 1..DAYS }
        val knownYear = year?.takeUnless { omitYear || it == APPLE_NO_YEAR || it == 0 }
        return if (month != null && day != null) Triple(month, day, knownYear) else null
    }

    /** The card's lines, with folded lines (a line break and a space or tab) joined. */
    internal fun unfolded(card: String): List<String> {
        val lines = mutableListOf<String>()
        for (raw in card.replace("\r\n", "\n").split('\n')) {
            if (raw.firstOrNull() in FOLDS && lines.isNotEmpty()) {
                lines[lines.lastIndex] = lines.last() + raw.substring(1)
            } else {
                lines += raw
            }
        }
        return lines
    }

    /** The colon that ends the property name and parameters (not one inside a quoted parameter value). */
    private fun colonIndex(line: String): Int? {
        var quoted = false
        line.forEachIndexed { index, char ->
            if (char == '"') quoted = !quoted
            if (char == ':' && !quoted) return index
        }
        return null
    }

    private fun unescaped(value: String): String =
        value
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\n", " ")
            .replace("\\N", " ")
            .replace("\\\\", "\\")
}
