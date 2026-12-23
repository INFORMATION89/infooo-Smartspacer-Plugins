package dev.marco.smartspacer.micrographics

import android.content.ComponentName
import dev.marco.smartspacer.micrographics.model.MicrographicsPresentation
import dev.marco.smartspacer.micrographics.model.PrimaryLine
import dev.marco.smartspacer.micrographics.model.SecondaryLine
import dev.marco.smartspacer.micrographics.model.TemperatureUnit
import dev.marco.smartspacer.micrographics.model.WeatherCondition
import dev.marco.smartspacer.micrographics.model.WeatherPresentation
import dev.marco.smartspacer.micrographics.model.dateParts
import dev.marco.smartspacer.micrographics.model.derivePresentation
import dev.marco.smartspacer.micrographics.model.formatTemperature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

private val ZONE: ZoneId = ZoneOffset.UTC

/** [TargetTexts] over the real strings.xml files, so the wording itself is under test */
private class FileTexts(
    private val folder: String = "values",
    override val locale: Locale = Locale.ENGLISH,
    private val is24Hour: Boolean = true,
) : TargetTexts {
    private val strings: Map<String, String> = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/$folder/strings.xml")).getElementsByTagName("string").let { nodes ->
            (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
        }

    private fun get(name: String, vararg args: Any) = String.format(locale, strings.getValue(name), *args)

    private fun format(duration: Duration, prefix: String): String {
        val (name, values) = durationFormat(duration, "${prefix}_minutes", "${prefix}_hours", "${prefix}_hours_minutes")
        return get(name, *values)
    }

    override fun weatherLabel(condition: WeatherCondition) = get("weather_${condition.name.lowercase(Locale.ROOT)}")
    override fun duration(duration: Duration) = format(duration, "duration")
    override fun shortDuration(duration: Duration) = format(duration, "duration_short")
    override fun endsIn(duration: String) = get("ends_in", duration)
    override fun upcomingIn(duration: String) = get("upcoming_in", duration)
    override fun allClear() = get("secondary_free")
    override fun allDay() = get("secondary_all_day")
    override fun noCalendar() = get("secondary_no_calendar")

    // On a device the pattern comes from DateFormat.getBestDateTimePattern
    override fun timeOfDay(instant: Instant) =
        formatTime(instant, if (is24Hour) "HH:mm" else "h:mm a", locale, ZONE)

    override fun fallbackDate(weekday: String, day: String, month: String) = get("fallback_date", weekday, day, month)
    override fun fallbackDateWeather(date: String, weather: String) = get("fallback_date_weather", date, weather)
    override fun fallbackWeather(label: String, temperature: String?) =
        if (temperature == null) label else get("fallback_weather", label, temperature)
    override fun fallbackSecondary(title: String, detail: String) = get("fallback_secondary", title, detail)
}

private val SPANISH = Locale.forLanguageTag("es")

class TargetSpecTest {
    private val date = LocalDate.of(2026, 12, 7) // a Monday
    private val weather = WeatherPresentation(WeatherCondition.RAIN, -3, TemperatureUnit.CELSIUS)

    private fun spec(
        secondary: SecondaryLine,
        weather: WeatherPresentation? = this.weather,
        isPreview: Boolean = false,
        texts: TargetTexts = FileTexts(),
    ) = createTargetSpec(MicrographicsPresentation(PrimaryLine(date, weather), secondary), isPreview, "7", texts)

    /** The whole path from the sample fixtures, at 13:30 on a Monday */
    private fun sample(state: SampleState, texts: TargetTexts = FileTexts(), title: String = "Sample event"): TargetSpec {
        val now = Instant.parse("2026-12-07T13:30:00Z")
        val presentation = derivePresentation(SampleData.create(now, ZONE, title, state), now, ZONE)
        return createTargetSpec(presentation, false, "7", texts)
    }

    // --- date parts and formatting ---

    @Test fun datePartsEnglish() {
        val parts = dateParts(date, Locale.ENGLISH)
        assertEquals(listOf("MON", "07", "DEC"), listOf(parts.weekday, parts.day, parts.month))
    }

    @Test fun datePartsSpanish() {
        val parts = dateParts(date, SPANISH)
        assertEquals(listOf("LUN", "07", "DIC"), listOf(parts.weekday, parts.day, parts.month))
    }

