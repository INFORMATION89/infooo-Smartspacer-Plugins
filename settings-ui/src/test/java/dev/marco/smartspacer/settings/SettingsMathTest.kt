package dev.marco.smartspacer.settings

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsMathTest {
    private val screen = 2000f

    @Test fun pullFromLowOnScreenNeedsTheFullShare() {
        // 0.7 * 2000 = 1400 is above the cap of 0.41 * 2000 = 820
        assertEquals(820f, pullDistanceFor(2000f, screen), 0.001f)
    }

    @Test fun pullFromHighUpNeedsLessButNeverUnderTheMinimum() {
        assertEquals(360f, pullDistanceFor(100f, screen), 0.001f) // floor 0.18 * 2000
        assertEquals(560f, pullDistanceFor(800f, screen), 0.001f) // 0.7 * 800
    }

    @Test fun flickNeedsSpeedAndEnoughPull() {
        assertTrue(isFinishingFlick(-1500f, 1200f, 100f, 800f))
        assertFalse(isFinishingFlick(-1000f, 1200f, 100f, 800f)) // too slow
        assertFalse(isFinishingFlick(-1500f, 1200f, 10f, 800f)) // barely pulled
        assertFalse(isFinishingFlick(1500f, 1200f, 100f, 800f)) // downwards
    }

    @Test fun spanSumsSizesAndSpacing() {
        val items = listOf("a", "b", "c")
        val sizes = mapOf("a" to 100, "b" to 50, "c" to 70)
        assertEquals(220 + 4, spanFrom("a", items, sizes, 2))
        assertEquals(120 + 2, spanFrom("b", items, sizes, 2))
        assertEquals(70, spanFrom("c", items, sizes, 2))
    }

    @Test fun spanIsUnknownUntilEverySizeIsMeasured() {
        assertNull(spanFrom("a", listOf("a", "b"), mapOf("a" to 10), 2))
    }

    @Test fun chipGapPicksFirstThatFitsElseLast() {
        val nav = 20.dp
        assertEquals(60.dp, chipGapFor(listOf(10.dp, 60.dp, 80.dp), nav)) // 10 < 28, 60 fits
        assertEquals(28.dp, chipGapFor(listOf(1.dp, 2.dp), nav)) // none fit: last, raised to the minimum
        assertEquals(180.dp, chipGapFor(listOf(500.dp), nav)) // capped at nav + max
    }

    @Test fun chipGapFallsBackWithNothingMeasured() {
        assertEquals(38.dp, chipGapFor(emptyList(), 20.dp))
    }

    @Test fun headerShadowStartsHalfwayAndPeaksWhenCollapsed() {
        assertEquals(0f, headerShadowShown(0.3f), 0f)
        assertEquals(0f, headerShadowShown(0.5f), 0f)
        assertEquals(0.5f, headerShadowShown(0.75f), 0.001f)
        assertEquals(1f, headerShadowShown(1f), 0f)
    }

    @Test fun pullPhasesHandOver() {
        assertEquals(0f, chipPhaseOf(0f), 0f)
        assertEquals(1f, chipPhaseOf(SettingsTokens.CHIP_PHASE), 0.001f)
        assertEquals(0f, takeoverPhaseOf(SettingsTokens.CHIP_PHASE), 0.001f)
        assertEquals(1f, takeoverPhaseOf(1f), 0.001f)
    }
}
