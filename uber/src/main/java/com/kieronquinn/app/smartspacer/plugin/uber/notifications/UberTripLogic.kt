package com.kieronquinn.app.smartspacer.plugin.uber.notifications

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

}
