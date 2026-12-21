package dev.marco.smartspacer.micrographics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.kieronquinn.app.smartspacer.sdk.provider.SmartspacerTargetProvider
import dev.marco.smartspacer.micrographics.model.derivePresentation
import dev.marco.smartspacer.settings.SectionHeader
import dev.marco.smartspacer.settings.SettingsChoiceGroup
import dev.marco.smartspacer.settings.SettingsPreview
import dev.marco.smartspacer.settings.SettingsScaffold
import dev.marco.smartspacer.settings.SettingsTheme
import dev.marco.smartspacer.settings.SmartspacerPreview
import dev.marco.smartspacer.settings.SourceCode
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

/** The plugin's settings screen: an example card preview (and, in debug builds, its sample state). */
class MicrographicsSettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { SettingsTheme { MicrographicsSettings() } }
    }
}

private const val SOURCE_URL = "https://github.com/INFORMATION89/infooo-Smartspacer-Plugins"
private const val MILLIS_PER_MINUTE = 60_000L

@Composable
private fun MicrographicsSettings() {
    val context = LocalContext.current
    var sampleState by remember { mutableStateOf(debugSampleState(context)) }

    var font by remember { mutableStateOf(targetFont(context)) }

    // The card shows the time until the sample event, so it is rebuilt when the minute ticks
    var minute by remember { mutableLongStateOf(System.currentTimeMillis() / MILLIS_PER_MINUTE) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(MILLIS_PER_MINUTE - System.currentTimeMillis() % MILLIS_PER_MINUTE)
            minute = System.currentTimeMillis() / MILLIS_PER_MINUTE
        }
    }
    val eventTitle = stringResource(R.string.sample_event_title)
    // Only when the minute or the sample state changes, not on every recomposition. Always synthetic data.
    val target = remember(sampleState, font, minute) {
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val presentation = derivePresentation(SampleData.create(now, zone, eventTitle, sampleState), now, zone)
        MicrographicsTargetBuilder(context, presentation, isPreview = true, zone = zone, font = font).build("").create()
    }

    SettingsScaffold(
        title = stringResource(R.string.app_name),
        source = SourceCode(SOURCE_URL, stringResource(R.string.source_code), BuildConfig.VERSION_NAME),
    ) {
        item {
            // Keyed by the user's choices, so the minute tick updates the card without a fade
            SettingsPreview(isExample = true) { SmartspacerPreview(target, contentKey = sampleState to font) }
        }
        item { SectionHeader(R.string.font_section) }
        item {
            SettingsChoiceGroup(TargetFont.entries, font, ::fontLabel) { chosen ->
                font = chosen
                saveTargetFont(context, chosen)
                SmartspacerTargetProvider.notifyChange(context, MicrographicsTargetProvider::class.java)
            }
        }
        debugSampleStateSection(sampleState) { chosen ->
            sampleState = chosen
            saveDebugSampleState(context, chosen)
            SmartspacerTargetProvider.notifyChange(context, MicrographicsTargetProvider::class.java)
        }
    }
}

private fun fontLabel(font: TargetFont) = when (font) {
    TargetFont.NORMAL -> R.string.font_normal
    TargetFont.MONOSPACE -> R.string.font_monospace
}
