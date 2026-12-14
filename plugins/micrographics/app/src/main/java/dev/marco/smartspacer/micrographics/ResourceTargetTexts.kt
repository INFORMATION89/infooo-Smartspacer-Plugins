package dev.marco.smartspacer.micrographics

import android.content.Context
import android.text.format.DateFormat
import dev.marco.smartspacer.micrographics.model.WeatherCondition
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** [TargetTexts] from the plugin's string resources, the current locale and the system 12/24 h setting */
class ResourceTargetTexts(private val context: Context, private val zone: ZoneId) : TargetTexts {
    override val locale: Locale get() = context.resources.configuration.locales[0]

    override fun weatherLabel(condition: WeatherCondition): String = context.getString(
        when (condition) {
            WeatherCondition.CLEAR -> R.string.weather_clear
            WeatherCondition.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
            WeatherCondition.CLOUDY -> R.string.weather_cloudy
            WeatherCondition.FOG -> R.string.weather_fog
            WeatherCondition.DRIZZLE -> R.string.weather_drizzle
            WeatherCondition.RAIN -> R.string.weather_rain
            WeatherCondition.SNOW -> R.string.weather_snow
            WeatherCondition.THUNDERSTORM -> R.string.weather_thunderstorm
            // Never shown: unknown weather is dropped before it reaches the spec
            WeatherCondition.UNKNOWN -> R.string.weather_cloudy
        },
    )

    override fun duration(duration: Duration): String = format(
        duration, R.string.duration_minutes, R.string.duration_hours, R.string.duration_hours_minutes,
    )

    override fun shortDuration(duration: Duration): String = format(
        duration, R.string.duration_short_minutes, R.string.duration_short_hours, R.string.duration_short_hours_minutes,
    )

    private fun format(duration: Duration, minutesOnly: Int, hoursOnly: Int, both: Int): String {
        val (id, values) = durationFormat(duration, minutesOnly, hoursOnly, both)
        return context.getString(id, *values)
    }

    override fun endsIn(duration: String) = context.getString(R.string.ends_in, duration)
    override fun upcomingIn(duration: String) = context.getString(R.string.upcoming_in, duration)
    override fun allClear() = context.getString(R.string.secondary_free)
    override fun noCalendar() = context.getString(R.string.secondary_no_calendar)
    override fun allDay() = context.getString(R.string.secondary_all_day)

    override fun timeOfDay(instant: Instant): String {
        val skeleton = timeSkeleton(DateFormat.is24HourFormat(context))
        return formatTime(instant, DateFormat.getBestDateTimePattern(locale, skeleton), locale, zone)
    }

    override fun fallbackDate(weekday: String, day: String, month: String) =
        context.getString(R.string.fallback_date, weekday, day, month)

    override fun fallbackDateWeather(date: String, weather: String) =
        context.getString(R.string.fallback_date_weather, date, weather)

    override fun fallbackWeather(label: String, temperature: String?) =
        if (temperature == null) label else context.getString(R.string.fallback_weather, label, temperature)

    override fun fallbackSecondary(title: String, detail: String) =
        context.getString(R.string.fallback_secondary, title, detail)
}

private const val MINUTES_PER_HOUR = 60

/** Which of the three duration strings applies, with the numbers it takes */
internal fun <T> durationFormat(duration: Duration, minutesOnly: T, hoursOnly: T, both: T): Pair<T, Array<Any>> {
    val hours = duration.toMinutes() / MINUTES_PER_HOUR
    val minutes = duration.toMinutes() % MINUTES_PER_HOUR
    return when {
        hours == 0L -> minutesOnly to arrayOf<Any>(minutes)
        minutes == 0L -> hoursOnly to arrayOf<Any>(hours)
        else -> both to arrayOf<Any>(hours, minutes)
    }
}

/** The pattern skeleton for the system's 12/24 h setting */
internal fun timeSkeleton(is24Hour: Boolean): String = if (is24Hour) "Hm" else "hm"

internal fun formatTime(instant: Instant, pattern: String, locale: Locale, zone: ZoneId): String =
    DateTimeFormatter.ofPattern(pattern, locale).withZone(zone).format(instant)
