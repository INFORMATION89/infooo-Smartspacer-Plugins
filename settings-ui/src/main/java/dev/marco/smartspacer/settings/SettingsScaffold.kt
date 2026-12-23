package dev.marco.smartspacer.settings

import android.app.Activity
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.net.toUri
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt

/**
 * The "Source code" pill at the bottom of a settings screen.
 *
 * @param url opened in the browser when the pill is tapped or pulled open
 * @param label the pill's text, e.g. "Source code"
 * @param version shown dimmed after the label (" · v1.0"); null for none
 */
@Immutable
class SourceCode(val url: String, val label: String, val version: String? = null)

/**
 * Tells [SettingsScaffold] which list items to size the footer from. The space around the
 * source pill is chosen so that, scrolled to the end, one of [rows] sits just under the header.
 *
 * @param items keys of every item from the first measured row down to the last, in order
 * @param rows keys of the card rows among [items] (not section labels), first choice first
 * @param rowsAfterCard keys in [rows] that directly follow another card, not a section label
 */
@Immutable
class SettingsEndLayout(
    val items: List<String> = emptyList(),
    val rows: List<String> = emptyList(),
    val rowsAfterCard: Set<String> = emptySet()
)

/** Distance from [key]'s top to the end of the last item, or null until all their sizes are known. */
internal fun spanFrom(key: String, items: List<String>, sizes: Map<String, Int>, spacingPx: Int): Int? {
    val keys = items.drop(items.indexOf(key))
    val measured = keys.map { sizes[it] }
    return if (measured.any { it == null }) null else measured.sumOf { it!! } + spacingPx * (keys.size - 1)
}

/** The gap above the source pill: the first candidate that leaves room, kept within the nav bar's limits. */
internal fun chipGapFor(gaps: List<Dp>, nav: Dp): Dp =
    (gaps.firstOrNull { it >= nav + SettingsTokens.CHIP_GAP_MIN } ?: gaps.lastOrNull())
        ?.coerceIn(nav + SettingsTokens.CHIP_GAP_MIN, nav + SettingsTokens.CHIP_GAP_MAX)
        ?: (nav + SettingsTokens.LIST_BOTTOM_GAP)

/** Header shadow strength: 0 until the bar is [SettingsTokens.SHADOW_FROM] collapsed, 1 when fully collapsed. */
internal fun headerShadowShown(collapsedFraction: Float): Float =
    ((collapsedFraction - SettingsTokens.SHADOW_FROM) / (1f - SettingsTokens.SHADOW_FROM)).coerceIn(0f, 1f)

/** Pull phases: first the pill grows into a full-width button (0..CHIP_PHASE), then it fills the screen. */
internal fun chipPhaseOf(progress: Float): Float =
    FastOutSlowInEasing.transform((progress / SettingsTokens.CHIP_PHASE).coerceIn(0f, 1f))

internal fun takeoverPhaseOf(progress: Float): Float =
    FastOutSlowInEasing.transform(((progress - SettingsTokens.CHIP_PHASE) / (1f - SettingsTokens.CHIP_PHASE)).coerceIn(0f, 1f))

