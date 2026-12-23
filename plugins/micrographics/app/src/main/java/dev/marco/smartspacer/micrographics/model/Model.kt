package dev.marco.smartspacer.micrographics.model

import java.time.Instant
import java.time.LocalDate

enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

/**
 * Small normalized vocabulary: enough to pick a symbol and a localized label. Providers map their
 * own vocabulary here; anything unmapped is [UNKNOWN] (no symbol, no label).
 */
enum class WeatherCondition { CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, THUNDERSTORM, UNKNOWN }

data class Weather(
    /** In [unit]; null when the provider gave a condition only */
    val temperature: Double?,
    val unit: TemperatureUnit,
    val condition: WeatherCondition,
    /** Freshness */
    val observedAt: Instant,
)

data class CalendarEvent(
    val title: String,
    val start: Instant,
    val end: Instant,
    val allDay: Boolean,
)

sealed interface CalendarState {
    /** Not integrated, or the query failed */
    data object Unavailable : CalendarState

    data object PermissionDenied : CalendarState

    /** An empty list means a free schedule */
    data class Available(val events: List<CalendarEvent>) : CalendarState
}

/**
 * Everything the target needs. Derived values (weekday and month names, formatted temperature,
 * countdown text, event status) are computed from this plus `now` and the zone at render time.
 */
data class MicrographicsData(
    /** System local date */
    val date: LocalDate,
    /** Null = unavailable */
    val weather: Weather?,
    val calendar: CalendarState,
)
