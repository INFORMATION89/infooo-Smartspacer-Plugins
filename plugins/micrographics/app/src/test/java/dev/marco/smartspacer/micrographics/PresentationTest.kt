package dev.marco.smartspacer.micrographics

import dev.marco.smartspacer.micrographics.model.CalendarEvent
import dev.marco.smartspacer.micrographics.model.CalendarState
import dev.marco.smartspacer.micrographics.model.COUNTDOWN_THRESHOLD
import dev.marco.smartspacer.micrographics.model.MicrographicsData
import dev.marco.smartspacer.micrographics.model.SecondaryLine
import dev.marco.smartspacer.micrographics.model.TemperatureUnit
import dev.marco.smartspacer.micrographics.model.WEATHER_STALE_AFTER
import dev.marco.smartspacer.micrographics.model.Weather
import dev.marco.smartspacer.micrographics.model.WeatherCondition
import dev.marco.smartspacer.micrographics.model.WeatherPresentation
import dev.marco.smartspacer.micrographics.model.derivePresentation
import dev.marco.smartspacer.micrographics.model.roundHalfUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class PresentationTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val now: Instant = Instant.parse("2026-12-07T10:00:00Z")
    private val date: LocalDate = LocalDate.of(2026, 12, 7)

    private fun event(title: String, startMin: Long, endMin: Long, allDay: Boolean = false) =
        CalendarEvent(title, now.plus(Duration.ofMinutes(startMin)), now.plus(Duration.ofMinutes(endMin)), allDay)

    private fun secondary(vararg events: CalendarEvent) =
        derive(CalendarState.Available(events.toList())).secondary

    private fun derive(calendar: CalendarState, weather: Weather? = null) =
        derivePresentation(MicrographicsData(date, weather, calendar), now, zone)

    private fun weather(
        temperature: Double? = 20.0,
        condition: WeatherCondition = WeatherCondition.CLEAR,
        age: Duration = Duration.ZERO,
    ) = Weather(temperature, TemperatureUnit.CELSIUS, condition, now.minus(age))

    // --- calendar state -> secondary line ---

    @Test fun unavailableAndPermissionDeniedAreHidden() {
        assertEquals(SecondaryLine.Hidden, derive(CalendarState.Unavailable).secondary)
        assertEquals(SecondaryLine.Hidden, derive(CalendarState.PermissionDenied).secondary)
    }

    @Test fun emptyScheduleIsFreeNotHidden() {
        assertEquals(SecondaryLine.Free, secondary())
    }

    @Test fun finishedAndTomorrowEventsLeaveFree() {
        val finished = event("Done", -60, -1)
        val tomorrow = event("Tomorrow", 24 * 60, 25 * 60)
        assertEquals(SecondaryLine.Free, secondary(finished, tomorrow))
    }

    @Test fun ongoingShowsRemainingRoundedUp() {
        val line = secondary(CalendarEvent("Now", now.minusSeconds(600), now.plusSeconds(61), false))
        assertEquals(SecondaryLine.Ongoing("Now", Duration.ofMinutes(2)), line)
    }

    @Test fun ongoingEndingNowIsNotOngoing() {
        assertEquals(SecondaryLine.Free, secondary(event("Over", -30, 0)))
    }

    @Test fun ongoingStartingExactlyNowIsOngoing() {
        assertEquals(SecondaryLine.Ongoing("Start", Duration.ofMinutes(30)), secondary(event("Start", 0, 30)))
    }

    @Test fun ongoingPicksEarliestEnd() {
        val late = event("Late", -30, 90)
        val early = event("Early", -10, 20)
        assertEquals(SecondaryLine.Ongoing("Early", Duration.ofMinutes(20)), secondary(late, early))
    }

    @Test fun ongoingBeatsUpcomingAndAllDay() {
        val ongoing = event("Ongoing", -5, 30)
        val upcoming = event("Upcoming", 10, 20)
        val allDay = event("All day", -600, 600, allDay = true)
        assertEquals(SecondaryLine.Ongoing("Ongoing", Duration.ofMinutes(30)), secondary(allDay, upcoming, ongoing))
    }

    @Test fun upcomingBeatsAllDay() {
        val upcoming = event("Upcoming", 10, 20)
        val allDay = event("All day", -600, 600, allDay = true)
        assertEquals(SecondaryLine.Upcoming("Upcoming", Duration.ofMinutes(10)), secondary(allDay, upcoming))
    }

    @Test fun nextUpcomingIsEarliestStart() {
        assertEquals(SecondaryLine.Upcoming("A", Duration.ofMinutes(5)), secondary(event("B", 30, 40), event("A", 5, 15)))
    }

    @Test fun allDayShowsNoCountdown() {
        assertEquals(SecondaryLine.AllDay("Holiday"), secondary(event("Holiday", -600, 600, allDay = true)))
    }

    @Test fun allDayThatStartsLaterTodayIsRelevant() {
        // 10:00 UTC; starts 12:00 UTC the same day
        assertEquals(SecondaryLine.AllDay("Soon"), secondary(event("Soon", 120, 24 * 60, allDay = true)))
    }

    // --- countdown boundaries ---

    @Test fun oneMinuteIsUpcoming() {
        assertEquals(SecondaryLine.Upcoming("E", Duration.ofMinutes(1)), secondary(event("E", 1, 30)))
    }

    @Test fun lessThanAMinuteRoundsUpNeverZero() {
        val line = secondary(CalendarEvent("E", now.plusMillis(1), now.plusSeconds(3600), false))
        assertEquals(SecondaryLine.Upcoming("E", Duration.ofMinutes(1)), line)
    }

    @Test fun exactlyThresholdIsUpcoming() {
        val line = secondary(event("E", COUNTDOWN_THRESHOLD.toMinutes(), 120))
        assertEquals(SecondaryLine.Upcoming("E", COUNTDOWN_THRESHOLD), line)
    }

    @Test fun thresholdPlusOneSecondIsLater() {
        val start = now.plus(COUNTDOWN_THRESHOLD).plusSeconds(1)
        val line = secondary(CalendarEvent("E", start, start.plusSeconds(3600), false))
        assertEquals(SecondaryLine.Later("E", start), line)
    }

    @Test fun longTitlesStayIntactInTheModel() {
        val title = "A".repeat(500)
        assertEquals(SecondaryLine.Upcoming(title, Duration.ofMinutes(5)), secondary(event(title, 5, 15)))
    }

    // --- weather ---

    @Test fun missingWeatherIsNull() {
        assertNull(derive(CalendarState.Unavailable, null).primary.weather)
    }

    @Test fun freshWeatherIsShown() {
        val presentation = derive(CalendarState.Unavailable, weather(21.4, WeatherCondition.RAIN)).primary
        assertEquals(WeatherPresentation(WeatherCondition.RAIN, 21, TemperatureUnit.CELSIUS), presentation.weather)
        assertEquals(date, presentation.date)
    }

    @Test fun weatherExactlyAtStalenessLimitIsShownAndOneSecondOlderIsHidden() {
        assertEquals(
            WeatherPresentation(WeatherCondition.CLEAR, 20, TemperatureUnit.CELSIUS),
            derive(CalendarState.Unavailable, weather(age = WEATHER_STALE_AFTER)).primary.weather,
        )
        assertNull(derive(CalendarState.Unavailable, weather(age = WEATHER_STALE_AFTER.plusSeconds(1))).primary.weather)
    }

    @Test fun unknownConditionIsHidden() {
        assertNull(derive(CalendarState.Unavailable, weather(condition = WeatherCondition.UNKNOWN)).primary.weather)
    }

    @Test fun conditionOnlyKeepsSymbolWithoutTemperature() {
        assertEquals(
            WeatherPresentation(WeatherCondition.SNOW, null, TemperatureUnit.CELSIUS),
            derive(CalendarState.Unavailable, weather(null, WeatherCondition.SNOW)).primary.weather,
        )
    }

    @Test fun nonFiniteTemperaturesAreDropped() {
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            assertEquals(
                WeatherPresentation(WeatherCondition.CLEAR, null, TemperatureUnit.CELSIUS),
                derive(CalendarState.Unavailable, weather(bad)).primary.weather,
            )
        }
    }

    @Test fun temperatureRoundsHalfUpIncludingNegatives() {
        assertEquals(3, roundHalfUp(2.5))
        assertEquals(2, roundHalfUp(2.49))
        assertEquals(-2, roundHalfUp(-2.5))
        assertEquals(-3, roundHalfUp(-2.51))
        assertEquals(0, roundHalfUp(-0.4))
        assertEquals(1, roundHalfUp(0.5))
        assertEquals(-1, roundHalfUp(-1.0))
    }
}
