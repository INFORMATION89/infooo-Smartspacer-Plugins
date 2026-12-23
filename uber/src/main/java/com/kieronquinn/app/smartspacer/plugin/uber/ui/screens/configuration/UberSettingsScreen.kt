package com.kieronquinn.app.smartspacer.plugin.uber.ui.screens.configuration

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import com.kieronquinn.app.smartspacer.plugin.uber.BuildConfig
import com.kieronquinn.app.smartspacer.plugin.uber.R
import com.kieronquinn.app.smartspacer.plugin.uber.model.TargetData
import com.kieronquinn.app.smartspacer.plugin.uber.notifications.UberTripLogic
import com.kieronquinn.app.smartspacer.plugin.uber.targets.UberTarget.UberTargetData
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UberSettingsScreen(
    settings: UberTargetData?,
    preview: TargetData?,
    onDynamicChanged: (Boolean) -> Unit,
    onHideChanged: (Boolean) -> Unit,
    onPercentageChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val haze = rememberHazeState()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colors = MaterialTheme.colorScheme
    val sourceUrl = stringResource(R.string.configuration_source_url)
    val listState = rememberLazyListState()
    val blurDistance = with(LocalDensity.current) { UberSettingsTokens.HEADER_BLUR_DISTANCE.toPx() }
    val headerBlur = {
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / blurDistance).coerceIn(0f, 1f)
    }
    // The Style block reads listState, so the blur follows the scroll without recomposition
    val headerHazeStyle = remember(colors) {
        HazeBlurStyle {
            backgroundColor(colors.surfaceContainer)
            colorEffects(listOf(HazeColorEffect.tint(colors.surfaceContainer.copy(alpha = UberSettingsTokens.HEADER_TINT_ALPHA))))
            noiseFactor(0f)
            blurRadius(lerp(UberSettingsTokens.HEADER_BLUR_MIN, UberSettingsTokens.HEADER_BLUR_MAX, headerBlur()))
        }
    }
    var touchStartedAtEnd by remember { mutableStateOf(false) }
    var touchStartY by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val openSource = { context.startActivity(Intent(Intent.ACTION_VIEW, sourceUrl.toUri())); Unit }
    val pull = rememberPullToOpen(armed = { touchStartedAtEnd }, startY = { touchStartY }, onOpen = openSource)
    // The theme's own motion, so the pull settles like every other transition in the app
    val pullProgress by animateFloatAsState(pull.progress, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "source pull")
    val chipPhase = FastOutSlowInEasing.transform((pullProgress / UberSettingsTokens.CHIP_PHASE).coerceIn(0f, 1f))
    val takeover = FastOutSlowInEasing.transform(((pullProgress - UberSettingsTokens.CHIP_PHASE) / (1f - UberSettingsTokens.CHIP_PHASE)).coerceIn(0f, 1f))
    var chipBounds by remember { mutableStateOf<Rect?>(null) }
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = colors.surfaceContainer,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.target_label), fontWeight = FontWeight.SemiBold) },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                modifier = Modifier.hazeBlur(input = HazeInput.Backdrop(haze), style = headerHazeStyle)
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(haze).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touchStartedAtEnd = !listState.canScrollForward
                    touchStartY = down.position.y
                }
            }.nestedScroll(pull.connection),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(UberSettingsTokens.ROW_SPACING)
        ) {
            item { UberPreview(preview, settings) }
            item { SectionHeader(R.string.configuration_section_card) }
            item {
                UberToggleRow(
                    settings?.showExpandedInfo == true, settings != null,
                    R.string.configuration_show_expanded_info_title, R.string.configuration_show_expanded_info_content,
                    Icons.Rounded.DirectionsCar, MaterialShapes.Cookie9Sided.toShape(), true, onDynamicChanged
                )
            }
            item {
                UberToggleRow(
                    settings?.showProgressPercentage == true, settings != null,
                    R.string.configuration_show_percentage_title, R.string.configuration_show_percentage_content,
                    Icons.Rounded.Percent, MaterialShapes.Arch.toShape(), false, onPercentageChanged
                )
            }
            item { SectionHeader(R.string.configuration_section_lock_screen) }
            item {
                UberToggleRow(
                    settings?.hideNotification == true, settings != null,
                    R.string.configuration_hide_notification_title, R.string.configuration_hide_notification_content,
                    if (settings?.hideNotification == true) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    MaterialShapes.Sunny.toShape(), false, onHideChanged
                )
            }
            item {
                Box(Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 24.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        onClick = openSource,
                        shape = RoundedCornerShape(50), color = lerp(colors.surfaceContainerHigh, colors.primaryContainer, chipPhase),
                        border = BorderStroke(1.dp, lerp(colors.outlineVariant, colors.primary.copy(alpha = 0.5f), chipPhase)),
                        modifier = Modifier.fillMaxWidth().layout { measurable, constraints ->
                            val natural = measurable.maxIntrinsicWidth(constraints.maxHeight).coerceAtMost(constraints.maxWidth)
                            val width = (natural + (constraints.maxWidth - natural) * chipPhase).roundToInt()
                            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                            layout(constraints.maxWidth, placeable.height) { placeable.place((constraints.maxWidth - width) / 2, 0) }
                        }.height(lerp(UberSettingsTokens.CHIP_HEIGHT, UberSettingsTokens.CHIP_HEIGHT_FULL, chipPhase))
                            .onGloballyPositioned { chipBounds = it.boundsInRoot() }
                            .graphicsLayer { alpha = if (takeover > 0f) 0f else 1f }
                    ) {
                        Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                            UberSourceLabel(1f + (UberSettingsTokens.LABEL_FULL_BUTTON - 1f) * chipPhase)
                        }
                    }
                }
            }
        }
    }
    if (takeover > 0f && chipBounds != null) {
        val from = chipBounds!!
        // Clickable too: once it covers the chip, a tap here should still open the repo
        Surface(
            onClick = openSource,
            shape = RoundedCornerShape(lerp(32.dp, 0.dp, takeover)),
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            modifier = Modifier.fillMaxSize().layout { measurable, constraints ->
                val left = from.left * (1f - takeover)
                val top = from.top * (1f - takeover)
                val right = from.right + (constraints.maxWidth - from.right) * takeover
                val bottom = from.bottom + (constraints.maxHeight - from.bottom) * takeover
                val placeable = measurable.measure(Constraints.fixed((right - left).roundToInt(), (bottom - top).roundToInt()))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(left.roundToInt(), top.roundToInt()) }
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                UberSourceLabel(UberSettingsTokens.LABEL_FULL_BUTTON + (UberSettingsTokens.LABEL_FULL_SCREEN - UberSettingsTokens.LABEL_FULL_BUTTON) * takeover)
            }
        }
    }
    }
}

