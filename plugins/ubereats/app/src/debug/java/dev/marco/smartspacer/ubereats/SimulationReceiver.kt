package dev.marco.smartspacer.ubereats

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kieronquinn.app.smartspacer.sdk.provider.SmartspacerTargetProvider

/**
 * Debug builds only: injects a synthetic Uber Eats order so the Target can be checked without one.
 *
 * `adb shell am broadcast -n <applicationId>/dev.marco.smartspacer.ubereats.SimulationReceiver --ei progress 40`
 * `adb shell am broadcast -n <applicationId>/dev.marco.smartspacer.ubereats.SimulationReceiver --ez clear true`
 */
class SimulationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_CLEAR, false)) {
            OrderStore.state = null
        } else {
            val sample = SampleOrder.create(context)
            val progress = intent.getIntExtra(EXTRA_PROGRESS, NO_PROGRESS)
            OrderStore.state = if (progress in 0..PERCENT_MAX) {
                sample.copy(progress = progress / PERCENT_MAX.toFloat())
            } else sample
        }
        SmartspacerTargetProvider.notifyChange(context, UberEatsTarget::class.java)
    }

    private companion object {
        const val EXTRA_PROGRESS = "progress"
        const val EXTRA_CLEAR = "clear"
        const val NO_PROGRESS = -1
        const val PERCENT_MAX = 100
    }
}
