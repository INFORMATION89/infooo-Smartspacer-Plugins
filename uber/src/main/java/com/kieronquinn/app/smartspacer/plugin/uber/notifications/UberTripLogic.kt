package com.kieronquinn.app.smartspacer.plugin.uber.notifications

import kotlin.math.roundToInt

/** The pure decisions of [UberNotificationProvider], separate so they can be tested on the JVM */
internal object UberTripLogic {

    //Below this, an Uber notification probably isn't the active trip (eg. a background service)
    private const val MIN_SCORE = 2

    /** How much a notification looks like the live trip, higher is better */
    fun score(
        isRichLayout: Boolean,
        isProgressStyle: Boolean,
        isPromoted: Boolean,
        hasProgress: Boolean,
        isOngoing: Boolean,
        hasTripCategory: Boolean,
        hasImage: Boolean
    ): Int = listOf(
        isRichLayout to 3,
        isProgressStyle to 3,
        isPromoted to 2,
        hasProgress to 2,
        isOngoing to 1,
        hasTripCategory to 1,
        hasImage to 1
    ).sumOf { (matches, points) -> if(matches) points else 0 }

    fun isTrip(score: Int): Boolean = score >= MIN_SCORE

    /** 0..1, or null when the notification has no usable maximum */
    fun progressFraction(progress: Int, max: Int): Float? {
        if(max <= 0) return null
        return (progress / max.toFloat()).coerceIn(0f, 1f)
    }

    /** "40%" for text-only surfaces such as AOD, or null without usable progress */
    fun progressPercentage(progress: Float?): String? = progress
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0f, 1f)
        ?.let { "${(it * 100).roundToInt()}%" }

    /**
     * The card subtitle with the percentage appended when enabled. AOD and other text-only
     * surfaces hide the rendered image, so the percentage has to be in the text to stay visible.
     */
    fun subtitleWithPercentage(subtitle: String, progress: Float?, show: Boolean): String {
        val percentage = if (show) progressPercentage(progress) else null
        if (percentage == null) return subtitle
        return listOf(subtitle, percentage).filter { it.isNotBlank() }.joinToString(SEPARATOR)
    }

    private const val SEPARATOR = " · "

}