/**
 * A settings screen: a large collapsing title over a frosted (Haze) header, a scrolling list
 * ([content]) that blurs through the header, and a [source] pill at the end of the list that
 * grows to fill the screen as you pull past the end and then opens [SourceCode.url].
 * Wrap it in [SettingsTheme].
 *
 * @param title the large app bar title
 * @param endLayout optional, so the pill's gaps are sized from the last rows (see [SettingsEndLayout])
 * @param content the list; give the items named in [endLayout] stable keys
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScaffold(
    title: String,
    source: SourceCode,
    modifier: Modifier = Modifier,
    endLayout: SettingsEndLayout = SettingsEndLayout(),
    content: LazyListScope.() -> Unit
) {
    val context = LocalContext.current
    val openSource = {
        val intent = Intent(Intent.ACTION_VIEW, source.url.toUri())
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    // The list blurs through the header once it scrolls under it
    val haze = rememberHazeState()

    // Where the list stops: the space around the source pill is sized so that, scrolled
    // to the end, a row sits just under the header (any section label above it tucked away
    // beneath it), whatever the language or text size makes the rows' height. The first
    // card row if it fits; if the rows are too tall for that, the next row, and so on.
    val density = LocalDensity.current
    val screenPx = LocalWindowInfo.current.containerSize.height
    val headerBottomPx = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopAppBarDefaults.TopAppBarExpandedHeight).toPx()
    }
    // Heights of the end rows, recorded as each one is laid out. Scrolling down, every row has
    // been on screen before the end of the list comes into view, so the end is settled before
    // you reach it and doesn't move under your finger.
    val itemSizes = remember { mutableStateMapOf<String, Int>() }
    LaunchedEffect(listState, endLayout) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo
                .filter { it.key in endLayout.items }
                .associate { it.key as String to it.size }
        }.collect { itemSizes.putAll(it) }
    }
    val rowSpacingPx = with(density) { SettingsTokens.ROW_SPACING.roundToPx() }
    val shadowColor = Color.Black
    // 0 at the top of the list, 1 once it has scrolled SettingsTokens.HEADER_BLUR_DISTANCE
    val blurDistancePx = with(density) { SettingsTokens.HEADER_BLUR_DISTANCE.toPx() }
    val headerBlur = {
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / blurDistancePx).coerceIn(0f, 1f)
    }
    val headerColor = MaterialTheme.colorScheme.surfaceContainer
    // The Style block reads listState, so the blur follows the scroll without recomposition
    val headerHazeStyle = remember(headerColor) {
        HazeBlurStyle {
            backgroundColor(headerColor)
            colorEffects(listOf(HazeColorEffect.tint(headerColor.copy(alpha = SettingsTokens.HEADER_TINT_ALPHA))))
            noiseFactor(0f)
            blurRadius(lerp(SettingsTokens.HEADER_BLUR_MIN, SettingsTokens.HEADER_BLUR_MAX, headerBlur()))
        }
    }
    // Whether the current touch started with the list already at the bottom
    var touchStartedAtEnd by remember { mutableStateOf(false) }
    // Where that touch started, so a swipe from anywhere has room to open the repo
    var touchStartY by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val pullToOpen = rememberPullToOpen(armed = { touchStartedAtEnd }, startY = { touchStartY }) { openSource() }
    // A light spring follows the finger, smoothing out uneven touch events, and each phase is
    // eased so it starts and settles gently instead of moving at a constant rate.
    val progress by animateFloatAsState(
        pullToOpen.progress,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pull"
    )
    val chipPhase = chipPhaseOf(progress)
    val takeover = takeoverPhaseOf(progress)
    var chipBounds by remember { mutableStateOf<Rect?>(null) }
    Box(modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            topBar = {
                LargeTopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    scrollBehavior = scroll,
                    // Clear bar; with the list under it, a frosted (blurred, tinted) material
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent
                    ),
                    // Always frosted; the blur gets stronger the further the list is scrolled
                    modifier = Modifier
                        // Very soft shadow just under the header's edge, so it reads as sitting on
                        // top of the list. Hidden until the header has collapsed halfway, then it
                        // fades in, reaching full strength once the header is fully collapsed.
                        .drawWithContent {
                            drawContent()
                            val shown = headerShadowShown(scroll.state.collapsedFraction)
                            if (shown > 0f) drawRect(
                                Brush.verticalGradient(
                                    0f to shadowColor.copy(alpha = SettingsTokens.HEADER_SHADOW_ALPHA * shown),
                                    1f to Color.Transparent,
                                    startY = size.height, endY = size.height + SettingsTokens.HEADER_SHADOW.toPx()
                                ),
                                topLeft = Offset(0f, size.height),
                                size = Size(size.width, SettingsTokens.HEADER_SHADOW.toPx())
                            )
                        }
                        // The screen's own background color, mostly opaque, and no grain: the
                        // header matches the background exactly, with only the blurred list
                        // showing through it
                        .hazeBlur(input = HazeInput.Backdrop(haze), style = headerHazeStyle)
                )
            }
        ) { padding ->
            val nav = padding.calculateBottomPadding()
            // Gap above the chip; the gap below is this plus SettingsTokens.NAV_BAR_OPTICAL. From the first row's
            // top to the screen's bottom: rows + gap + chip + gap + optical = the room under the
            // header, so: gap = (room - rows - chip - optical) / 2
            val gaps = endLayout.rows.mapNotNull { key ->
                spanFrom(key, endLayout.items, itemSizes, rowSpacingPx)?.let { span ->
                    // A row under a section label sits a little below the header (the label
                    // hides beneath it); a row right after another card sits with that card's
                    // bottom exactly at the header's edge, so no sliver of it shows
                    val below = if (key in endLayout.rowsAfterCard) SettingsTokens.ROW_SPACING else SettingsTokens.END_ROW_GAP
                    with(density) {
                        ((screenPx - headerBottomPx - below.toPx() - span - (SettingsTokens.CHIP_HEIGHT + SettingsTokens.NAV_BAR_OPTICAL).toPx()) / 2f).toDp()
                    }
                }
            }
            val chipGap = chipGapFor(gaps, nav)
            LazyColumn(
                contentPadding = PaddingValues(
                    start = SettingsTokens.LIST_SIDE_PADDING, end = SettingsTokens.LIST_SIDE_PADDING,
                    top = padding.calculateTopPadding(),
                    // The gesture bar takes up more visual space than its inset, so a little
                    // extra room below keeps the Source code chip looking centered
                    bottom = chipGap + SettingsTokens.NAV_BAR_OPTICAL
                ),
                verticalArrangement = Arrangement.spacedBy(SettingsTokens.ROW_SPACING),
                state = listState,
                modifier = Modifier.fillMaxSize()
                    .hazeSource(haze)
                    // Note where each touch starts, without taking the touch from the list
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            touchStartedAtEnd = !listState.canScrollForward
                            touchStartY = down.position.y
                        }
                    }
                    .nestedScroll(pullToOpen.connection)
            ) {
                content()

                // Sits at the end of the list; grows as you pull past the end (see rememberPullToOpen)
                item {
                    // Same gap above the resting chip as below it (to the screen's bottom edge,
                    // past the gesture bar): footer = that gap + the chip, minus the row spacing
                    // the list already adds above it
                    Box(Modifier.fillMaxWidth().height(chipGap - SettingsTokens.ROW_SPACING + SettingsTokens.CHIP_HEIGHT)) {
                        SourceChip(
                            source, chipPhase, openSource,
                            Modifier.align(Alignment.BottomCenter)
                                // Grows up past the footer's top as it's pulled, so the list's
                                // length never changes
                                .wrapContentHeight(Alignment.Bottom, unbounded = true)
                                .onGloballyPositioned { chipBounds = it.boundsInRoot() }
                                // Hidden while the full-screen version takes over from it
                                .graphicsLayer { alpha = if (takeover > 0f) 0f else 1f }
                        )
                    }
                }
            }
        }
        SourceTakeover(source, takeover, chipBounds)
    }
}

/**
 * Second half of the pull: the full-width source button grows from where it sits until
 * it fills the whole screen (corners straightening, icon and text getting bigger), right as
 * the repo opens. Letting go shrinks it back into the button.
 */
