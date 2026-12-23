package dev.marco.smartspacer.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * The preview container at the top of a settings screen: a darker fill with a lighter outline,
 * both tinted from the wallpaper's primary color, that springs to its new height when its
 * [content] changes size. With [isExample], an "Example" note sits under it (outside it, so
 * the container itself looks exactly like the real card).
 */
@Composable
fun SettingsPreview(
    modifier: Modifier = Modifier,
    isExample: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Surface(
            shape = RoundedCornerShape(SettingsTokens.PREVIEW_CORNER),
            color = lerp(colors.primaryContainer, colors.surfaceContainerLowest, SettingsTokens.PREVIEW_FILL_BLEND),
            border = BorderStroke(SettingsTokens.PREVIEW_BORDER, lerp(colors.primaryContainer, colors.primary, SettingsTokens.PREVIEW_BORDER_BLEND)),
            modifier = Modifier.fillMaxWidth().padding(bottom = SettingsTokens.PREVIEW_GAP_BELOW)
                .animateContentSize(spring<IntSize>(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        ) {
            Column(Modifier.fillMaxWidth().padding(SettingsTokens.PREVIEW_PADDING), content = content)
        }
        // Note under the card
        if (isExample) {
            Text(
                stringResource(R.string.settings_preview_example),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
            )
        }
    }
}
