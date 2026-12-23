package dev.marco.smartspacer.micrographics

import dev.marco.smartspacer.micrographics.model.CalendarEvent
import dev.marco.smartspacer.micrographics.model.CalendarState
import dev.marco.smartspacer.micrographics.model.MicrographicsData
import dev.marco.smartspacer.micrographics.model.TemperatureUnit
import dev.marco.smartspacer.micrographics.model.Weather
import dev.marco.smartspacer.micrographics.model.WeatherCondition
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** The calendar situations the second line can be in */
enum class SampleState { UPCOMING, ONGOING, LATER, ALL_CLEAR, NO_CALENDAR }

/**
 * Clearly synthetic fixtures. Used only in the settings preview and in debug builds of the target;
 * release builds of the target never show them.
 */
object SampleData {
    private const val SAMPLE_TEMPERATURE = 21.0
    private val SAMPLE_WEATHER_AGE: Duration = Duration.ofMinutes(10)
    private val UPCOMING_IN: Duration = Duration.ofMinutes(12)
    private val ONGOING_ENDS_IN: Duration = Duration.ofMinutes(20)
    private val LATER_IN: Duration = Duration.ofHours(3)
    private val EVENT_LENGTH: Duration = Duration.ofMinutes(60)
    private val LAST_START: LocalTime = LocalTime.of(23, 59)

    /** Deterministic for a given [now]: sunny 21 °C and a calendar in [state] */
    fun create(now: Instant, zone: ZoneId, eventTitle: String, state: SampleState = SampleState.UPCOMING): MicrographicsData {
        val today = now.atZone(zone).toLocalDate()
        fun event(start: Instant, end: Instant = start.plus(EVENT_LENGTH)) =
            CalendarState.Available(listOf(CalendarEvent(eventTitle, start, end, allDay = false)))

        val calendar = when (state) {
            SampleState.UPCOMING -> event(now.plus(UPCOMING_IN))
            SampleState.ONGOING -> {
                val end = now.plus(ONGOING_ENDS_IN)
                event(end.minus(EVENT_LENGTH), end)
            }
            // Kept on today's date; in the last hour of a day it reads as upcoming instead
            SampleState.LATER -> event(minOf(now.plus(LATER_IN), today.atTime(LAST_START).atZone(zone).toInstant()))
            SampleState.ALL_CLEAR -> CalendarState.Available(emptyList())
            SampleState.NO_CALENDAR -> CalendarState.Unavailable
        }
        return MicrographicsData(
            date = today,
            weather = Weather(
                temperature = SAMPLE_TEMPERATURE,
                unit = TemperatureUnit.CELSIUS,
                condition = WeatherCondition.CLEAR,
                observedAt = now.minus(SAMPLE_WEATHER_AGE),
            ),
            calendar = calendar,
        )
    }
}
