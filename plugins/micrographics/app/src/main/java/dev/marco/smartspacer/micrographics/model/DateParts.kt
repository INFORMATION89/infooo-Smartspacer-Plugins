package dev.marco.smartspacer.micrographics.model

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The locale-aware pieces of the date line, upper case; the day always has two digits */
data class DateParts(val weekday: String, val day: String, val month: String)

fun dateParts(date: LocalDate, locale: Locale): DateParts = DateParts(
    weekday = shortName(date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), locale),
    day = NumberFormat.getIntegerInstance(locale).apply {
        isGroupingUsed = false
        minimumIntegerDigits = DAY_DIGITS
    }.format(date.dayOfMonth),
    month = shortName(date.month.getDisplayName(TextStyle.SHORT, locale), locale),
)

/**
 * No abbreviation dot. In the app's languages, at most three letters: some locale data says "Sept",
 * which would not match the other capsules.
 */
private fun shortName(name: String, locale: Locale): String {
    val plain = name.removeSuffix(".")
    val cut = if (locale.language in THREE_LETTER_LANGUAGES) plain.take(SHORT_NAME_LENGTH) else plain
    return cut.uppercase(locale)
}

private const val DAY_DIGITS = 2
private const val SHORT_NAME_LENGTH = 3
private val THREE_LETTER_LANGUAGES = setOf("en", "es")

/** A locale number followed by the degree sign; the unit is drawn separately */
fun formatTemperature(rounded: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale).apply { isGroupingUsed = false }.format(rounded.toLong()) + DEGREE_SIGN

private const val DEGREE_SIGN = "\u00B0"
