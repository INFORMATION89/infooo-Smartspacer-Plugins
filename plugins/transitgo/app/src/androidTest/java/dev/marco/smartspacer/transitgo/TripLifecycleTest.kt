package dev.marco.smartspacer.transitgo

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The reader's state across posts, removals and reconnection, with synthetic notifications */
@RunWith(AndroidJUnit4::class)
class TripLifecycleTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Suppress("DEPRECATION")
    private fun posted(notification: Notification, id: Int = 1, pkg: String = TransitNotificationContract.PACKAGE_NAME) =
        StatusBarNotification(pkg, pkg, id, null, 0, 0, 0, notification, Process.myUserHandle(), System.currentTimeMillis())

    private fun trip(title: String, flags: Int = Notification.FLAG_FOREGROUND_SERVICE) =
        Notification.Builder(context, TransitNotificationContract.GO_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setSubText("in 16 minutes")
            .build()
            .also { it.flags = it.flags or flags }

    @Before fun reset() = TripReader.onLost(context)

    @Test fun onlyTheLiveTripIsShownAndOnlyItsRemovalClearsIt() {
        TripReader.onPosted(context, posted(trip("One-off alert", flags = 0), id = 2))
        assertNull(GoStore.state)
        val live = posted(trip("Sample instruction"))
        TripReader.onPosted(context, live)
        assertEquals("Sample instruction", GoStore.state?.title)
        TripReader.onRemoved(context, posted(trip("x"), id = 9).key)
        assertEquals("Sample instruction", GoStore.state?.title)
        TripReader.onRemoved(context, live.key)
        assertNull(GoStore.state)
    }

    @Test fun disconnectionClearsAndReconnectionRestores() {
        val live = posted(trip("Sample instruction"))
        TripReader.onPosted(context, live)
        TripReader.onLost(context)
        assertNull(GoStore.state)
        TripReader.onPosted(context, live)
        assertEquals("in 16 minutes", GoStore.state?.text)
        TripReader.onLost(context)
    }

    /** A layout without Transit's view ids (renamed, or a redesign) yields nothing, not a crash */
    @Test fun unknownLayoutDegradesToEmpty() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val rendered = ChipRenderer.render(context, RemoteViews(context.packageName, android.R.layout.simple_list_item_1))
            assertEquals(ChipRenderer.Rendered(null, null, null, null, null, null), rendered)
        }
    }
}
