package dev.marco.smartspacer.ubereats

import android.app.Notification
import android.os.Process
import android.service.notification.StatusBarNotification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The reader's state across posts, removals and reconnection, with synthetic notifications */
@RunWith(AndroidJUnit4::class)
class OrderLifecycleTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Suppress("DEPRECATION")
    private fun posted(notification: Notification, id: Int = 1, pkg: String = EatsListener.EATS_PACKAGE) =
        StatusBarNotification(pkg, pkg, id, null, 0, 0, 0, notification, Process.myUserHandle(), System.currentTimeMillis())

    private fun order(title: String, progress: Int = 30, short: String? = null, ongoing: Boolean = true) =
        Notification.Builder(context, "orders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setOngoing(ongoing)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setProgress(100, progress, false)
            .apply { if (short != null) extras.putCharSequence("android.shortCriticalText", short) }
            .build()

    private fun promo() = Notification.Builder(context, "promos")
        .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Sample offer").build()

    @Before fun reset() = OrderReader.onLost(context)

    @Test fun etaOnlyUpdateReplacesTheState() {
        OrderReader.onPosted(context, posted(order("Sample status", short = "12 min")))
        assertEquals("12 min", OrderStore.state?.timeLeft)
        OrderReader.onPosted(context, posted(order("Sample status", short = "9 min")))
        assertEquals("9 min", OrderStore.state?.timeLeft)
    }

    @Test fun theOrderWinsOverAPromoAndRemovalFallsBack() {
        val first = posted(order("First order", progress = 20), id = 1)
        val second = posted(order("Second order", progress = 40, ongoing = false), id = 2)
        OrderReader.onPosted(context, first)
        OrderReader.onPosted(context, second)
        OrderReader.onPosted(context, posted(promo(), id = 3))
        assertEquals("First order", OrderStore.state?.title)
        OrderReader.onRemoved(context, first.key)
        assertEquals("Second order", OrderStore.state?.title)
        OrderReader.onRemoved(context, second.key)
        assertNull(OrderStore.state)
    }

    @Test fun disconnectionClearsAndReconnectionRestores() {
        val order = posted(order("Sample status"))
        OrderReader.onPosted(context, order)
        OrderReader.onLost(context)
        assertNull(OrderStore.state)
        OrderReader.onPosted(context, order)
        assertEquals("Sample status", OrderStore.state?.title)
        OrderReader.onLost(context)
    }
}
