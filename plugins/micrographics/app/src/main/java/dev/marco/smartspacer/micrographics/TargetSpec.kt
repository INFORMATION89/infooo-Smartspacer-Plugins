package dev.marco.smartspacer.micrographics

import dev.marco.smartspacer.micrographics.model.MicrographicsPresentation
import dev.marco.smartspacer.micrographics.model.SecondaryLine
import dev.marco.smartspacer.micrographics.model.TemperatureUnit
import dev.marco.smartspacer.micrographics.model.WeatherCondition
import dev.marco.smartspacer.micrographics.model.dateParts
import dev.marco.smartspacer.micrographics.model.formatTemperature
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** The words the target shows, so the spec can be built and tested without Android resources */
interface TargetTexts {
    val locale: Locale
    fun weatherLabel(condition: WeatherCondition): String
    /** A duration already rounded to whole minutes, e.g. "25 min" or "1 h 5 min" */
    fun duration(duration: Duration): String
    /** The compact form, e.g. "20m" or "1h 5m" */
    fun shortDuration(duration: Duration): String
    fun endsIn(duration: String): String
    fun upcomingIn(duration: String): String
    fun allClear(): String
    fun noCalendar(): String
    fun allDay(): String
    fun timeOfDay(instant: Instant): String
    fun fallbackDate(weekday: String, day: String, month: String): String
    fun fallbackDateWeather(date: String, weather: String): String
    fun fallbackWeather(label: String, temperature: String?): String
    fun fallbackSecondary(title: String, detail: String): String
}

/** [temperature] and [unit] are both null when there is a condition but no temperature */
data class WeatherSpec(val condition: WeatherCondition, val label: String, val temperature: String?, val unit: String?)

/** [status] is null when there is only a title ("all clear") */
data class SecondarySpec(val title: String, val status: String?)

/**
 * Everything the target shows, as plain upper-case values. The target renders this spec into
 * RemoteViews and a Basic fallback; it holds no actions at all, so a preview built from it cannot be
 * interactive.
 */
data class TargetSpec(
    val targetId: String,
    val weekday: String,
    val day: String,
    val month: String,
    val weather: WeatherSpec?,
    /** Always shown, so the target keeps the two-line geometry in every state */
    val secondary: SecondarySpec,
    val fallbackTitle: String,
    val fallbackSubtitle: String,
    val font: TargetFont = TargetFont.DEFAULT,
)

/** Stable id of the settings preview target (no actions, never shown by a host) */
const val PREVIEW_TARGET_ID = "micrographics_settings_preview"
private const val TARGET_ID_PREFIX = "micrographics_"

fun createTargetSpec(
    presentation: MicrographicsPresentation,
    isPreview: Boolean,
    smartspacerId: String,
    texts: TargetTexts,
    font: TargetFont = TargetFont.DEFAULT,
): TargetSpec {
    val parts = dateParts(presentation.primary.date, texts.locale)
    fun String.upper() = uppercase(texts.locale)

    val weather = presentation.primary.weather?.let {
        val temperature = it.temperature?.let { t -> formatTemperature(t, texts.locale) }
        WeatherSpec(
            condition = it.condition,
            label = texts.weatherLabel(it.condition).upper(),
            temperature = temperature,
            unit = temperature?.let { _ -> unitLetter(it.unit) },
        )
    }
    val secondary = secondarySpec(presentation.secondary, texts)
        .let { SecondarySpec(it.title.upper(), it.status?.upper()) }

    val date = texts.fallbackDate(parts.weekday, parts.day, parts.month)
    val title = weather?.let {
        val temperature = it.temperature?.plus(it.unit)
        texts.fallbackDateWeather(date, texts.fallbackWeather(it.label, temperature))
    } ?: date
    val subtitle = secondary.status?.let { texts.fallbackSecondary(secondary.title, it) } ?: secondary.title

    return TargetSpec(
        targetId = if (isPreview) PREVIEW_TARGET_ID else TARGET_ID_PREFIX + smartspacerId,
        weekday = parts.weekday,
        day = parts.day,
        month = parts.month,
        weather = weather,
        secondary = secondary,
        fallbackTitle = title,
        fallbackSubtitle = subtitle,
        font = font,
    )
}

private fun unitLetter(unit: TemperatureUnit) = when (unit) {
    TemperatureUnit.CELSIUS -> "C"
    TemperatureUnit.FAHRENHEIT -> "F"
}

private fun secondarySpec(line: SecondaryLine, texts: TargetTexts): SecondarySpec = when (line) {
    // Unavailable calendar: say so, never claim an empty schedule
    SecondaryLine.Hidden -> SecondarySpec(texts.noCalendar(), null)
    SecondaryLine.Free -> SecondarySpec(texts.allClear(), null)
    is SecondaryLine.Ongoing -> SecondarySpec(line.title, texts.endsIn(texts.shortDuration(line.remaining)))
    is SecondaryLine.Upcoming -> SecondarySpec(line.title, texts.upcomingIn(texts.duration(line.until)))
    is SecondaryLine.Later -> SecondarySpec(line.title, texts.timeOfDay(line.start))
    is SecondaryLine.AllDay -> SecondarySpec(line.title, texts.allDay())
}
