# Micrographics

A small Smartspacer plugin: one two-line target, all upper case.

- **Line 1:** weekday, a filled day-of-month pill, an outlined month pill, temperature with its unit (C or F) in a circle, a weather symbol and the condition in a filled pill.
- **Line 2:** the next calendar event, with its status ("in 12 min", "ends in 20m" or the start time) inside an L-shaped bracket; "All clear" when nothing is left today, "No calendar" when none is available.
- Transparent background, no clock, no blur. Hosts that cannot render custom layouts show a standard two-line Basic target.

One setting, target font: Normal (system default) or Monospace. Geist cannot be offered: a host ignores another app's `@font` resources.

## Status

Static target with a settings preview. Release builds show the real date only (no weather, no calendar); debug builds use clearly synthetic sample data and have a sample-state selector in settings. Real data sources are not integrated, and the layout still needs device validation. See `plan.md` in the repository root.

## Device acceptance checklist

Record PASS, FAIL or NOT TESTED with device and Android version.

1. Install the debug APK; the target is offered in Smartspacer and added.
2. Renders in the Smartspacer widget, on the Pixel home screen, lock screen and AOD. Note where only the Basic fallback shows.
3. All five sample states keep two start-aligned lines.
4. Normal and Monospace each change the target and preview at once, and survive closing the app.
5. No clipping in English and Spanish, with a long title and the largest font size.
6. Readable on light and dark wallpapers, and with the widget colour forced white and black (known open item R6).
7. Spacing and weight next to a native Smartspacer target (R2).
8. Date and countdown update on the minute and at midnight.
9. Settings: header blur and shadow, Source pill tap and pull-to-open, rotation; tapping the preview does nothing.
10. Existing plugins, with real notifications: Uber Rides settings for two instances; Uber Eats percentage and food/ride separation; Transit GO route chip and arrival time.

## Permissions

None. The plugin declares no permissions and reads nothing beyond the system date.