    @Test fun monthsAreThreeLettersInTheAppLanguages() {
        for (locale in listOf(Locale.ENGLISH, Locale.UK, SPANISH)) {
            for (month in 1..12) assertEquals(3, dateParts(LocalDate.of(2026, month, 1), locale).month.length)
        }
    }

    @Test fun temperatureIsLocaleNumberWithDegreeSign() {
        assertEquals("-3\u00B0", formatTemperature(-3, Locale.ENGLISH))
        assertEquals("22\u00B0", formatTemperature(22, SPANISH))
    }

    // --- the first line ---

    @Test fun firstLineHasDateTemperatureUnitAndCondition() {
        val spec = sample(SampleState.UPCOMING)
        assertEquals(listOf("MON", "07", "DEC"), listOf(spec.weekday, spec.day, spec.month))
        assertEquals(WeatherSpec(WeatherCondition.CLEAR, "SUNNY", "21\u00B0", "C"), spec.weather)
        assertEquals("MON 07 DEC \u00B7 21\u00B0C SUNNY", spec.fallbackTitle)
    }

    @Test fun fahrenheitShowsF() {
        val spec = spec(SecondaryLine.Free, weather = WeatherPresentation(WeatherCondition.RAIN, 70, TemperatureUnit.FAHRENHEIT))
        assertEquals("F", spec.weather?.unit)
        assertEquals("MON 07 DEC \u00B7 70\u00B0F RAIN", spec.fallbackTitle)
    }

    @Test fun conditionOnlyWeatherHasNoTemperatureOrUnit() {
        val spec = spec(SecondaryLine.Free, weather = WeatherPresentation(WeatherCondition.SNOW, null, TemperatureUnit.CELSIUS))
        assertNull(spec.weather?.temperature)
        assertNull(spec.weather?.unit)
        assertEquals("MON 07 DEC \u00B7 SNOW", spec.fallbackTitle)
    }

    @Test fun fallbackWithoutWeatherIsJustTheDate() {
        assertEquals("MON 07 DEC", spec(SecondaryLine.Free, weather = null).fallbackTitle)
        assertNull(spec(SecondaryLine.Free, weather = null).weather)
    }

    // --- the five states of the second line ---

    @Test fun upcomingState() {
        val spec = sample(SampleState.UPCOMING)
        assertEquals(SecondarySpec("SAMPLE EVENT", "IN 12 MIN"), spec.secondary)
        assertEquals("SAMPLE EVENT \u00B7 IN 12 MIN", spec.fallbackSubtitle)
    }

    @Test fun ongoingState() {
        assertEquals(SecondarySpec("SAMPLE EVENT", "ENDS IN 20M"), sample(SampleState.ONGOING).secondary)
    }

    @Test fun laterStateFollowsThe12Or24HourSetting() {
        assertEquals("16:30", sample(SampleState.LATER).secondary.status)
        assertEquals("4:30 PM", sample(SampleState.LATER, FileTexts(is24Hour = false)).secondary.status)
        assertEquals("Hm", timeSkeleton(true))
        assertEquals("hm", timeSkeleton(false))
    }

    @Test fun allClearStateHasNoStatus() {
        val spec = sample(SampleState.ALL_CLEAR)
        assertEquals(SecondarySpec("ALL CLEAR", null), spec.secondary)
        assertEquals("ALL CLEAR", spec.fallbackSubtitle)
    }

    @Test fun unavailableCalendarKeepsTheSecondLineWithoutClaimingAnEmptySchedule() {
        val spec = sample(SampleState.NO_CALENDAR)
        assertEquals(SecondarySpec("NO CALENDAR", null), spec.secondary)
        assertEquals("NO CALENDAR", spec.fallbackSubtitle)
    }

    @Test fun normalFontIsTheDefaultAndUnknownStoredValuesFallBackToIt() {
        assertEquals(TargetFont.NORMAL, spec(SecondaryLine.Free).font)
        assertEquals(TargetFont.NORMAL, TargetFont.fromStored(null))
        assertEquals(TargetFont.NORMAL, TargetFont.fromStored("GEIST"))
        for (font in TargetFont.entries) assertEquals(font, TargetFont.fromStored(font.name))
    }