@Composable
private fun UberSourceLabel(scale: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Icon(painterResource(R.drawable.ic_github), null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.configuration_source_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun UberPreview(preview: TargetData?, settings: UberTargetData?) {
    val expanded = settings?.showExpandedInfo ?: true
    val subtitle = preview?.let { data ->
        UberTripLogic.subtitleWithPercentage(data.subtitle, data.progress, settings?.showProgressPercentage == true)
    }
    val colors = MaterialTheme.colorScheme
    Column {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = lerp(colors.primaryContainer, colors.surfaceContainerLowest, 0.55f),
            border = BorderStroke(1.5.dp, lerp(colors.primaryContainer, colors.primary, 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                .animateContentSize(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(preview?.title ?: stringResource(R.string.configuration_preview_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = colors.onPrimaryContainer)
                AnimatedContent(targetState = expanded, label = "preview") { show ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp).height(32.dp)) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(subtitle ?: stringResource(if (show) R.string.configuration_preview_dynamic else R.string.configuration_preview_basic), style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer, maxLines = 1)
                        }
                        if (show && preview?.image != null) {
                            Image(preview.image.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                        }
                    }
                }
            }
        }
        if (preview == null) Text(stringResource(R.string.configuration_preview_example), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 4.dp))
    }
}

@Composable
private fun UberToggleRow(checked: Boolean, enabled: Boolean, title: Int, summary: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, shape: androidx.compose.ui.graphics.Shape, colorfulWhenOn: Boolean, onChange: (Boolean) -> Unit) {
    var accent by remember { mutableStateOf(UberSettingsTokens.ACCENT_PALETTE.random()) }
    val toggle: (Boolean) -> Unit = { value ->
        if (value && !checked) accent = (UberSettingsTokens.ACCENT_PALETTE - accent).random()
        onChange(value)
    }
    SettingRow(icon, shape, title, summary, Position.Single, if (checked && colorfulWhenOn) accent else null, onClick = { if (enabled) toggle(!checked) }) {
        Switch(checked = checked, enabled = enabled, onCheckedChange = toggle, thumbContent = if (checked) {{ Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }} else null)
    }
}
