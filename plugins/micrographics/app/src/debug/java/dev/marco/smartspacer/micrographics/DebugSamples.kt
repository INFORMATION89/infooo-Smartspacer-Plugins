package dev.marco.smartspacer.micrographics

import android.content.Context
import androidx.compose.foundation.lazy.LazyListScope
import androidx.core.content.edit
import dev.marco.smartspacer.settings.SectionHeader
import dev.marco.smartspacer.settings.SettingsChoiceGroup

/**
 * Debug builds only: chooses which synthetic calendar situation the target and preview show, for
 * checking each one on a device. The release source set has an empty counterpart of this file.
 */
private const val PREFERENCES = "micrographics_debug"
private const val KEY_STATE = "sample_state"

fun debugSampleState(context: Context): SampleState {
    val stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_STATE, null)
    return SampleState.entries.firstOrNull { it.name == stored } ?: SampleState.UPCOMING
}

fun saveDebugSampleState(context: Context, state: SampleState) {
    context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit { putString(KEY_STATE, state.name) }
}

fun LazyListScope.debugSampleStateSection(selected: SampleState, onSelect: (SampleState) -> Unit) {
    item { SectionHeader(R.string.debug_sample_section) }
    item { SettingsChoiceGroup(SampleState.entries, selected, ::label, onSelect) }
}

private fun label(state: SampleState) = when (state) {
    SampleState.UPCOMING -> R.string.debug_sample_upcoming
    SampleState.ONGOING -> R.string.debug_sample_ongoing
    SampleState.LATER -> R.string.debug_sample_later
    SampleState.ALL_CLEAR -> R.string.debug_sample_all_clear
    SampleState.NO_CALENDAR -> R.string.debug_sample_no_calendar
}
