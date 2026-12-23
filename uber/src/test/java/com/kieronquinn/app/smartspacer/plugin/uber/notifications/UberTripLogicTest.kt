package com.kieronquinn.app.smartspacer.plugin.uber.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UberTripLogicTest {
    private fun score(
        rich: Boolean = false,
        progressStyle: Boolean = false,
        promoted: Boolean = false,
        progress: Boolean = false,
        ongoing: Boolean = false,
        category: Boolean = false,
        image: Boolean = false
    ) = UberTripLogic.score(rich, progressStyle, promoted, progress, ongoing, category, image)

    @Test fun weakSignalsAloneAreNotATrip() {
        assertFalse(UberTripLogic.isTrip(score()))
        assertFalse(UberTripLogic.isTrip(score(ongoing = true)))
        assertFalse(UberTripLogic.isTrip(score(category = true)))
        assertFalse(UberTripLogic.isTrip(score(image = true)))
    }

    @Test fun liveUpdateProgressOrRichLayoutIsATrip() {
        assertTrue(UberTripLogic.isTrip(score(progressStyle = true)))
        assertTrue(UberTripLogic.isTrip(score(rich = true)))
        assertTrue(UberTripLogic.isTrip(score(progress = true)))
        assertTrue(UberTripLogic.isTrip(score(ongoing = true, category = true)))
    }

    @Test fun theTripOutranksAPromoWithAPicture() {
        assertTrue(score(progressStyle = true, ongoing = true) > score(image = true, category = true))
        assertEquals(13, score(true, true, true, true, true, true, true))
    }

    @Test fun progressIsAFractionOfTheMaximum() {
        assertEquals(0.5f, UberTripLogic.progressFraction(50, 100))
        assertEquals(0f, UberTripLogic.progressFraction(-5, 100))
        assertEquals(1f, UberTripLogic.progressFraction(150, 100))
        assertNull(UberTripLogic.progressFraction(5, 0))
        assertNull(UberTripLogic.progressFraction(5, -1))
    }

    @Test fun progressPercentageIsRoundedAndClamped() {
        assertEquals("0%", UberTripLogic.progressPercentage(0f))
        assertEquals("40%", UberTripLogic.progressPercentage(0.4f))
        assertEquals("67%", UberTripLogic.progressPercentage(2f / 3f))
        assertEquals("100%", UberTripLogic.progressPercentage(1f))
        assertEquals("100%", UberTripLogic.progressPercentage(1.5f))
        assertEquals("0%", UberTripLogic.progressPercentage(-0.5f))
    }

    @Test fun progressPercentageNeedsARealNumber() {
        assertNull(UberTripLogic.progressPercentage(null))
        assertNull(UberTripLogic.progressPercentage(Float.NaN))
        assertNull(UberTripLogic.progressPercentage(Float.POSITIVE_INFINITY))
    }

    @Test fun subtitleCarriesThePercentageOnlyWhenEnabled() {
        assertEquals("Arriving in 5 min · 40%", UberTripLogic.subtitleWithPercentage("Arriving in 5 min", 0.4f, true))
        assertEquals("Arriving in 5 min", UberTripLogic.subtitleWithPercentage("Arriving in 5 min", 0.4f, false))
        assertEquals("40%", UberTripLogic.subtitleWithPercentage("", 0.4f, true))
        assertEquals("Arriving in 5 min", UberTripLogic.subtitleWithPercentage("Arriving in 5 min", null, true))
    }
}
