package dev.marco.smartspacer.micrographics

import android.content.Context
import androidx.core.content.edit

/** The target's font: a system family, or null for the host's default */
enum class TargetFont(val family: String?) {
    NORMAL(null),
    MONOSPACE("monospace");

    companion object {
        val DEFAULT = NORMAL

        /** A missing or unrecognised stored value reads as the default */
        fun fromStored(value: String?): TargetFont = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

private const val PREFERENCES = "micrographics_settings"
private const val KEY_FONT = "target_font"

private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

fun targetFont(context: Context): TargetFont = TargetFont.fromStored(preferences(context).getString(KEY_FONT, null))

fun saveTargetFont(context: Context, font: TargetFont) = preferences(context).edit { putString(KEY_FONT, font.name) }
