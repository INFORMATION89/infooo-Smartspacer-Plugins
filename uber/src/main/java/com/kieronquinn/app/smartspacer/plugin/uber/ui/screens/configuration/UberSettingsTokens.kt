package com.kieronquinn.app.smartspacer.plugin.uber.ui.screens.configuration

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Values retained from the existing plugin settings design. */
internal object UberSettingsTokens {
    val ACCENT_PALETTE = listOf(
        Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFF9AB00), Color(0xFFEA4335),
        Color(0xFFA142F4), Color(0xFF24C1E0), Color(0xFFFA7B17), Color(0xFFF538A0)
    )
    const val CHIP_PHASE = 0.35f
    const val LABEL_FULL_BUTTON = 1.3f
    const val LABEL_FULL_SCREEN = 2.2f
    val HEADER_BLUR_MIN = 8.dp
    val HEADER_BLUR_MAX = 28.dp
    val HEADER_BLUR_DISTANCE = 240.dp
    const val HEADER_TINT_ALPHA = 0.72f
    val ROW_SPACING = 2.dp
    val CHIP_HEIGHT = 40.dp
    val CHIP_HEIGHT_FULL = 64.dp
}
