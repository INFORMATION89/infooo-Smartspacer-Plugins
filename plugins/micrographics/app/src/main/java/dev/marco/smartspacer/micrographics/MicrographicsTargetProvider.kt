package dev.marco.smartspacer.micrographics

import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import com.kieronquinn.app.smartspacer.sdk.model.SmartspaceTarget
import com.kieronquinn.app.smartspacer.sdk.provider.SmartspacerTargetProvider
import dev.marco.smartspacer.micrographics.model.CalendarState
import dev.marco.smartspacer.micrographics.model.MicrographicsData
import dev.marco.smartspacer.micrographics.model.derivePresentation
import java.time.Instant
import java.time.ZoneId

/**
 * Smartspacer target. Debug builds show synthetic sample data; release builds show the real date
 * only (weather and calendar stay unavailable until real sources are approved in Phase D).
 */
class MicrographicsTargetProvider : SmartspacerTargetProvider() {

    override fun getSmartspaceTargets(smartspacerId: String): List<SmartspaceTarget> {
        val ctx = provideContext()
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val data = if (BuildConfig.DEBUG) {
            SampleData.create(now, zone, ctx.getString(R.string.sample_event_title), debugSampleState(ctx))
        } else {
            MicrographicsData(date = now.atZone(zone).toLocalDate(), weather = null, calendar = CalendarState.Unavailable)
        }
        val presentation = derivePresentation(data, now, zone)
        return listOf(MicrographicsTargetBuilder(ctx, presentation, isPreview = false, zone = zone).build(smartspacerId).create())
    }

    override fun getConfig(smartspacerId: String?): Config {
        val ctx = provideContext()
        return Config(
            label = ctx.getString(R.string.target_label),
            description = ctx.getString(R.string.target_description),
            icon = AndroidIcon.createWithResource(ctx, R.drawable.ic_target),
            // A minimum: the countdown and the midnight date change need periodic refreshes
            refreshPeriodMinutes = REFRESH_PERIOD_MINUTES,
            // The target's settings button in Smartspacer opens the plugin's settings screen
            configActivity = Intent(ctx, MicrographicsSettingsActivity::class.java),
        )
    }

    override fun onDismiss(smartspacerId: String, targetId: String): Boolean = false

    private companion object {
        /** Countdowns are in whole minutes */
        const val REFRESH_PERIOD_MINUTES = 1
    }
}
