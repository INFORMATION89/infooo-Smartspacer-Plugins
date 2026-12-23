package com.kieronquinn.app.smartspacer.plugin.uber

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.kieronquinn.app.smartspacer.sdk.SmartspacerConstants.EXTRA_SMARTSPACER_ID
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConfigurationReuseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun intent(id: String) = Intent()
        .setComponent(ComponentName(
            instrumentation.targetContext.packageName,
            "${instrumentation.targetContext.packageName}.ui.activities.UberConfigurationActivity"
        ))
        .putExtra(EXTRA_SMARTSPACER_ID, id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun resumed(): Activity {
        lateinit var activity: Activity
        instrumentation.runOnMainSync {
            activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).single()
        }
        return activity
    }

    /** The screen is singleInstance: opening another Target's settings must switch to that Target */
    @Test fun openingAnotherInstanceEditsThatInstance() {
        instrumentation.startActivitySync(intent("first"))
        instrumentation.targetContext.startActivity(intent("second"))
        Thread.sleep(2_000)
        instrumentation.waitForIdleSync()
        val activity = resumed()
        assertEquals("second", activity.intent.getStringExtra(EXTRA_SMARTSPACER_ID))
        instrumentation.runOnMainSync { activity.finish() }
    }
}
