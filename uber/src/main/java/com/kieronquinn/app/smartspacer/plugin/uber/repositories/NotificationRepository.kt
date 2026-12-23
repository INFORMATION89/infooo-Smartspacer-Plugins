package com.kieronquinn.app.smartspacer.plugin.uber.repositories

import android.content.Context
import android.util.Log
import com.kieronquinn.app.smartspacer.plugin.uber.drawing.drawNotificationData
import com.kieronquinn.app.smartspacer.plugin.uber.model.NotificationData
import com.kieronquinn.app.smartspacer.plugin.uber.model.TargetData
import com.kieronquinn.app.smartspacer.plugin.uber.targets.UberTarget
import com.kieronquinn.app.smartspacer.sdk.provider.SmartspacerNotificationProvider
import com.kieronquinn.app.smartspacer.sdk.provider.SmartspacerTargetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface NotificationRepository {

    val previewData: StateFlow<TargetData?>

    fun setNotifications(notifications: List<NotificationData>)
    fun dismissNotification(id: String): Boolean
    fun getTargetData(): List<TargetData>

}

class NotificationRepositoryImpl(private val context: Context): NotificationRepository {

    private val scope = MainScope()
    //Read from Smartspacer's binder threads
    @Volatile
    private var targetData = emptyList<TargetData>()
    private val mutablePreviewData = MutableStateFlow<TargetData?>(null)
    override val previewData: StateFlow<TargetData?> = mutablePreviewData.asStateFlow()
    //One at a time and in arrival order, so an older update can never replace a newer one
    private val updates = Dispatchers.IO.limitedParallelism(1)

    override fun setNotifications(notifications: List<NotificationData>) {
        scope.launch(updates) {
            updateTargets(notifications)
        }
    }

    override fun dismissNotification(id: String): Boolean {
        val targetData = targetData.firstOrNull { it.notification.id.toString() == id }
            ?: return false
        SmartspacerNotificationProvider.dismissNotification(context, targetData.notification)
        return true
    }

    private fun updateTargets(notifications: List<NotificationData>) {
        targetData = notifications.map {
            it.toTargetData()
        }
        mutablePreviewData.value = targetData.firstOrNull()
        SmartspacerTargetProvider.notifyChange(context, UberTarget::class.java)
    }

    private fun NotificationData.toTargetData(): TargetData {
        val image = try {
            context.drawNotificationData(this)
        }catch (e: Exception) {
            Log.w("UberPlugin", "Failed to render Uber target image (${e.javaClass.simpleName})")
            null
        }
        return TargetData(notification, icon, title, subtitle, image, progress)
    }

    override fun getTargetData(): List<TargetData> {
        return targetData
    }

}
