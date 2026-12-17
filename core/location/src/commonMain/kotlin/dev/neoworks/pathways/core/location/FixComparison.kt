package dev.neoworks.pathways.core.location

import dev.neoworks.pathways.core.model.Location

private const val SIGNIFICANT_AGE_MILLIS = 2 * 60 * 1000L
private const val SIGNIFICANT_ACCURACY_LOSS_METERS = 200f

/**
 * Whether this fix should replace [current] when several providers (GPS, network) report at once:
 * the heuristic from the Android location guide. A newer fix wins unless it is much less accurate,
 * and a clearly more accurate one wins even if older. Platform-independent so it can be tested.
 */
internal fun Location.isBetterThan(current: Location?): Boolean {
    if (current == null) return true
    val ageDelta = timestampMillis - current.timestampMillis
    if (ageDelta > SIGNIFICANT_AGE_MILLIS) return true
    if (ageDelta < -SIGNIFICANT_AGE_MILLIS) return false

    val accuracyLoss = (accuracyMeters ?: Float.MAX_VALUE) - (current.accuracyMeters ?: Float.MAX_VALUE)
    return when {
        accuracyLoss < 0 -> true
        ageDelta > 0 && accuracyLoss <= SIGNIFICANT_ACCURACY_LOSS_METERS -> true
        else -> false
    }
}
