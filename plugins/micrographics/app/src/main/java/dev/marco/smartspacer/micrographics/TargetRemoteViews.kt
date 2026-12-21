package dev.marco.smartspacer.micrographics

import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.style.TypefaceSpan
import android.view.View
import android.widget.RemoteViews
import dev.marco.smartspacer.micrographics.model.WeatherCondition

/**
 * Renders a [TargetSpec] into RemoteViews. Display only: there are deliberately no click handlers,
 * so the same views are safe in the settings preview.
 */
object TargetRemoteViews {
    fun create(context: Context, spec: TargetSpec): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.micrographics_target)
        views.setText(R.id.mg_weekday, spec.weekday, spec.font)
        views.setText(R.id.mg_day, spec.day, spec.font)
        views.setText(R.id.mg_month, spec.month, spec.font)

        val weather = spec.weather
        views.setVisible(R.id.mg_temperature_group, weather?.temperature != null)
        views.setVisible(R.id.mg_weather_icon, weather != null)
        views.setVisible(R.id.mg_condition, weather != null)
        if (weather != null) {
            views.setImageViewResource(R.id.mg_weather_icon, weatherIcon(weather.condition))
            views.setText(R.id.mg_condition, weather.label, spec.font)
            if (weather.temperature != null) {
                views.setText(R.id.mg_temperature, weather.temperature, spec.font)
                views.setText(R.id.mg_unit, weather.unit, spec.font)
            }
        }

        val secondary = spec.secondary
        views.setText(R.id.mg_secondary_title, secondary.title, spec.font)
        views.setVisible(R.id.mg_secondary_status, secondary.status != null)
        if (secondary.status != null) views.setText(R.id.mg_secondary_status, secondary.status, spec.font)
        return views
    }

    /**
     * RemoteViews has no typeface setter and hosts ignore the plugin's own fonts, so the choice is
     * a system font family carried as a span, which survives the trip to the host.
     */
    private fun RemoteViews.setText(id: Int, text: String?, font: TargetFont) {
        if (text == null) return
        val family = font.family
        if (family == null) {
            setTextViewText(id, text)
        } else {
            val spanned = SpannableString(text)
            spanned.setSpan(TypefaceSpan(family), 0, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setTextViewText(id, spanned)
        }
    }

    private fun RemoteViews.setVisible(id: Int, visible: Boolean) =
        setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)

    private fun weatherIcon(condition: WeatherCondition) = when (condition) {
        WeatherCondition.CLEAR -> R.drawable.mg_weather_clear
        WeatherCondition.PARTLY_CLOUDY -> R.drawable.mg_weather_partly_cloudy
        WeatherCondition.CLOUDY -> R.drawable.mg_weather_cloudy
        WeatherCondition.FOG -> R.drawable.mg_weather_fog
        WeatherCondition.DRIZZLE -> R.drawable.mg_weather_drizzle
        WeatherCondition.RAIN -> R.drawable.mg_weather_rain
        WeatherCondition.SNOW -> R.drawable.mg_weather_snow
        WeatherCondition.THUNDERSTORM -> R.drawable.mg_weather_thunderstorm
        // Never shown: unknown weather is dropped before it reaches the spec
        WeatherCondition.UNKNOWN -> R.drawable.mg_weather_cloudy
    }
}
