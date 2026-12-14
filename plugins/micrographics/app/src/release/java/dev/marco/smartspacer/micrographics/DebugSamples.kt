package dev.marco.smartspacer.micrographics

import android.content.Context
import androidx.compose.foundation.lazy.LazyListScope

/** Release builds have no sample-state selector: these do nothing (see the debug source set). */
@Suppress("UNUSED_PARAMETER")
fun debugSampleState(context: Context): SampleState = SampleState.UPCOMING

@Suppress("UNUSED_PARAMETER")
fun saveDebugSampleState(context: Context, state: SampleState) = Unit

@Suppress("UNUSED_PARAMETER")
fun LazyListScope.debugSampleStateSection(selected: SampleState, onSelect: (SampleState) -> Unit) = Unit
