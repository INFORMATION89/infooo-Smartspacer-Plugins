package dev.marco.smartspacer.micrographics

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Icon as AndroidIcon
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kieronquinn.app.smartspacer.sdk.client.views.SmartspacerView
import com.kieronquinn.app.smartspacer.sdk.client.views.base.SmartspacerBasePageView.SmartspaceTargetInteractionListener
import com.kieronquinn.app.smartspacer.sdk.model.SmartspaceTarget
import com.kieronquinn.app.smartspacer.sdk.model.uitemplatedata.Icon
import com.kieronquinn.app.smartspacer.sdk.model.uitemplatedata.Text
import com.kieronquinn.app.smartspacer.sdk.utils.TargetTemplate
import dev.marco.smartspacer.micrographics.model.derivePresentation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId

private val SILENT = object : SmartspaceTargetInteractionListener {
    override fun onInteraction(target: SmartspaceTarget, actionId: String?) = Unit
    override fun onLongPress(target: SmartspaceTarget) = true
    override fun launch(isBlocking: Boolean, block: () -> Unit) = Unit
}

private const val ICON_PIXELS = 48

private fun View.all(): Sequence<View> = sequence {
    yield(this@all)
    if (this@all is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).all())
}

/** Runs the official client renderer, and RemoteViews inflation as a widget host does it */
@RunWith(AndroidJUnit4::class)
class RendererTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun preview(font: TargetFont): SmartspaceTarget {
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val data = SampleData.create(now, zone, "Sample event")
        return MicrographicsTargetBuilder(context, derivePresentation(data, now, zone), true, zone, font).build("").create()
    }

    private fun render(vararg targets: SmartspaceTarget, tint: Int = Color.BLACK, check: (SmartspacerView) -> Unit) {
        ActivityScenario.launch(MicrographicsSettingsActivity::class.java).use { scenario ->
            lateinit var view: SmartspacerView
            scenario.onActivity { activity ->
                view = SmartspacerView(activity)
                activity.setContentView(FrameLayout(activity).apply { addView(view) })
                for (target in targets) view.setTarget(target, SILENT, tint, false)
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            scenario.onActivity { check(view) }
        }
    }

    @Test fun rapidFontChangesLeaveOnlyTheLastCard() {
        val targets = List(20) { preview(if (it % 2 == 0) TargetFont.MONOSPACE else TargetFont.NORMAL) }
        render(*targets.toTypedArray()) { view ->
            val titles = view.all().filter { it.id == R.id.mg_secondary_title }.toList()
            assertEquals(1, titles.size)
            assertTrue("the card has no size", view.width > 0 && view.height > 0)
            val line = view.all().first { it.id == R.id.mg_primary_line } as ViewGroup
            val last = line.getChildAt(line.childCount - 1)
            assertTrue("line 1 is clipped", last.right <= line.width)
        }
    }

    @Test fun previewCarriesNoActions() {
        val target = preview(TargetFont.NORMAL)
        assertEquals(null, target.headerAction?.intent)
        assertEquals(null, target.headerAction?.pendingIntent)
        assertEquals(null, target.baseAction?.intent)
        assertEquals(null, target.baseAction?.pendingIntent)
        assertEquals(null, target.sourceNotificationKey)
        assertTrue(target.actionChips.isEmpty())
        assertTrue(target.iconGrid.isEmpty())
    }

    /** The preview survives the activity being recreated, with a stored font choice */
    @Test fun settingsSurviveRecreation() {
        for (font in TargetFont.entries) {
            saveTargetFont(context, font)
            ActivityScenario.launch(MicrographicsSettingsActivity::class.java).use { scenario ->
                repeat(3) { scenario.recreate() }
                assertEquals(font, targetFont(context))
            }
        }
        saveTargetFont(context, TargetFont.DEFAULT)
    }

    /** A widget host inflates with a restricted context; the monospace span has to survive that */
    @Test fun fontChoiceSurvivesARestrictedHostContext() {
        for (font in TargetFont.entries) {
            val spec = MicrographicsTargetBuilder(context, derivePresentation(
                SampleData.create(Instant.now(), ZoneId.systemDefault(), "Sample event"), Instant.now(), ZoneId.systemDefault(),
            ), true, font = font).spec()
            val views = TargetRemoteViews.create(context, spec)
            val host = context.createPackageContext(context.packageName, Context.CONTEXT_RESTRICTED)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val root = views.apply(host, FrameLayout(host))
                val text = root.findViewById<TextView>(R.id.mg_secondary_title).text
                val families = (text as? Spanned)?.getSpans(0, text.length, TypefaceSpan::class.java)?.map { it.family }.orEmpty()
                assertEquals(listOfNotNull(font.family), families)
            }
        }
    }

    // --- icon tinting, with synthetic red icons ---

    private fun redIcon(): AndroidIcon {
        val bitmap = Bitmap.createBitmap(ICON_PIXELS, ICON_PIXELS, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.RED)
        return AndroidIcon.createWithBitmap(bitmap)
    }

    private fun basic(shouldTint: Boolean): SmartspaceTarget = TargetTemplate.Basic(
        id = "fixture_$shouldTint",
        componentName = ComponentName(context, MicrographicsTargetProvider::class.java),
        featureType = SmartspaceTarget.FEATURE_UNDEFINED,
        title = Text("Fixture"),
        subtitle = Text("Fixture"),
        icon = Icon(redIcon(), shouldTint = shouldTint),
    ).create()

    /** The colour at the centre of the first rendered image that shows the fixture icon */
    private fun renderedIconColor(shouldTint: Boolean, tint: Int): Int {
        var color = 0
        render(basic(shouldTint), tint = tint) { view ->
            val image = view.all().filterIsInstance<ImageView>().first { it.drawable != null && it.isShown && it.width > 0 }
            val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
            image.draw(Canvas(bitmap))
            color = bitmap.getPixel(image.width / 2, image.height / 2)
        }
        return color
    }

    @Test fun tintableIconsTakeTheRendererTint() {
        assertEquals(Color.WHITE, renderedIconColor(shouldTint = true, tint = Color.WHITE))
        assertEquals(Color.BLACK, renderedIconColor(shouldTint = true, tint = Color.BLACK))
    }

    @Test fun colouredIconsKeepTheirColourWhenMarkedUntinted() {
        assertEquals(Color.RED, renderedIconColor(shouldTint = false, tint = Color.WHITE))
        assertEquals(Color.RED, renderedIconColor(shouldTint = false, tint = Color.BLACK))
    }
}
