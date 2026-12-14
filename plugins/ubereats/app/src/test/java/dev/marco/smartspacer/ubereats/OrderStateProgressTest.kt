package dev.marco.smartspacer.ubereats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderStateProgressTest {
    private fun state(progress: Float?) = OrderState(title = "t", text = null, contentIntent = null, progress = progress)

    /** A notification's whole percentage must come out unchanged (53/100 used to read 52%) */
    @Test fun wholePercentagesAreShownExactly() {
        for (percent in 0..100) assertEquals("$percent%", state(percent / 100f).progressText())
    }

    @Test fun partialPercentagesRoundDown() {
        assertEquals("66%", state(2f / 3f).progressText())
        assertEquals("99%", state(999f / 1000f).progressText())
    }

    @Test fun noProgressHasNoText() = assertNull(state(null).progressText())
}
