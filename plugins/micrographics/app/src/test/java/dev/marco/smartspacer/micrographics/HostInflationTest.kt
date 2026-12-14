package dev.marco.smartspacer.micrographics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * A Smartspacer host adds these layouts into its own view tree. The root's layout_* attributes are
 * then resolved against the host's resources, so an app reference there breaks the whole widget
 * ("You must supply a layout_height attribute"). The settings preview cannot catch this.
 */
class HostInflationTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"

    /** Every layout in the module is a RemoteViews layout (the settings screen is Compose) */
    private fun roots(): Map<String, Element> {
        // Includes qualified folders such as layout-land
        val files = File("src/main/res").listFiles().orEmpty()
            .filter { it.name == "layout" || it.name.startsWith("layout-") }
            .flatMap { it.listFiles().orEmpty().toList() }
        assertTrue("no layouts found", files.isNotEmpty())
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return files.associate { it.path to factory.newDocumentBuilder().parse(it).documentElement }
    }

    @Test fun rootLayoutAttributesNeedNoAppResources() {
        for ((path, root) in roots()) {
            for (i in 0 until root.attributes.length) {
                val attribute = root.attributes.item(i)
                if (attribute.localName?.startsWith("layout_") != true) continue
                val value = attribute.nodeValue
                val hostSafe = !(value.startsWith("@") || value.startsWith("?")) || value.startsWith("@android:")
                assertTrue("$path root ${attribute.nodeName}=$value", hostSafe)
            }
            for (required in listOf("layout_width", "layout_height")) {
                assertTrue("$path root has no $required", root.getAttributeNS(androidNs, required).isNotEmpty())
            }
        }
    }

    /** A root theme would override how the host colours the text */
    @Test fun rootSetsNoTheme() {
        for ((path, root) in roots()) {
            assertEquals(path, "", root.getAttributeNS(androidNs, "theme"))
        }
    }

    /** The host's FrameLayout ignores its own gravity, so the root has to centre itself */
    @Test fun rootCentresItselfVertically() {
        for ((path, root) in roots()) {
            assertEquals(path, "center_vertical", root.getAttributeNS(androidNs, "layout_gravity"))
        }
    }

    /** A host cannot load another app's fonts, so a bundled font would only show in our own preview */
    @Test fun layoutsUseNoAppFonts() {
        for (path in roots().keys) assertFalse(path, File(path).readText().contains("=\"@font/"))
    }

    /** The sample-state selector must not exist in release builds */
    @Test fun sampleSelectorIsDebugOnly() {
        val shipped = listOf("src/main/res", "src/release").flatMap { File(it).walk().filter(File::isFile).toList() }
        assertTrue("no sources found", shipped.isNotEmpty())
        for (file in shipped) {
            val text = file.readText()
            assertFalse(file.path, text.contains("debug_sample_"))
        }
        assertTrue(File("src/debug/res/values/strings.xml").readText().contains("debug_sample_"))
    }
}