@Composable
private fun SourceTakeover(source: SourceCode, t: Float, from: Rect?) {
    if (t <= 0f || from == null) return
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(lerp(SettingsTokens.TAKEOVER_CORNER, 0.dp, t)),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = Modifier
            .fillMaxSize()
            // Place a box between the button's bounds and the full screen
            .layout { measurable, c ->
                val w = c.maxWidth.toFloat(); val h = c.maxHeight.toFloat()
                val left = from.left * (1 - t)
                val top = from.top * (1 - t)
                val right = from.right + (w - from.right) * t
                val bottom = from.bottom + (h - from.bottom) * t
                val placeable = measurable.measure(
                    Constraints.fixed((right - left).roundToInt(), (bottom - top).roundToInt())
                )
                layout(c.maxWidth, c.maxHeight) { placeable.place(left.roundToInt(), top.roundToInt()) }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            SourceLabel(source, scale = SettingsTokens.LABEL_FULL_BUTTON + (SettingsTokens.LABEL_FULL_SCREEN - SettingsTokens.LABEL_FULL_BUTTON) * t)
        }
    }
}

/**
 * "[GitHub] Source code" chip at the bottom, opening the repo in the browser.
 * At [progress] 0 it's a small chip; it grows as you pull past the end of the list until, at
 * 1 (when the repo opens), it's a full-width button: taller, bigger icon and text, tinted.
 */
@Composable
private fun SourceChip(source: SourceCode, progress: Float, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val p = progress
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = lerp(colors.surfaceContainerHigh, colors.primaryContainer, p),
        contentColor = lerp(colors.onSurface, colors.onPrimaryContainer, p),
        border = BorderStroke(1.dp, lerp(colors.outlineVariant, colors.primary.copy(alpha = 0.5f), p)),
        modifier = modifier
            .fillMaxWidth()
            // Width goes from the chip's natural width to the full row
            .layout { measurable, constraints ->
                val natural = measurable.maxIntrinsicWidth(constraints.maxHeight)
                val w = (natural + (constraints.maxWidth - natural) * p).toInt()
                    .coerceIn(natural.coerceAtMost(constraints.maxWidth), constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place((constraints.maxWidth - w) / 2, 0)
                }
            }
            .height(lerp(SettingsTokens.CHIP_HEIGHT, SettingsTokens.CHIP_HEIGHT_FULL, p))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
            SourceLabel(source, scale = 1f + (SettingsTokens.LABEL_FULL_BUTTON - 1f) * p)
        }
    }
}

/**
 * "[GitHub] Source code", laid out once at its smallest size and enlarged with [scale] on the
 * GPU, so growing it doesn't re-measure the text on every frame.
 */
@Composable
private fun SourceLabel(source: SourceCode, scale: Float) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
) {
    Icon(painterResource(R.drawable.ic_settings_github), null, Modifier.size(18.dp))
    Spacer(Modifier.size(8.dp))
    // "Source code · v1.3.0", the version a bit dimmer
    val dim = LocalContentColor.current.copy(alpha = 0.7f)
    Text(
        buildAnnotatedString {
            append(source.label)
            source.version?.let { withStyle(SpanStyle(color = dim)) { append(" · v$it") } }
        },
        style = MaterialTheme.typography.labelLarge, maxLines = 1
    )
}
