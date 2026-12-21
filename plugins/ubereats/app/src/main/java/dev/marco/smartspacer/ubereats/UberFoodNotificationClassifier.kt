package dev.marco.smartspacer.ubereats

/** Pure notification-text/channel heuristics used only for the Uber app's mixed feed. */
internal object UberFoodNotificationClassifier {
    private val FOOD_CHANNEL = Regex("eats|order|deliver|food", RegexOption.IGNORE_CASE)
    private val FOOD_WORDS = Regex(
        "\\b(order|food|restaurant|courier|delivery|delivered|pedido|comida|restaurante|repartidor|entrega)",
        RegexOption.IGNORE_CASE
    )
    private val RIDE_WORDS = Regex("\\b(driver|ride|trip|conductor|viaje)", RegexOption.IGNORE_CASE)

    /**
     * Treat a food-oriented channel as sufficient evidence. Otherwise require food wording and
     * reject wording that also looks like an ordinary ride/trip.
     *
     * This is a candidate filter, not final order validation: OrderReader's notification score
     * still decides whether the notification is sufficiently like live order tracking.
     */
    fun looksLikeFoodOrder(channelId: String?, title: String, body: String?): Boolean {
        if (channelId?.let(FOOD_CHANNEL::containsMatchIn) == true) return true
        val words = listOfNotNull(title, body).joinToString(" ")
        return FOOD_WORDS.containsMatchIn(words) && !RIDE_WORDS.containsMatchIn(words)
    }
}

/** Matches the dedicated layout observed on Uber Eats' persistent order notification. */
internal object UberEatsPersistentOrderLayout {
    private const val TEMPLATE = "android.app.Notification\$DecoratedCustomViewStyle"
    private const val LAYOUT_NAME = "ub__persistent_push_layout"
    // The observed live notification refreshed about every minute but stayed posted after delivery.
    private const val REFRESH_TIMEOUT_MILLIS = 3 * 60 * 1000L

    fun expiresAt(postTime: Long): Long = postTime + REFRESH_TIMEOUT_MILLIS

    fun matches(
        sourcePackage: String,
        template: String?,
        collapsedLayoutId: Int?,
        expandedLayoutId: Int?,
        layoutName: (Int) -> String?
    ): Boolean = sourcePackage == EatsListener.EATS_PACKAGE &&
        template == TEMPLATE &&
        collapsedLayoutId != null &&
        collapsedLayoutId == expandedLayoutId &&
        layoutName(collapsedLayoutId) == LAYOUT_NAME
}

/** Scoring inputs extracted from Android notifications so the decision is easy to unit-test. */
internal object OrderNotificationScoring {
    fun score(
        isProgressStyle: Boolean,
        isPromoted: Boolean,
        hasProgress: Boolean,
        isOngoing: Boolean,
        hasOrderCategory: Boolean,
        hasEtaOrCriticalText: Boolean
    ): Int =
        (if (isProgressStyle) 3 else 0) +
            (if (isPromoted) 2 else 0) +
            (if (hasProgress) 2 else 0) +
            (if (isOngoing) 1 else 0) +
            (if (hasOrderCategory) 1 else 0) +
            (if (hasEtaOrCriticalText) 1 else 0)
}
