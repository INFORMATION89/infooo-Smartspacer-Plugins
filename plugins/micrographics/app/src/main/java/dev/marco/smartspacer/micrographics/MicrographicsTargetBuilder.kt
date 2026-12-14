package dev.marco.smartspacer.micrographics

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon as AndroidIcon
import com.kieronquinn.app.smartspacer.sdk.model.SmartspaceTarget
import com.kieronquinn.app.smartspacer.sdk.model.uitemplatedata.Icon
import com.kieronquinn.app.smartspacer.sdk.model.uitemplatedata.Text
import com.kieronquinn.app.smartspacer.sdk.utils.TargetTemplate
import dev.marco.smartspacer.micrographics.model.MicrographicsPresentation
import java.time.ZoneId

/**
 * Builds the target: custom RemoteViews with a Basic fallback (title = the first line,
 * subtitle = the second). The settings preview uses the same builder with [isPreview], which
 * only changes the target id; nothing here ever attaches an action.
 */
class MicrographicsTargetBuilder(
    private val context: Context,
    private val presentation: MicrographicsPresentation,
    private val isPreview: Boolean,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val font: TargetFont = targetFont(context),
) {
    fun spec(smartspacerId: String = ""): TargetSpec =
        createTargetSpec(presentation, isPreview, smartspacerId, ResourceTargetTexts(context, zone), font)

    fun build(smartspacerId: String = ""): TargetTemplate.RemoteViews {
        val spec = spec(smartspacerId)
        val icon = Icon(AndroidIcon.createWithResource(context, R.drawable.ic_target))
        val fallback = fallbackTemplate(spec, ComponentName(context, MicrographicsTargetProvider::class.java), icon)
        return TargetTemplate.RemoteViews(TargetRemoteViews.create(context, spec), fallback)
    }

    companion object {
        /** The standard Basic target for hosts that cannot render the custom layout */
        fun fallbackTemplate(spec: TargetSpec, component: ComponentName, icon: Icon?): TargetTemplate.Basic =
            TargetTemplate.Basic(
                id = spec.targetId,
                componentName = component,
                featureType = SmartspaceTarget.FEATURE_UNDEFINED,
                title = Text(spec.fallbackTitle),
                subtitle = Text(spec.fallbackSubtitle),
                icon = icon,
            )
    }
}
