package dev.marco.smartspacer.micrographics.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.floor

/** Weather older than this is not shown (proposed; finalized in Phase D) */
val WEATHER_STALE_AFTER: Duration = Duration.ofHours(3)

/**
 * An event starting within this long is shown as an upcoming countdown; later ones show their
 * start time (proposed; owner to approve). Exactly this long is still a countdown.
 */
val COUNTDOWN_THRESHOLD: Duration = Duration.ofMinutes(60)

private const val MILLIS_PER_MINUTE = 60_000L
private const val ROUND_HALF_UP_OFFSET = 0.5

/** Weather ready to show: the symbol's condition, the rounded temperature and the unit it is in */
data class WeatherPresentation(val condition: WeatherCondition, val temperature: Int?, val unit: TemperatureUnit)

/** The date, from which the locale-aware weekday, day and month are formatted, and the weather if shown */
data class PrimaryLine(val date: LocalDate, val weather: WeatherPresentation?)

sealed interface SecondaryLine {
    /** Calendar not available: say nothing (never claim an empty schedule) */
    data object Hidden : SecondaryLine

    /** Nothing relevant left today */
    data object Free : SecondaryLine

    /** [remaining] is rounded up to whole minutes */
    data class Ongoing(val title: String, val remaining: Duration) : SecondaryLine

    /** [until] is rounded up to whole minutes, and never more than [COUNTDOWN_THRESHOLD] */
    data class Upcoming(val title: String, val until: Duration) : SecondaryLine

    data class Later(val title: String, val start: Instant) : SecondaryLine

    data class AllDay(val title: String) : SecondaryLine
}

data class MicrographicsPresentation(val primary: PrimaryLine, val secondary: SecondaryLine)

/** Pure derivation of what to show from the data, the current time and the zone */
fun derivePresentation(data: MicrographicsData, now: Instant, zone: ZoneId): MicrographicsPresentation =
    MicrographicsPresentation(
        primary = PrimaryLine(data.date, deriveWeather(data.weather, now)),
        secondary = deriveSecondary(data.calendar, now, zone),
    )

private fun deriveWeather(weather: Weather?, now: Instant): WeatherPresentation? {
    if (weather == null || weather.condition == WeatherCondition.UNKNOWN) return null
    if (Duration.between(weather.observedAt, now) > WEATHER_STALE_AFTER) return null
    val temperature = weather.temperature?.takeIf { it.isFinite() }?.let(::roundHalfUp)
    return WeatherPresentation(weather.condition, temperature, weather.unit)
}

/** Rounds half up (toward positive infinity): 2.5 -> 3, -2.5 -> -2, -2.6 -> -3 */
fun roundHalfUp(value: Double): Int = floor(value + ROUND_HALF_UP_OFFSET).toInt()

private fun deriveSecondary(calendar: CalendarState, now: Instant, zone: ZoneId): SecondaryLine {
    val events = when (calendar) {
        CalendarState.Unavailable, CalendarState.PermissionDenied -> return SecondaryLine.Hidden
        is CalendarState.Available -> calendar.events
    }
    val today = now.atZone(zone).toLocalDate()
    // Relevant: not over yet, and either under way or starting on today's local date
    val relevant = events.filter {
        it.end.isAfter(now) && (!it.start.isAfter(now) || it.start.atZone(zone).toLocalDate() == today)
    }
    val timed = relevant.filter { !it.allDay }

    timed.filter { !it.start.isAfter(now) }
        .minWithOrNull(compareBy<CalendarEvent> { it.end }.thenBy { it.start })
        ?.let { return SecondaryLine.Ongoing(it.title, ceilToMinutes(Duration.between(now, it.end))) }

    timed.filter { it.start.isAfter(now) }
        .minByOrNull { it.start }
        ?.let {
            val until = Duration.between(now, it.start)
            return if (until <= COUNTDOWN_THRESHOLD) {
                SecondaryLine.Upcoming(it.title, ceilToMinutes(until))
            } else {
                SecondaryLine.Later(it.title, it.start)
            }
        }

    relevant.filter { it.allDay }
        .minByOrNull { it.start }
        ?.let { return SecondaryLine.AllDay(it.title) }

    return SecondaryLine.Free
}

/** Rounds a positive duration up to whole minutes, so a countdown never reads "0 min" before the start */
fun ceilToMinutes(duration: Duration): Duration {
    val millis = duration.toMillis()
    val minutes = (millis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE
    return Duration.ofMinutes(minutes)
}
