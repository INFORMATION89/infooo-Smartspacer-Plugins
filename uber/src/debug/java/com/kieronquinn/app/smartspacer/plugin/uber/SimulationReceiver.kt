package com.kieronquinn.app.smartspacer.plugin.uber

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Process
import android.service.notification.StatusBarNotification
import com.kieronquinn.app.smartspacer.plugin.uber.model.NotificationData
import com.kieronquinn.app.smartspacer.plugin.uber.repositories.NotificationRepository
import org.koin.core.context.GlobalContext

/**
 * Debug builds only: injects a synthetic Uber trip so the Target can be checked without a ride.
 *
 * `adb shell am broadcast -n <applicationId>/com.kieronquinn.app.smartspacer.plugin.uber.SimulationReceiver --ei progress 40`
 * `adb shell am broadcast -n <applicationId>/com.kieronquinn.app.smartspacer.plugin.uber.SimulationReceiver --ez clear true`
 */
class SimulationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repository = GlobalContext.get().get<NotificationRepository>()
        if (intent.getBooleanExtra(EXTRA_CLEAR, false)) {
            repository.setNotifications(emptyList())
            return
        }
        val progress = intent.getIntExtra(EXTRA_PROGRESS, DEFAULT_PROGRESS)
            .coerceIn(0, 100) / 100f
        repository.setNotifications(listOf(sample(context, progress)))
    }

    @Suppress("DEPRECATION")
    private fun sample(context: Context, progress: Float): NotificationData {
        val title = context.getString(R.string.simulation_title)
        val subtitle = context.getString(R.string.simulation_subtitle)
        val notification = Notification.Builder(context)
            .setSmallIcon(R.drawable.ic_uber)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setProgress(PERCENT_MAX, (progress * PERCENT_MAX).toInt(), false)
            .build()
        val sbn = StatusBarNotification(
            UberPlugin.PACKAGE_NAME, UberPlugin.PACKAGE_NAME, NOTIFICATION_ID, null,
            0, 0, 0, notification, Process.myUserHandle(), System.currentTimeMillis()
        )
        return NotificationData(
            notification = sbn,
            icon = notification.smallIcon ?: Icon.createWithResource(context, R.drawable.ic_uber),
            title = title,
            subtitle = subtitle,
            progress = progress,
            progressCar = null,
            driver = null,
            car = null,
            expandedTitle = title,
            expandedSubtitle = subtitle,
            score = SAMPLE_SCORE
        )
    }

    private companion object {
        const val EXTRA_PROGRESS = "progress"
        const val EXTRA_CLEAR = "clear"
        const val DEFAULT_PROGRESS = 60
        const val PERCENT_MAX = 100
        const val NOTIFICATION_ID = 1
        const val SAMPLE_SCORE = 10
    }
}
