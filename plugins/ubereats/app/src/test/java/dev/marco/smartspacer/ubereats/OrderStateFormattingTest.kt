package dev.marco.smartspacer.ubereats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pure formatting of [OrderState], with no Android runtime involved. */
class OrderStateFormattingTest {

    private fun state(
        timeLeft: String? = null,
        etaMillis: Long? = null,
        progress: Float? = null
    ) = OrderState(
        title = "Preparing your order",
        text = null,
        contentIntent = null,
        timeLeft = timeLeft,
        etaMillis = etaMillis,
        progress = progress
    )

    @Test
    fun timeLeftPrefersUberEatsOwnText() {
        assertEquals("12 min", state(timeLeft = "12 min", etaMillis = 10_000L).timeLeftText(now = 0L))
    }

    @Test
    fun timeLeftRoundsUpRemainingMinutes() {
        assertEquals("1 min", state(etaMillis = 60_000L).timeLeftText(now = 0L))
        assertEquals("2 min", state(etaMillis = 60_001L).timeLeftText(now = 0L))
        assertEquals("2 min", state(etaMillis = 120_000L).timeLeftText(now = 0L))
    }

    @Test
    fun timeLeftOmitsAnEtaThatIsNowOrPast() {
        assertNull(state(etaMillis = 0L).timeLeftText(now = 0L))
        assertNull(state(etaMillis = 1L).timeLeftText(now = 2L))
    }

    @Test
    fun progressTextRoundsInsteadOfTruncating() {
        //0.29f * 100 is 28.999998f: truncating showed "28%" for 29% progress
        assertEquals("29%", state(progress = 0.29f).progressText())
        assertEquals("58%", state(progress = 0.58f).progressText())
        assertEquals("0%", state(progress = 0f).progressText())
        assertEquals("100%", state(progress = 1f).progressText())
    }

    @Test
    fun progressTextClampsOutOfRangeValues() {
        assertEquals("100%", state(progress = 1.5f).progressText())
        assertEquals("0%", state(progress = -0.5f).progressText())
    }

    @Test
    fun progressTextIsNullWithoutProgress() {
        assertNull(state().progressText())
    }
}
