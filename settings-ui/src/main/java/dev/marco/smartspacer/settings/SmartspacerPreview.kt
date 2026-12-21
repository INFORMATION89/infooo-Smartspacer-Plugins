package dev.marco.smartspacer.settings

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import com.kieronquinn.app.smartspacer.sdk.client.views.SmartspacerView
import com.kieronquinn.app.smartspacer.sdk.client.views.base.SmartspacerBasePageView.SmartspaceTargetInteractionListener
import com.kieronquinn.app.smartspacer.sdk.model.SmartspaceTarget

/**
 * Never lets a tap do anything. A null listener would let the SDK run the target's tap
 * actions (open apps, send intents), so the preview always gets this one, which swallows
 * every click and long press.
 */
internal object NoOpInteractionListener : SmartspaceTargetInteractionListener {
    override fun onInteraction(target: SmartspaceTarget, actionId: String?) = Unit
    override fun onLongPress(target: SmartspaceTarget): Boolean = true
    override fun launch(isBlocking: Boolean, block: () -> Unit) = Unit
}

/** What the view was last given, so [SmartspacerView.setTarget] only runs when something changed. */
private data class Rendered(val target: SmartspaceTarget, val tint: Int, val contentKey: Any?)

/**
 * Renders [target] with Smartspacer's own client renderer ([SmartspacerView]), so the preview is
 * the real card. Meant to sit inside [SettingsPreview].
 *
 * - Tinted pure black or pure white, whichever contrasts with the container. The SDK picks the
 *   light RemoteViews theme only when the tint is exactly black (`tint == Color.BLACK`), so any
 *   other dark tint would give custom RemoteViews white text on a light container. No shadow; as
 *   tall as the card needs.
 * - Not interactive: taps do nothing, at the Compose level (an overlay takes the touches, while
 *   leaving scroll gestures to the list) and in the SDK ([NoOpInteractionListener]).
 * - [SmartspacerView.setTarget] runs only when [target] (or the tint) actually changes.
 * - When [contentKey] changes, the new card fades in with a plain view alpha animation. There is deliberately
 *   no transition (AndroidX Transition, AnimatedContent) around the swap: the SDK rebuilds its
 *   child views inside setTarget, and an outgoing transition on them crashes.
 * - A null [target] shows nothing.
 */
@Composable
fun SmartspacerPreview(
    target: SmartspaceTarget?,
    modifier: Modifier = Modifier,
    contentKey: Any? = Unit
) {
    if (target == null) return
    val tint = previewTint(MaterialTheme.colorScheme.onPrimaryContainer.luminance())
    Box(modifier.fillMaxWidth()) {
        AndroidView(
            factory = { context ->
                SmartspacerView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    // Nothing in the preview takes focus or reads as a button
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                }
            },
            update = { view ->
                val next = Rendered(target, tint, contentKey)
                val previous = view.tag as? Rendered
                if (previous != next) {
                    view.tag = next
                    view.setTarget(
                        target,
                        NoOpInteractionListener,
                        tint,
                        false
                    )
                    // Only the incoming card fades; the first one just appears
                    if (previous != null && previous.contentKey != contentKey) {
                        view.animate().cancel()
                        view.alpha = 0f
                        view.animate().alpha(1f).setDuration(SettingsTokens.PREVIEW_FADE_MS).start()
                    }
                }
            },
            onRelease = { it.animate().cancel() },
            modifier = Modifier.fillMaxWidth()
        )
        // Takes the touches before the view can. It doesn't consume them, so the list behind
        // still scrolls when a drag starts on the preview.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent() }
        })
    }
}

/** Luminance above which the container's content color counts as light. */
private const val LIGHT_CONTENT_LUMINANCE = 0.5f

/**
 * The SDK's two supported tints: [android.graphics.Color.BLACK] selects the light RemoteViews
 * theme, [android.graphics.Color.WHITE] the dark one.
 */
internal fun previewTint(contentLuminance: Float): Int =
    if (contentLuminance > LIGHT_CONTENT_LUMINANCE) android.graphics.Color.WHITE
    else android.graphics.Color.BLACK
