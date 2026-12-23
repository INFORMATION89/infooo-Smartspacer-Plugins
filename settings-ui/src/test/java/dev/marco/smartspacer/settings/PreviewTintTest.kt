package dev.marco.smartspacer.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewTintTest {
    @Test fun darkContentOnLightContainerUsesBlack() =
        assertEquals(android.graphics.Color.BLACK, previewTint(0.05f))

    @Test fun lightContentOnDarkContainerUsesWhite() =
        assertEquals(android.graphics.Color.WHITE, previewTint(0.9f))
}
