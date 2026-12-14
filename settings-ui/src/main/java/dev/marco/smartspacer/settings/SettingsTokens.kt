package dev.marco.smartspacer.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Named layout and motion values for the settings screen, taken unchanged from the original
 * Transit GO / Uber Eats screens. Keep intentional visual constants centralized; don't turn
 * every one-off number into a token.
 */
object SettingsTokens {
    /** Choice rows: side padding and label gap, row height, and the card's top and bottom room */
    val ROW_PADDING = 16.dp
    val CHOICE_PADDING = 12.dp
    val CHOICE_GROUP_PADDING = 8.dp

    /** Fixed green for a "working" status, the same in light and dark */
    val ACCESS_GREEN = Color(0xFF1E8E3E)

    /** Width of the fade at each edge of text that doesn't fit */
    val FADE_EDGE = 24.dp

    /** Bright accents for the colorful icon containers */
    val ACCENT_PALETTE = listOf(
        Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFF9AB00), Color(0xFFEA4335),
        Color(0xFFA142F4), Color(0xFF24C1E0), Color(0xFFFA7B17), Color(0xFFF538A0)
    )

    /** Share of the pull spent growing the chip into a full-width button (the rest fills the screen) */
    const val CHIP_PHASE = 0.35f

    /** Source code label size on the full-width button and on the full screen (1 = chip) */
    const val LABEL_FULL_BUTTON = 1.3f
    const val LABEL_FULL_SCREEN = 2.2f

    /** Gap above the Source code chip until the rows have been measured (then it's computed) */
    val LIST_BOTTOM_GAP = 18.dp

    /** Limits for the computed gap above the chip (on top of the gesture bar's height) */
    val CHIP_GAP_MIN = 8.dp
    val CHIP_GAP_MAX = 160.dp

    /** Scrolled to the end, space between the header and the first row the list stops at */
    val END_ROW_GAP = 8.dp

    /** Extra space under the list only, to balance the gesture bar's visual weight */
    val NAV_BAR_OPTICAL = 16.dp

    /** Header blur at the top of the list, and once scrolled [HEADER_BLUR_DISTANCE] */
    val HEADER_BLUR_MIN = 8.dp
    val HEADER_BLUR_MAX = 28.dp
    val HEADER_BLUR_DISTANCE = 240.dp

    /** Shadow under the header: how far it reaches, and how dark it starts */
    val HEADER_SHADOW = 10.dp
    const val HEADER_SHADOW_ALPHA = 0.025f

    /** How much of the background color covers the blurred list behind the header */
    const val HEADER_TINT_ALPHA = 0.72f

    /** How collapsed the header is (0..1) when its shadow starts to appear */
    const val SHADOW_FROM = 0.5f

    /** Space between rows in the list */
    val ROW_SPACING = 2.dp

    /** Source code chip at rest, and as the full-width button it grows into */
    val CHIP_HEIGHT = 40.dp
    val CHIP_HEIGHT_FULL = 64.dp

    /** Padding of the list's sides */
    val LIST_SIDE_PADDING = 16.dp

    /** Preview container: corner radius, outline width, inner padding, and the space below it */
    val PREVIEW_CORNER = 32.dp
    val TAKEOVER_CORNER = 32.dp
    const val PREVIEW_FADE_MS = 180L
    val PREVIEW_BORDER = 1.5.dp
    val PREVIEW_PADDING = 24.dp
    val PREVIEW_GAP_BELOW = 8.dp

    /** Preview container fill: how far from primaryContainer toward surfaceContainerLowest */
    const val PREVIEW_FILL_BLEND = 0.55f

    /** Preview container outline: how far from primaryContainer toward primary */
    const val PREVIEW_BORDER_BLEND = 0.6f
}
