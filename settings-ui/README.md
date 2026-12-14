# settings-ui

Shared Android library with the Material 3 Expressive settings presentation first built for
Transit GO (`plugins/transitgo`, origin/main), lifted out so other plugins can reuse it.
Package and namespace: `dev.marco.smartspacer.settings`. Behaviour and visuals are the Transit GO
originals; only names and strings were de-specialised. Transit GO itself is not wired to it yet.

## Origin

| Here | Transit GO original |
| --- | --- |
| `SettingsTheme` | `SettingsTheme.kt` |
| `SettingsTokens` | `TransitGoSettingsTokens.kt` (app-specific item keys removed, preview tokens added) |
| `SettingsMotion` (`rememberPullToOpen`) | `SettingsMotion.kt`, unchanged apart from two pure helpers extracted for tests |
| `SectionHeader`, `Position`, `SettingRow`, `IconBadge`, `RowTexts`, `FadingText` | `SettingsComponents.kt` (`AccessRow` stays in the app) |
| `SettingsScaffold`, `SourceCode`, `SettingsEndLayout` | `TransitGoSettingsScreen.kt` lines 144-475 |
| `SettingsPreview` | the container in `SettingsPreview.kt` |
| `SmartspacerPreview` | new; renders a `SmartspaceTarget` with the SDK's `SmartspacerView` |

## API

```kotlin
@Composable fun SettingsTheme(content: @Composable () -> Unit)

@Composable fun SettingsScaffold(
    title: String, source: SourceCode, modifier: Modifier = Modifier,
    endLayout: SettingsEndLayout = SettingsEndLayout(),
    content: LazyListScope.() -> Unit
)
class SourceCode(val url: String, val label: String, val version: String? = null)
class SettingsEndLayout(items: List<String>, rows: List<String>, rowsAfterCard: Set<String>)

@Composable fun SettingsPreview(modifier: Modifier = Modifier, isExample: Boolean = false, content: @Composable ColumnScope.() -> Unit)
@Composable fun SmartspacerPreview(target: SmartspaceTarget?, modifier: Modifier = Modifier, contentKey: Any? = Unit)

@Composable fun SectionHeader(@StringRes text: Int)
enum class Position { First, Middle, Last, Single }; fun Position.shape(): Shape
@Composable fun SettingRow(icon, iconShape, @StringRes title, @StringRes summary, position, badgeColor, onClick, trailing)
@Composable fun IconBadge(icon: ImageVector, shape: Shape, accent: Color? = null)
@Composable fun RowTexts(@StringRes title: Int, @StringRes summary: Int, modifier: Modifier)
@Composable fun FadingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier)
object SettingsTokens
```

`SmartspacerPreview` always passes a no-op interaction listener (a null one lets the SDK run the
target's tap actions), blocks touches at the Compose level without stopping list scrolling, calls
`setTarget` only when the target or tint changes, and wraps its content height. It fades only the
incoming card, when `contentKey` changes, using a plain view alpha animation: no AndroidX Transition or `AnimatedContent`
around `setTarget`, because the SDK rebuilds its child views there and outgoing transitions crash
(`IllegalStateException` in `BoundView.onAttachedToWindow`).

## Fonts and licence (open decision)

`res/font/google_sans_text_{regular,medium,bold}.ttf` are copied byte for byte from Transit GO.
Their licence has not been decided by the owner: the repository carries no licence or notice for
them (only the GPLv3 for the code), and Google Sans Text is not published under an open font
licence. Resolve this before publishing a release that bundles them: ship under a licence that
allows it, or switch `SettingsTheme` to an open font.

## Not done here

Used only by `:micrographics`; `SettingsChoiceGroup` was added for it. Strings for rows are the app's own; this module only ships `Example` /
`Ejemplo` (`settings_preview_example`) and the GitHub icon (`ic_settings_github`).