    /** One weight everywhere: synthetic bold on a single-weight family looks uneven */
    @Test fun layoutSetsNoTextStyleOrFontFamily() {
        val layout = File("src/main/res/layout/micrographics_target.xml").readText()
        assertFalse(layout.contains("android:textStyle"))
        assertFalse(layout.contains("android:fontFamily"))
    }

    @Test fun allDayEvent() {
        assertEquals(SecondarySpec("T", "ALL DAY"), spec(SecondaryLine.AllDay("T")).secondary)
    }

    @Test fun longerDurationsUseHours() {
        assertEquals("ENDS IN 1H 5M", spec(SecondaryLine.Ongoing("T", Duration.ofMinutes(65))).secondary.status)
        assertEquals("ENDS IN 2H", spec(SecondaryLine.Ongoing("T", Duration.ofMinutes(120))).secondary.status)
        assertEquals("IN 1 H", spec(SecondaryLine.Upcoming("T", Duration.ofMinutes(60))).secondary.status)
    }

    @Test fun longTitlesAreLeftForTheViewToEllipsize() {
        val title = "quarterly planning review ".repeat(20)
        val spec = sample(SampleState.UPCOMING, title = title)
        assertEquals(title.uppercase(Locale.ENGLISH), spec.secondary.title)
        assertEquals("IN 12 MIN", spec.secondary.status)
    }

    // --- Spanish ---

    @Test fun spanishWording() {
        val texts = FileTexts("values-es", SPANISH)
        val upcoming = sample(SampleState.UPCOMING, texts, "Evento de ejemplo")
        assertEquals(listOf("LUN", "07", "DIC"), listOf(upcoming.weekday, upcoming.day, upcoming.month))
        assertEquals("SOLEADO", upcoming.weather?.label)
        assertEquals(SecondarySpec("EVENTO DE EJEMPLO", "EN 12 MIN"), upcoming.secondary)
        assertEquals("TERMINA EN 20M", sample(SampleState.ONGOING, texts).secondary.status)
        assertEquals(SecondarySpec("TODO LIBRE", null), sample(SampleState.ALL_CLEAR, texts).secondary)
    }

    /** The condition shares the first line with the date and temperature, so the words stay short */
    @Test fun conditionWordsStayShort() {
        for (texts in listOf(FileTexts(), FileTexts("values-es", SPANISH))) {
            for (condition in WeatherCondition.entries - WeatherCondition.UNKNOWN) {
                val label = texts.weatherLabel(condition)
                assertTrue("$label is too long", label.length <= 8)
            }
        }
    }

    // --- preview safety ---

    @Test fun previewUsesTheStablePreviewId() {
        assertEquals("micrographics_settings_preview", spec(SecondaryLine.Free, isPreview = true).targetId)
        assertEquals("micrographics_7", spec(SecondaryLine.Free, isPreview = false).targetId)
    }

    @Test fun previewFallbackHasNoTapActionOrComplication() {
        val spec = spec(SecondaryLine.Upcoming("T", Duration.ofMinutes(5)), isPreview = true)
        val basic = MicrographicsTargetBuilder.fallbackTemplate(spec, ComponentName("pkg", "cls"), icon = null)
        assertNull(basic.onClick)
        assertNull(basic.subComplication)
        assertEquals("micrographics_settings_preview", basic.id)
    }

    /**
     * RemoteViews cannot be inspected on the JVM, so guard the code that fills them: it must not
     * attach click handlers or pending intents (the comment lines are ignored).
     */
    @Test fun targetBuildingCodeAttachesNoActions() {
        val forbidden = listOf(
            "PendingIntent", "setOnClick", "setPendingIntentTemplate", "setRemoteAdapter", "TapAction",
            "onClick =", "subComplication =",
        )
        for (name in listOf("TargetRemoteViews.kt", "MicrographicsTargetBuilder.kt", "TargetSpec.kt")) {
            val file = File("src/main/java/dev/marco/smartspacer/micrographics/$name")
            assertTrue("${file.path} not found", file.exists())
            val code = file.readLines().filterNot {
                val t = it.trim()
                t.startsWith("//") || t.startsWith("*") || t.startsWith("/**") || t.startsWith("/*")
            }.joinToString("\n")
            for (token in forbidden) assertFalse("$name contains $token", code.contains(token))
        }
    }
}
